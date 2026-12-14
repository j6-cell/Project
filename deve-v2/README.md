# D.E.V.E Android app

This directory contains the supplied native Android application source. The voice-first interface includes app launching, reminders, secure memory, Android integrations, imported AI skills and optional server-backed model chat.

## Build an APK

The GitHub Actions workflow named Android APK builds a debug APK when mobile source changes and supports manual runs. Download D.E.V.E-Android-APK from the workflow run artifacts. A local build needs JDK 17, Gradle 8.7, Android Studio and Android SDK 34:

    cd mobile/android
    gradle assembleDebug

## Connect an AI server

Deploy the repository-root Render Blueprint and configure provider API keys and model IDs in Render. In the APK, tap MODEL · LOCAL and enter the HTTPS server URL, provider ID, model ID and server token. Android Keystore encrypts the saved settings; provider API keys remain server-side.

The server is a separate project in server/; it supports API chat, a 2–5 model AI Council, and authenticated Streamable HTTP MCP tools. See the root render.yaml and server/README.md.

## Imported AI skills

The 10 original skill packages are preserved under skills/source-packs/. Their short Android prompt cards cover Personal AI Fusion, Inventors Forge, Computational Architecture, Software Architect, Finance Intelligence, Universal Science Mastery, Master Artist, Omnimedia, Storybound and Idea Engine.

Marvel-inspired profiles provide styles for orchestration, analysis, authorized research, coaching, mentorship, simulation, lab notes and bounded ideation. They are prompt styles, not autonomous agents, device permissions or claims of consciousness.

## App integration limits

The app can launch installed Android apps and connect to hosted MCP services from compatible clients. Desktop-only local stdio MCP processes and FFmpeg editing remain in the Electron build. Android does not control proprietary editor timelines. Each third-party service still requires its own account, connector, permissions and API access.
