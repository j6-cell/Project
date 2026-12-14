# D.E.V.E native app

The supplied Android app is a voice-first personal assistant. A native Kotlin bridge hosts its local HTML interface and connects Android capabilities to its skills and optional model backend.

## What it includes

- Voice input, text-to-speech, hands-free mode, floating orb, app launching, reminders and timers.
- Android settings shortcuts, flashlight, volume/media controls, contacts, notifications and navigation intents, subject to system permissions.
- Encrypted memory and app settings backed by Android Keystore.
- Local model fallback using the companion Termux/llama.cpp setup.
- Optional HTTPS connection to the D.E.V.E server for any provider/model configured there.
- Thirteen prompt modes: DEVE, Care, Engineer, Tutor, Finance, Storyteller, Scientist, Architect, Developer, Artist, Studio, Idea Engine and FRIDAY.
- Ten compact skill cards plus eleven Marvel-inspired prompt-style profiles. These profiles do not add Android permissions or autonomous capabilities.

## AI server connection

The hosted backend supports configured providers, a multi-model Council and Streamable HTTP MCP tools. Provider keys remain on the server. In the app, use MODEL · LOCAL to save the server URL, provider, model and access token; the token is encrypted with Android Keystore. The app requires HTTPS for remote servers and permits cleartext only for localhost development.

## Build

GitHub Actions builds the native Gradle project at android/ and uploads a debug APK artifact. The build uses Java 17, Android SDK 34 and Gradle 8.7. A local build uses the same toolchain.

## Limits

The app does not bundle a frontier model, and AI quality depends on the selected local or hosted model. Installed-app launching is limited to Android's exposed launch intents. Connected app actions need that app's API, MCP server or explicit operating-system permission. The Android APK does not implement FFmpeg video editing, local desktop stdio MCP or editor-specific project/timeline editing; those remain in the Windows app.

The skill archives in ../skills/source-packs/ contain the full user-supplied skills. The app uses concise prompt cards because lengthy skill documents do not fit the small local model context.

