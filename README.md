# D.E.V.E AI Workspace

This repository contains the original D.E.V.E project plus a new Android and hosted-server edition.

## Android APK

The Android app is in [deve-v2](deve-v2/README.md). It uses the React AI workspace, supports private server-backed chat across multiple providers, and includes an optional parallel AI Council.

Every push to `main` or `codex/android-ai-server` that changes `deve-v2/` builds an installable debug APK. Download the `D.E.V.E-Android-APK` artifact from the **Android APK** workflow run. You can also start it manually from GitHub Actions.

## Hosted AI and MCP server

The dependency-free Node server is in [deve-v2/server](deve-v2/server/README.md). It exposes authenticated chat and 2–5 model council endpoints, plus Streamable HTTP MCP tools. Provider API keys remain in the server environment; no keys are included in this repository or APK.

The repository-root [Render Blueprint](render.yaml) can create the server. After deployment, set the provider keys and model IDs in Render, then connect its HTTPS URL and generated server token in Android under **Providers**. GitHub stores the code and builds the APK; Render runs the API service.

## Scope

The Android edition includes chat, the 150-service directory, and server-backed providers. Local stdio MCP processes and FFmpeg editing stay in the Electron desktop build. Apps still require their own API/MCP integrations and accounts.
