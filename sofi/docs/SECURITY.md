# SOFI — Security Model

## Default deny
Every capability in `PermissionPolicy.ALL` starts **denied**. `PermissionManager`
only grants NORMAL capabilities directly; SENSITIVE and RESTRICTED capabilities
require an explicit user approval token (`approve(id, userConfirmed=true)`).

## Sensitive actions
- **Wallpaper** (`wallpaper.set`): `WallpaperManagerModule` returns
  `RequiresApproval` unless `user_confirmed=true` is passed. Never silent.
- **Overlay** (`overlay.draw`): requires the capability grant AND the system
  "Display over other apps" special access. `OverlayManager` can only *open the
  settings screen*; it can never self-grant.
- **Voice** (`voice.listen`): microphone only after grant; no always-on wake word
  unless `VOICE_WAKE_WORD` is explicitly enabled by the user.

## Secrets
- Groq / Hermes API keys are read from environment variables on the **server**
  only (`backend/app/config.py`). They are never shipped in the APK.
- On-device `SecureStorage` (EncryptedSharedPreferences) holds only non-secret
  preferences and short-lived tokens.

## Prohibited
No root, no shell, no Accessibility Service, no Notification Listener, no hidden
API reflection. External tools (Termux/ACode/Pydroid/UserLAnd/Tailscale) are
launched via explicit public intents only.

## Data
`android:allowBackup="false"`. No telemetry. No cloud STT.