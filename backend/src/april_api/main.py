"""HTTP entry point for the April API."""

from fastapi import FastAPI

from april_api.execution_api import router as execution_router
from april_api.files_api import router as files_router
from april_api.routes import router as api_router
from april_api.storage_api import router as storage_router
from april_api.workspaces import router as workspace_router

app = FastAPI(
    title="April API",
    version="0.2.0",
    description="Cloud API for the April mobile development workshop.",
)
app.include_router(api_router)
app.include_router(workspace_router)
app.include_router(files_router)
app.include_router(storage_router)
app.include_router(execution_router)


@app.get("/health", tags=["operations"])
async def health() -> dict[str, str]:
    """Liveness check: the process is running."""
    return {"status": "ok", "service": "april-api"}


@app.get("/ready", tags=["operations"])
async def ready() -> dict[str, str]:
    """Process-level readiness; external dependencies are not checked yet."""
    return {"status": "ready", "service": "april-api"}
