"""Shared FastAPI dependencies."""

from __future__ import annotations

from functools import lru_cache

from fastapi import Header, HTTPException, status

from ..config import settings
from ..ai_host.interface import AIProvider
from ..ai_host.orchestrator import build_provider


@lru_cache(maxsize=1)
def get_provider() -> AIProvider:
    """Return the configured provider singleton."""
    return build_provider()


def require_access_key(authorization: str | None = Header(default=None)) -> None:
    """Static GATEWAY access gate for the AI Host API, driven by AI_HOST_ENV.

    - development: open (no-op) so local work needs no auth.
    - production: require ``Authorization: Bearer <AI_HOST_API_KEY>``. Startup
      validation guarantees the key is configured, so this never fails open.

    IMPORTANT: this is a shared gateway secret comparison, NOT per-user JWT
    authentication. It does not validate signature, issuer, audience or expiry.
    Real user authentication requires the TokenVerifier contract in
    ``app.ai_host.auth`` (not implemented yet). The key is a server/gateway
    secret and is never embedded in the Android app.
    """
    if settings.ai_host_env != "production":
        return
    key = settings.ai_host_api_key
    if not key:
        # Defensive: startup validation should have prevented this.
        raise HTTPException(
            status_code=status.HTTP_500_INTERNAL_SERVER_ERROR,
            detail="AI host authentication is not configured",
        )
    if authorization != f"Bearer {key}":
        # Sanitized: do not reveal whether the key was missing vs wrong.
        raise HTTPException(
            status_code=status.HTTP_401_UNAUTHORIZED,
            detail="Unauthorized",
        )