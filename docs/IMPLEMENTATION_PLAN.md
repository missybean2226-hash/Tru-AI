# April Implementation Plan

## Phase 1 — Foundation and workspace
- Define app/API contracts and repository conventions.
- Establish secure authentication and server-side secret handling.
- Provision PostgreSQL and object storage.
- Implement users, projects, workspace metadata, and audit events.
- Deliver an Android home screen with project list and create/open flows.
- Add backups, migrations, and a repeatable local/cloud development setup.

**Exit checks:** a user can sign in, create a project, persist metadata and files, reopen the project from another session, and export their data.

## Phase 2 — Development workbench
- Add a phone-usable code editor and file tree.
- Add terminal sessions backed by isolated workers.
- Add Python execution and controlled package installation.
- Add website preview and logs.
- Add queued Android builds and downloadable APK artifacts.

**Exit checks:** a user can edit a project, run a Python task safely, preview a website, and request an Android build with visible status and logs.

## Phase 3 — Intelligence layer
- Define provider-neutral model interfaces.
- Add configurable model providers without binding the product to OpenAI.
- Add coding, debugging, research, and project-assistant workflows.
- Store project-specific memory with user visibility and controls.
- Add evaluation tests and usage/cost tracking.

**Exit checks:** providers can be changed without rewriting app workflows; generated changes are reviewable and testable before being applied.

## Phase 4 — Creation studio and integrations
- Add guided builders for websites, apps, AI assistants, and 3D projects.
- Add integration/plugin catalog and connection management.
- Add reusable templates, assets, and project starters.
- Add import/export paths for Git repositories and common project formats.

**Exit checks:** each creation workflow can produce a real editable project that can be previewed, exported, and continued later.

## Phase 5 — Release, operations, and growth
- Harden authentication, authorization, isolation, and secret management.
- Add automated tests, monitoring, backups, restore drills, and operational alerts.
- Add signing configuration and reproducible APK release builds.
- Document deployment, recovery, privacy, and cost controls.
- Optimize mobile performance, accessibility, and low-bandwidth use.

**Exit checks:** a documented release can be built and installed, data can be restored, and core workflows have automated regression coverage.

## Immediate sequence
1. Commit the architecture and implementation plan.
2. Establish a minimal FastAPI service with health/readiness endpoints.
3. Add tests and CI checks.
4. Define database models and migrations.
5. Start the Android client shell against the documented API contract.
