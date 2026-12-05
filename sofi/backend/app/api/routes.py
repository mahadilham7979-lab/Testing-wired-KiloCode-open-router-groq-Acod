"""API routes for the SOFI AI Host.

POST /v1/complete  -> provider-independent completion.
GET  /v1/health    -> liveness + selected provider (no secrets).
"""

from __future__ import annotations

from fastapi import APIRouter, Depends
from pydantic import BaseModel

from ..config import settings
from ..ai_host.interface import AIProvider
from .deps import get_provider

router = APIRouter(prefix=settings.api_prefix)


class CompleteRequest(BaseModel):
    prompt: str
    system: str | None = None


class CompleteResponse(BaseModel):
    text: str
    provider: str
    model: str


@router.get("/health")
async def health() -> dict:
    return {"status": "ok", "provider": settings.ai_host_provider}


@router.post("/complete", response_model=CompleteResponse)
async def complete(
    req: CompleteRequest,
    provider: AIProvider = Depends(get_provider),
) -> CompleteResponse:
    result = await provider.complete(req.prompt, req.system)
    return CompleteResponse(text=result.text, provider=result.provider, model=result.model)