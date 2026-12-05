package com.sofi.universal.core

/**
 * Unified result type returned by every command execution across modules.
 */
sealed class CommandResult {
    data class Success(val output: String, val data: Map<String, Any?> = emptyMap()) : CommandResult()
    data class Denied(val reason: String) : CommandResult()
    data class RequiresApproval(val action: String, val detail: String) : CommandResult()
    data class Failure(val error: String, val cause: Throwable? = null) : CommandResult()
}

fun CommandResult.isSuccess(): Boolean = this is CommandResult.Success