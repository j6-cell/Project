# Native Android app source

This is the Android app from the supplied deve-app archive. It uses a native Kotlin shell around the supplied voice-first HTML interface.

## Structure

- android/ contains the Gradle app, Kotlin bridge, Android manifest and secure-network policy.
- brain/ contains the optional Termux llama.cpp setup and Python fallback. The supplied personal long_term.json memory file is intentionally excluded.
- SKILLS.md documents the compact phone prompt cards.
- ../skills/source-packs/ preserves the 10 original .skill bundles.

## Build

From this directory, use JDK 17, Gradle 8.7 and Android SDK 34:

    cd android
    gradle assembleDebug

GitHub Actions builds the same app and publishes app/build/outputs/apk/debug/app-debug.apk as the D.E.V.E-Android-APK artifact.

## Models and privacy

The app works with a local llama.cpp-compatible endpoint or a configured D.E.V.E AI server. Tap MODEL · LOCAL to configure an HTTPS server URL, provider/model IDs and a bearer token. Android Keystore encrypts these settings. Provider API keys belong on the server and are not bundled in the APK.

The WebView itself remains network-restricted; native Android code sends model requests only to the configured endpoint. A server or provider can process prompts sent to it.

## Connected apps and media

Android can launch apps installed on the phone and use Android integrations granted by the user. Desktop FFmpeg workflows, local stdio MCP and direct editing of proprietary third-party video timelines are not part of this native APK.
