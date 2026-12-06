"""Tests for AI Host authentication / access policy (P7-R2).

Covers:
- open development mode (explicit)
- production fail-closed startup (missing key)
- unknown AI_HOST_ENV rejected
- invalid / valid gateway token
- provider errors are sanitized (no raw body leak)
- TokenVerifier CONTRACT shape (valid / expired / wrong issuer / wrong audience
  / invalid signature) using a FAKE verifier.

NOTE: The TokenVerifier tests exercise a fake implementation to prove the
contract shape only. Real issuer/signature verification is NOT implemented and
these tests must not be read as evidence that it works.
"""

from __future__ import annotations

import pytest
from fastapi.testclient import TestClient

from app.ai_host.auth import TokenClaims, TokenVerifier
from app.ai_host.interface import Completion
from app.api.deps import get_provider
from app.config import Settings, settings, validate_runtime_config
from app.main import create_app


class FakeProvider:
    name = "fake"

    async def complete(self, prompt: str, system: str | None) -> Completion:
        return Completion(text="ok", provider="fake", model="fake-model")


class ExplodingProvider:
    name = "boom"

    async def complete(self, prompt: str, system: str | None) -> Completion:
        raise RuntimeError("secret upstream detail: sk_live_abc123")


def _client_with(monkeypatch, env: str, key: str, provider=None) -> TestClient:
    monkeypatch.setattr(settings, "ai_host_env", env)
    monkeypatch.setattr(settings, "ai_host_api_key", key)
    app = create_app()
    app.dependency_overrides[get_provider] = lambda: provider or FakeProvider()
    return TestClient(app)


# --- gateway access gate -------------------------------------------------

def test_health_is_public_and_leaks_no_secret(monkeypatch):
    client = _client_with(monkeypatch, "development", "")
    r = client.get("/v1/health")
    assert r.status_code == 200
    body = r.json()
    assert body["status"] == "ok"
    assert "api_key" not in body
    assert "key" not in body


def test_development_mode_is_open_without_auth(monkeypatch):
    client = _client_with(monkeypatch, "development", "")
    r = client.post("/v1/complete", json={"prompt": "hi"})
    assert r.status_code == 200
    assert r.json()["text"] == "ok"


def test_production_missing_key_fails_closed_at_startup():
    s = Settings(ai_host_env="production", ai_host_api_key="")
    with pytest.raises(RuntimeError):
        validate_runtime_config(s)


def test_production_startup_succeeds_with_key():
    s = Settings(ai_host_env="production", ai_host_api_key="YOUR_AI_HOST_KEY")
    validate_runtime_config(s)  # must not raise


def test_unknown_env_is_rejected():
    s = Settings(ai_host_env="staging", ai_host_api_key="YOUR_AI_HOST_KEY")
    with pytest.raises(RuntimeError):
        validate_runtime_config(s)


def test_production_rejects_missing_or_invalid_token(monkeypatch):
    client = _client_with(monkeypatch, "production", "secret")
    assert client.post("/v1/complete", json={"prompt": "hi"}).status_code == 401
    r = client.post(
        "/v1/complete",
        json={"prompt": "hi"},
        headers={"Authorization": "Bearer wrong"},
    )
    assert r.status_code == 401


def test_production_accepts_valid_token(monkeypatch):
    client = _client_with(monkeypatch, "production", "secret")
    r = client.post(
        "/v1/complete",
        json={"prompt": "hi"},
        headers={"Authorization": "Bearer secret"},
    )
    assert r.status_code == 200
    assert r.json()["text"] == "ok"


def test_provider_error_is_sanitized(monkeypatch):
    client = _client_with(monkeypatch, "development", "", provider=ExplodingProvider())
    r = client.post("/v1/complete", json={"prompt": "hi"})
    assert r.status_code == 502
    body = r.text
    assert "sk_live_abc123" not in body
    assert "secret upstream detail" not in body


# --- TokenVerifier contract (FAKE verifier; real verification NOT impl.) ---

class _FakeVerifier(TokenVerifier):
    """Minimal fake to prove the TokenVerifier contract shape only."""

    def __init__(self, issuer: str, audience: str, now: int):
        self.issuer = issuer
        self.audience = audience
        self.now = now

    def verify(self, raw: str) -> TokenClaims:
        # token format (fake): "sig|subject|issuer|audience|expires_at"
        sig, subject, issuer, audience, exp = raw.split("|")
        if sig != "good":
            raise ValueError("invalid signature")
        if issuer != self.issuer:
            raise ValueError("wrong issuer")
        if audience != self.audience:
            raise ValueError("wrong audience")
        if int(exp) <= self.now:
            raise ValueError("expired")
        return TokenClaims(subject, issuer, audience, int(exp), "id-1")


def _verifier():
    return _FakeVerifier(issuer="sofi-auth", audience="sofi-ai-host", now=1_000)


def test_verifier_accepts_valid_token():
    claims = _verifier().verify("good|user-1|sofi-auth|sofi-ai-host|2000")
    assert claims.subject == "user-1"
    assert claims.issuer == "sofi-auth"
    assert claims.audience == "sofi-ai-host"


def test_verifier_rejects_expired():
    with pytest.raises(ValueError):
        _verifier().verify("good|user-1|sofi-auth|sofi-ai-host|1000")


def test_verifier_rejects_wrong_issuer():
    with pytest.raises(ValueError):
        _verifier().verify("good|user-1|evil-issuer|sofi-ai-host|2000")


def test_verifier_rejects_wrong_audience():
    with pytest.raises(ValueError):
        _verifier().verify("good|user-1|sofi-auth|evil-audience|2000")


def test_verifier_rejects_invalid_signature():
    with pytest.raises(ValueError):
        _verifier().verify("bad|user-1|sofi-auth|sofi-ai-host|2000")