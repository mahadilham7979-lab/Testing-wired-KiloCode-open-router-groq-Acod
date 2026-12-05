"""Shared base class for providers.

Holds the common error handling so concrete providers only implement the
transport-specific request.
"""

from __future__ import annotations

from ..interface import AIProvider, Completion


class BaseProvider(AIProvider):
    """Base provider with a uniform failure mode."""

    async def complete(self, prompt: str, system: str | None) -> Completion:
        try:
            return await self._complete(prompt, system)
        except Exception as exc:  # noqa: BLE001 - surface a clean error upward
            raise RuntimeError(f"{self.name} request failed: {exc}") from exc

    async def _complete(self, prompt: str, system: str | None) -> Completion:
        raise NotImplementedError