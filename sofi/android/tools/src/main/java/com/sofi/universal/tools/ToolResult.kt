package com.sofi.universal.tools

/**
 * Result of preparing a tool launch. The actual launch is performed by the app
 * layer after the permission/approval check passes.
 */
sealed class ToolResult {
    data class Launch(val packageName: String?, val action: String, val extras: Map<String, Any?>) : ToolResult()
    data class Unavailable(val reason: String) : ToolResult()
    data class Blocked(val reason: String) : ToolResult()
}