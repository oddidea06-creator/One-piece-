# App Architecture

## Overview

ONE PIECE ASSISTANT is a native Android application written in Kotlin with Jetpack Compose. It calls Google's Gemini API over HTTPS using an API key supplied by the user. AI inference is online only.

## Current components

- `MainActivity.kt`: Android activity entry point.
- `OnePieceApp.kt`: app-level screen routing and API-key state.
- `HomeScreen.kt`, `ChatScreen.kt`, `ChatHistoryScreen.kt`, `SettingsScreen.kt`: Compose UI.
- `GeminiApi.kt`: Gemini request construction, streaming response parsing, retries, and optional Google Search grounding.
- `MessageItem.kt`: message rendering, copy and Android Text-to-Speech playback.
- `ApiKeyStorage.kt`: encrypted API-key persistence.
- `ChatStorage.kt` and `ChatModels.kt`: local chat session data, backup, restore and persistence.
- `UpdateManager.kt`: retrieves update metadata and restricts APK URLs to this repository's official HTTPS GitHub Releases path.

## Current data flow

1. The user enters or dictates a prompt in the chat screen.
2. The UI passes conversation history and generation settings to `GeminiApi`.
3. `GeminiApi` sends an HTTPS request to Google's Generative Language API.
4. Streaming text deltas are delivered to the UI.
5. The completed response is saved with the local chat session.
6. The user can copy or play assistant text using Android Text-to-Speech.

## Planned JARVIS architecture

### Voice controller

A lifecycle-aware controller should own speech recognition, TTS, cancellation and voice state. Compose screens render state; they should not own a permanently running microphone. Default mode is user-initiated tap-to-talk.

### Research pipeline

The Gemini response parser should preserve:
- response text,
- grounding web chunks (title and URI),
- search queries,
- searchEntryPoint rendered content,
- grounding supports when present.

The UI must display grounding sources and any required Google Search suggestions. A plain source list is not a substitute for Google's required Search entry-point rendering when one is returned.

### Tool execution

Use a local typed registry:
1. Send tool declarations with the prompt.
2. Parse the model's structured function call.
3. Validate tool name, arguments, permissions and confirmation policy locally.
4. Ask the user before consequential actions.
5. Execute only an approved, registered function.
6. Return the real tool result to Gemini.
7. Report success only after the operation is verified.

Never execute arbitrary code or shell commands produced by the model.

### Multimodal input

Use Android's document picker/camera contracts. Pass only user-selected content to supported Gemini modalities. Validate MIME type and payload size, show the selected file, and allow cancellation.

### Memory

Keep local chat history and long-term assistant memory separate. Memory must be opt-in, inspectable, editable and deletable. Do not sync it silently.

## Security boundaries

- API keys must never be hard-coded or committed.
- API keys are protected using Android Keystore-backed encrypted storage.
- Signing keys belong in protected CI secrets, not in the repository.
- Network traffic must use HTTPS.
- Update APK URLs must point to the official repository release path.
- Chat history remains local unless a user explicitly chooses an export or a future sync feature.
- Do not add cloud sync, analytics, or background collection without a clear user-facing choice and privacy explanation.
- Microphone and camera access must be user-initiated and permission-gated.
- No background wake-word listener by default.
- Never instruct users to uninstall during a signing-key migration until chat export/import has been implemented and tested.

## Build and release

The GitHub Actions workflow restores the permanent release keystore from protected secrets, builds the signed Release APK, verifies its APK signature, and packages release assets. Debug APKs use a different signing identity and are not a stable upgrade channel.

A successful CI build and physical-device update test must be confirmed before publishing a release.
