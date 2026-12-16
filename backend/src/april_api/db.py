"""Async database session lifecycle with transaction-local RLS identity context."""

from collections.abc import AsyncIterator
from functools import lru_cache
from uuid import UUID

from fastapi import Depends, HTTPException
from sqlalchemy import text
from sqlalchemy.ext.asyncio import AsyncSession, async_sessionmaker, create_async_engine

from april_api.auth import current_user_id
from april_api.config import get_settings


@lru_cache(maxsize=1)
def _session_factory() -> async_sessionmaker[AsyncSession]:
    database_url = get_settings().database_url
    if not database_url:
        raise RuntimeError("DATABASE_URL is not configured")
    if database_url.startswith("postgres://"):
        database_url = database_url.replace("postgres://", "postgresql+psycopg://", 1)
    elif database_url.startswith("postgresql://"):
        database_url = database_url.replace("postgresql://", "postgresql+psycopg://", 1)
    engine = create_async_engine(database_url, pool_pre_ping=True, pool_size=5, max_overflow=5)
    return async_sessionmaker(engine, expire_on_commit=False)


async def get_db_session(
    user_id: UUID = Depends(current_user_id),
) -> AsyncIterator[AsyncSession]:
    """Yield a DB session scoped to the verified API user for PostgreSQL RLS."""
    try:
        factory = _session_factory()
    except RuntimeError:
        raise HTTPException(status_code=503, detail="Database is not configured") from None
    async with factory() as session:
        # Transaction-local so pooled connections cannot leak one user's identity
        # into the next request. Endpoints commit only after their final DB operation.
        await session.execute(
            text("SELECT set_config('app.user_id', :user_id, true)"),
            {"user_id": str(user_id)},
        )
        yield session
