"""Owner-scoped, queued code execution requests. Execution happens in a separate sandbox worker."""

from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, status
from pydantic import BaseModel, Field
from sqlalchemy import text
from sqlalchemy.exc import SQLAlchemyError
from sqlalchemy.ext.asyncio import AsyncSession

from april_api.auth import current_user_id
from april_api.db import get_db_session

router = APIRouter(prefix="/v1/projects", tags=["cloud execution"])


class RunCreate(BaseModel):
    file_id: UUID
    language: str = Field(default="python", pattern="^python$")
    timeout_seconds: int = Field(default=10, ge=1, le=20)


class RunOut(BaseModel):
    id: UUID
    project_id: UUID
    file_id: UUID
    language: str
    status: str
    stdout: str
    stderr: str
    exit_code: int | None
    created_at: str


@router.post("/{project_id}/runs", response_model=RunOut, status_code=status.HTTP_202_ACCEPTED)
async def queue_run(
    project_id: UUID,
    body: RunCreate,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> RunOut:
    try:
        result = await session.execute(
            text("""INSERT INTO april_execution_jobs
                    (owner_user_id, project_id, file_id, language, source_snapshot, timeout_seconds)
                    SELECT :owner_id, p.id, f.id, :language, f.content, :timeout
                    FROM april_projects p
                    JOIN april_workspaces w ON w.id = p.workspace_id
                    JOIN april_project_files f ON f.project_id = p.id
                    WHERE p.id = :project_id AND f.id = :file_id AND w.owner_user_id = :owner_id
                    RETURNING id, project_id, file_id, language, status, stdout, stderr, exit_code, created_at"""),
            {"owner_id": user_id, "project_id": project_id, "file_id": body.file_id,
             "language": body.language, "timeout": body.timeout_seconds},
        )
        row = result.mappings().one_or_none()
        if row is None:
            await session.rollback()
            raise HTTPException(status_code=404, detail="Project file not found")
        await session.commit()
        return RunOut(**{**row, "created_at": row["created_at"].isoformat()})
    except SQLAlchemyError:
        await session.rollback()
        raise HTTPException(status_code=503, detail="Could not queue cloud execution") from None


@router.get("/{project_id}/runs/{run_id}", response_model=RunOut)
async def get_run(
    project_id: UUID,
    run_id: UUID,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> RunOut:
    try:
        result = await session.execute(
            text("""SELECT id, project_id, file_id, language, status, stdout, stderr, exit_code, created_at
                    FROM april_execution_jobs
                    WHERE id = :run_id AND project_id = :project_id AND owner_user_id = :owner_id"""),
            {"run_id": run_id, "project_id": project_id, "owner_id": user_id},
        )
        row = result.mappings().one_or_none()
        if row is None:
            raise HTTPException(status_code=404, detail="Run not found")
        return RunOut(**{**row, "created_at": row["created_at"].isoformat()})
    except SQLAlchemyError:
        raise HTTPException(status_code=503, detail="Could not retrieve cloud execution status") from None
