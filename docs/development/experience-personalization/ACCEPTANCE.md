# v1.6.1 development acceptance

The public releases API identified v1.6.0, code 12 in the tagged source. The clean planning tip 4d67ead included all of origin/main and had no app changes relative to the tag. Version 1.6.1 (13) leaves v1.7 route weather intact. The initial wrapper download failed. Verification used Gradle 8.13 with JDK 17, Android 35 and the system trust store. There was no separate successful pre-change test run.

## Source and package evidence

At 097b6cd, the GitHub debug app and Android test APK assembled. All 92 JVM tests passed with no skips, including six new tests covering upgrade eligibility, custom layout retention, Live content, local forecast dates and alert thresholds. Lint passed after correcting indentation, with 17 warnings including dependency notices, static context, widget accessibility and storage guidance. Repeat with the project wrapper on a configured SDK host.

```sh
bash gradlew testGithubDebugUnitTest assembleGithubDebug assembleGithubDebugAndroidTest lintGithubDebug
apk=app/build/outputs/apk/github/debug/app-github-debug.apk
"$ANDROID_HOME/build-tools/35.0.0/zipalign" -c -P 16 4 "$apk"
python tools/verify_native_alignment.py "$apk"
```

The debug APK SHA-256 was `b928dcf7644e6df4336573210447072c25c41bc3f067440117ced467934de9e6`. The local debug signature verified. Package com.wearcast.app, minimum SDK 29, target 35, version 1.6.1 (13), install permission and verified update provider were present. ZIP checks passed with both 4 and 16 KiB page settings. All ten ARM64 and x86-64 libraries passed the 16 KiB ELF check. These checks do not establish runtime or production signature compatibility.

## Remaining gates

