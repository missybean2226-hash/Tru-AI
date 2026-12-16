# April API and execution worker

The API is a Python 3.12 / FastAPI service. It verifies Neon Managed Auth JWTs and serves owner-scoped workspace, project, file, storage, and execution-job endpoints.

## Local API

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
pip install -e ".[dev]"
uvicorn april_api.main:app --reload
```

Configure DATABASE_URL, AUTH_JWKS_URL, and AUTH_ISSUER in the API service environment. AUTH_ISSUER is the scheme and host of the Neon Auth base URL, without the /neondb/auth path. Set AUTH_AUDIENCE only if issued JWTs contain a known audience. Never put database or storage credentials in the Android app.

## Android client

The native Kotlin/Jetpack Compose client signs in through Neon Managed Auth's Better Auth REST endpoints, encrypts the session JWT with Android Keystore, and sends it as Authorization: Bearer to the April API. The API URL is configured on the sign-in screen.

The client supports sign-in, workspace and project management, project files, version history, and queueing/polling Python runs.

## API routes

- GET /v1/me
- GET and POST /v1/workspaces
- GET and POST /v1/workspaces/{workspace_id}/projects
- GET and POST /v1/projects/{project_id}/files
- PUT /v1/files/{file_id}
- GET /v1/files/{file_id}/versions
- POST /v1/projects/{project_id}/runs
- GET /v1/projects/{project_id}/runs/{run_id}
- POST /v1/projects/{project_id}/uploads
- GET /v1/projects/{project_id}/downloads

Every project, file, and execution lookup is scoped to the verified account UUID. File writes create immutable version-history entries.

## Cloud execution architecture

The API stores an immutable source snapshot in the execution queue; it never runs submitted code inside the API process. The separate Node.js worker claims jobs with PostgreSQL row locks, then creates a disposable Railway Sandbox VM for each run using the pinned Python 3.12 Alpine image. Sandboxes use Railway's default ISOLATED network mode, 0.5 vCPU / 0.5 GB requested resources, a 1–20 second execution timeout, and are destroyed after the run. The worker truncates captured output before storing it.

The worker does not mount or expose a Docker socket. Submitted code receives no database credentials or Railway token. Python is the only enabled runtime. Add more runtimes only with separate policy and resource-limit review.

## Database migrations

Apply migrations in order:

1. migrations/0001_workspace_foundation.sql
2. migrations/0003_execution_jobs.sql
3. migrations/0004_row_level_security.sql
4. migrations/0005_execution_worker_policy.sql

The worker uses a dedicated, least-privilege Postgres role named april_worker_runtime. Its RLS policy grants access only to the execution queue table; the API's owner-scoped policies remain in place.

## Railway deployment configuration

The API and execution worker are separate services. The worker service root is /backend/worker and its Dockerfile is Dockerfile.

Worker runtime variables:
- DATABASE_URL: the connection string for april_worker_runtime, not the API's owner or admin role.
- RAILWAY_TOKEN: a Railway project token scoped to the target project environment; required by the Railway Sandbox SDK.
- APRIL_WORKER_POLL_MS: optional queue polling interval (default 2000).

Keep both credentials server-side in Railway Variables. Do not put them in GitHub, the Android app, logs, or submitted-code sandboxes. The worker has no public HTTP endpoint.

## CI

GitHub Actions runs Ruff and pytest for the Python API and checks the Node.js worker syntax. Android CI is separate. A green workflow is required before claiming a build passed. CI does not prove the production API, authentication, storage, or sandbox execution works end to end.
