package com.sofi.universal.wallpaper

import android.app.WallpaperManager
import android.content.Context
import android.graphics.BitmapFactory
import com.sofi.universal.core.CommandResult
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.core.ModuleContract
import com.sofi.universal.permissions.PermissionManager

/**
 * Wallpaper module. A wallpaper change is NEVER silent: [execute] returns
 * RequiresApproval and the actual set operation only runs after the caller
 * passes an explicit user-confirmed token.
 */
class WallpaperManagerModule(
    private val context: Context,
    private val permissions: PermissionManager,
) : ModuleContract {

    override val id = "wallpaper"
    override val featureFlag = FeatureFlags.WALLPAPER_MODULE

    override fun capabilities(): List<String> = listOf("wallpaper.set")

    override suspend fun execute(command: String, args: Map<String, Any?>): CommandResult {
        if (!permissions.isGranted("wallpaper.set")) {
            return CommandResult.Denied("wallpaper.set not granted")
        }
        val confirmed = args["user_confirmed"] as? Boolean ?: false
        if (!confirmed) {
            return CommandResult.RequiresApproval(
                "wallpaper.set",
                "Changing the wallpaper requires explicit user confirmation",
            )
        }
        return when (command) {
            "set_static" -> {
                val path = args["path"] as? String
                    ?: return CommandResult.Denied("Missing image path")
                val bmp = BitmapFactory.decodeFile(path)
                    ?: return CommandResult.Failure("Could not decode image: $path")
                val wm = WallpaperManager.getInstance(context)
                val target = when (args["target"] as? String) {
                    "lock" -> whichLock()
                    else -> whichSystem()
                }
                wm.setBitmap(bmp, null, true, target)
                CommandResult.Success("wallpaper updated")
            }
            else -> CommandResult.Denied("Unknown wallpaper command: $command")
        }
    }

    private fun whichSystem(): Int =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N)
            WallpaperManager.FLAG_SYSTEM else 0

    private fun whichLock(): Int =
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.N)
            WallpaperManager.FLAG_LOCK else 0
}