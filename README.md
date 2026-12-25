# GAUR LOCKIFY

A native Kotlin + Jetpack Compose lock-screen design studio and experimental AMOLED-style AOD for Samsung Galaxy J8 / Android 10.

## Included in this update
- Premium dark glass feature studio.
- Optional screen-off AOD foreground service with a pure-black clock, date and battery display.
- Ten selectable animated charging preview styles; selected style is saved and used by the AOD charging indicator.
- User-authorized active media-session detection with previous, play/pause and next controls in the app and on the AOD while playback is active.
- Rear fingerprint-inspired glow/ripple preview. It is visual only; Samsung's physical rear sensor and Android keyguard remain responsible for authentication.
- Existing lock-screen design themes, draggable clock and saved presets.

## Enable on the phone
1. Install the debug APK.
2. Open **AOD, charging & music studio**.
3. Grant **Display over other apps** and enable Always-On Display.
4. Grant **Notification access** to GAUR LOCKIFY to allow media-session metadata and playback controls.
5. Select one of the ten charging styles.

## Important Android 10 / Galaxy J8 limitations
- This is a third-party overlay, not Samsung's hardware-integrated AOD. Android apps cannot draw on a panel that is fully powered off. The service uses a dim-screen wake lock while the AOD is visible, so it can consume more power than Samsung's native AOD. Use the toggle to stop it when battery life matters.
- Screen-off delivery and overlay startup can vary with Samsung firmware and battery optimization. Near-instant activation is best-effort, not guaranteed.
- The AOD is black with limited illuminated elements to reduce AMOLED pixel use. This does not eliminate panel or CPU power draw.
- Music metadata and controls require the user to enable Android notification access. Lockify reads active media-session metadata and transport controls, not notification message text.
- The fingerprint graphic is a visual effect only. It does not read the rear fingerprint sensor or unlock the phone.
- Android's PIN, password, pattern and native fingerprint security remain enabled. This app does not replace the secure system lock screen.

## Build the APK
Open the **Actions** tab, select **Build GAUR LOCKIFY APK**, and download the `gaur-lockify-debug-apk` artifact after the workflow succeeds.

## Project
- Repository: https://github.com/raghav4069/Gaur-LOCKEFY
- Android package: `com.gaur.lockify`
- Minimum Android: API 23
- Target SDK: API 32 (Android 10 compatible)
- Kotlin, Jetpack Compose and Gradle.
