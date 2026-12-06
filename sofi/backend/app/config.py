"""Application configuration. Secrets are read from the environment only."""

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    # Deployment mode: "development" (open, no auth required) or "production"
    # (fail-closed: AI_HOST_API_KEY must be set or the app refuses to start).
    ai_host_env: str = "development"

    # Provider selection: "groq" (temporary) or "hermes" (future).
    ai_host_provider: str = "groq"

    # Server-side secrets. NEVER shipped to the client.
    groq_api_key: str = ""
    groq_model: str = "llama-3.1-70b-versatile"
    hermes_endpoint: str = ""
    hermes_api_key: str = ""

    # Access key for this API (server-side only).
    # This is a GATEWAY shared key, NOT a user/session JWT. Real per-user
    # authentication requires the SessionTokenIssuer/TokenVerifier contract in
    # app/ai_host/auth.py, which is not implemented yet. When empty the API is
    # open (development default); in production set a strong value and require
    # clients to send "Authorization: Bearer <key>". Never ship this in the APK.
    ai_host_api_key: str = ""

    app_name: str = "SOFI AI Host"
    api_prefix: str = "/v1"


settings = Settings()


def validate_runtime_config(s: "Settings" = settings) -> None:
    """Fail-closed startup validation.

    In production the AI Host API must be protected by an access key. If the
    key is missing, refuse to start rather than silently exposing an open,
    abusable endpoint. Development mode stays open by design and must be
    selected explicitly (AI_HOST_ENV=development).
    """
    if s.ai_host_env not in ("development", "production"):
        raise RuntimeError(
            f"AI_HOST_ENV must be 'development' or 'production', got {s.ai_host_env!r}."
        )
    if s.ai_host_env == "production" and not s.ai_host_api_key:
        raise RuntimeError(
            "AI_HOST_ENV=production requires AI_HOST_API_KEY to be set; "
            "refusing to start with an unauthenticated AI Host API."
        )