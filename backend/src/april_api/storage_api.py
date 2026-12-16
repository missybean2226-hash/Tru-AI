"""Private, owner-scoped presigned upload/download URLs for Neon Object Storage."""

import re
from functools import lru_cache
from uuid import UUID, uuid4

import boto3
from botocore.config import Config
from botocore.exceptions import BotoCoreError, ClientError
from fastapi import APIRouter, Depends, HTTPException, Query, status
from pydantic import BaseModel, Field
from sqlalchemy import text
from sqlalchemy.exc import SQLAlchemyError
from sqlalchemy.ext.asyncio import AsyncSession

from april_api.auth import current_user_id
from april_api.config import get_settings
from april_api.db import get_db_session

router = APIRouter(prefix="/v1/projects", tags=["object storage"])
FILENAME_PATTERN = re.compile(r"^[A-Za-z0-9][A-Za-z0-9._-]{0,127}$")


class UploadRequest(BaseModel):
    filename: str = Field(min_length=1, max_length=128)
    content_type: str = Field(min_length=1, max_length=120)


class PresignedUrlResponse(BaseModel):
    object_key: str
    url: str
    expires_in: int
    method: str


def _validate_filename(filename: str) -> str:
    if not FILENAME_PATTERN.fullmatch(filename) or filename in {".", ".."}:
        raise HTTPException(status_code=422, detail="Filename contains unsupported characters")
    return filename


def _project_prefix(user_id: UUID, project_id: UUID) -> str:
    return f"users/{user_id}/projects/{project_id}/"


def _is_owned_key(object_key: str, user_id: UUID, project_id: UUID) -> bool:
    return object_key.startswith(_project_prefix(user_id, project_id)) and ".." not in object_key.split("/")


@lru_cache(maxsize=1)
def _storage_client():
    settings = get_settings()
    if not all((settings.object_storage_endpoint, settings.object_storage_bucket,
                settings.object_storage_access_key, settings.object_storage_secret_key)):
        return None
    return boto3.client(
        "s3",
        endpoint_url=str(settings.object_storage_endpoint),
        region_name=settings.object_storage_region,
        aws_access_key_id=settings.object_storage_access_key,
        aws_secret_access_key=settings.object_storage_secret_key,
        config=Config(signature_version="s3v4", s3={"addressing_style": "path"}),
    )


async def _require_owned_project(session: AsyncSession, project_id: UUID, user_id: UUID) -> None:
    try:
        result = await session.execute(
            text("""SELECT 1 FROM april_projects AS p
                   JOIN april_workspaces AS w ON w.id = p.workspace_id
                   WHERE p.id = :project_id AND w.owner_user_id = :owner_id"""),
            {"project_id": project_id, "owner_id": user_id},
        )
        if result.first() is None:
            raise HTTPException(status_code=404, detail="Project not found")
    except SQLAlchemyError:
        raise HTTPException(status_code=503, detail="Project storage is temporarily unavailable") from None


@router.post("/{project_id}/uploads", response_model=PresignedUrlResponse, status_code=status.HTTP_201_CREATED)
async def create_upload_url(
    project_id: UUID,
    body: UploadRequest,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> PresignedUrlResponse:
    await _require_owned_project(session, project_id, user_id)
    client = _storage_client()
    if client is None:
        raise HTTPException(status_code=503, detail="Private object storage is not configured")
    filename = _validate_filename(body.filename)
    settings = get_settings()
    object_key = f"{_project_prefix(user_id, project_id)}{uuid4()}/{filename}"
    try:
        url = client.generate_presigned_url(
            "put_object",
            Params={"Bucket": settings.object_storage_bucket, "Key": object_key,
                     "ContentType": body.content_type},
            ExpiresIn=600,
        )
    except (BotoCoreError, ClientError):
        raise HTTPException(status_code=503, detail="Could not create an upload link") from None
    return PresignedUrlResponse(object_key=object_key, url=url, expires_in=600, method="PUT")


@router.get("/{project_id}/downloads", response_model=PresignedUrlResponse)
async def create_download_url(
    project_id: UUID,
    object_key: str = Query(min_length=1, max_length=1024),
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> PresignedUrlResponse:
    await _require_owned_project(session, project_id, user_id)
    if not _is_owned_key(object_key, user_id, project_id):
        raise HTTPException(status_code=404, detail="Object not found")
    client = _storage_client()
    if client is None:
        raise HTTPException(status_code=503, detail="Private object storage is not configured")
    settings = get_settings()
    try:
        url = client.generate_presigned_url(
            "get_object", Params={"Bucket": settings.object_storage_bucket, "Key": object_key},
            ExpiresIn=600,
        )
    except (BotoCoreError, ClientError):
        raise HTTPException(status_code=503, detail="Could not create a download link") from None
    return PresignedUrlResponse(object_key=object_key, url=url, expires_in=600, method="GET")
