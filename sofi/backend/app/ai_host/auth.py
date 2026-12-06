"""Authentication contracts for the AI Host (INTERFACES ONLY).

This module defines the *shape* of a future trusted session-token issuer and
verifier. It deliberately contains NO concrete issuer, identity provider,
signing key, token format, endpoint or credential — those must come from a real
trusted authority and are NOT invented here.

Until a concrete [TokenVerifier] implementation exists, protected AI requests
stay disabled and the only gate is the static gateway key in
``app.api.deps.require_access_key`` (which is NOT user authentication).
"""

from __future__ import annotations

from abc import ABC, abstractmethod
from dataclasses import dataclass


@dataclass(frozen=True)
class TokenClaims:
    """Verified claims extracted from a session token."""

    subject: str
    issuer: str
    audience: str
    expires_at: int  # unix seconds
    token_id: str


class SessionTokenIssuer(ABC):
    """Issues and manages short-lived session tokens. Not implemented yet."""

    @abstractmethod
    def issue(self, subject: str, ttl_seconds: int) -> str:
        """Mint a short-lived signed token for ``subject``."""
        raise NotImplementedError

    @abstractmethod
    def refresh(self, token: str) -> str:
        """Exchange a valid token for a fresh one."""
        raise NotImplementedError

    @abstractmethod
    def revoke(self, token: str) -> None:
        """Revoke a token so it can no longer be verified."""
        raise NotImplementedError


class TokenVerifier(ABC):
    """Verifies a session token. Not implemented yet.

    A concrete implementation MUST validate the signature, issuer, audience and
    expiry, and raise on any failure. Callers must not assume verification works
    until such an implementation and its tests exist.
    """

    @abstractmethod
    def verify(self, token: str) -> TokenClaims:
        """Return verified claims or raise if the token is invalid."""
        raise NotImplementedError