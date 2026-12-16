# April API

The API is a Python/FastAPI service. User code must run in isolated workers, never inside this web process.

## Run locally

Requires Python 3.12 or newer.

```bash
cd backend
python -m venv .venv
source .venv/bin/activate
pip install -e ".[dev]"
uvicorn april_api.main:app --reload
```

## Authentication foundation

The API accepts Neon Managed Auth access JWTs as `Authorization: Bearer <token>`. It verifies signatures against the configured JWKS endpoint and requires the Neon Managed Auth issuer, expiration, issued-at, and UUID subject claims. Audience validation is enabled when an explicit audience is configured; Neon’s Managed Auth verification guidance requires issuer validation and does not require an audience claim. Signing keys are cached and refreshed when a token references an unknown key ID. Only asymmetric signing algorithms used by the auth provider are allowed.

Set `AUTH_JWKS_URL` and `AUTH_ISSUER` in the environment. For Neon Managed Auth, set `AUTH_ISSUER` to the origin of `NEON_AUTH_BASE_URL` (the scheme and host, without the `/neondb/auth` path), as specified in Neon’s JWT verification guidance. `AUTH_AUDIENCE` is optional and should be set only if your issued token includes a known audience. The mobile client must send the SDK’s signed session JWT (currently exposed as `data.session.token`), not the opaque HTTP-only session cookie. Missing configuration fails closed with HTTP 503. Invalid tokens receive HTTP 401.

`GET /v1/me` is the first protected route and returns only the verified account UUID. It does not yet expose workspace data. The mobile client must send the SDK's JWT access token, not the opaque HTTP-only session cookie.

## Workspace and project API

- `POST /v1/workspaces` creates a workspace for the verified user.
- `GET /v1/workspaces` lists only that user's workspaces.
- `POST /v1/workspaces/{workspace_id}/projects` creates a project only if the caller owns the workspace.
- `GET /v1/workspaces/{workspace_id}/projects` lists projects only for an owned workspace.

Every query includes the verified user UUID in its ownership condition; project creation uses an ownership-filtered `INSERT ... SELECT` to avoid a check-then-write race. Database access uses the server-side `DATABASE_URL` and an async Psycopg/PostgreSQL pool. The migration in `migrations/0001_workspace_foundation.sql` documents the schema for new environments. The existing Neon production tables were inspected and already match this foundation; the migration has not been run against production.

## Project files and version history

- `POST /v1/projects/{project_id}/files` creates a file and its initial version.
- `GET /v1/projects/{project_id}/files` lists files in an owned project.
- `PUT /v1/files/{file_id}` updates a file and appends an immutable version.
- `GET /v1/files/{file_id}/versions` returns the version history for an owned file.

File paths are restricted to safe relative POSIX paths. File reads and writes are scoped through the workspace owner on every query. Updates lock the file row while calculating and inserting the next version number, preventing concurrent edits from silently sharing a version number.

## Private object storage

- `POST /v1/projects/{project_id}/uploads` returns a short-lived presigned PUT URL.
- `GET /v1/projects/{project_id}/downloads?object_key=...` returns a short-lived presigned GET URL.

The bucket remains private. Object keys are generated beneath a user-and-project-specific prefix, and every request first verifies project ownership in PostgreSQL. Presigned links expire after ten minutes. Configure `OBJECT_STORAGE_ENDPOINT`, `OBJECT_STORAGE_BUCKET`, `OBJECT_STORAGE_ACCESS_KEY`, `OBJECT_STORAGE_SECRET_KEY`, and `OBJECT_STORAGE_REGION` only in the backend's secret environment. The Neon bucket's access keys have not yet been configured, so these endpoints currently fail closed until deployment secrets are supplied.

## Operations

- `GET /health`: process liveness.
- `GET /ready`: process-level readiness only. Database and object-storage probes will be added when those integrations are implemented.

## Continuous integration

GitHub Actions runs Ruff and pytest for backend changes. A green CI run is required before considering a backend change verified. Test fixtures are kept separate from live Neon credentials.

## Tests

```bash
pytest
ruff check src tests
```

## Security boundaries and current limitations

This commit establishes token verification only. Database access, workspace/project ownership checks, storage authorization, migrations, and job execution are not implemented yet. Do not expose a database connection or object-storage credentials to the Android client. Project execution must be isolated from the API process.

Copy `.env.example` to `.env` for local development. Never commit real credentials; production secrets belong in the hosting platform's secret manager.
