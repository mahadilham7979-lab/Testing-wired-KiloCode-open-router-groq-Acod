package com.sofi.universal.devicebridge

import android.content.Context
import com.sofi.universal.core.CommandResult
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.core.ModuleContract
import com.sofi.universal.permissions.PermissionManager

/**
 * Core device bridge module. Always enabled. Exposes safe, permission-checked
 * device queries to the command engine.
 */
class DeviceBridge(
    private val context: Context,
    private val permissions: PermissionManager,
) : ModuleContract {

    override val id = "device_bridge"
    override val featureFlag = FeatureFlags.CORE_DEVICE_BRIDGE

    private val info = DeviceInfoProvider(context)

    override fun capabilities(): List<String> = listOf("device.info")

    override suspend fun execute(command: String, args: Map<String, Any?>): CommandResult {
        if (!permissions.isGranted("device.info")) {
            return CommandResult.Denied("device.info not granted")
        }
        return when (command) {
            "info" -> CommandResult.Success("device info", info.summary())
            else -> CommandResult.Denied("Unknown device command: $command")
        }
    }
}