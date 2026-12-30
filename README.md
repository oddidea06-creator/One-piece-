# ONE PIECE AI

An Android AI chat application powered by Google's Gemini API.

## About

ONE PIECE AI is an independent Android application that provides an AI chat experience using a Gemini API key supplied by the user.

## Features

- AI chat powered by the configured Gemini model
- Encrypted API key storage using Android Keystore
- Local chat history and multiple chat sessions
- Chat history management
- Copy and listen to AI responses
- Voice input in the chat composer
- App settings and update checking through GitHub
- Jetpack Compose interface with a minimalist dark design

## Technology

- Kotlin and Android SDK
- Jetpack Compose and Material 3
- Google Gemini API
- Android Keystore
- Gradle and GitHub Actions

## Requirements

- Android 6.0 or later
- Internet connection
- Your own Google Gemini API key

## Getting Started

1. Download the latest APK from the [GitHub Releases page](https://github.com/oddidea06-creator/One-piece-/releases/tag/latest).
2. Install the APK. If Android asks, allow installation from the app used to open the APK.
3. Open ONE PIECE AI and enter your Gemini API key when prompted.
4. Start chatting.

Create or manage a Gemini API key at:

https://aistudio.google.com/apikey

Keep your API key private. Do not post it in this public repository.

## Build

The GitHub Actions workflow builds the debug APK with:

```bash
gradle assembleDebug
```

APK output:

`app/build/outputs/apk/debug/app-debug.apk`

The workflow also packages the APK into a ZIP and publishes both files to the GitHub Release named `latest`.

## Version

- Version name: 3.0
- Version code: 12

## Disclaimer

ONE PIECE AI is an independent project and is not officially affiliated with Google or the creators of One Piece.

Gemini API usage is subject to Google's terms and policies.
