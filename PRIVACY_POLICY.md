# Privacy Policy — LOCK IN – NO BRAIN ROT

**Effective Date:** December 5, 2026  
**Package Name:** `com.lockin.nobrainrot`

LOCK IN – NO BRAIN ROT ("Lock In") is designed from the ground up as a local-only, privacy-first productivity application.

## 1. Information We Do Not Collect
- We do **not** collect personal identifiers, names, email addresses, or account credentials.
- We do **not** collect passwords, keystrokes, private messages, DMs, comments, or media files.
- We do **not** record your screen or upload screenshots/window contents.
- We do **not** embed any advertising SDKs, analytics trackers, telemetry libraries, or crash-reporting third parties.
- The app **does not request the Android `INTERNET` permission**, making network transmission technically impossible at the OS permission level.

## 2. Android AccessibilityService Usage Disclosure
Lock In uses Android's `AccessibilityService` API **exclusively** for its disclosed core functionality: detecting short-form video user interface elements inside three specific supported applications:
- YouTube (`com.google.android.youtube`)
- Instagram (`com.instagram.android`)
- Facebook (`com.facebook.katana`)

Our `accessibility_service_config.xml` explicitly restricts the service's package scope to those three package names. No accessibility events from other apps (such as keyboards, browsers, banking apps, or messaging apps) are processed. Node text from password fields (`isPassword = true`) and editable input fields (`EditText`) is strictly ignored.

## 3. Local Data Storage
The following data is stored **only locally on your device** using Android Jetpack DataStore Preferences:
- Blocking preferences (master switch, per-app switches, selected dark theme, onboarding completion state).
- Aggregated daily/weekly block counts and daily lock-in streak dates.

You can clear all stored statistics anytime from **Settings → Reset Statistics**, or delete all app data by uninstalling the app.

## 4. User Control
- Accessibility permission is never enabled silently; you explicitly grant it in Android System Settings.
- Blocking can be paused or disabled anytime from **Lock In → Settings** or by disabling the AccessibilityService in Android System Settings.
