"""Hermes provider (future).

Self-hosted / private Hermes endpoint. Same BaseProvider contract as Groq, so
switching providers is a one-line settings change. No client-visible change.
"""

from __future__ import annotations

import httpx

from ...config import settings
from ..interface import Completion
from .base import BaseProvider


class HermesProvider(BaseProvider):
    name = "hermes"

    async def _complete(self, prompt: str, system: str | None) -> Completion:
        if not settings.hermes_endpoint:
            raise RuntimeError("HERMES_ENDPOINT is not configured on the server")

        headers = {}
        if settings.hermes_api_key:
            headers["Authorization"] = f"Bearer {settings.hermes_api_key}"

        messages = []
        if system:
            messages.append({"role": "system", "content": system})
        messages.append({"role": "user", "content": prompt})

        async with httpx.AsyncClient(timeout=60.0) as client:
            resp = await client.post(
                settings.hermes_endpoint,
                headers=headers,
                json={"messages": messages},
            )
            resp.raise_for_status()
            data = resp.json()

        text = data["choices"][0]["message"]["content"]
        return Completion(text=text, provider=self.name, model="hermes")