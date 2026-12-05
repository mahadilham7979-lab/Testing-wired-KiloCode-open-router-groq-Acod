# AI Host Migration — Groq → Hermes

The AI Host is provider-independent. Switching providers is a configuration
change, not a code change.

## How it works
- `backend/app/ai_host/interface.py` defines `AIProvider` + `Completion`.
- `providers/base.py` gives uniform error handling.
- `providers/groq_provider.py` and `providers/hermes_provider.py` implement the
  same `_complete()` contract.
- `orchestrator.build_provider()` picks one based on `AI_HOST_PROVIDER`.

## Switch to Hermes
1. Set in `.env`:
   ```
   AI_HOST_PROVIDER=hermes
   HERMES_ENDPOINT=https://your-hermes-host/v1/chat/completions
   HERMES_API_KEY=...
   ```
2. Restart the backend. No client (Android) change is required — the app only
   calls `POST /v1/complete`.

## Rollback
Set `AI_HOST_PROVIDER=groq` (with `GROQ_API_KEY`) and restart.

## Guarantees
- Secrets never leave the server.
- The Android client is provider-agnostic (`AiHostClient` -> `/v1/complete`).
- Response schema is stable: `{text, provider, model}`.