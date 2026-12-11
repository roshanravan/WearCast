# WearCast v1.5.1 phone, foldable and tablet checklist

Use only a privately delivered production-signed candidate whose SHA-256 matches the signed candidate report. This checklist is for Farshid on the Galaxy S25 Ultra and Sia on the Galaxy Z Fold and Samsung tablet. Reserve about 15 minutes per device for the core checklist.

## Before installing

1. Record the exact device model, Android and One UI versions, installed WearCast version, candidate edition and APK filename. In WearCast, write down the test city, temperature units and a planner setting. If you already use a v1.5 wardrobe, export a backup including photos and verify you can find the file. Do not clear app data or uninstall the working app for an upgrade test.
2. Open the signed APK normally using the installation method you already trust. If Android rejects it, leave the working app installed and record the exact message. Do not disable a device security setting. Send the developer the model, Android/One UI versions, candidate filename and result through a private channel.

## Core checks on all three devices

- [ ] WearCast installs in place, opens and shows **1.5.1 (11)** in About. The saved city, units and planner setting are still there. If starting fresh, save a city, close the app and confirm the city survives restart.
- [ ] Today shows weather and an outfit. Open a city forecast, plan a short activity and make sure buttons and text fit at your normal display size.
- [ ] Add a fake garment in My Wardrobe, optionally scan a test label and confirm the garment remains after closing and reopening the app. Use sample data for any screenshot.
- [ ] Open a saved outfit and confirm the garment list. Open a saved trip and verify the packed count and the unpacked-only filter. If using TalkBack, check the announced destination, screen headings, checklist actions, and the widget’s Refresh and Settings actions.
- [ ] Add the native WearCast widget, choose a city and change its layout. Confirm it displays the configured forecast and advice. Restart the device if convenient and check the widget again.
- [ ] Open Settings → Help & Support. The diagnostics switch starts off. Enable it, review the preview and switch it back off. No test message needs to be sent.
- [ ] Check the candidate's update channel. Samsung says updates are managed through Galaxy Store. FOSS says F-Droid. GitHub shows its own update controls. A store candidate installed privately will not receive an update through the store during this checklist.

## Galaxy S25 Ultra · Farshid

- [ ] On the signed build, check Today and Settings in Light and AMOLED. Increase system font size, check menu labels and primary buttons, then restore your normal size.
- [ ] Enable TalkBack and navigate from Today to Settings with swipe gestures. Repeat in Wardrobe and ensure interactive controls announce their purpose and current state.
- [ ] If using KWGT, enable the bridge, change a city slot, and verify the receiver display. Restart WearCast, then reboot and verify synchronization again. Record the KWGT version and whether the receiver can export and reimport a portable preset.

## Galaxy Z Fold · Sia

- [ ] Install in place from the working official version, if one is already installed. Preserve it if the candidate is rejected.
- [ ] On the cover display, open a planner or wardrobe form and enter sample values without saving. Unfold and verify the active screen and draft values. Rotate the inner display and repeat. Fold and reopen the app to check the cover experience again.
- [ ] On both displays, check that city selection, navigation, dialog actions, and the on-screen keyboard remain usable at your preferred display and font sizes.
- [ ] If the launcher supports widgets on both displays, add and configure a WearCast widget on each. Verify city and layout settings persist after folding and unfolding.

## Samsung tablet · Sia

- [ ] Open Today, Wardrobe, Weather Comparison, and Travel in portrait and landscape. Verify visible controls, scroll reachability and retained content after rotating.
- [ ] If split-screen is available, narrow WearCast beside Settings. Verify navigation, a planner form and its confirmation buttons remain reachable.
- [ ] Add a widget and resize it to the launcher minimum and a wide size. Check truncation, refresh and reopening WearCast from the widget.
- [ ] Increase system font size and compare the settings, activity selector and wardrobe grid. Restore your normal size when finished.

## If installation fails

With USB debugging already enabled or enabled specifically for the test, connect to a trusted computer with Android Platform Tools and approve its device prompt. Use these commands only if you are comfortable with ADB. `-r` requests an in-place install and displays the Package Manager error when one occurs.

```sh
adb devices
adb install -r WearCast-Samsung-v1.5.1.apk
adb shell dumpsys package com.wearcast.app
adb shell getconf PAGE_SIZE
```

Substitute the filename for your assigned signed edition. With more than one connected device, add `-s DEVICE_SERIAL` after `adb`. Privately report only the exact `INSTALL_FAILED_*` line, the relevant version fields and page size if available. Leave device serials, full logs, private locations and wardrobe photos out of shared screenshots. A report can be as short as `Galaxy Z Fold [model] | Android / One UI | APK edition and SHA-256 | install pass/fail | data retained yes/no | screen checks | notes`.

Use an isolated emulator or spare device for a fresh install or an official older-version baseline. Do not downgrade or uninstall a working personal installation to run this checklist. [Official upgrade matrix](OFFICIAL_UPGRADE_MATRIX.md).