- Exercise setup interruption, skip, denial, offline and upgrade, then verify all settings, city caches, wardrobe profiles and saved items survive recreation and in-place upgrades. Compare signed release baselines only with owner authorization. Never uninstall an owner's stable installation to test a debug APK.
- Test navigation and state restoration from widgets and Live. Check TalkBack, keyboard, 200% scale, large system fonts, contrast, dynamic and AMOLED themes, split screen, landscape and physical fold changes. Check S25 Ultra, OnePlus, Sia Fold and tablet. The current separating-hinge fallback uses one side. Custom layout keeps a single ordered column.
- Check collapsed and expanded Live on each OEM, notification denial, private lock screen, custom garments, reboot, Doze, quiet hours, warning visibility and offline refresh. Scheduled Live work consumes cached weather. Explicit Refresh can contact the configured provider. Android controls field truncation and delivery time.
- Follow the [regression matrix](CHECKPOINTS.md#regression-matrix) for physical ARM64 page size, 16 KiB runtime, provider fallback, offline behavior, AI privacy with no billable requests, equipment, SmartScan, widgets, KWGT reception, updater handoff and equivalent startup, memory, network and battery comparisons. No physical or performance claim is made.
- GitHub and Obtainium are the active channels. Verify dependency compliance, reproducibility, channel isolation, security, signing continuity and signed retention before distribution. Other editions and external integrations retain their separate gates. No merge, production signing, tag, publication or store action was performed.

## Additional builds and emulator

With production signing variables unset, assembleGithubRelease passed. The unsigned APK SHA-256 was `0edeb9084edf78a959f4a9a1cb5ef946661386d8572a012497e3491f48679f24`. Its manifest, both ZIP checks and 64-bit ELF checks passed. FOSS, Play and Samsung debug Kotlin compilation passed. These were compilation checks only for the inactive editions.

An isolated Android 10 AOSP x86-64 AVD ran with software CPU emulation, 4096-byte pages, 540 × 1080 at 240 dpi. The first UiAutomation connection timed out. The second returned a launcher hierarchy before installation. Both debug APKs installed. The activity launch wait timed out, Android later logged the activity as displayed, and a System UI timeout required choosing Wait. These conditions preclude meaningful timing comparisons.

[First setup](evidence/setup.png) is an untouched ADB screencap from the fresh debug installation at 097b6cd. SHA-256 `425d3c35322f8b835b0ea410c8389617a1e6d8250733ce9f8ed459edd672cc59`.

Skip persisted step −1. The AndroidJUnitRunner suite reported OK for 32 discovered cases, with 24 executed and eight conditional probes skipped. This includes the new dashboard and notification preference round-trip test, plus wardrobe, migration, comparison and widget checks. Separate opt-in runs seeded the repository's synthetic New York and Oslo fixture, verified cached Live advice against KWGT, private visibility, Open app, quiet suppression and unchanged provider request counts, and passed the Smart Clothing Alerts quiet-hours baseline test. The isolated Live test checked notification content programmatically. Physical notification rendering remains open.

The first direct Studio route exposed Home metadata above the settings content. The correction initializes Studio before first composition and reads one destination for the whole frame. The follow-up also groups cache status with update time, prioritizes the active saved city and adds a dedicated settings gear.

For a repeatable check, use an isolated debug emulator with no personal data. Verify boot and a nonempty UI hierarchy, then install both APKs. Inspect first launch, skip setup and run the standard suite before seeding. Fixture weather is synthetic. Keep the test backend and official updater probes separate.

```sh
runner=com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w "$runner"
observed=$(adb shell date -u +%Y-%m-%dT%H:%M:%SZ)
adb shell am instrument -w -e class com.wearcast.app.VisualFixtureProbe#seedEmptyDebugEmulator -e visualFixture manual -e fixtureObservedAt "$observed" "$runner"
adb shell am instrument -w -e class com.wearcast.app.ClothingAlertProbe -e liveAdvice fixture -e clothingAlerts fixture "$runner"
adb shell am start -n com.wearcast.app/.MainActivity --es liveRoute studio
adb exec-out screencap -p > studio.png
```

Merged manifest review found the update provider and installer permission in GitHub release and neither in the FOSS, Samsung or Play debug manifests. Full store packaging and acceptance remain deferred.

## Corrected build 82d2d72

The corrected GitHub debug and unsigned release builds passed. The 92 JVM tests, debug lint (0 errors, 17 warnings), both manifest and alignment checks, and debug signature verification passed again. The Android suite and other flavor compiler results above cover the earlier build. This build received focused Android verification.

| Artifact | SHA-256 |
|---|---|
| GitHub debug | `166f97bee0d2c80ff304017c767fec99274ecdb47de7d6a07163633ab0b543b2` |
| GitHub unsigned release | `a4268a911748d47f4a9b60a9b1a8b1cfcb1cc0d88a523445c2a7750b491289a7` |

An in-place debug update from 097b6cd passed the fixture retention probe for active and default city, both saved cities, widget layout, location, units and font, wardrobe items, saved outfit and second profile. The corrected direct Studio route returned the expected controls without the Home header in both the UI hierarchy and screen capture. No official release was installed over or replaced.

## Latest implementation 5236b70

At 200% font scale the active city was nearly outside the initial visible scroll area. The city selector now starts with the active location and resets its horizontal offset on selection. The Android 10 hierarchy recheck showed New York at x=75–243 within the 540 px screen, together with the four labeled navigation icons and the current outfit heading. The rest of the location list scrolls horizontally. This was a focused check, not comprehensive accessibility certification.

Both GitHub builds, 92 JVM tests, debug lint (0 errors, 17 warnings), manifest, debug signature and ZIP and native library alignment checks passed after this change. The APKs are local build outputs and are not official downloads.

| Artifact | SHA-256 |
|---|---|
| GitHub debug | `ba00c01a15b124ac7dd091a963391434439e0e3ff360bf7556cbb322d0b2fdfc` |
| GitHub unsigned release | `f8c514e8028f3ca6e4876b161c3aac5544dc52ddabeedb0948cca3da52edf5d2` |

The remaining captures use the same isolated Android 10 emulator and untouched ADB screencaps. [Studio](evidence/studio.png) shows the in-app sample at 82d2d72. [Home](evidence/home.png) shows the synthetic cached New York fixture at 5236b70.

[Wide layout](evidence/wide.png) shows the same fixture at 5236b70 after overriding the emulator window to 1000 × 1200 at 160 dpi. The rail and two panes appeared. Physical tablet and foldable acceptance remain open.

```text
7cf67ad4a676b0f42fc3879ac7b53ed23af60bb48436ad4b1b0e52a6e0ea0462  home.png
425d3c35322f8b835b0ea410c8389617a1e6d8250733ce9f8ed459edd672cc59  setup.png
0b746fd35b92113065473a045753a28426adf034c1931b7356735bf4932a6aab  studio.png
21d9a73e7b58f83f1d271b4c4a342ffffe92b2e6ff595375c2a651afe1cb830c  wide.png
```

## Signed candidate 799c7ab

The owner authorized stable publication subject to mandatory checks. **Owner-approved exception.** For v1.6.1 only, the project owner explicitly accepted the remaining risk and deferred physical-device acceptance until after publication. Physical testing remains outstanding. All signing, security and automated upgrade requirements remain in force. Follow the [device procedure](DEVICE.md) using the verified candidate.

- [Debug build, tests, lint and package checks](https://github.com/roshanravan/WearCast/actions/runs/50100884689) passed for com.wearcast.app 1.6.1 (13), minimum API 29, target 35. AndroidX Window 1.3.0 is the added direct dependency, covered by the AndroidX Apache 2.0 attribution. The manifest and updater sources are unchanged from v1.6.0.
- [Runtime matrix](https://github.com/roshanravan/WearCast/actions/runs/50100935830) passed on API 29 and 16 KiB API 35 Google APIs, API 35 Play and API 36 Google APIs. These are x86-64 emulator results.
- [Signed acceptance](https://github.com/roshanravan/WearCast/actions/runs/50102790445) passed release lint and unit tests, permanent single signer and v2 verification, ZIP and native alignment, fresh launch and all seven upgrades on API 36 with 16 KiB pages. Versions 1.0.0, 1.0.1, 1.3.0, 1.3.1, 1.4.0, 1.5.0 and 1.6.0 retained installation time, both synthetic cities, active and default selection and Celsius. The last two also preserved synthetic profile, garment, outfit and membership rows.
- Two earlier API 35 signed runs stopped on package service errors ([broken pipe](https://github.com/roshanravan/WearCast/actions/runs/50101141159), [dead object](https://github.com/roshanravan/WearCast/actions/runs/50101251859)). Neither counts as a completed signed matrix. All three builds produced SHA-256 `447cd60770cca3a1be5c80d49476c9ccaa0f04273f5a901bca08eff9fd3a9eb2`.
- Public latest-release metadata, single APK download and published checksum passed for v1.6.0. After publication run `python3 tools/verify_github_download.py v1.6.1 447cd60770cca3a1be5c80d49476c9ccaa0f04273f5a901bca08eff9fd3a9eb2` and check actual in-app and Obtainium discovery from the prior release. Physical data, notification behavior and installer handoff require separate evidence.
