"""Authenticated API routes."""

from uuid import UUID

from fastapi import APIRouter, Depends

from april_api.auth import current_user_id

router = APIRouter(prefix="/v1", tags=["account"])


@router.get("/me")
async def get_current_account(user_id: UUID = Depends(current_user_id)) -> dict[str, str]:
    """Return the authenticated account identifier without exposing auth records."""
    return {"user_id": str(user_id)}
