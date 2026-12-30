# App Architecture

## Overview

ONE PIECE AI is a native Android application written in Kotlin with Jetpack Compose. It calls Google's Gemini API directly over HTTPS using an API key supplied by the user.

## Main components

- `MainActivity.kt`: Android activity entry point.
- `OnePieceApp.kt`: app-level screen routing and API-key state.
- `HomeScreen.kt`, `ChatScreen.kt`, `ChatHistoryScreen.kt`, `SettingsScreen.kt`: Compose UI.
- `GeminiApi.kt`: Gemini request construction, streaming response parsing, and optional Google Search grounding.
- `ApiKeyStorage.kt`: encrypted API-key persistence.
- `ChatStorage.kt` and `ChatModels.kt`: local chat session data and persistence.
- `UpdateManager.kt`: checks the configured GitHub release metadata and handles update flow.

## Data flow

1. The user enters a prompt in the chat screen.
2. The UI passes the conversation history and selected generation settings to `GeminiApi`.
3. `GeminiApi` sends an HTTPS request to Google's Generative Language API.
4. Streaming text deltas are delivered to the UI.
5. The completed response is saved with the local chat session.

## Security boundaries

- API keys must never be hard-coded or committed.
- Signing keys belong in protected CI secrets, not in the repository.
- Network traffic must use HTTPS.
- Chat history is local app data. Do not add cloud sync or analytics without a clear user-facing choice and privacy explanation.

## Build

The GitHub Actions workflow builds the debug APK with Java 17 and Gradle. A debug APK is for testing and is not a stable signed upgrade channel. Production releases need a persistent private signing key stored as GitHub Actions secrets.
