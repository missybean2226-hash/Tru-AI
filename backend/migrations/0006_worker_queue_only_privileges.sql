-- Restrict the isolated worker to the execution queue only.
-- It claims queued jobs and writes their status/output; it never reads workspace,
-- project, source-file, or version-history tables.
REVOKE ALL PRIVILEGES ON TABLE
    public.april_workspaces,
    public.april_projects,
    public.april_project_files,
    public.april_file_versions,
    public.april_execution_jobs
FROM april_worker_runtime;

GRANT SELECT, UPDATE ON TABLE public.april_execution_jobs TO april_worker_runtime;
