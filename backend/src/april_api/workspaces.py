"""Workspace and project endpoints with owner-scoped SQL queries."""

import re
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import text
from sqlalchemy.exc import IntegrityError, SQLAlchemyError
from sqlalchemy.ext.asyncio import AsyncSession

from april_api.auth import current_user_id
from april_api.db import get_db_session
from april_api.schemas import ProjectCreate, ProjectOut, WorkspaceCreate, WorkspaceOut

router = APIRouter(prefix="/v1", tags=["workspaces"])
SLUG_PATTERN = re.compile(r"^[a-z0-9]+(?:-[a-z0-9]+)*$")


def _validate_slug(slug: str) -> str:
    if not SLUG_PATTERN.fullmatch(slug):
        raise HTTPException(status_code=422, detail="Slug must use lowercase letters, numbers, and single hyphens")
    return slug


@router.post("/workspaces", response_model=WorkspaceOut, status_code=status.HTTP_201_CREATED)
async def create_workspace(
    body: WorkspaceCreate,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> WorkspaceOut:
    _validate_slug(body.slug)
    try:
        result = await session.execute(
            text("""INSERT INTO april_workspaces (owner_user_id, name, slug)
                   VALUES (:owner_id, :name, :slug)
                   RETURNING id, name, slug, created_at, updated_at"""),
            {"owner_id": user_id, "name": body.name, "slug": body.slug},
        )
        row = result.mappings().one()
        await session.commit()
        return WorkspaceOut(**row)
    except IntegrityError:
        await session.rollback()
        raise HTTPException(status_code=409, detail="A workspace with that slug already exists") from None
    except SQLAlchemyError:
        await session.rollback()
        raise HTTPException(status_code=503, detail="Workspace storage is temporarily unavailable") from None


@router.get("/workspaces", response_model=list[WorkspaceOut])
async def list_workspaces(
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> list[WorkspaceOut]:
    try:
        result = await session.execute(
            text("""SELECT id, name, slug, created_at, updated_at
                   FROM april_workspaces WHERE owner_user_id = :owner_id
                   ORDER BY created_at, id"""),
            {"owner_id": user_id},
        )
        return [WorkspaceOut(**row) for row in result.mappings().all()]
    except SQLAlchemyError:
        raise HTTPException(status_code=503, detail="Workspace storage is temporarily unavailable") from None


@router.post("/workspaces/{workspace_id}/projects", response_model=ProjectOut, status_code=status.HTTP_201_CREATED)
async def create_project(
    workspace_id: UUID,
    body: ProjectCreate,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> ProjectOut:
    _validate_slug(body.slug)
    try:
        result = await session.execute(
            text("""INSERT INTO april_projects (workspace_id, name, slug, description, project_type)
                   SELECT w.id, :name, :slug, :description, :project_type
                   FROM april_workspaces AS w
                   WHERE w.id = :workspace_id AND w.owner_user_id = :owner_id
                   RETURNING id, workspace_id, name, slug, description, project_type, status, created_at, updated_at"""),
            {"workspace_id": workspace_id, "owner_id": user_id, "name": body.name,
             "slug": body.slug, "description": body.description, "project_type": body.project_type},
        )
        row = result.mappings().one_or_none()
        if row is None:
            await session.rollback()
            raise HTTPException(status_code=404, detail="Workspace not found")
        await session.commit()
        return ProjectOut(**row)
    except IntegrityError:
        await session.rollback()
        raise HTTPException(status_code=409, detail="A project with that slug already exists") from None
    except SQLAlchemyError:
        await session.rollback()
        raise HTTPException(status_code=503, detail="Project storage is temporarily unavailable") from None


@router.get("/workspaces/{workspace_id}/projects", response_model=list[ProjectOut])
async def list_projects(
    workspace_id: UUID,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> list[ProjectOut]:
    try:
        result = await session.execute(
            text("""SELECT p.id, p.workspace_id, p.name, p.slug, p.description,
                          p.project_type, p.status, p.created_at, p.updated_at
                   FROM april_projects AS p
                   JOIN april_workspaces AS w ON w.id = p.workspace_id
                   WHERE w.id = :workspace_id AND w.owner_user_id = :owner_id
                   ORDER BY p.created_at, p.id"""),
            {"workspace_id": workspace_id, "owner_id": user_id},
        )
        return [ProjectOut(**row) for row in result.mappings().all()]
    except SQLAlchemyError:
        raise HTTPException(status_code=503, detail="Project storage is temporarily unavailable") from None
