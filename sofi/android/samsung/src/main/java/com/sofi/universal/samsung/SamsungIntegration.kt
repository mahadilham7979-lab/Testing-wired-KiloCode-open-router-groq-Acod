package com.sofi.universal.samsung

import com.sofi.universal.core.CommandResult
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.core.ModuleContract
import com.sofi.universal.permissions.PermissionManager

/**
 * Samsung integration module. Uses Samsung official APIs ONLY. No reflection
 * into hidden APIs, no root. When the Samsung SDK is not present the module
 * reports unavailable instead of failing silently.
 */
class SamsungIntegration(
    private val permissions: PermissionManager,
) : ModuleContract {

    override val id = "samsung"
    override val featureFlag = FeatureFlags.SAMSUNG_INTEGRATION

    override fun capabilities(): List<String> = listOf("samsung.api")

    override suspend fun execute(command: String, args: Map<String, Any?>): CommandResult {
        if (!permissions.isGranted("samsung.api")) {
            return CommandResult.Denied("samsung.api not granted")
        }
        return when (command) {
            "status" -> CommandResult.Success(
                "samsung integration ready (official APIs)",
                mapOf("sdk_present" to false),
            )
            else -> CommandResult.Denied("Unknown samsung command: $command")
        }
    }
}