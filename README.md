# GravityModule

GravityModule is an experimental Android launcher module that adds gravity-like motion to home-screen items using device motion sensors.

> [!WARNING]
> **Early beta — very buggy and experimental.** Some widgets do not work correctly and may disappear. This has not been tested on all phones running ColorOS 17, and behavior may vary between launcher versions and devices. Keep a backup of your home-screen layout and do not rely on this module for stable daily use.

## v0.0.1 beta

This is a prerelease for testing, not a stable release. Expect visual glitches, widget incompatibilities, and other bugs. Please include your device model, ColorOS version, launcher version, and steps to reproduce when reporting a problem.

## Requirements

- Android device with a supported motion sensor.
- ColorOS launcher / compatible launcher build.
- A supported Xposed-compatible framework with this module enabled for both the launcher process and System UI.

The module has **not** been tested across all ColorOS 17 phones. Other Android versions and launchers are not guaranteed to work.

## Install

1. Download the APK from the [v0.0.1 beta prerelease](https://github.com/zabyt/GravityModule/releases/tag/v0.0.1-beta).
2. Install the APK.
3. Enable GravityModule in your Xposed-compatible framework for both `com.android.launcher` and `com.android.systemui`.
4. Restart the launcher and System UI, or reboot the device.
5. Open GravityModule and enable gravity. The battery-icon long-press control is also available when the System UI hook is loaded.

To turn gravity off, use the app control again. Dock app icons are hidden while gravity is active and restored when it is disabled.

## Build from source

Use JDK 17 and Android SDK platform 35:

```powershell
cd GravityModule
.\gradlew.bat :app:assembleDebug
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Known limitations

- Some widgets may not work correctly and may disappear while gravity is active.
- Widget sizing, touch behavior, and launcher-specific wrappers can cause visual or hitbox glitches.
- This project is very buggy and in its early stages.
- It has not been tested on all ColorOS 17 phones or launcher builds.
- Enabling the module for the launcher and System UI and restarting them may be required for hooks to load.

## Feedback

Bug reports are welcome. Include device model, Android/ColorOS build, launcher version, whether both module scopes are enabled, and relevant logs. Do not include personal data from device logs or screenshots.

## License

No license has been assigned yet. All rights are reserved unless a license is added to this repository.
