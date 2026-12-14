# D.E.V.E AI Workspace

D.E.V.E is a Windows AI workspace with an Android companion app and an optional hosted AI and MCP server. It combines model chat, skill profiles, an AI service directory, app connectors, media workflows and a native voice-first Android assistant.

## Desktop

Install Node.js 22 or later, then install the project dependencies with npm install and the renderer dependencies with npm --prefix renderer install. Start with npm start. Build a Windows installer with npm run build:win.

The desktop UI includes:
- Model selection for Ollama, OpenAI, Anthropic, Gemini, OpenRouter and compatible endpoints.
- 10 imported skill profiles and 11 Marvel-inspired prompt styles.
- A searchable directory of the 150 AI services named in the project request.
- Authenticated local stdio and hosted Streamable HTTP MCP connectors.
- A video workspace for FFmpeg-based trim, join, crop, resize, compression, conversion, GIFs, audio and thumbnails, with handoff to installed editors.

The directory is an integration catalog. Each third-party product still requires its own account, API access or connector. FFmpeg workflows create standard media files; they do not reproduce each editor’s proprietary timeline or every feature in every editing app.

## Android APK

The supplied native Android source is in deve-v2/mobile. The GitHub Actions workflow named Android APK builds a debug APK and publishes it as the D.E.V.E-Android-APK artifact. The app includes voice controls, app launching, local skill prompts, reminders, secure memory and mobile integrations.

For hosted AI chat, deploy render.yaml, configure provider keys and model IDs on the server, then connect the server in the app using the MODEL · LOCAL chip. Provider keys stay server-side; the Android client encrypts its server token with Android Keystore. A local llama.cpp server remains an optional offline fallback.

## AI and MCP server

The Node server in deve-v2/server/ offers provider-backed chat, 2–5 model Council responses and authenticated Streamable HTTP MCP tools. It routes only among providers configured on the server. See deve-v2/server/README.md and deve-v2/server/.env.example.

## Imported skill packs and evaluation data

The original 10 skill archives are preserved under deve-v2/skills/source-packs/. Compact prompt cards are integrated in both desktop chat and the native Android app. The evaluation bundle is preserved in deve-v2/evals/. Its supplied Python runner looks only for */tests/test_*.py files; the archive contains none, so that runner does not evaluate the YAML cases.

## Limits and safety

Model capability depends on the selected provider and model. The application does not bundle a frontier model, grant access to every third-party service, or perform unattended actions across apps. Connected tools must be configured and authorized. Confirm consequential actions and verify outputs in the destination app.

