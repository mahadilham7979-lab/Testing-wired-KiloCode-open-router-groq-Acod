"""FastAPI application factory."""

from __future__ import annotations

import logging

from fastapi import FastAPI

from .api import router
from .config import settings, validate_runtime_config

logger = logging.getLogger("sofi.ai_host")


def create_app() -> FastAPI:
    # Fail closed in production if auth is misconfigured (no silent open API).
    validate_runtime_config()
    # Log the mode only — never secrets, keys or tokens.
    logger.info("AI Host starting in %s mode", settings.ai_host_env)
    app = FastAPI(title=settings.app_name, version="1.0.0")
    app.include_router(router)
    return app


app = create_app()