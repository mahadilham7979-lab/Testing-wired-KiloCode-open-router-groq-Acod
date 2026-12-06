package com.sofi.universal.permissions

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** Unit tests for [PermissionPolicy] (pure JVM, no Android Context). */
class PermissionPolicyTest {

    @Test
    fun aiHostComplete_isSensitive() {
        val spec = PermissionPolicy.spec("ai_host.complete")
        assertNotNull(spec)
        assertEquals(PermissionPolicy.Risk.SENSITIVE, spec!!.risk)
    }

    @Test
    fun deviceApps_isSensitive() {
        val spec = PermissionPolicy.spec("device.apps")
        assertNotNull(spec)
        assertEquals(PermissionPolicy.Risk.SENSITIVE, spec!!.risk)
    }

    @Test
    fun deviceNormalCapabilities_areNormal() {
        listOf(
            "device.info",
            "device.launch",
            "device.battery",
            "device.storage",
            "device.connectivity",
        ).forEach { id ->
            val spec = PermissionPolicy.spec(id)
            assertNotNull("missing spec $id", spec)
            assertEquals("wrong risk for $id", PermissionPolicy.Risk.NORMAL, spec!!.risk)
        }
    }

    @Test
    fun unknownCapability_returnsNull() {
        assertNull(PermissionPolicy.spec("does.not.exist"))
    }

    @Test
    fun allSpecsHaveUniqueIds() {
        val ids = PermissionPolicy.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}