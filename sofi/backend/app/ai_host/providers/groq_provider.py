"""Groq provider (temporary default).

API key is read from the environment via settings and is never exposed to the
client. Uses the OpenAI-compatible Groq HTTP API over httpx.
"""

from __future__ import annotations

import httpx

from ...config import settings
from ..interface import Completion
from .base import BaseProvider

GROQ_URL = "https://api.groq.com/openai/v1/chat/completions"


class GroqProvider(BaseProvider):
    name = "groq"

    async def _complete(self, prompt: str, system: str | None) -> Completion:
        if not settings.groq_api_key:
            raise RuntimeError("GROQ_API_KEY is not configured on the server")

        messages = []
        if system:
            messages.append({"role": "system", "content": system})
        messages.append({"role": "user", "content": prompt})

        async with httpx.AsyncClient(timeout=60.0) as client:
            resp = await client.post(
                GROQ_URL,
                headers={"Authorization": f"Bearer {settings.groq_api_key}"},
                json={
                    "model": settings.groq_model,
                    "messages": messages,
                    "temperature": 0.3,
                },
            )
            resp.raise_for_status()
            data = resp.json()

        text = data["choices"][0]["message"]["content"]
        return Completion(text=text, provider=self.name, model=settings.groq_model)