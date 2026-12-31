# ONE PIECE ASSISTANT Development Roadmap

Product direction: Complete personal AI assistant and permission-based agent.
Product name: ONE PIECE ASSISTANT (permanent).
Design direction: Premium, modern, dark-first, lightweight Android UI.
First AI brain: Google Gemini. Provider-independent architecture is a future goal.

## Phase 0: Safe foundation and release continuity

- Keep the permanent Android release keystore private and outside Git.
- Build release APKs only with protected GitHub Actions secrets.
- Keep debug builds separate from production releases.
- Keep Gradle versionCode/versionName aligned with update.json.
- Restrict update metadata to official HTTPS GitHub release assets.
- Verify every release APK signature and test upgrades from the previous permanent-signed release.
- Keep user-controlled chat export/import available before any signing migration or destructive reinstall.
- Never silently upload chats, API keys, or user files.
- Preserve the application ID, signing identity, local history, encrypted Gemini key, and existing integrations during redesign.

## Phase 1: ONE PIECE ASSISTANT foundation and identity

- Complete the repository audit and maintain the confirmed baseline in docs/STEP1_FOUNDATION.md.
- Replace the chatbot-first entry experience with Welcome, Account, Personal Setup, Gemini Brain Connection, and Assistant Dashboard.
- Keep app account authentication separate from Gemini API authentication.
- Use real account authentication only; do not ship a fake local username/password login.
- Recommended account provider: Firebase Authentication with Email/Password and Google Sign-In.
- Require the owner's Firebase project configuration and SHA fingerprints before enabling live authentication.
- Store initial profile preferences locally: display name, assistant form of address, language, response style, and voice preference.
- Keep Gemini API keys encrypted using Android Keystore.
- Build a separate Brain screen with connection status, model selection, reconnect/disconnect, and safe validation.
- Keep the Dashboard accessible when Gemini is disconnected, while clearly disabling AI-dependent actions.
- Add navigation for Home, Voice, AI Brain, Tools, Memory, Automations, Profile, and Settings.
- Mark unfinished tools as coming soon; never show fake connected states.

Acceptance: onboarding and navigation are coherent; account auth is real when configured; Gemini remains independently connectable; existing data and core chat features remain intact.

## Phase 2: Premium assistant workspace

- Establish consistent colors, typography, spacing, shapes, and subtle motion.
- Build the assistant dashboard with clear status, quick actions, and recent activity.
- Improve chat bubbles, composer, streaming, empty states, and navigation.
- Preserve chat search, rename, export/import, and delete with confirmation.
- Support light/dark themes and accessible contrast.
- Keep animations lightweight for Android 11-class hardware.

Acceptance: UI remains responsive on mid-range devices; all existing chat actions remain usable.

## Phase 3: Voice assistant

- Improve speech-to-text input and permission handling.
- Add play, pause, stop, and playback-speed controls for spoken answers.
- Offer language selection and clear microphone/listening states.
- Add wake-word support only if it can be implemented safely and reliably within Android background limits.
- Explain network use and microphone permissions clearly.

Acceptance: voice features work without blocking other screens and fail gracefully when permissions or network are unavailable.

## Phase 4: Agent core and tools

- Introduce a tool registry with capability descriptions and explicit permission requirements.
- Add task planning, step tracking, cancellation, and user-visible progress.
- Require confirmation before sending messages, deleting files, making purchases, or performing other consequential actions.
- Start with safe, reversible actions and expand gradually.
- Keep tool execution auditable and never claim an action succeeded before verifying its result.

Acceptance: agent tasks are bounded, cancellable, permission-gated, and report truthful outcomes.

## Phase 5: Productivity and connected services

- Add browser research and source summaries.
- Add document import and user-confirmed processing.
- Add image understanding and supported image workflows.
- Add optional integrations such as calendar, email, and messaging only after explicit connection and permissions.
- Keep credentials out of source code and APK assets.

Acceptance: each integration has a clear connection state, permissions, error handling, and disconnect control.

## Phase 6: Memory and personalization

- Add user-controlled memory review, editing, and deletion.
- Separate short-term task context from long-term preferences.
- Explain what is stored and where.
- Do not silently sync personal data across devices.

Acceptance: memory is transparent, editable, and does not store sensitive details without a clear need and permission.

## Phase 7: Reliability, privacy, and release quality

- Add unit tests for profile storage, auth state, update metadata, version comparisons, and chat storage.
- Add regression tests for API-key storage and chat history.
- Review Android permissions and exported components.
- Add network timeouts, cancellation, and safe error messages.
- Verify release signing certificate continuity before publishing.
- Test install, update, rollback guidance, and fresh install on supported Android versions.
- Maintain changelog and release notes.

Acceptance: critical user flows pass CI and device testing; data and signing continuity are preserved.

## Product boundaries

- Online AI only unless a genuinely supported on-device model is added later.
- No claim of offline Gemini inference.
- No silent cloud sync, analytics, or background collection.
- No hard-coded API keys, Firebase service-account secrets, or committed signing credentials.
- Google account sign-in does not automatically connect Gemini API.
- No destructive migration or uninstall instruction until user data export/import is available and tested.
- No public release or merge to main without explicit approval.
