# App Architecture

## Overview

ONE PIECE AI is a native Android application written in Kotlin with Jetpack Compose. It calls Google's Gemini API over HTTPS using an API key supplied by the user. AI inference is online only.

## Main components

- `MainActivity.kt`: Android activity entry point.
- `OnePieceApp.kt`: app-level screen routing and API-key state.
- `HomeScreen.kt`, `ChatScreen.kt`, `ChatHistoryScreen.kt`, `SettingsScreen.kt`: Compose UI.
- `GeminiApi.kt`: Gemini request construction, streaming response parsing, and optional Google Search grounding.
- `ApiKeyStorage.kt`: encrypted API-key persistence.
- `ChatStorage.kt` and `ChatModels.kt`: local chat session data and persistence.
- `UpdateManager.kt`: retrieves update metadata and restricts APK URLs to this repository's official HTTPS GitHub Releases path.

## Data flow

1. The user enters a prompt in the chat screen.
2. The UI passes conversation history and generation settings to `GeminiApi`.
3. `GeminiApi` sends an HTTPS request to Google's Generative Language API.
4. Streaming text deltas are delivered to the UI.
5. The completed response is saved with the local chat session.

## Security boundaries

- API keys must never be hard-coded or committed.
- API keys are protected using Android Keystore-backed encrypted storage.
- Signing keys belong in protected CI secrets, not in the repository.
- Network traffic must use HTTPS.
- Update APK URLs must point to the official repository release path.
- Chat history remains local unless a user explicitly chooses an export or a future sync feature.
- Do not add cloud sync, analytics, or background collection without a clear user-facing choice and privacy explanation.
- Never instruct users to uninstall during a signing-key migration until chat export/import has been implemented and tested.

## Build and release

The GitHub Actions workflow restores the permanent release keystore from protected secrets, builds the signed Release APK, verifies its APK signature, and packages release assets. Debug APKs use a different signing identity and are not a stable upgrade channel.

A successful CI build and physical-device update test must be confirmed before publishing a release.
