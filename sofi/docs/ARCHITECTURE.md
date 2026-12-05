# SOFI — Architecture

SOFI is split into a **modular Android app** (multi-module Gradle) and a
**provider-independent AI Host backend** (FastAPI).

## Principles
- **Core always on.** `:core` provides `FeatureFlags`, `CommandEngine`,
  `ModuleContract`, `CommandResult`. Everything else is optional.
- **Isolation.** Each feature lives in its own module and registers with the
  `CommandEngine` only if its feature flag is enabled. A change in one module
  cannot break another because there is no compile-time coupling between feature
  modules.
- **Default deny.** `:permissions` starts every capability denied; sensitive and
  restricted actions require explicit user approval.
- **No Gemini.** Google Assistant is integrated only through App Actions.
- **Samsung official APIs only.** No hidden APIs, no root.
- **Secrets stay server-side.** The Groq/Hermes keys live only in the backend.

## Layering
```
:app  (composition root, Compose UI)
  -> :overlay :device-bridge :samsung :tools :voice :assistant :wallpaper :ai-host
:overlay -> :core :device-bridge :voice :permissions
:ai-host -> :core            (talks to backend over HTTP; no keys on device)
:*       -> :core :permissions :secure-storage
```

## Request flow
1. A command arrives (UI, voice, or App Action).
2. `CommandEngine.dispatch(moduleId, ...)` routes it.
3. The module checks `PermissionManager` (and user approval where required).
4. On success it returns `CommandResult.Success`; otherwise `Denied`,
   `RequiresApproval`, or `Failure`.

## Backend
`backend/` exposes `POST /v1/complete` and `GET /v1/health`. The provider is
chosen by `AI_HOST_PROVIDER` (groq | hermes) in `orchestrator.build_provider()`.
See `docs/AI_HOST_MIGRATION.md`.