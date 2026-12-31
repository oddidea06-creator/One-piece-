# STEP 1: ONE PIECE ASSISTANT Foundation

Status: Audit completed; implementation blueprint approved for staged development.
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

### Gaps confirmed in source

- No real account registration or authentication flow.
- No persistent user identity/profile or preferred assistant address-name.
- Current home screen is still a chat prompt screen, not an assistant dashboard.
- Gemini connection is currently an API-key screen; no separate account-vs-brain onboarding.
- No agent tool registry, task planner, or permission-gated Android action layer yet.
- Current app label and many visible labels still say ONE PIECE AI.

### Critical constraints

- Do not delete chat history, API key storage, signing configuration, update metadata, or existing integrations during UI work.
- Do not fake authentication with a local username/password. A real account needs an auth backend and its project configuration.
- Google account sign-in and Gemini API authentication are separate. Signing into the app does not automatically grant Gemini API access.
- Do not embed a private Gemini key or server secret in the APK.
- Do not add cloud sync, analytics, or background collection without an explicit user-facing explanation and consent.
- Keep package ID `com.onepiece.ai`, signing certificate, and current release identity unchanged.

## 3. First-run and returning-user flow

1. Splash / Welcome: ONE PIECE ASSISTANT identity and Get Started / Sign In.
2. Account access: Create Account, Sign In, Google Sign-In, Forgot Password.
3. Personal setup: user display name, what the assistant should call the user, preferred language, response style, and voice preference.
4. Gemini Brain: connect with a Gemini API key, validate it with a safe minimal request, show Connected / Needs attention, model selection, and reconnect/disconnect.
5. Assistant dashboard: enter even when Gemini is not connected; show the brain as disconnected and guide the user to connect it before AI tasks.

Returning users should resume their authenticated session and open the dashboard. Sign-out must be explicit and must not silently erase local chats or the Gemini key.

## 4. Authentication architecture decision

Recommended first implementation: Firebase Authentication with Email/Password and Google Sign-In, because it supports a real account, password reset, and a standard Android integration path.

Prerequisites before enabling live authentication:
- A Firebase project owned/controlled by the app owner.
- Android app registered with package `com.onepiece.ai`.
- Correct SHA-1 and SHA-256 fingerprints registered for Google Sign-In.
- Firebase configuration file and enabled Email/Password + Google providers.
- A decision on whether user profile data stays on-device initially or is stored in a database.

Until those owner-controlled settings are supplied and verified, only UI scaffolding may be built. Never ship a fake login or claim Google Sign-In works without an end-to-end test.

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
- Real Firebase authentication only after owner configuration is available.
- Registration, sign-in, Google sign-in, password reset, sign-out, and session restore tested.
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

Live account login cannot be completed from repository code alone. The Firebase project and its Android configuration are owner-controlled credentials/configuration and must be supplied before live auth can be enabled. This does not block repository audit, UI design, navigation work, local profile scaffolding, or Gemini Brain UI work.
