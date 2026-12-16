-- Queue records only. The API never executes submitted source code itself.
CREATE TABLE IF NOT EXISTS april_execution_jobs (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id UUID NOT NULL REFERENCES neon_auth."user"(id) ON DELETE CASCADE,
    project_id UUID NOT NULL REFERENCES april_projects(id) ON DELETE CASCADE,
    file_id UUID NOT NULL REFERENCES april_project_files(id) ON DELETE CASCADE,
    language VARCHAR(20) NOT NULL CHECK (language = 'python'),
    source_snapshot TEXT NOT NULL CHECK (octet_length(source_snapshot) <= 100000),
    timeout_seconds INTEGER NOT NULL DEFAULT 10 CHECK (timeout_seconds BETWEEN 1 AND 20),
    status VARCHAR(20) NOT NULL DEFAULT 'queued'
        CHECK (status IN ('queued', 'running', 'succeeded', 'failed', 'timed_out')),
    stdout TEXT NOT NULL DEFAULT '',
    stderr TEXT NOT NULL DEFAULT '',
    exit_code INTEGER,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    started_at TIMESTAMPTZ,
    finished_at TIMESTAMPTZ
);

CREATE INDEX IF NOT EXISTS idx_april_execution_jobs_queue
    ON april_execution_jobs(status, created_at)
    WHERE status = 'queued';
CREATE INDEX IF NOT EXISTS idx_april_execution_jobs_owner
    ON april_execution_jobs(owner_user_id, created_at DESC);
