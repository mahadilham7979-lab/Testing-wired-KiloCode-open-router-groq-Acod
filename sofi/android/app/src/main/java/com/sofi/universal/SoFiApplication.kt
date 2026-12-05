package com.sofi.universal

import android.app.Application
import com.sofi.universal.core.CommandEngine
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.devicebridge.DeviceBridge
import com.sofi.universal.overlay.OverlayManager
import com.sofi.universal.permissions.PermissionManager
import com.sofi.universal.samsung.SamsungIntegration
import com.sofi.universal.voice.VoiceInteraction
import com.sofi.universal.wallpaper.WallpaperManagerModule

/**
 * Application entry point. Builds the core engine and registers every module
 * that is enabled by feature flags. A disabled module is simply not registered,
 * so it can never break the others.
 */
class SoFiApplication : Application() {

    lateinit var flags: FeatureFlags
        private set
    lateinit var permissions: PermissionManager
        private set
    lateinit var engine: CommandEngine
        private set

    override fun onCreate() {
        super.onCreate()
        flags = FeatureFlags.get(this)
        permissions = PermissionManager(this)

        engine = CommandEngine(flags).apply {
            register(DeviceBridge(this@SoFiApplication, permissions))
            register(VoiceInteraction(this@SoFiApplication, permissions))
            register(SamsungIntegration(permissions))
            register(OverlayManager(this@SoFiApplication, permissions))
            register(WallpaperManagerModule(this@SoFiApplication, permissions))
            // :tools registry is wired where external integrations are provisioned.
        }
    }
}