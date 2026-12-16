"""Validated file and version request/response models."""

from datetime import datetime
from uuid import UUID

from pydantic import BaseModel, ConfigDict, Field


class FileCreate(BaseModel):
    path: str = Field(min_length=1, max_length=500)
    content: str = Field(default="", max_length=1_000_000)
    language: str | None = Field(default=None, max_length=40)


class FileUpdate(BaseModel):
    content: str = Field(max_length=1_000_000)
    commit_message: str | None = Field(default=None, max_length=200)


class FileOut(BaseModel):
    model_config = ConfigDict(from_attributes=True)

    id: UUID
    project_id: UUID
    path: str
    content: str
    language: str | None
    created_at: datetime
    updated_at: datetime


class FileVersionOut(BaseModel):
    id: UUID
    file_id: UUID
    version_number: int
    content: str
    commit_message: str | None
    created_by: UUID | None
    created_at: datetime
