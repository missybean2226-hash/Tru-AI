# April for Android

Native Android client built with Kotlin and Jetpack Compose. The visual direction is charcoal-black with hot neon orange accents, the Guy Fawkes-inspired masked icon, and the slogan:

> WE DO NOT FORGIVE. WE DO NOT FORGET. EXPECT US.

## Current client features

- Neon Managed Auth email/password sign-in and account registration.
- Session cookies persisted encrypted with Android Keystore; API access JWT stored encrypted with Android Keystore.
- April API base URL entered on the login screen.
- Owner-scoped workspace and project listing/creation.
- Project file listing, creation, editing, and versioned save.
- Queue a saved Python file for cloud execution and poll its result.

## Build

From this directory, run `gradle :app:assembleDebug`. GitHub Actions builds and uploads `app-debug.apk` as the `april-debug-apk` artifact.

## Current limitations

The Android client requires a deployed HTTPS April API URL. The API and separate Docker execution worker still need deployment configuration and runtime secrets. Cloud execution currently supports Python only. The editor is a first functional source editor; syntax highlighting, file tree improvements, and a richer terminal remain planned.
