# April

April is a phone-first, cloud-assisted development workshop designed to run from an Android device. The goal is one app where its owner can create and manage websites, Android apps, Python projects, AI assistants, and 3D projects; manage source code and files; and build installable APKs.

## Product principles

- **Android-first:** everyday use must work from a phone, without requiring a desktop.
- **Cloud-assisted:** heavy builds and compute run in cloud services; the phone is the control room.
- **Owner-directed:** actions that change projects or external services happen only when the owner asks for them.
- **Provider-independent:** the finished April app must not depend on OpenAI components. Models and providers should be replaceable.
- **Real project ownership:** source code, files, build outputs, and version history belong to the owner and remain exportable.
- **Build in stages:** design the whole system coherently, then implement and test it in manageable phases.

## Five-phase delivery plan

The full architecture is planned up front. Each phase must leave the project in a usable, testable state before the next phase expands it.

1. **Foundation and workspace** — authentication, secure configuration, database, cloud file storage, persistent project workspaces, source history, and the April home screen.
2. **Development workbench** — mobile code editor, terminal, Python execution, package management, web preview, and cloud Android builds.
3. **Intelligence layer** — interchangeable model providers, reasoning and coding agents, debugging, research, and project memory.
4. **Creation studio and integrations** — workflows for websites, apps, AI assistants, and 3D assets, plus a controlled integration/plugin layer.
5. **Release, operations, and growth** — APK packaging and delivery, testing, backups, monitoring, security hardening, documentation, and future extensibility.

## Architecture direction

Keep the Android client thin and mobile-friendly. Put long-running or resource-intensive work behind authenticated cloud services. Use clear service boundaries so the database, object storage, execution workers, model providers, and build system can be replaced independently.

Do not commit API keys, passwords, signing secrets, private tokens, or other credentials. Store secrets in an appropriate server-side secret manager and keep only non-secret configuration in the repository.

## Repository status

This repository is the starting point for April. The README records the product direction and delivery plan; it does not claim that the application has already been implemented.

## Immediate engineering sequence

1. Confirm the technical stack and deployment constraints.
2. Add architecture decisions and environment-variable documentation.
3. Create the backend and database foundation.
4. Create the Android client shell and connect it to authenticated backend endpoints.
5. Add automated checks and a repeatable development workflow before expanding features.

## Working rule

Prefer small, verifiable commits. Every feature should include a clear purpose, a way to test it, and documentation for running it from a phone-first workflow.
