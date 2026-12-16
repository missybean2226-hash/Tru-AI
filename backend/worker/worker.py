"""Poll the queue and execute Python snapshots in disposable, restricted containers."""

import asyncio
import logging
import os

import docker
from docker.errors import DockerException
from requests.exceptions import ReadTimeout
from sqlalchemy import text
from sqlalchemy.ext.asyncio import async_sessionmaker, create_async_engine

DATABASE_URL = os.environ["DATABASE_URL"].replace("postgresql://", "postgresql+psycopg://", 1)
RUNNER_IMAGE = os.getenv("APRIL_RUNNER_IMAGE", "python:3.12-alpine")
POLL_SECONDS = float(os.getenv("APRIL_WORKER_POLL_SECONDS", "2"))
engine = create_async_engine(DATABASE_URL, pool_pre_ping=True)
sessions = async_sessionmaker(engine, expire_on_commit=False)
docker_client = docker.from_env()
logger = logging.getLogger(__name__)


async def claim_job():
    async with sessions() as session:
        result = await session.execute(text("""
            SELECT id, source_snapshot, timeout_seconds
            FROM april_execution_jobs
            WHERE status = 'queued'
            ORDER BY created_at
            FOR UPDATE SKIP LOCKED
            LIMIT 1
        """))
        row = result.mappings().one_or_none()
        if row is None:
            await session.rollback()
            return None
        await session.execute(text("""
            UPDATE april_execution_jobs SET status = 'running', started_at = now()
            WHERE id = :id
        """), {"id": row["id"]})
        await session.commit()
        return dict(row)


def execute_in_sandbox(source: str, timeout: int):
    container = None
    try:
        container = docker_client.containers.run(
            RUNNER_IMAGE,
            command=["python", "-I", "-c", source],
            detach=True,
            network_disabled=True,
            read_only=True,
            mem_limit="128m",
            nano_cpus=500_000_000,
            pids_limit=64,
            cap_drop=["ALL"],
            security_opt=["no-new-privileges:true"],
            tmpfs={"/tmp": "rw,noexec,nosuid,size=16m"},
            user="65534:65534",
            stdout=True,
            stderr=True,
            log_config=docker.types.LogConfig(type="json-file", config={"max-size": "1m", "max-file": "1"}),
        )
        try:
            result = container.wait(timeout=timeout)
            output = container.logs(stdout=True, stderr=False).decode("utf-8", "replace")[-20000:]
            error = container.logs(stdout=False, stderr=True).decode("utf-8", "replace")[-20000:]
            code = int(result.get("StatusCode", 1))
            return ("succeeded" if code == 0 else "failed", output, error, code)
        except ReadTimeout as exc:
            return ("timed_out", "", f"Execution stopped: {type(exc).__name__}", None)
    except DockerException as exc:
        return ("failed", "", f"Runner unavailable: {type(exc).__name__}", None)
    finally:
        if container is not None:
            try:
                container.remove(force=True)
            except DockerException:
                logger.warning("Could not remove completed execution container", exc_info=True)


async def finish_job(job_id, outcome):
    state, stdout, stderr, exit_code = outcome
    async with sessions() as session:
        await session.execute(text("""
            UPDATE april_execution_jobs
            SET status = :status, stdout = :stdout, stderr = :stderr,
                exit_code = :exit_code, finished_at = now()
            WHERE id = :id AND status = 'running'
        """), {"id": job_id, "status": state, "stdout": stdout, "stderr": stderr, "exit_code": exit_code})
        await session.commit()


async def main():
    # Pull the approved runtime before accepting queued work.
    await asyncio.to_thread(docker_client.images.pull, RUNNER_IMAGE)
    while True:
        job = await claim_job()
        if job is None:
            await asyncio.sleep(POLL_SECONDS)
            continue
        outcome = await asyncio.to_thread(
            execute_in_sandbox, job["source_snapshot"], job["timeout_seconds"]
        )
        await finish_job(job["id"], outcome)


if __name__ == "__main__":
    asyncio.run(main())
