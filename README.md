# LOCK IN – NO BRAIN ROT

**Less scrolling. More solving. More living.**

A privacy-first native Android application built with Kotlin, Jetpack Compose, and Material 3 that selectively blocks short-form video feeds (YouTube Shorts, Instagram Reels, and Facebook Reels) while keeping regular videos, educational lectures (JEE / Physics Wallah / Physics / Chemistry / Mathematics), posts, Stories, and direct messages accessible.

---

## Key Features

- **Selective Blocking (Never Blocks Whole Apps)**
  - **YouTube**: Blocks the Shorts viewer, selected Shorts tab, Shorts shelves, and identifiable Shorts search/feed cards while allowing regular videos, JEE/PW lectures, podcasts, search, and subscriptions. Never blocks normal videos just for being short in duration.
  - **Instagram**: Blocks the Reels viewer, Reels tab, and identifiable Reels shelves while preserving normal posts, Stories, Direct Messages, profiles, and photo carousels.
  - **Facebook**: Blocks the Reels viewer, Reels tab/feed, and identifiable Reels sections while keeping regular posts, Groups, Pages, Messenger, and horizontal videos accessible.
- **High-Agency Blocking Screen**: Displays `"STOP SCROLLING. START BUILDING YOUR FUTURE."`, motivational quotes, live today stats, **Return to Studying**, **Go Back**, and **Disable Blocking (only through settings)**.
- **Premium Dark Dashboard & Statistics**: Track Shorts blocked today, Reels blocked today, weekly 7-day bar chart, daily lock-in streak, and estimated time saved (explicitly marked as an estimate at ~45s per blocked Short/Reel), persisted locally via Jetpack DataStore.
- **Privacy & Play Policy Compliant**:
  - Zero `INTERNET` permission in `AndroidManifest.xml`.
  - Zero ads, zero analytics, zero screen recording, zero keystroke/password reading.
  - `AccessibilityService` explicitly scoped via `android:packageNames` only to YouTube, Instagram, and Facebook.

---

## Technology Stack

- **Language:** Kotlin (`2.2.10`)
- **UI:** Jetpack Compose + Material 3 (`Compose BOM 2026.02.01`)
- **Architecture:** MVVM (`LockInViewModel` + `LockInRepository`)
- **Persistence:** Jetpack DataStore Preferences (`1.1.1`)
- **Min SDK:** Android 9 (API 28)
- **Target / Compile SDK:** Android 17 (API 37)
- **Package Name:** `com.lockin.nobrainrot`

---

## Known Platform Limitations

1. **Third-Party App UI Updates**: YouTube, Instagram, and Facebook occasionally update internal view IDs or accessibility labels. Lock In is intentionally engineered to **fail safely** (`DetectionResult.None`) when indicators are ambiguous so normal lectures, posts, and messages are never mistakenly blocked.
2. **In-App / External Browsers**: Embedded Shorts/Reels opened inside external web browsers or alternative third-party clients are outside the three monitored official app packages.
3. **Estimated Time Saved**: Displayed time saved is an estimate (~45 seconds per blocked Short/Reel detour), not an exact measured screen-time figure.
4. **Google Play Protect**: Building and signing with a valid release certificate follows Android security best practices, while Google Play Protect performs its own independent security checks on user devices.

---

## Build Instructions

### Prerequisites
- Android Studio / JDK 17+ (tested with Android Studio JBR / OpenJDK 25)
- Android SDK with Platform 37 (`android-37.0`) and Build Tools `36.0.0`

### Run Unit Tests
```powershell
.\gradlew.bat testDebugUnitTest
```

### Build Signed Release APK
See [RELEASE_SIGNING.md](RELEASE_SIGNING.md) for setting up your release keystore via environment variables or untracked `keystore.properties`, then run:
```powershell
.\gradlew.bat assembleRelease
```
The signed APK is output to `app/build/outputs/apk/release/app-release.apk`.

---

## Installing the APK on Android

1. Transfer `app-release.apk` to your Android 9+ device (or install via USB debugging: `adb install -r app-release.apk`).
2. If installing directly on-device from a file manager, allow **Install unknown apps** for your file manager when prompted.
3. Launch **Lock In – No Brain Rot** and follow the onboarding walkthrough.
4. Tap **Open Accessibility Settings**, select **Lock In – Short-Form Blocker**, and enable it.
5. (Android 13+ note): If Android disables Accessibility toggles for sideloaded APKs under "Restricted Settings", open **App Info → ⋮ (top-right menu) → Allow restricted settings**, then enable the Accessibility service normally.
