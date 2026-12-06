package com.sofi.universal.permissions

/**
 * Minimal read-only view of the permission system used by feature modules.
 * Implemented by [PermissionManager]; the narrow interface keeps modules
 * testable without an Android [android.content.Context].
 */
interface PermissionChecker {
    fun isGranted(id: String): Boolean
}