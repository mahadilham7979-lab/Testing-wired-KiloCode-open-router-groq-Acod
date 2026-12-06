package com.sofi.universal.core

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * FeatureFlags — central, modular feature toggle system.
 * 4 CORE flags always ON. Optional features default OFF. EncryptedSharedPreferences.
 */
class FeatureFlags private constructor(context: Context) {

    private val prefs: SharedPreferences = run {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context,
            PREFS_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    fun isEnabled(flag: String): Boolean = when (flag) {
        in CORE_FLAGS -> true
        else -> prefs.getBoolean(flag, DEFAULTS[flag] ?: false)
    }

    fun setEnabled(flag: String, enabled: Boolean) {
        if (flag in CORE_FLAGS) return
        prefs.edit().putBoolean(flag, enabled).apply()
    }

    fun all(): Map<String, Boolean> = (CORE_FLAGS + DEFAULTS.keys).associateWith { isEnabled(it) }

    fun enforceCoreFeatures() { /* isEnabled() forces core true */ }

    companion object {
        const val PREFS_NAME = "sofi_feature_flags"

        const val CORE_COMMAND_ENGINE = "core_command_engine"
        const val CORE_DEVICE_BRIDGE = "core_device_bridge"
        const val CORE_SECURITY = "core_security"
        const val CORE_PERMISSION_MANAGER = "core_permission_manager"

        const val FLOATING_ORB = "floating_orb"
        const val ORB_ANIMATIONS = "orb_animations"
        const val ORB_PARTICLES = "orb_particles"

        const val WALLPAPER_MODULE = "wallpaper_module"
        const val WALLPAPER_STATIC = "wallpaper_static"
        const val WALLPAPER_LIVE = "wallpaper_live"
        const val WALLPAPER_HOME_SCREEN = "wallpaper_home_screen"
        const val WALLPAPER_LOCK_SCREEN = "wallpaper_lock_screen"

        const val UNIVERSAL_FLOATING_ORB = "universal_floating_orb"
        const val UNIVERSAL_ORB_APP_VISIBILITY = "universal_orb_app_visibility"
        const val UNIVERSAL_ORB_SECURE_HIDE = "universal_orb_secure_hide"
        const val UNIVERSAL_ORB_LOW_POWER = "universal_orb_low_power"

        const val VOICE_INTERACTION = "voice_interaction"
        const val VOICE_WAKE_WORD = "voice_wake_word"
        const val GOOGLE_ASSISTANT_INTEGRATION = "google_assistant_integration"
        const val APP_ACTIONS = "app_actions"

        const val SAMSUNG_INTEGRATION = "samsung_integration"

        const val AI_HOST_MODULE = "ai_host_module"
        const val CONVERSATION_MODULE = "conversation_module"

        const val TOOL_INTEGRATIONS = "tool_integrations"
        const val TERMUX_INTEGRATION = "termux_integration"
        const val ACODE_INTEGRATION = "acode_integration"
        const val PYDROID_INTEGRATION = "pydroid_integration"
        const val USERLAND_INTEGRATION = "userland_integration"
        const val TAILSCALE_INTEGRATION = "tailscale_integration"

        private val CORE_FLAGS = setOf(
            CORE_COMMAND_ENGINE,
            CORE_DEVICE_BRIDGE,
            CORE_SECURITY,
            CORE_PERMISSION_MANAGER,
        )

        val DEFAULTS: Map<String, Boolean> = linkedMapOf(
            FLOATING_ORB to true,
            ORB_ANIMATIONS to true,
            ORB_PARTICLES to false,
            WALLPAPER_MODULE to false,
            WALLPAPER_STATIC to true,
            WALLPAPER_LIVE to false,
            WALLPAPER_HOME_SCREEN to true,
            WALLPAPER_LOCK_SCREEN to true,
            UNIVERSAL_FLOATING_ORB to false,
            UNIVERSAL_ORB_APP_VISIBILITY to true,
            UNIVERSAL_ORB_SECURE_HIDE to true,
            UNIVERSAL_ORB_LOW_POWER to true,
            VOICE_INTERACTION to true,
            VOICE_WAKE_WORD to false,
            GOOGLE_ASSISTANT_INTEGRATION to true,
            APP_ACTIONS to true,
            SAMSUNG_INTEGRATION to true,
        AI_HOST_MODULE to true,
        CONVERSATION_MODULE to false,
            TOOL_INTEGRATIONS to true,
            TERMUX_INTEGRATION to true,
            ACODE_INTEGRATION to true,
            PYDROID_INTEGRATION to true,
            USERLAND_INTEGRATION to false,
            TAILSCALE_INTEGRATION to false,
        )

        @Volatile
        private var instance: FeatureFlags? = null

        fun get(context: Context): FeatureFlags =
            instance ?: synchronized(this) {
                instance ?: FeatureFlags(context.applicationContext).also { instance = it }
            }
    }
}