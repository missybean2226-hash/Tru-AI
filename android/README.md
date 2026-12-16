# April Android client

This is the native Android client for April, built with Kotlin and Jetpack Compose.

## Current state

- Native Android application module and Compose dependency setup.
- Dark charcoal / black visual system with neon-orange accents.
- First home-screen layout with the requested slogan:
  **WE DO NOT FORGIVE. WE DO NOT FORGET. EXPECT US.**
- Initial build target: Android 8.0 (API 26) and newer.

The current home screen is a visual foundation. Workspace buttons are placeholders until the authenticated API client and navigation flows are connected. Do not treat this scaffold as a finished app or production APK.

## Build

A cloud GitHub Actions workflow builds a debug APK from this directory. A local Android SDK and Gradle installation are required for local builds.

## Planned client milestones

1. Login and registration against the April API / Neon Managed Auth.
2. Secure token storage using Android Keystore-backed storage.
3. Workspace and project browsing / creation.
4. Project file editor and version history.
5. Cloud task execution, web preview, and Android build jobs.
6. Downloadable APK artifacts and release signing.
