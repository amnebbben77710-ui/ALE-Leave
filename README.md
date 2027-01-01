# ALE Leave

Arabic-first Android social voice-room app, built as an independent project.

## Selected foundation
I selected the official **LiveKit Android SDK** as the real-time audio foundation instead of copying an unrelated third-party social app. LiveKit provides Android/Kotlin WebRTC rooms and is published under Apache-2.0. See the official [Android SDK](https://github.com/livekit/client-sdk-android) and [Android setup guide](https://docs.livekit.io/transport/sdk-platforms/android/).

## Current app features
- Arabic RTL interface with black-and-gold ALE Leave branding.
- Room directory and local room creation.
- Supported seat counts: 5, 10, 15, 20, 25, 30.
- Demo password-locked rooms and local seat toggles.
- Room search by name, topic, or host, with open/locked filters.
- Room-screen chat mockup and a local speak-request toggle.
- Favorites, virtual demo points, and owner demo panel.
- LiveKit Android SDK dependency and microphone/network permissions added.


- Expandable community tools inside rooms: room conduct rules, sample community event cards, and a demo report flow with selectable reasons.
- The report flow is local-only and does not reach moderators or a server yet.

## Important status
**Live voice is not connected yet.** Adding the SDK is only the first integration step. Real rooms require:
1. A LiveKit Cloud project or self-hosted LiveKit server.
2. A secure server-side token endpoint. Never embed the LiveKit API secret in the APK.
3. App-side connect/disconnect, microphone permission handling, mute controls, participant state, and error handling.
4. A real backend for accounts, rooms, moderation, and owner permissions.

Authentication, cross-device sync, server-side room management, networked chat, notifications, and real payments are not implemented. Search, chat messages, and speak requests currently run locally on the device. Points are demo-only and cannot be redeemed, transferred, or withdrawn. The 12-hour counter is a local demonstration only.

## Build
GitHub Actions builds a debug APK artifact. A successful build checks compilation only; it does not verify live voice or production readiness.
