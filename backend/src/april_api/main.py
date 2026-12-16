"""HTTP entry point for the April API."""

from fastapi import FastAPI

app = FastAPI(
    title="April API",
    version="0.1.0",
    description="Cloud API for the April mobile development workshop.",
)


@app.get("/health", tags=["operations"])
async def health() -> dict[str, str]:
    """Liveness check: the process is running."""
    return {"status": "ok", "service": "april-api"}


@app.get("/ready", tags=["operations"])
async def ready() -> dict[str, str]:
    """Initial readiness check; dependency checks will be added with infrastructure."""
    return {"status": "ready", "service": "april-api"}
