# GAUR LOCKIFY

A native Kotlin + Jetpack Compose lock-screen design studio and AMOLED-style preview app.

## Current starter build
- First-launch visual theme gallery (no theme is silently preselected).
- Four visual themes: AMOLED Minimal, Arctic Glass, Midnight Violet and Silver Mist.
- Lock-screen preview with live clock and date.
- Drag the clock to reposition it while Edit mode is enabled.
- Save multiple named design presets and switch between them.
- GitHub Actions builds a debug APK on every push to `main`.

## Build the APK
Open the **Actions** tab in this repository, select **Build GAUR LOCKIFY APK**, and download the `gaur-lockify-debug-apk` artifact after the workflow succeeds.

## Device and security notes
This app currently provides a customizable lock-screen design preview. Android and Samsung security rules do not let an ordinary app replace the secure system lock screen on every device. The preview does not authenticate users. Keep Android's PIN, password, pattern and native fingerprint security enabled. A fingerprint graphic is visual only; biometric authentication must use the device's supported system prompt and sensor.

A true always-on display service, notification access, wallpaper import, widget framework, and device-specific lock-screen integration are future work and require explicit Android permissions and compatibility testing. Background operation and burn-in protection must be designed around each device's power-management rules.

## Project
- Android package: `com.gaur.lockify`
- Minimum Android: API 23
- Target Android: API 35
- Built with Kotlin, Jetpack Compose and Gradle.
