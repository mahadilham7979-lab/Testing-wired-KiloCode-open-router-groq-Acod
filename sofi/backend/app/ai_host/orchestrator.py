"""Provider registry / factory.

Selects a provider from settings without the caller needing to know which one.
Adding a new provider means adding one import + one branch here.
"""

from __future__ import annotations

from ..config import settings
from .interface import AIProvider
from .providers.groq_provider import GroqProvider
from .providers.hermes_provider import HermesProvider


def build_provider() -> AIProvider:
    if settings.ai_host_provider == "hermes":
        return HermesProvider()
    return GroqProvider()