# GravityModule v0.0.4 beta

> Experimental prerelease for testing. Back up your home-screen layout before use. This APK is signed with the Android debug certificate; it is intended for beta testing, not production distribution.

## Changes

- Ignore stale launcher setup-check responses and report sensor initialization failures back to the app.
- Keep the first battery-icon long press available and debounce repeated toggles correctly.
- Reduce per-frame temporary allocations and workspace-item membership scans in the physics loop.
- Avoid touch-slop work for unrelated System UI move events.
- Declare vibration permission for the haptic toggle feedback.
- Add regression tests for request state, gesture timing, widget policy, and touch-slop boundaries.

## Install and use

1. Enable the module for both `com.android.launcher` and `com.android.systemui` in your Xposed-compatible framework.
2. Restart the launcher and System UI, or reboot the device.
3. Open GravityModule and run the setup check.
4. Press and hold the status-bar battery icon at the top-right for about 650 ms without moving your finger. Repeat the long press to disable gravity.

The System UI scope must be enabled for the battery-icon gesture. Widgets and launcher behavior can vary; this beta is not recommended for daily use.
