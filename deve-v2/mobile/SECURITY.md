# DEVE security

**There is no such thing as 100% secure.** This is layered defence with honest limits.

## What is protected
| Layer | What it does |
|---|---|
| Own origin | The UI loads from `https://deve.local`, served by the app. No `file://` access. |
| App firewall | Every other web request from the UI is refused and counted (`Blocked web requests`). |
| Content Security Policy | `default-src 'none'`, no network from the page, no frames, no forms. |
| WebView hardening | File and content access off, no pop-ups, no mixed content, debugging off, Safe Browsing on. |
| Network config | Cleartext traffic denied except localhost (the optional local model). Remote AI server connections require HTTPS. |
| Lock | Salted-hash PIN, lockout after 5 tries, biometric unlock, auto-lock when idle or when you leave. |
| Locked = deaf | Typed or spoken commands are ignored while the lock screen is showing. |
| Encrypted storage | Memory, notes, lists, routines, reminders and the security log are AES-256-GCM encrypted with a hardware-backed key. |
| No screenshots / backups | `FLAG_SECURE` and `allowBackup=false`. |
| Command safety | 500-character cap, 40 commands per minute, routines cannot contain security or wipe commands. |
| Injection defence | Model replies, notifications and contact names are treated as data. They never run commands. Replies are stripped of control characters. |
| Real-money actions | Blocked. |
| Tamper checks | Root traces, debug build, debugger attached, app signature changed since first run. |
| Wipe | "Erase everything", then "confirm wipe" within 20 seconds. Deletes the key, flags and web storage. |
| Audit | Security events (locks, wrong PINs, blocks) are logged, encrypted, and shown by "run a security check". |
| AI server settings | Server URL, provider/model IDs and bearer token are stored encrypted with Android Keystore AES-GCM. The token is sent only to the configured server. Provider API keys remain server-side. |
| Cloud server | HMAC-signed requests, 2-minute expiry, replay protection, rate limit, ban after repeated failures, 1 MB cap, atomic writes, localhost by default, TLS option and no secrets in logs. |

## What this does NOT stop
- Someone who knows your PIN and has your unlocked phone.
- A rooted or malware-infected phone (we detect root traces only; a determined attacker can hide them).
- Anyone you grant Notification or Contacts access to, once granted.
- A compromised configured AI server or provider can see prompts sent to it. Use endpoints you trust.
- Network attacks on the local model: it only listens on localhost, but any app on the same phone can reach localhost.
- Debug builds are not hardened like release builds. Build a release APK when you are ready to rely on it.

## Next hardening steps
1. Release build with R8 shrinking and a private signing key.
2. Client-side encrypted cloud sync with a passphrase-derived key.
3. Certificate pinning for your cloud server.
4. Independent security review before trusting it with anything sensitive.

