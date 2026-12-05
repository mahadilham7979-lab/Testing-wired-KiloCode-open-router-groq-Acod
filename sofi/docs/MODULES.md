# SOFI — Modules

| Module | Role | Key flag(s) | Default |
| --- | --- | --- | --- |
| `:core` | Engine, flags, contracts | 4 CORE flags | always ON |
| `:permissions` | Default-deny policy + grants | CORE_PERMISSION_MANAGER | ON |
| `:secure-storage` | EncryptedSharedPreferences | — | ON |
| `:device-bridge` | Safe device info | CORE_DEVICE_BRIDGE | ON |
| `:tools` | External tool integrations | TOOL_INTEGRATIONS + per-tool | ON |
| `:voice` | SpeechRecognizer intents | VOICE_INTERACTION | ON |
| `:samsung` | Samsung official APIs | SAMSUNG_INTEGRATION | ON |
| `:assistant` | Google App Actions | GOOGLE_ASSISTANT_INTEGRATION, APP_ACTIONS | ON |
| `:overlay` | Floating orb | FLOATING_ORB | ON |
| `:wallpaper` | Static/live wallpaper | WALLPAPER_MODULE | OFF |
| `:ai-host` | Backend HTTP client | — | ON |
| `:app` | Composition root + UI | — | ON |

## Isolation guarantees
- Feature modules depend only on `:core`, `:permissions`, `:secure-storage`.
- No feature module depends on another feature module (except `:overlay` which
  composes `:device-bridge` + `:voice` behind flags).
- Disabling a flag prevents registration; the module is inert.

## Adding a feature
1. Create a module with its own flag in `FeatureFlags.DEFAULTS`.
2. Implement `ModuleContract`.
3. Register it in `SoFiApplication.onCreate()`.
4. Add `:module` to `:app` and `settings.gradle.kts`.