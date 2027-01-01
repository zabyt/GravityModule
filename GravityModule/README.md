# GravityModule

GravityModule is an experimental LibXposed module for applying motion-driven movement to items on a supported ColorOS launcher home screen. A long press on the System UI battery area toggles Gravity while the launcher is on its home screen.

## Status and compatibility

This project is **pre-release beta software**, not a stable 1.0 release. The app currently targets Android API 35, requires Android API 34 or later, and uses LibXposed API 102. Those build settings are not a promise that every Android 14+ device or launcher is supported.

The project handoff documents one successful smoke-test configuration: OPPO CPH2795 with ColorOS 17 / Android API 37. Other devices, OS/launcher versions, widgets, and manager combinations have not been established as supported. Back up the launcher layout before testing. Widgets, touch behavior, dock visibility, and the System UI gesture may behave unexpectedly.

## Requirements

- Android 14 (API 34) or later (minimum configured SDK).
- A compatible LibXposed framework and manager.
- A launcher build that matches the hook implementation. The hook currently targets `com.android.launcher.Launcher`; package visibility entries alone do not guarantee runtime compatibility.
- GravityModule enabled in the manager for both the supported launcher and `com.android.systemui`.

The app can detect some installed packages and confirm that a loaded launcher hook answered a query. It cannot read or prove manager scope settings. Confirm both scopes manually in the manager and restart the launcher and System UI after changing them.

## Build and test (PowerShell)

From the repository directory:

```powershell
Set-Location .\GravityModule\GravityModule
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

The debug APK is written to `app\build\outputs\apk\debug\app-debug.apk`. This is a development build, not a production-signed release. No production signing configuration is included in this repository; do not distribute the debug APK as an official release.

## Install for development (ADB)

Authorize the connected device, then run from the Android project directory:

```powershell
adb devices -l
adb install -r .\app\build\outputs\apk\debug\app-debug.apk
adb shell am start -n dev.dancingroot.gravity/.MainActivity
```

In the Xposed manager, enable GravityModule for the launcher and System UI, then restart those processes or reboot. The in-app check confirms only that the launcher hook responded; test the System UI battery-area long press separately.

## Normal use

1. Open GravityModule and complete the Setup check.
2. Confirm launcher and System UI module scope in the Xposed manager.
3. Return to the launcher home screen.
4. Long-press the status-bar battery area for about 650 ms to toggle Gravity; tilt the device to move supported workspace items.
5. Repeat the long press to disable it.

## Recovery and removal

- If the launcher or System UI behaves incorrectly, disable GravityModule for both target packages in the Xposed manager and reboot the device. This stops further hook loading; restoring an already affected process may require a reboot.
- If Gravity is active and the launcher remains usable, repeat the battery-area long press while on the launcher home screen to disable it.
- If the manager is inaccessible, use the framework's documented recovery/disable procedure for that manager. Do not delete launcher data as a first-line recovery step.
- To remove the dashboard app, uninstall **Gravity Module** from Android settings. Uninstalling the app alone may not unload hooks already loaded in other processes; disable the module in the manager and reboot as well.
- Keep a launcher-layout backup before testing and restore it using the launcher's own backup/restore feature if needed.

## Reporting a problem

Include device model, Android/ColorOS build, launcher version, manager/framework version, enabled scopes, exact reproduction steps, and relevant `GravityModule` log lines. Redact personal data before sharing logs.
