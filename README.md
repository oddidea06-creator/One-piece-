# ONE PIECE ASSISTANT

A native Android personal AI assistant and future permission-based agent. Google Gemini is the first AI brain; the app's identity, profile, navigation, tools, and user permissions remain part of ONE PIECE ASSISTANT.

## Product direction

- Product name: **ONE PIECE ASSISTANT** (permanent).
- Complete personal assistant, not a chatbot-only app.
- Premium, modern, dark-first Android interface.
- Gemini as the first AI brain, with room for additional providers later.
- Build in small, tested phases and preserve working features.

## Existing foundation

The current 3.1 foundation includes:

- Streaming Gemini chat.
- Quick, Smart, and Deep reasoning modes.
- Optional Google Search grounding with source links.
- Gemini API key encrypted with Android Keystore.
- Local chat history, multiple sessions, and JSON backup/restore.
- Voice input, copy, and text-to-speech playback.
- Settings and manual update checking through official GitHub Releases.
- Signed release build workflow with certificate verification.

## Current implementation status

The `v3.1-foundation` branch now includes the welcome/login flow, Firebase Email/Password registration and sign-in, password reset, guest entry, a locally stored captain profile, and the assistant dashboard alongside the existing chat features. Firebase account login and the Gemini API key remain separate systems. Local profile and chat data are stored on the device and are not cloud-synced.

The branch is still under active validation. A passing CI build, permanent-signing verification, and physical-device tests are required before calling this release-ready. The confirmed audit and implementation architecture are documented in [STEP 1 Foundation](docs/STEP1_FOUNDATION.md). The staged roadmap is in [Development Roadmap](docs/ROADMAP.md).

## Account login and Gemini are separate

The planned app account supports real Email/Password and Google Sign-In through Firebase Authentication. This requires an owner-controlled Firebase project, Android app registration for package `com.onepiece.ai`, registered signing fingerprints, and the Firebase configuration file.

Gemini Brain connection remains separate and uses a Gemini API key protected by Android Keystore. Signing into ONE PIECE ASSISTANT does not automatically provide Gemini API access.

Never enter or commit API keys, passwords, Firebase service-account credentials, or signing secrets in this public repository.

## Technology

- Kotlin and Android SDK
- Jetpack Compose and Material 3
- Google Gemini API over HTTPS
- Android Keystore
- Gradle and GitHub Actions

## Build and release

The CI workflow restores the permanent release keystore from protected GitHub Actions secrets, builds the signed release APK, verifies its signature, and packages release assets.

Do not commit the keystore or signing passwords. Debug builds and permanent-signed release builds have different signing identities. Do not uninstall an installed app or publish a release until data migration and signing continuity have been tested.

## Repository

- Package ID: `com.onepiece.ai` (preserve).
- Current baseline version: 3.1 / versionCode 13.
- Development branch: `v3.1-foundation`.
- Default branch: `main`.

## Disclaimer

ONE PIECE ASSISTANT is an independent project and is not officially affiliated with Google or the creators of One Piece.

Gemini API usage is subject to Google's terms and policies.
