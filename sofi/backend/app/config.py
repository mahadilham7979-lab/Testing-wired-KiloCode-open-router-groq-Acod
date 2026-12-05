"""Application configuration. Secrets are read from the environment only."""

from pydantic_settings import BaseSettings, SettingsConfigDict


class Settings(BaseSettings):
    model_config = SettingsConfigDict(env_file=".env", extra="ignore")

    # Provider selection: "groq" (temporary) or "hermes" (future).
    ai_host_provider: str = "groq"

    # Server-side secrets. NEVER shipped to the client.
    groq_api_key: str = ""
    groq_model: str = "llama-3.1-70b-versatile"
    hermes_endpoint: str = ""
    hermes_api_key: str = ""

    app_name: str = "SOFI AI Host"
    api_prefix: str = "/v1"


settings = Settings()