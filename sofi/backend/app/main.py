"""FastAPI application factory."""

from __future__ import annotations

from fastapi import FastAPI

from .api import router
from .config import settings


def create_app() -> FastAPI:
    app = FastAPI(title=settings.app_name, version="1.0.0")
    app.include_router(router)
    return app


app = create_app()