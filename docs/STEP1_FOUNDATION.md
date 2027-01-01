# STEP 1: ONE PIECE ASSISTANT Foundation

Status: Core foundation implemented on `v3.1-foundation`; CI validation is in progress and physical-device acceptance remains pending.
Target branch: `v3.1-foundation`
Product name: **ONE PIECE ASSISTANT** (do not rename)

## 1. Product definition

ONE PIECE ASSISTANT is a personal AI assistant and agent shell for Android, not a chatbot rebrand. Gemini is the first AI brain/provider. The app identity, user profile, navigation, tools, permissions, and future agent orchestration belong to ONE PIECE ASSISTANT.

Build in small, testable increments. Do not remove working capabilities just to make the redesign look clean.

## 2. Repository audit

### Existing foundation to preserve

- Native Android app using Kotlin, Jetpack Compose, and Material 3.
- Existing application ID: `com.onepiece.ai`; preserve it to avoid package identity changes.
- Gemini API integration, streaming responses, optional Google Search grounding, Quick/Smart/Deep modes.
- Gemini API key encrypted with Android Keystore through `ApiKeyStorage`.
- Local multi-chat history and JSON backup/restore.
- Voice input and text-to-speech response playback.
- Settings, update checking, permanent signing workflow, and signed APK validation.
- Existing Android 11-compatible design constraints; keep animations and screens lightweight.

### Remaining gaps after the foundation work

- Google Sign-In is not implemented; the working account provider is Email/Password through Firebase Authentication.
- Profile and chat data remain local to the device. Firebase account login does not currently provide cloud sync.
- No agent tool registry, task planner, or permission-gated Android action layer yet.
- Image/PDF attachment analysis, persistent user-controlled memory, automations, and background wake-word listening are not implemented.
- Some legacy visible labels may still say ONE PIECE AI and should be consolidated carefully without changing the approved Home or Login layouts.

### Critical constraints

- Do not delete chat history, API key storage, signing configuration, update metadata, or existing integrations during UI work.
- Do not fake authentication with a local username/password. A real account needs an auth backend and its project configuration.
- Google account sign-in and Gemini API authentication are separate. Signing into the app does not automatically grant Gemini API access.
- Do not embed a private Gemini key or server secret in the APK.
- Do not add cloud sync, analytics, or background collection without an explicit user-facing explanation and consent.
- Keep package ID `com.onepiece.ai`, signing certificate, and current release identity unchanged.

## 3. First-run and returning-user flow

1. Welcome / Login: Email/Password registration, sign-in, password reset, and an explicit guest path.
2. Personal setup: display name, preferred assistant address-name, language, and voice-reply preference, stored locally.
3. Assistant dashboard: available after account sign-in or guest continuation.
4. Gemini Brain: connect separately with a user-supplied Gemini API key. Chat routes to Settings when no key is configured; a live connection test is still a pending enhancement.

Returning users should resume their authenticated session and open the dashboard. Sign-out must be explicit and must not silently erase local chats or the Gemini key.

## 4. Authentication architecture decision

Implemented first provider: Firebase Authentication Email/Password. The Android app configuration is in `app/google-services.json`, and Email/Password has been enabled in the owner's Firebase console.

Remaining authentication work:
- Run an end-to-end registration, sign-in, password-reset, sign-out, and cold-start session test on a physical Android device.
- Google Sign-In is not implemented. If it is added later, register the permanent release SHA-1/SHA-256 fingerprints in Firebase and configure the Google provider.
- Keep profile and chat data local until a separate, explicit cloud-sync design is approved.

Never ship a fake login or claim an untested authentication flow works.

## 5. Gemini Brain architecture

- Keep Gemini as the first provider and preserve the existing Gemini API client.
- Keep the Gemini API key separately encrypted with Android Keystore.
- Provide a dedicated Brain Connection screen, separate from account login.
- Validate the key with a low-cost supported request and show useful error states.
- Display selected model and connection state without exposing the key.
- Later provider adapters may be added without tying the user account to one model vendor.

## 6. Personal profile

Initial local profile fields:
- Display name.
- Assistant's preferred way to address the user.
- Preferred language.
- Response style.
- Voice output preference.

Profile editing and reset must be available from Settings. Do not infer or collect sensitive personal attributes.

## 7. Dashboard and navigation

Primary destinations:
- Home
- Voice
- AI Brain
- Tools
- Memory
- Automations
- Profile
- Settings

For the first foundation UI, Tools, Memory, and Automations may be clearly marked as coming soon until real functionality exists. Do not show fake connected statuses or buttons that do nothing.

## 8. Visual system

- Premium, modern dark-first interface with restrained blue/violet accents.
- Strong visual hierarchy, readable typography, large touch targets, clear status labels.
- A central assistant identity/voice entry point on the dashboard.
- Separate cards for Brain status, quick actions, and recent activity.
- Keep layouts usable on small Android screens and Android 11 devices.
- Motion must be subtle and optional; avoid heavy 3D effects and continuous animations.

## 9. Delivery order and acceptance criteria

### Step 1A: Audit and blueprint
- Repository, dependencies, permissions, storage, signing, and current screens reviewed.
- This document records the confirmed baseline and product architecture.

### Step 1B: Design system and navigation shell
- App branding and theme updated consistently.
- Dashboard and navigation implemented without removing existing chat/history/settings entry points.
- All navigation destinations work or are explicitly marked unavailable.

### Step 1C: Account and profile
- Firebase Email/Password account flow is implemented using owner-provided project configuration.
- Registration, sign-in, password reset, sign-out, and session restore require physical-device end-to-end verification.
- Google Sign-In remains out of scope until implemented and configured.
- Profile setup and editing persist safely.

### Step 1D: Gemini Brain connection
- Separate connection UI and safe validation.
- Existing encrypted key migration and chat calls remain intact.
- Connected/disconnected/error states tested.

### Step 1E: Integration and release validation
- Debug compilation and signed release CI pass.
- Existing chat history, backup/restore, voice, Gemini streaming, and update checking regression-checked.
- No APK or public release is published as part of this stage without explicit approval.

## 10. Current external dependency

Firebase Email/Password is now configured in the repository and Firebase console. The remaining live validation requires installing the signed APK on an Android device and completing real account flows. Google Sign-In, cloud profile sync, and cloud chat sync are not currently provided.
