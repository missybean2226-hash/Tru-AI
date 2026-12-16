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

Configure DATABASE_URL, AUTH_JWKS_URL, and AUTH_ISSUER in the server environment. AUTH_ISSUER is the scheme and host of the Neon Auth base URL, without the /neondb/auth path. Set AUTH_AUDIENCE only if your actual issued JWTs contain a known audience. Never put database or storage credentials in the Android app.

## Android client

The native Kotlin/Jetpack Compose client signs in through Neon Managed Auth's Better Auth REST endpoints, obtains the signed session JWT from the session response header, encrypts that token with Android Keystore, and sends it as Authorization: Bearer to the April API. The Neon sign-in endpoint is POST /sign-in/email; the session JWT is obtained with GET /get-session. The app's April API URL is configured on its sign-in screen because the backend has not yet been deployed to a public host.

The client currently supports sign-in, workspace listing/creation, project listing/creation, project file listing/creation/editing, saving versioned changes, and queueing/polling Python runs.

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

The API only queues a snapshot of a saved Python file; it never executes user code inside the web process. A separate worker claims queued jobs and runs each snapshot in a disposable Docker container with networking disabled, a read-only root filesystem, no Linux capabilities, no-new-privileges, a non-root user, and CPU, memory, PID, and execution-time limits. Output is capped before it is stored.

The worker requires access to a Docker daemon through its socket. Treat the worker host as privileged infrastructure. Do not expose the Docker socket to the API container or submitted code; use a dedicated execution host/daemon for production. Python is the only enabled runtime so far.

## Database migration

The execution-job migration is migrations/0003_execution_jobs.sql. It has been applied to the connected Neon production branch (production / neondb). The migration is additive: it creates the queue table and supporting indexes. Existing workspace/project/file schema was already present.

## Deploy API and worker

A Dockerfile is provided for the API, a separate Dockerfile for the worker, and a root docker-compose.yml to run both services. Supply DATABASE_URL, AUTH_JWKS_URL, and AUTH_ISSUER through deployment secrets. Configure OBJECT_STORAGE_* only when the private Neon bucket credentials are provisioned.

The worker container mounts the Docker socket and therefore has elevated host-level capabilities. Deploy it only on a dedicated, secured worker host. Do not expose it as a public service.

## CI

GitHub Actions runs Ruff and pytest for backend changes and builds a debug APK for Android changes. A green workflow is required before claiming a build passed. CI tests do not prove that the API is deployed or that Neon Auth and the object-storage integration have passed live end-to-end tests.
