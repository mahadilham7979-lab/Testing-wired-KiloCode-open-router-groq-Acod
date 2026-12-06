package com.sofi.universal

import android.app.Application
import com.sofi.universal.aihost.AiHostClient
import com.sofi.universal.aihost.AiHostModule
import com.sofi.universal.core.CommandEngine
import com.sofi.universal.core.FeatureFlags
import com.sofi.universal.devicebridge.DeviceBridge
import com.sofi.universal.overlay.OverlayManager
import com.sofi.universal.permissions.PermissionManager
import com.sofi.universal.samsung.SamsungIntegration
import com.sofi.universal.tools.ToolRegistry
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
    lateinit var aiHost: AiHostClient
        private set
    lateinit var toolRegistry: ToolRegistry
        private set
    lateinit var engine: CommandEngine
        private set

    override fun onCreate() {
        super.onCreate()
        flags = FeatureFlags.get(this)
        permissions = PermissionManager(this)
        aiHost = AiHostClient(
            baseUrl = BuildConfig.AI_HOST_BASE_URL,
            // No trusted session-token issuer exists yet, so the AI host stays
            // disabled (AiHostModule returns a stable AI_HOST_DISABLED).
            tokenProvider = null,
        )
        toolRegistry = ToolRegistry(flags)

        engine = CommandEngine(flags).apply {
            register(DeviceBridge(this@SoFiApplication, permissions))
            register(VoiceInteraction(this@SoFiApplication, permissions))
            register(SamsungIntegration(permissions))
            register(OverlayManager(this@SoFiApplication, permissions))
            register(WallpaperManagerModule(this@SoFiApplication, permissions))
            // Registered (feature-flag gated); the module itself returns a stable
            // AI_HOST_DISABLED while the base URL or trusted auth is unavailable,
            // and no network request is made in that state.
            register(AiHostModule(aiHost, permissions))
            // Tool integrations are registered into toolRegistry as they are provisioned.
        }
    }
}