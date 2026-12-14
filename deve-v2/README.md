# D.E.V.E Android app

This is the Android build of the React D.E.V.E workspace. Capacitor packages the same AI directory, chat, provider setup, and navigation used by the desktop renderer.

## Build an APK

The GitHub Actions workflow **Android APK** builds a debug APK on every change to this folder and supports manual runs. Download `D.E.V.E-Android-APK` from the workflow run's artifacts. A local build needs Node.js 22+, pnpm, Android Studio, and an Android SDK:

```sh
pnpm install
pnpm exec cap add android
pnpm run android:sync
cd android
./gradlew assembleDebug
```

## Connect the AI server

Deploy the repository-root Render Blueprint, configure provider API keys and model IDs in Render, then enter the HTTPS server URL and generated server token under **Providers** in the APK. The token stays in memory for the current app session. The APK does not contain provider secrets.

The server is a separate project in `server/`; it supports API chat, a 2–5 model AI Council, and authenticated Streamable HTTP MCP tools. See the root `render.yaml` and `server/README.md`.

The Android edition does not launch local desktop MCP processes or include native FFmpeg editing. Those features remain in the Electron build.

