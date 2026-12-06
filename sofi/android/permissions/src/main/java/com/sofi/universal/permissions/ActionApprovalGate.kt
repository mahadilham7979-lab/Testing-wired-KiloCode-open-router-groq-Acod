package com.sofi.universal.permissions

/**
 * Per-action approval gate.
 *
 * This is DISTINCT from [PermissionManager]'s persistent capability grants: a
 * capability grant alone NEVER satisfies this gate. A sensitive action must be
 * approved for the CURRENT action, every time.
 *
 * Production default is DENY ([DenyAllActionApprovalGate]) until the P11
 * approval UI exists. JVM tests inject a fake gate that approves specific
 * actions. This prevents a persistent permission grant from accidentally
 * unlocking app discovery.
 */
interface ActionApprovalGate {
    /** True only if the current action has been explicitly approved right now. */
    fun isApproved(action: String): Boolean
}

/** Default-deny gate used in production until the approval UI (P11) exists. */
class DenyAllActionApprovalGate : ActionApprovalGate {
    override fun isApproved(action: String): Boolean = false
}