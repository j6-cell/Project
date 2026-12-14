# Mobile capability map

This document describes what the supplied Android source implements and what depends on other services or operating-system permissions.

| Capability | Android implementation | Dependency or boundary |
|---|---|---|
| Voice and speech | Android speech recognition and text-to-speech bridge | Phone speech services and microphone permission |
| Installed apps | Enumerate and launch app activities | Can launch exposed apps; cannot operate arbitrary app screens |
| Reminders and timers | Android AlarmManager notifications | Notification permission on recent Android versions |
| Contacts and notifications | Native read access after explicit permission | User grants permission in system settings |
| Model chat | Local llama.cpp fallback or hosted D.E.V.E API | Local model setup or configured provider server |
| Research and search | Hosted provider/search connector if configured | Credentials and an authorized integration |
| AI skill profiles | Ten compact skill cards and mode routing | Long source-pack procedures need a larger model/context |
| Video editing | No native timeline editor in this APK | Windows FFmpeg workflow and installed editors remain available in desktop app |
| Cross-app control | Launch intents and explicitly configured connectors | No universal control of every app; each app exposes its own APIs and permissions |
| Offline operation | Local tools, memory, timers and local model | Hosted model answers require network access |

## Attached evaluation suite

The supplied runner looks for Python files matching */tests/test_*.py. The attached archive contains no such test files. Its YAML skill cases and rubrics remain available as evaluation data, but require a compatible evaluation harness and configured model to execute.
