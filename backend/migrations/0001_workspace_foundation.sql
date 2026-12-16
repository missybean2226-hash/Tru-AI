-- April workspace foundation. Apply only after Neon Auth is enabled on this database.
-- Safe for an empty/new database; existing tables are left unchanged.
CREATE TABLE IF NOT EXISTS public.april_workspaces (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_user_id uuid NOT NULL REFERENCES neon_auth."user"(id) ON DELETE CASCADE,
    name text NOT NULL,
    slug text NOT NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT april_workspaces_owner_user_id_slug_key UNIQUE (owner_user_id, slug)
);

CREATE TABLE IF NOT EXISTS public.april_projects (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    workspace_id uuid NOT NULL REFERENCES public.april_workspaces(id) ON DELETE CASCADE,
    name text NOT NULL,
    slug text NOT NULL,
    description text,
    project_type text NOT NULL DEFAULT 'general',
    status text NOT NULL DEFAULT 'active',
    settings jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT april_projects_workspace_id_slug_key UNIQUE (workspace_id, slug)
);
CREATE INDEX IF NOT EXISTS april_projects_workspace_idx ON public.april_projects(workspace_id);

CREATE TABLE IF NOT EXISTS public.april_project_files (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    project_id uuid NOT NULL REFERENCES public.april_projects(id) ON DELETE CASCADE,
    path text NOT NULL,
    content text NOT NULL DEFAULT '',
    language text,
    metadata jsonb NOT NULL DEFAULT '{}'::jsonb,
    created_at timestamptz NOT NULL DEFAULT now(),
    updated_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT april_project_files_project_id_path_key UNIQUE (project_id, path)
);
CREATE INDEX IF NOT EXISTS april_project_files_project_idx ON public.april_project_files(project_id);

CREATE TABLE IF NOT EXISTS public.april_file_versions (
    id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    file_id uuid NOT NULL REFERENCES public.april_project_files(id) ON DELETE CASCADE,
    version_number integer NOT NULL CHECK (version_number > 0),
    content text NOT NULL,
    commit_message text,
    created_by uuid REFERENCES neon_auth."user"(id) ON DELETE SET NULL,
    created_at timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT april_file_versions_file_id_version_number_key UNIQUE (file_id, version_number)
);
CREATE INDEX IF NOT EXISTS april_file_versions_file_created_idx
    ON public.april_file_versions(file_id, created_at DESC);
