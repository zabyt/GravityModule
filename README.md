# GravityModule

GravityModule is an Android LibXposed module that applies motion-driven movement to items on a supported launcher home screen. A long press on the System UI battery area toggles Gravity while the launcher home screen is active.

> [!WARNING]
> **Pre-release beta, not a 1.0 release.** Widgets or launcher items may render, respond to touch, or recover incorrectly. Back up your home-screen layout before every test. Do not rely on this module for daily use until the release checklist has been completed.

## Verified device scope

The only device configuration currently in the intended test scope is OPPO CPH2795 with ColorOS build `CPH2795_17.0.0.110(EX01)` / Android 17 (API 37), launcher `com.android.launcher` version `17.3.12`, System UI version `17.99.02`, and Vector Manager `org.matrix.vector.manager` version `2.2`. Gravity and accelerometer sensors are present.

This is a single-device test scope, not a guarantee that every CPH2795 firmware update works. No other phone, firmware, launcher, or manager combination is claimed supported. Confirmed module scopes and repeatable recovery testing are still required before 1.0.

The app's Setup check can confirm that a loaded launcher hook answered; it cannot independently inspect manager scope settings. Device smoke-test logs have shown a System UI toggle request reach the launcher, but that does not replace repeated gesture and recovery testing.

## Current release

The current update is `0.0.5` (versionCode 5). It is published as a normal GitHub Release, but remains beta/testing software and its APK is signed with the Android debug certificate. It can update the existing debug-signed beta; it is not a production-signed 1.0 build.

## Requirements

- The tested CPH2795 firmware/launcher/manager combination listed above; other combinations are unverified.
- GravityModule enabled for both `com.android.launcher` and `com.android.systemui` in Vector Manager.
- Gravity or accelerometer motion sensor.

The app's minSdk is Android 14 (API 34), but that setting is not a compatibility claim for other devices or OS versions.

## Install

1. Download the APK from the [v0.0.5 GitHub release](https://github.com/zabyt/GravityModule/releases/tag/v0.0.5).
2. Install the APK.
3. Enable GravityModule in your Xposed-compatible framework for both `com.android.launcher` and `com.android.systemui`.
4. Restart the launcher and System UI, or reboot the device.
5. Open GravityModule and run the setup check. To activate gravity, return to the launcher home screen and press and hold the status-bar battery icon for about 650 ms without moving your finger. Requests made while another app is open are ignored.

Repeat the battery-icon long press to turn gravity off. Dock app icons are hidden while gravity is active and restored when it is disabled. The System UI scope must be enabled for the long-press control to work.

## Build and test from source

Use JDK 17 and Android SDK platform 35:

```powershell
Set-Location .\GravityModule
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
.\gradlew.bat :app:lintDebug
```

The debug APK is written to `GravityModule/app/build/outputs/apk/debug/app-debug.apk`.

## Known limitations

- Some widgets may not work correctly and may disappear while gravity is active.
- Widget sizing, touch behavior, and launcher-specific wrappers can cause visual or hitbox glitches.
- This project is very buggy and in its early stages.
- It has not been tested on all ColorOS 17 phones or launcher builds.
- Enabling the module for the launcher and System UI and restarting them may be required for hooks to load.

## Feedback

Bug reports are welcome. Include device model, Android/ColorOS build, launcher version, whether both module scopes are enabled, and relevant logs. Do not include personal data from device logs or screenshots.

## License

No license is currently assigned. Unless a license is added, standard copyright applies; public source availability alone does not grant permission to redistribute or modify the code.
