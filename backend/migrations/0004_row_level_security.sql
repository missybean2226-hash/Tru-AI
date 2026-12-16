-- Defense-in-depth row ownership for every April application table.
-- The API sets app.user_id transaction-locally from a verified Neon Auth JWT
-- in get_db_session(). Missing context intentionally matches no rows.
ALTER TABLE public.april_workspaces ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.april_workspaces FORCE ROW LEVEL SECURITY;
CREATE POLICY april_workspaces_owner_isolation ON public.april_workspaces
    FOR ALL TO april_api_runtime
    USING (owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid)
    WITH CHECK (owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid);

ALTER TABLE public.april_projects ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.april_projects FORCE ROW LEVEL SECURITY;
CREATE POLICY april_projects_owner_isolation ON public.april_projects
    FOR ALL TO april_api_runtime
    USING (EXISTS (
        SELECT 1 FROM public.april_workspaces AS w
        WHERE w.id = april_projects.workspace_id
          AND w.owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid
    ))
    WITH CHECK (EXISTS (
        SELECT 1 FROM public.april_workspaces AS w
        WHERE w.id = april_projects.workspace_id
          AND w.owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid
    ));

ALTER TABLE public.april_project_files ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.april_project_files FORCE ROW LEVEL SECURITY;
CREATE POLICY april_project_files_owner_isolation ON public.april_project_files
    FOR ALL TO april_api_runtime
    USING (EXISTS (
        SELECT 1
        FROM public.april_projects AS p
        JOIN public.april_workspaces AS w ON w.id = p.workspace_id
        WHERE p.id = april_project_files.project_id
          AND w.owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid
    ))
    WITH CHECK (EXISTS (
        SELECT 1
        FROM public.april_projects AS p
        JOIN public.april_workspaces AS w ON w.id = p.workspace_id
        WHERE p.id = april_project_files.project_id
          AND w.owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid
    ));

ALTER TABLE public.april_file_versions ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.april_file_versions FORCE ROW LEVEL SECURITY;
CREATE POLICY april_file_versions_owner_isolation ON public.april_file_versions
    FOR ALL TO april_api_runtime
    USING (EXISTS (
        SELECT 1
        FROM public.april_project_files AS f
        JOIN public.april_projects AS p ON p.id = f.project_id
        JOIN public.april_workspaces AS w ON w.id = p.workspace_id
        WHERE f.id = april_file_versions.file_id
          AND w.owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid
    ))
    WITH CHECK (EXISTS (
        SELECT 1
        FROM public.april_project_files AS f
        JOIN public.april_projects AS p ON p.id = f.project_id
        JOIN public.april_workspaces AS w ON w.id = p.workspace_id
        WHERE f.id = april_file_versions.file_id
          AND w.owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid
    ));

ALTER TABLE public.april_execution_jobs ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.april_execution_jobs FORCE ROW LEVEL SECURITY;
CREATE POLICY april_execution_jobs_owner_isolation ON public.april_execution_jobs
    FOR ALL TO april_api_runtime
    USING (owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid)
    WITH CHECK (owner_user_id = NULLIF(current_setting('app.user_id', true), '')::uuid);
