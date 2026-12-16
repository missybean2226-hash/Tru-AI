# April System Architecture

## Goal
April is a phone-first development workshop. The Android app is the control room; authenticated cloud services handle persistent data, project execution, AI-provider calls, and resource-intensive builds.

## High-level components

- **Android client:** native Kotlin + Jetpack Compose interface, project navigation, editor surfaces, task status, previews, and owner approvals.
- **API service:** Python + FastAPI. Owns authentication enforcement, project metadata, job orchestration, provider adapters, and audit events.
- **Relational database:** PostgreSQL (Neon is the initial hosted option) for users, projects, workspace metadata, jobs, provider configuration references, and audit history.
- **Object storage:** S3-compatible storage for source snapshots, uploaded assets, generated files, build artifacts, and backups.
- **Worker service:** isolated cloud workers for Python tasks, package installation, website builds, and Android builds. Never execute untrusted project code inside the API process.
- **Provider adapters:** interchangeable model and external-service integrations behind stable interfaces. The finished April product must not require OpenAI components.
- **Git integration:** repository import/export and version history, with narrowly scoped tokens held server-side.

## Trust and permission model

1. The owner is the authority for actions that modify projects or external accounts.
2. Read-only operations may run when requested by the owner.
3. Before a consequential external action (publish, deploy, spend money, delete, send, or change account settings), present the exact action and obtain an explicit approval unless the owner has already explicitly authorized that specific action.
4. Never expose provider keys, Git tokens, database credentials, signing keys, or worker credentials to the Android client.
5. Record important operations with actor, target, timestamp, outcome, and a redacted summary.
6. Run project code in disposable, resource-limited workers with network and filesystem boundaries.

## Initial technology choices

These are practical defaults, not irreversible commitments:

- Android: Kotlin, Jetpack Compose, Android Gradle Plugin.
- API: Python 3.12+, FastAPI, Pydantic Settings.
- Database: PostgreSQL, accessed through SQLAlchemy and Alembic migrations.
- Storage: S3-compatible object storage.
- Jobs: a durable queue and separate worker process; select the hosted queue after deployment constraints and budget are confirmed.
- Tests: pytest for API/worker code; Android unit and instrumentation tests for the client.

## Delivery boundaries

The five phases are planned together but delivered incrementally. Each phase must produce a runnable, testable result. Avoid building a monolith that couples the mobile UI to one cloud vendor or one model provider.
