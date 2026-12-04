# NEXUS 2D Animation Studio

Native Android frame-by-frame animation editor. BUILD 001 foundation.

## Build
GitHub Actions workflow: `.github/workflows/android-build.yml`.

The CI workflow provisions JDK 17, Android SDK Platform 35, Build Tools 35.0.0 and Gradle 8.9, runs unit tests, builds the debug APK and uploads it as an artifact.

## Current scope
- Touch drawing canvas
- Frame creation and deletion
- Frame selection timeline
- Previous-frame onion skin
- Basic playback preview

Frames are currently in-memory only. Project persistence, export, asset library, rigging and MCP integration are future milestones.
