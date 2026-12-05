"""Shared FastAPI dependencies."""

from __future__ import annotations

from functools import lru_cache

from ..ai_host.interface import AIProvider
from ..ai_host.orchestrator import build_provider


@lru_cache(maxsize=1)
def get_provider() -> AIProvider:
    """Return the configured provider singleton."""
    return build_provider()