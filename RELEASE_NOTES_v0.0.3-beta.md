# GravityModule v0.0.3 beta

> Experimental prerelease for testing. Back up your home-screen layout before use. This APK is signed with the Android debug certificate; it is intended for beta testing, not production distribution.

## Changes

- Removed the dashboard gravity toggle; gravity is controlled by a long press on the status-bar battery icon.
- Added in-app guidance for the battery-icon gesture and clarified setup instructions.
- Improved launcher workspace item discovery and logging.
- Hide the launcher dock container while gravity is active and restore its previous visibility when disabled.
- Preserve launcher clipping settings while allowing items to move beyond their original bounds.
- Keep clock widgets upright while retaining their gravity movement.
- Added unit tests for control authorization, lifecycle state, and widget rotation policy.
- Added GitHub Actions CI to run unit tests and build the debug APK.

## Install and use

1. Enable the module for both `com.android.launcher` and `com.android.systemui` in your Xposed-compatible framework.
2. Restart the launcher and System UI, or reboot the device.
3. Open GravityModule and run the setup check.
4. Press and hold the status-bar battery icon at the top-right for about 650 ms without moving your finger. Repeat the long press to disable gravity.

The System UI scope must be enabled for the battery-icon gesture. Widgets and launcher behavior can vary; this beta is not recommended for daily use.
