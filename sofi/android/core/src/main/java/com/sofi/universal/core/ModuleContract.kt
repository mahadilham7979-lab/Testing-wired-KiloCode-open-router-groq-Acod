package com.sofi.universal.core

/**
 * Contract every optional module implements so the core command engine can route
 * work to it without a compile-time dependency.
 */
interface ModuleContract {
    val id: String
    val featureFlag: String
    fun capabilities(): List<String>
    suspend fun execute(command: String, args: Map<String, Any?>): CommandResult
}