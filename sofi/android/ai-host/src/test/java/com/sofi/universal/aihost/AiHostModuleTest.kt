package com.sofi.universal.aihost

import com.sofi.universal.core.CommandResult
import com.sofi.universal.permissions.PermissionChecker
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Unit tests for [AiHostModule]. Uses fakes only (no Android Context, no
 * network) so they run on the JVM via :ai-host:testDebugUnitTest.
 */
class AiHostModuleTest {

    private class FakeClient(
        private val enabled: Boolean,
        private val authAvailable: Boolean = true,
        private val reply: AiHostReply? = null,
        private val error: Throwable? = null,
    ) : AiHostContract {
        var completeCalls = 0
            private set
        override val isEnabled: Boolean = enabled
        override val isAuthAvailable: Boolean = authAvailable
        override suspend fun complete(prompt: String, system: String?): AiHostReply {
            completeCalls++
            error?.let { throw it }
            return reply ?: AiHostReply("ok", "fake", "fake-model")
        }

        override suspend fun chat(messages: List<ChatMessage>): AiHostReply {
            error?.let { throw it }
            return reply ?: AiHostReply("ok", "fake", "fake-model")
        }
    }

    private class FakePerms(private val granted: Boolean) : PermissionChecker {
        override fun isGranted(id: String): Boolean = granted
    }

    @Test
    fun disabled_returnsAiHostDisabled_andNoNetwork() = runTest {
        val client = FakeClient(enabled = false)
        val module = AiHostModule(client, FakePerms(granted = true))
        val r = module.execute("complete", mapOf("prompt" to "hi"))
        assertTrue(r is CommandResult.Denied)
        assertTrue((r as CommandResult.Denied).reason.contains("AI_HOST_DISABLED"))
        assertEquals(0, client.completeCalls)
    }

    @Test
    fun authUnavailable_returnsAiHostDisabled_andNoNetwork() = runTest {
        val client = FakeClient(enabled = true, authAvailable = false)
        val module = AiHostModule(client, FakePerms(granted = true))
        val r = module.execute("complete", mapOf("prompt" to "hi"))
        assertTrue(r is CommandResult.Denied)
        assertTrue((r as CommandResult.Denied).reason.contains("AI_HOST_DISABLED"))
        assertEquals(0, client.completeCalls)
    }

    @Test
    fun permissionDenied_returnsDenied() = runTest {
        val module = AiHostModule(FakeClient(enabled = true), FakePerms(granted = false))
        val r = module.execute("complete", mapOf("prompt" to "hi"))
        assertTrue(r is CommandResult.Denied)
        assertTrue((r as CommandResult.Denied).reason.contains("ai_host.complete"))
    }

    @Test
    fun success_returnsTextWithProviderAndModel() = runTest {
        val module = AiHostModule(FakeClient(enabled = true), FakePerms(granted = true))
        val r = module.execute("complete", mapOf("prompt" to "hi"))
        assertTrue(r is CommandResult.Success)
        val s = r as CommandResult.Success
        assertEquals("ok", s.output)
        assertEquals("fake", s.data["provider"])
        assertEquals("fake-model", s.data["model"])
    }

    @Test
    fun clientError_returnsFailure() = runTest {
        val module = AiHostModule(
            FakeClient(enabled = true, error = RuntimeException("boom")),
            FakePerms(granted = true),
        )
        val r = module.execute("complete", mapOf("prompt" to "hi"))
        assertTrue(r is CommandResult.Failure)
    }

    @Test
    fun missingPrompt_returnsDenied() = runTest {
        val module = AiHostModule(FakeClient(enabled = true), FakePerms(granted = true))
        val r = module.execute("complete", emptyMap())
        assertTrue(r is CommandResult.Denied)
    }

    @Test
    fun authTokenFromArgs_isIgnored() = runTest {
        // Credentials must never be accepted through command arguments.
        val client = FakeClient(enabled = true)
        val module = AiHostModule(client, FakePerms(granted = true))
        val r = module.execute(
            "complete",
            mapOf("prompt" to "hi", "auth_token" to "attacker-supplied"),
        )
        assertTrue(r is CommandResult.Success)
        assertEquals(1, client.completeCalls)
    }

    @Test
    fun failureMessage_isSanitized_noRawBody() = runTest {
        val module = AiHostModule(
            FakeClient(enabled = true, error = AiHostException(500)),
            FakePerms(granted = true),
        )
        val r = module.execute("complete", mapOf("prompt" to "hi"))
        assertTrue(r is CommandResult.Failure)
        val f = r as CommandResult.Failure
        assertFalse(f.error.contains("raw"))
        assertTrue(f.error.contains("AI host request failed"))
    }
}