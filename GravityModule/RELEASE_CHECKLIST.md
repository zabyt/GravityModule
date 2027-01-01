# GravityModule Release Readiness Checklist

This checklist is a set of release gates, not a claim that the current project is ready for 1.0. Mark an item complete only with recorded evidence.

## Current verified baseline

- Project build configuration: minSdk 34, targetSdk 35, compileSdk 35, JVM target 17, LibXposed API 102.
- Intended 1.0 claim is limited to the single OPPO CPH2795 device tested by the owner; do not claim other devices are supported.
- Current connected-device identifiers: model OPPO CPH2795; Android 17 / API 37; build `CPH2795_17.0.0.110(EX01)`; launcher package `com.android.launcher` version `17.3.12`; System UI version `17.99.02`.
- Device reports gravity and accelerometer sensors; installed manager is Vector `org.matrix.vector.manager` version `2.2`. Both scopes must still be confirmed in the manager UI for release evidence.
- The project handoff records successful launcher hook response, sensor selection, workspace item discovery, and dock hiding on this device. These observations do not cover every recovery/lifecycle scenario.
- Latest debug smoke test on CPH2795: after reinstalling the debug APK and restarting System UI and launcher, both processes returned; the launcher hook answered; logcat showed System UI-originated toggle requests accepted, Gravity enabled/disabled, gravity sensor selected, 11 workspace items discovered, and dock hidden while enabled. Visual dock/item restoration was not independently inspected in this pass.
- Automated validation in this workspace: 16 Gradle unit tests passed with a clean process-local PATH; `lintDebug` and `assembleDebug` succeeded. The normal terminal PATH contains malformed entries that break the Gradle test worker; CI has not yet been observed on GitHub.
- The app can verify a response from the launcher hook. It cannot inspect Xposed manager scope or establish that the System UI hook is loaded.
- The app version is currently `0.0.4-beta` (versionCode 3).
- Production signing inputs are absent. They must be configured as protected GitHub repository secrets before a version tag can generate a signed artifact.
- The release workflow publishes a signed APK and SHA-256 checksum directly for stable semantic-version tags; it requires protected signing secrets and explicit tag push.

## Required before 1.0

### Support policy and compatibility

- [ ] Capture evidence that Vector Manager 2.2 has GravityModule enabled for both target scopes on CPH2795.
- [ ] Publish the CPH2795 / `CPH2795_17.0.0.110(EX01)` / launcher `17.3.12` / System UI `17.99.02` configuration as the only supported baseline; classify updates and all other configurations as unverified until tested.
- [ ] Maintain a test record with date, app/module version, device/build identifiers, enabled scopes, actions, results, and known issues.
- [ ] Define how launcher/framework updates are evaluated before compatibility is claimed.

### Safety and recovery

- [x] On CPH2795, test basic enable/disable and restart System UI/launcher; logcat showed hook response and Gravity state transitions.
- [ ] On CPH2795, test leaving/returning to Home, reboot, module disable/removal; record evidence.
- [ ] Verify dock visibility, item translations/rotations, clipping properties, and view animations are restored after disable and every lifecycle exit.
- [ ] Test widgets, folders, dock items, touch targets, paging, rotation, and missing/unavailable motion sensors; record failures and known limitations.
- [ ] Confirm recovery instructions work with Gravity active, launcher unresponsive, and manager temporarily unavailable.
- [ ] Keep a known-good launcher layout backup for each device test.

### Security and permissions

- [ ] Review all dynamic and manifest components, sender identity checks, signature permissions, and exported states against the supported framework behavior.
- [ ] Verify unauthorized and malformed broadcasts cannot enable/disable Gravity or spoof UI status.
- [ ] Confirm only the minimum permissions and package visibility declarations are requested.

### Automated and manual quality

- [ ] Run unit tests from a clean checkout/CI run and retain the passing result with release evidence.
- [ ] Add regression tests for physics math/item selection where separable from Android Views, in addition to contract/security tests.
- [ ] Run Android lint and resolve or document release-relevant findings.
- [ ] Test accessibility text scaling, contrast, TalkBack labels, and touch target sizes on a device.
- [ ] Capture sanitized logs for successful and failing hook checks.

### Build and distribution

- [ ] Choose a stable versioning policy and raise versionCode/versionName for every distributed build.
- [ ] Configure production signing using protected GitHub secrets; verify upgrade signing and document key backup/rotation policy.
- [ ] Build and test the release variant, not only the debuggable APK.
- [ ] Publish release notes, installation/upgrade/removal instructions, privacy/permission explanation, known issues, and decide/add an explicit license before inviting redistribution.
- [ ] Verify the signed artifact checksum and install/upgrade/uninstall flow on CPH2795 before pushing a stable tag that publishes the GitHub release.

## Release decision

Do not label or distribute a 1.0 release until all mandatory gates above have evidence, the supported matrix is published, recovery has been tested, and the production-signed release artifact has passed the same relevant checks as the debug build.
