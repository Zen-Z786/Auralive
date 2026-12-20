# Aura Live (Native Android)

Native Kotlin + Jetpack Compose + Material 3 app for **Aura Live** — a live voice chat and audio room platform.

## Tech Stack
- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Navigation:** Navigation Compose
- **Persistence:** Jetpack DataStore Preferences
- **Package:** `com.auralive.app`
- **Min SDK:** 24 | **Target SDK:** 35

## Implemented Flows
- **Login Screen:** `+91` 10-digit mobile number validation (`Sahi mobile number daalo`), Google Login & Guest Login demo shortcuts.
- **OTP Screen:** 4-digit OTP input with `Demo OTP: 1234` and Hinglish validation (`OTP galat hai`).
- **Profile Setup Screen:** Gradient-ring avatar style picker, name, `@username`, bio, and multi-select interest chips (`Music`, `Comedy`, `Shayari`, `Gaming`, `Friendship`, `Singing`).
- **Profile Screen:** Displays Aura ID (`AURA1001`), Level badge, Coins (`100`), Diamonds (`0`), Followers/Following/Friends (`0`), Edit Profile, Logout, and 5-tab bottom navigation with `"Coming Soon"` toast on upcoming tabs.

## CI / Debug APK
Push to `main` or `master` triggers `.github/workflows/build.yml` to build `app-debug.apk` and upload it as the `auralive-debug-apk` GitHub Actions artifact.
