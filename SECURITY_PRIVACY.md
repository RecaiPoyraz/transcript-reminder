# Security and privacy

- Local-only reminder utility.
- No recording, caption capture, transcript retrieval or AI processing.
- No Microsoft Graph permissions.
- No network transmission by application code.
- The optional Chrome/Edge extension checks meeting controls on the supported meeting sites. Its native messaging connection reports only whether the browser detects an active call. Registration is restricted to the extension's fixed ID. The native connection and status are local to the computer.
- No meeting identifiers, titles, attendees or content persisted.
- Settings are non-sensitive user preferences.
- Diagnostics must use reason codes, scores and timestamps only.
- The app must not weaken SmartScreen, Gatekeeper, execution policy or enterprise controls.
- Development builds must be identified as unsigned. Deployment should follow applicable organization policies.
- Run dependency and secret scans before every release.
