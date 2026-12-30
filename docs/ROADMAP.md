# ONE PIECE AI Development Roadmap

Product direction: Complete AI Assistant
Design direction: Premium futuristic
Connectivity: Online AI only

This roadmap prioritizes data safety and a reliable release channel before adding new features.

## Phase 0: Safe foundation and release continuity

- Keep the permanent Android release keystore private and outside Git.
- Build release APKs only with protected GitHub Actions secrets.
- Keep debug builds separate from production releases.
- Keep Gradle versionCode/versionName aligned with update.json.
- Restrict update metadata to official HTTPS GitHub release assets.
- Verify every release APK signature and test upgrades from the previous permanent-signed release.
- Add a user-controlled chat export/import flow before any signing migration or destructive reinstall.
- Explain that Android confirms sideloaded installs and that a signing-key change cannot update an app in place.
- Never silently upload chats, API keys, or user files.

## Phase 1: Premium futuristic interface

- Create a consistent design system: colors, typography, spacing, shapes, and motion.
- Build a polished home dashboard with clear entry points to Chat, Voice, Documents, Images, and Tools.
- Improve chat bubbles, composer, loading states, empty states, and navigation.
- Support light/dark themes and accessible contrast.
- Keep animations lightweight for mid-range Android devices.

Acceptance: UI remains responsive on Android 11-class hardware; all existing chat actions remain usable.

## Phase 2: AI conversation workspace

- Keep Gemini API access online and user-key based.
- Improve conversation context handling and per-chat settings.
- Add chat search, rename, pin, archive, and delete with confirmation.
- Preserve Quick, Smart, and Deep modes.
- Add clear model capability labels and graceful API/rate-limit errors.
- Add optional per-chat system instructions.

Acceptance: conversations remain isolated, history persists locally, and errors never erase drafts.

## Phase 3: Voice assistant

- Improve speech-to-text input and permission handling.
- Add play, pause, stop, and playback-speed controls for spoken answers.
- Offer language selection and clear microphone/listening states.
- Keep voice processing online only where required and explain network use.

Acceptance: voice features work without blocking chat and fail gracefully when permissions or network are unavailable.

## Phase 4: Document assistant

- Import supported PDFs and text documents through Android's document picker.
- Extract text safely, show file name and size, and ask before processing.
- Summarize, explain, translate, and answer questions about selected documents.
- Set file-size and request-length limits; do not upload files without explicit user action.

Acceptance: unsupported, encrypted, oversized, or unreadable files show useful errors without crashing.

## Phase 5: Image assistant

- Let users select or capture an image with explicit permission.
- Send images only after the user submits a prompt.
- Support image understanding first; add image generation only when the chosen Gemini model/API supports it.
- Show upload status and network/data-use notices.

Acceptance: image requests show clear progress, errors, and user-controlled retry.

## Phase 6: Productivity toolkit

- Writing and rewriting
- Translation and language practice
- Summaries and explanations
- Coding help and formatted code blocks
- Brainstorming and planning
- Reusable prompt templates

Acceptance: tools are easy to discover and preserve the user's ability to edit before sending.

## Phase 7: Reliability, privacy, and release quality

- Add unit tests for update metadata parsing, version comparisons, and chat storage.
- Add regression tests for API-key storage and chat history.
- Review Android permissions and exported components.
- Add network timeouts, cancellation, and safe error messages.
- Verify release signing certificate continuity before publishing.
- Test install, update, rollback guidance, and fresh install on supported Android versions.
- Maintain changelog and release notes.

## Product boundaries

- Online AI only. No claim of offline Gemini inference.
- No silent cloud sync, analytics, or background collection.
- No hard-coded API keys or committed signing credentials.
- No destructive migration or uninstall instruction until user data export/import is available and tested.
