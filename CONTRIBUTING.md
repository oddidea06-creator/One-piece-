# Contributing

Thanks for helping improve ONE PIECE AI.

## Before changing code

1. Open an issue describing the bug or improvement.
2. Keep changes focused and explain the user benefit.
3. Preserve existing chat history and encrypted API-key behavior.
4. Never add API keys, signing credentials, personal chat data, or generated secrets to commits.

## Android development

- Language: Kotlin
- UI: Jetpack Compose and Material 3
- Minimum Android version: Android 6.0 (API 23)
- Java target: 17

## Validation

Before submitting a change, run:

```bash
gradle assembleDebug
```

When adding logic that can be tested independently, include unit tests and the required test dependencies. Do not claim device testing unless it was performed on a physical or emulated Android device.

## Pull requests

Include:
- What changed and why.
- How the change was tested.
- Screenshots for visible UI changes.
- Any privacy, permission, or API behavior changes.
