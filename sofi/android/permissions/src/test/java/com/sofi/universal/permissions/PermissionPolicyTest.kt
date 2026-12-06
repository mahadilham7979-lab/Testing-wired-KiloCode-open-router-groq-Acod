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
    fun unknownCapability_returnsNull() {
        assertNull(PermissionPolicy.spec("does.not.exist"))
    }

    @Test
    fun allSpecsHaveUniqueIds() {
        val ids = PermissionPolicy.ALL.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }
}