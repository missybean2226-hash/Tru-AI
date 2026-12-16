"""Owner-scoped project file editing and immutable version history."""

from pathlib import PurePosixPath
from uuid import UUID

from fastapi import APIRouter, Depends, HTTPException, status
from sqlalchemy import text
from sqlalchemy.exc import IntegrityError, SQLAlchemyError
from sqlalchemy.ext.asyncio import AsyncSession

from april_api.auth import current_user_id
from april_api.db import get_db_session
from april_api.file_schemas import FileCreate, FileOut, FileUpdate, FileVersionOut

router = APIRouter(prefix="/v1", tags=["project files"])


def _validate_path(path: str) -> str:
    parsed = PurePosixPath(path)
    if ("\\" in path or "\x00" in path or path.startswith("/")
            or any(part in {"", ".", ".."} for part in path.split("/"))):
        raise HTTPException(status_code=422, detail="File path must be a safe relative POSIX path")
    if parsed.is_absolute():
        raise HTTPException(status_code=422, detail="File path must be relative")
    return path


@router.post("/projects/{project_id}/files", response_model=FileOut, status_code=status.HTTP_201_CREATED)
async def create_project_file(
    project_id: UUID,
    body: FileCreate,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> FileOut:
    _validate_path(body.path)
    try:
        result = await session.execute(
            text("""INSERT INTO april_project_files (project_id, path, content, language)
                   SELECT p.id, :path, :content, :language
                   FROM april_projects AS p
                   JOIN april_workspaces AS w ON w.id = p.workspace_id
                   WHERE p.id = :project_id AND w.owner_user_id = :owner_id
                   RETURNING id, project_id, path, content, language, created_at, updated_at"""),
            {"project_id": project_id, "owner_id": user_id, "path": body.path,
             "content": body.content, "language": body.language},
        )
        row = result.mappings().one_or_none()
        if row is None:
            await session.rollback()
            raise HTTPException(status_code=404, detail="Project not found")
        await session.execute(
            text("""INSERT INTO april_file_versions
                   (file_id, version_number, content, commit_message, created_by)
                   VALUES (:file_id, 1, :content, 'Initial version', :owner_id)"""),
            {"file_id": row["id"], "content": body.content, "owner_id": user_id},
        )
        await session.commit()
        return FileOut(**row)
    except IntegrityError:
        await session.rollback()
        raise HTTPException(status_code=409, detail="A file already exists at that project path") from None
    except SQLAlchemyError:
        await session.rollback()
        raise HTTPException(status_code=503, detail="File storage is temporarily unavailable") from None


@router.get("/projects/{project_id}/files", response_model=list[FileOut])
async def list_project_files(
    project_id: UUID,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> list[FileOut]:
    try:
        result = await session.execute(
            text("""SELECT f.id, f.project_id, f.path, f.content, f.language, f.created_at, f.updated_at
                   FROM april_project_files AS f
                   JOIN april_projects AS p ON p.id = f.project_id
                   JOIN april_workspaces AS w ON w.id = p.workspace_id
                   WHERE p.id = :project_id AND w.owner_user_id = :owner_id
                   ORDER BY f.path"""),
            {"project_id": project_id, "owner_id": user_id},
        )
        return [FileOut(**row) for row in result.mappings().all()]
    except SQLAlchemyError:
        raise HTTPException(status_code=503, detail="File storage is temporarily unavailable") from None


@router.put("/files/{file_id}", response_model=FileOut)
async def update_project_file(
    file_id: UUID,
    body: FileUpdate,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> FileOut:
    try:
        current = await session.execute(
            text("""SELECT f.id, f.project_id, f.path, f.language
                   FROM april_project_files AS f
                   JOIN april_projects AS p ON p.id = f.project_id
                   JOIN april_workspaces AS w ON w.id = p.workspace_id
                   WHERE f.id = :file_id AND w.owner_user_id = :owner_id
                   FOR UPDATE OF f"""),
            {"file_id": file_id, "owner_id": user_id},
        )
        file_row = current.mappings().one_or_none()
        if file_row is None:
            await session.rollback()
            raise HTTPException(status_code=404, detail="File not found")
        updated = await session.execute(
            text("""UPDATE april_project_files SET content = :content, updated_at = now()
                   WHERE id = :file_id
                   RETURNING id, project_id, path, content, language, created_at, updated_at"""),
            {"file_id": file_id, "content": body.content},
        )
        version_result = await session.execute(
            text("SELECT COALESCE(MAX(version_number), 0) + 1 AS next_version FROM april_file_versions WHERE file_id = :file_id"),
            {"file_id": file_id},
        )
        next_version = version_result.mappings().one()["next_version"]
        await session.execute(
            text("""INSERT INTO april_file_versions
                   (file_id, version_number, content, commit_message, created_by)
                   VALUES (:file_id, :version_number, :content, :commit_message, :owner_id)"""),
            {"file_id": file_id, "version_number": next_version, "content": body.content,
             "commit_message": body.commit_message, "owner_id": user_id},
        )
        await session.commit()
        return FileOut(**updated.mappings().one())
    except SQLAlchemyError:
        await session.rollback()
        raise HTTPException(status_code=503, detail="File update is temporarily unavailable") from None


@router.get("/files/{file_id}/versions", response_model=list[FileVersionOut])
async def list_file_versions(
    file_id: UUID,
    user_id: UUID = Depends(current_user_id),
    session: AsyncSession = Depends(get_db_session),
) -> list[FileVersionOut]:
    try:
        result = await session.execute(
            text("""SELECT v.id, v.file_id, v.version_number, v.content,
                          v.commit_message, v.created_by, v.created_at
                   FROM april_file_versions AS v
                   JOIN april_project_files AS f ON f.id = v.file_id
                   JOIN april_projects AS p ON p.id = f.project_id
                   JOIN april_workspaces AS w ON w.id = p.workspace_id
                   WHERE f.id = :file_id AND w.owner_user_id = :owner_id
                   ORDER BY v.version_number DESC"""),
            {"file_id": file_id, "owner_id": user_id},
        )
        return [FileVersionOut(**row) for row in result.mappings().all()]
    except SQLAlchemyError:
        raise HTTPException(status_code=503, detail="Version history is temporarily unavailable") from None
