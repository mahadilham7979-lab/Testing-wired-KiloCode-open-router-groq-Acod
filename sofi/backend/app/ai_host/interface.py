"""Provider-independent AI Host interface.

The rest of the backend depends only on these abstractions, so switching the
concrete provider (Groq -> Hermes) never changes calling code.
"""

from __future__ import annotations

from abc import ABC, abstractmethod
from dataclasses import dataclass


@dataclass
class ChatMessage:
    role: str  # "system" | "user" | "assistant"
    content: str


@dataclass
class Completion:
    text: str
    provider: str
    model: str


class AIProvider(ABC):
    """A concrete model backend. Implementations hold their own secrets."""

    name: str

    @abstractmethod
    async def complete(self, prompt: str, system: str | None) -> Completion:
        """Return a completion for the given prompt."""
        raise NotImplementedError