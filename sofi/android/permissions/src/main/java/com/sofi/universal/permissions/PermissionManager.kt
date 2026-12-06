package com.sofi.universal.permissions

import android.content.Context

/**
 * Strict default-deny permission manager. Nothing is granted silently.
 */
class PermissionManager(context: Context) : PermissionChecker {

    private val appContext = context.applicationContext
    private val granted = mutableSetOf<String>()
    private val approvals = mutableMapOf<String, Long>()

    override fun isGranted(id: String): Boolean {
        val spec = PermissionPolicy.spec(id) ?: return false
        if (id !in granted) return false
        return when (spec.risk) {
            PermissionPolicy.Risk.NORMAL -> true
            PermissionPolicy.Risk.SENSITIVE,
            PermissionPolicy.Risk.RESTRICTED -> approvals.containsKey(id)
        }
    }

    fun grant(id: String): Boolean {
        val spec = PermissionPolicy.spec(id) ?: return false
        if (spec.risk != PermissionPolicy.Risk.NORMAL) return false
        granted.add(id)
        return true
    }

    fun approve(id: String, userConfirmed: Boolean) {
        if (!userConfirmed) return
        val spec = PermissionPolicy.spec(id) ?: return
        if (spec.risk == PermissionPolicy.Risk.NORMAL) return
        granted.add(id)
        approvals[id] = System.currentTimeMillis()
    }

    fun revoke(id: String) {
        granted.remove(id)
        approvals.remove(id)
    }

    fun snapshot(): Map<String, Boolean> =
        PermissionPolicy.ALL.associate { it.id to isGranted(it.id) }
}