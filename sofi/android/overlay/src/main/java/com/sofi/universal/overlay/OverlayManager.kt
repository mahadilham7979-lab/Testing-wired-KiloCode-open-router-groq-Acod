package com.sofi.universal.overlay

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.sofi.universal.core.CommandResult
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.core.ModuleContract
import com.sofi.universal.permissions.PermissionManager

/**
 * Overlay manager. The floating orb NEVER appears without an explicit user
 * grant of both the feature flag and the "overlay.draw" capability plus the
 * system "draw over apps" special access.
 */
class OverlayManager(
    private val context: Context,
    private val permissions: PermissionManager,
) : ModuleContract {

    override val id = "overlay"
    override val featureFlag = FeatureFlags.FLOATING_ORB

    override fun capabilities(): List<String> = listOf("overlay.draw")

    fun systemOverlayAllowed(): Boolean = Settings.canDrawOverlays(context)

    fun openOverlaySettings() {
        val intent = Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    override suspend fun execute(command: String, args: Map<String, Any?>): CommandResult {
        if (!permissions.isGranted("overlay.draw")) {
            return CommandResult.Denied("overlay.draw not granted")
        }
        if (!systemOverlayAllowed()) {
            return CommandResult.RequiresApproval(
                "overlay.draw",
                "User must enable 'Display over other apps' in system settings",
            )
        }
        return when (command) {
            "start" -> {
                context.startForegroundService(
                    Intent(context, FloatingOrbService::class.java),
                )
                CommandResult.Success("orb started")
            }
            "stop" -> {
                context.stopService(Intent(context, FloatingOrbService::class.java))
                CommandResult.Success("orb stopped")
            }
            else -> CommandResult.Denied("Unknown overlay command: $command")
        }
    }
}