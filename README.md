# ONE PIECE AI

A native Android AI assistant powered by Google's Gemini API.

## Product direction

- Complete AI Assistant
- Premium futuristic interface
- Online AI features only

## Current features

- Streaming Gemini chat
- Quick, Smart, and Deep reasoning modes
- Optional Google Search grounding with source links
- Encrypted API-key storage using Android Keystore
- Local chat history and multiple chat sessions
- Voice input, copy, and text-to-speech
- Manual update checking through official GitHub Releases

## Technology

- Kotlin and Android SDK
- Jetpack Compose and Material 3
- Google Gemini API over HTTPS
- Android Keystore
- Gradle and GitHub Actions

## Requirements

- Android 6.0 or later
- Internet connection
- Your own Google Gemini API key

## Getting started

1. Download the APK from the [GitHub Releases page](https://github.com/oddidea06-creator/One-piece-/releases/tag/latest).
2. Install the APK. Android may ask you to allow installation from the app used to open it.
3. Open ONE PIECE AI and enter your Gemini API key.
4. Start chatting.

Create or manage a Gemini API key at:

https://aistudio.google.com/apikey

Keep your API key private. Never post it in this public repository.

## Build

The CI workflow restores the permanent release keystore from protected GitHub Actions secrets, builds a signed release APK, verifies its signature, and packages the release.

Do not commit the keystore or any signing passwords. Debug builds and permanent-signed release builds have different signing identities.

## Version

- Version name: 3.1
- Version code: 13

## Roadmap

See [docs/ROADMAP.md](docs/ROADMAP.md) for the complete product plan.

## Important upgrade note

Android only allows an in-place update when the installed app and new APK have compatible signing certificates. A move from a debug-signed installation to the permanent release key requires a carefully planned migration. Back up important chat data before any reinstall. Do not uninstall until a tested export/import path is available.

## Disclaimer

ONE PIECE AI is an independent project and is not officially affiliated with Google or the creators of One Piece.

Gemini API usage is subject to Google's terms and policies.
