package com.sofi.universal.aihost

import com.sofi.universal.core.CommandResult
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * JVM unit tests for [ConversationModule]. Uses a real [ConversationStore]
 * (pure logic) — no Android Context, no network.
 */
class ConversationModuleTest {

    private fun module(store: ConversationStore = ConversationStore()) =
        ConversationModule(store)

    @Test
    fun append_success() = runTest {
        val m = module()
        val r = m.execute(
            "append",
            mapOf("conversationId" to "c1", "role" to "user", "content" to "hi"),
        )
        assertTrue(r is CommandResult.Success)
    }

    @Test
    fun append_invalidRole_denied() = runTest {
        val m = module()
        val r = m.execute(
            "append",
            mapOf("conversationId" to "c1", "role" to "bogus", "content" to "hi"),
        )
        assertTrue(r is CommandResult.Denied)
    }

    @Test
    fun append_oversizedMessage_denied() = runTest {
        val m = module(ConversationStore(maxMessageBytes = 5))
        val r = m.execute(
            "append",
            mapOf("conversationId" to "c1", "role" to "user", "content" to "123456"),
        )
        assertTrue(r is CommandResult.Denied)
    }

    @Test
    fun history_returnsOrderedMessages() = runTest {
        val m = module()
        m.execute("append", mapOf("conversationId" to "c1", "role" to "user", "content" to "a"))
        m.execute("append", mapOf("conversationId" to "c1", "role" to "assistant", "content" to "b"))
        val r = m.execute("history", mapOf("conversationId" to "c1"))
        assertTrue(r is CommandResult.Success)
        @Suppress("UNCHECKED_CAST")
        val messages = (r as CommandResult.Success).data["messages"] as List<Map<String, Any?>>
        assertEquals(2, messages.size)
        assertEquals("user", messages[0]["role"])
        assertEquals("assistant", messages[1]["role"])
    }

    @Test
    fun clear_success() = runTest {
        val m = module()
        m.execute("append", mapOf("conversationId" to "c1", "role" to "user", "content" to "a"))
        val r = m.execute("clear", mapOf("conversationId" to "c1"))
        assertTrue(r is CommandResult.Success)
        val h = m.execute("history", mapOf("conversationId" to "c1"))
        @Suppress("UNCHECKED_CAST")
        val messages = (h as CommandResult.Success).data["messages"] as List<*>
        assertTrue(messages.isEmpty())
    }

    @Test
    fun clearAll_success() = runTest {
        val m = module()
        m.execute("append", mapOf("conversationId" to "c1", "role" to "user", "content" to "a"))
        val r = m.execute("clear_all", emptyMap())
        assertTrue(r is CommandResult.Success)
    }

    @Test
    fun unknownCommand_denied() = runTest {
        val m = module()
        val r = m.execute("nope", mapOf("conversationId" to "c1"))
        assertTrue(r is CommandResult.Denied)
    }

    @Test
    fun missingConversationId_denied() = runTest {
        val m = module()
        val r = m.execute("history", emptyMap())
        assertTrue(r is CommandResult.Denied)
    }
}