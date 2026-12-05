package com.sofi.universal.core

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Core command engine. Always enabled. Routes commands to registered
 * [ModuleContract]s. Disabled features never register, so a change in one
 * module cannot break another.
 */
class CommandEngine(private val flags: FeatureFlags) {

    private val modules = LinkedHashMap<String, ModuleContract>()
    private val mutex = Mutex()

    fun register(module: ModuleContract) {
        if (!flags.isEnabled(module.featureFlag)) return
        modules[module.id] = module
    }

    fun unregister(id: String) {
        modules.remove(id)
    }

    fun registered(): Set<String> = modules.keys

    suspend fun dispatch(moduleId: String, command: String, args: Map<String, Any?> = emptyMap()): CommandResult = mutex.withLock {
        val module = modules[moduleId]
            ?: return@withLock CommandResult.Denied("Module '$moduleId' not available")
        if (!flags.isEnabled(module.featureFlag)) {
            return@withLock CommandResult.Denied("Feature '${module.featureFlag}' disabled")
        }
        try {
            module.execute(command, args)
        } catch (t: Throwable) {
            CommandResult.Failure("Module '$moduleId' failed: ${t.message}", t)
        }
    }
}