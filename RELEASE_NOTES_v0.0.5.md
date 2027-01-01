# GravityModule v0.0.5

It is still beta/testing software, not a production-ready 1.0 release. The attached APK uses the Android debug certificate; it is intended for testing and upgrades the existing debug-signed beta, but it is not production-signed.

## Changes

- Refresh the dashboard with a simpler Home screen focused on module status and quick-start steps.
- Clarify Setup readiness checks and show next-action guidance for missing requirements and launcher-hook responses.
- Remove the motion preview and About destination; retain the three-tab Home, Setup, Guide navigation.
- Use Liquid Glass buttons and components throughout the dashboard.
- Require the expected sender for each launcher control broadcast action, with regression test coverage.
- Add release/recovery documentation and a single-device CPH2795 test scope.

## Validation

- 16 Gradle unit tests passed.
- Android `lintDebug` and `assembleDebug` succeeded.
- Debug APK smoke-tested on OnePlus CPH2795, ColorOS build `CPH2795_17.0.0.110(EX01)`, Android 17/API 37; launcher `com.android.launcher` 17.3.12; System UI 17.99.02; Vector Manager 2.2.
- Device logs showed launcher hook query response, System UI toggle requests accepted, gravity sensor selected, 11 workspace items discovered, and Gravity enabled/disabled.
- Full reboot/module-disable recovery, visual layout restoration, accessibility checks, and broader device compatibility have not been verified. Back up the launcher layout before testing.

## Install

1. Back up the launcher layout.
2. Install `app-debug.apk` from this release. It is signed with the same Android debug certificate as the prior beta APK.
3. In Vector Manager, confirm GravityModule is enabled for both `com.android.launcher` and `com.android.systemui`, then restart those processes or reboot.
4. Open GravityModule and run Setup. Test the battery-area long press from the launcher Home screen.

## Recovery

If behavior becomes unstable, disable GravityModule for both target packages in Vector Manager and reboot. If Gravity is active and the launcher is responsive, repeat the status-bar battery-area long press from Home to disable it. Keep a launcher-layout backup and avoid clearing launcher data as a first recovery step.
