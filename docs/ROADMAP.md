# ONE PIECE ASSISTANT: JARVIS Roadmap

Product: ONE PIECE ASSISTANT
Platform: Native Android (Kotlin + Jetpack Compose), Android 11+
AI provider: User-supplied Google Gemini API key
Working branch: v3.1-foundation

## Non-negotiable product decisions

- Home design is FINAL: the user's selected Image 2. Do not redesign or rearrange it.
- Login design is FINAL: the user's selected Image 3. Do not redesign or rearrange it.
- Keep secondary controls in Settings, not as new Home cards.
- Keep the application ID, permanent signing certificate, existing user data, and update channel stable.
- Work on v3.1-foundation. Never merge to main or publish a public release without explicit approval.
- Never hard-code API keys, signing credentials, Firebase secrets, or other private tokens.
- No always-on microphone or wake-word listener by default.
- No fake login, fake online status, fake tool execution, or claims of unlimited free AI.

## Existing implementation verified in source

- Gemini text chat with streaming output.
- Quick / Smart / Deep thinking-level selector.
- Optional Google Search grounding request.
- Local conversation persistence and Chat History.
- Chat rename, delete, search, JSON export and restore.
- Speech-to-text input through Android RecognizerIntent.
- Text-to-speech playback for assistant messages.
- Copy assistant response.
- Secure API-key storage using Android Keystore-backed storage.
- Settings routes for API key, history, profile, about, updates, screen saver and Firebase sign-out.
- Firebase Email/Password registration, sign-in, password reset, restored user session and guest entry.
- GitHub Actions release build, signature verification and APK/ZIP artifact packaging.

These features must be improved in place, not duplicated.

## Research-backed technical direction

1. Gemini GenerateContent remains a supported API. Keep the current direct API-key architecture for now rather than migrating infrastructure without a user-owned Firebase project.
2. Google Search grounding returns answer text plus grounding metadata. The app must display useful source links and comply with Google's Search suggestion display requirements when the response includes searchEntryPoint.
3. Function calling is a proposal/execute/return cycle: Gemini proposes structured arguments, the Android app validates permissions and parameters, the app executes the approved function, and the result is sent back to Gemini. A model response alone must never be treated as an executed action.
4. Multimodal input can be added for images, PDFs, audio and video when the selected model/API supports the modality and payload limits.
5. Tap-to-talk is the safe first voice experience. A wake word is a later opt-in feature because it has battery, privacy and Android background-execution implications.

## Priority 1: JARVIS voice experience

- Upgrade the chat entry experience to a clear voice-assistant state machine: Idle, Listening, Thinking, Speaking, Error.
- Keep tap-to-talk as the default.
- Support interruption: stop speech playback and cancel generation when the user taps Stop.
- Add explicit language/voice preferences and a visible microphone state.
- Keep speech engine lifecycle outside repeated message rendering where practical.
- Never listen in the background without a separately explained opt-in.

Acceptance: voice input, streamed answer, spoken playback, stop/cancel and graceful failure all work on a physical Android device.

## Priority 2: Search and research quality

- Preserve the optional Google Search switch.
- Parse grounding chunks, web titles/URIs, search queries and searchEntryPoint.
- Render source links clearly and make them open through Android's safe browser intent.
- Render Google's Search suggestions/entry point when returned, following current Google requirements.
- Do not label an answer as researched when no grounding metadata was returned.
- Explain when Search is off, unavailable, or quota-limited.

Acceptance: a user can distinguish model knowledge from grounded web research and open the cited sources.

## Priority 3: Tool calling and safe actions

- Add a typed tool registry. Every tool declares its name, description, input schema, permission requirement, and whether confirmation is required.
- Start with reversible local tools: save a note, search local chat history, create a draft reminder.
- Add Android notifications/alarms only after runtime permission handling and exact-alarm constraints are understood.
- Require confirmation for sending messages, deleting data, purchases, posting, or other consequential actions.
- Validate all arguments locally. Reject unknown tool names and malformed arguments.
- Show progress, cancellation and verified outcomes.

Acceptance: model-proposed actions cannot execute unless the local registry recognizes and authorizes them.

## Priority 4: Multimodal workspace

- Add image attachment and camera capture with explicit permission.
- Add PDF/document picker and text extraction.
- Send only user-selected files to the configured AI provider.
- Enforce file-size/type limits and show upload/processing state.
- Never upload files silently or store them remotely without a separate opt-in.

Acceptance: users see exactly which attachment is being analyzed and can cancel before sending.

## Priority 5: User-controlled memory

- Keep chat History separate from persistent assistant Memory.
- Add opt-in memory, visible entries, edit/delete controls and a clear-all confirmation.
- Store locally by default; no silent cloud sync.
- Do not store secrets or sensitive personal details.
- Add a simple memory retrieval layer only after the storage format and deletion behavior are tested.

Acceptance: memory is transparent, controllable and demonstrably removable.

## Priority 6: Reliability and security

- Add unit tests for encrypted key storage, chat import/export, profile storage and update metadata.
- Test cancellation, offline errors, HTTP 401/403/404/429 and server errors.
- Ensure source URLs are HTTPS where possible and safely opened.
- Verify Android permissions and exported components.
- Test install and update on the supported Android version/device range.
- Preserve permanent signing certificate continuity.

Acceptance: CI passes and critical flows are physically tested before release.

## Known external requirements / limitations

- The owner must supply a valid Gemini API key. Free-tier availability, quotas, rate limits and model access depend on Google's current account/project rules.
- Firebase Email/Password is configured for the current Android app. Google Sign-In is not wired into the app and remains disabled until it is deliberately implemented and configured.
- Firebase authentication uses the owner-provided Android configuration in `app/google-services.json`; Email/Password must remain enabled in the Firebase console. Do not commit service-account credentials or private signing material.
- Calendar, email, messaging, browser automation and third-party integrations require the relevant account connection, app/API permissions and user approval.
- Full-duplex low-latency speech, background wake word, offline AI, unrestricted phone control and unlimited free usage are not currently implemented and must not be advertised as available.

## Release gate

Do not publish or merge to main until CI passes, APK signature is verified, user data continuity is checked, and the owner explicitly approves release.
