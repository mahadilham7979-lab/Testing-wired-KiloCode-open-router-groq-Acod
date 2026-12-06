"""API routes for the SOFI AI Host.

POST /v1/complete  -> provider-independent completion.
GET  /v1/health    -> liveness + selected provider (no secrets).
"""

from __future__ import annotations

from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field

from ..config import settings
from ..ai_host.interface import AIProvider
from .deps import get_provider, require_access_key

router = APIRouter(prefix=settings.api_prefix)


class CompleteRequest(BaseModel):
    # Bound request size to reduce abuse (prompt + system are short by design).
    prompt: str = Field(min_length=1, max_length=8000)
    system: str | None = Field(default=None, max_length=4000)


class CompleteResponse(BaseModel):
    text: str
    provider: str
    model: str


@router.get("/health")
async def health() -> dict:
    return {"status": "ok", "provider": settings.ai_host_provider}


@router.post(
    "/complete",
    response_model=CompleteResponse,
    dependencies=[Depends(require_access_key)],
)
async def complete(
    req: CompleteRequest,
    provider: AIProvider = Depends(get_provider),
) -> CompleteResponse:
    try:
        result = await provider.complete(req.prompt, req.system)
    except Exception:
        # Sanitized: never expose provider errors, raw bodies or secrets.
        raise HTTPException(
            status_code=status.HTTP_502_BAD_GATEWAY,
            detail="AI host provider error",
        )
    return CompleteResponse(text=result.text, provider=result.provider, model=result.model)