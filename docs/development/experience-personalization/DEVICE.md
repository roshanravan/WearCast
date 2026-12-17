# WearCast 1.6.1 device acceptance

Use the original Windows workstation and Windows account with the protected receiver in `.gradle/v160-private-delivery/receiver.dpapi`. Keep the receiver and signing material local. Use PowerShell 7, the existing Android SDK and Java installation, and the development branch. The scripts expect the same local setup as v1.6.0.

1. Back up the wardrobe including photos. Record the installed official version, cities, units, notification and widget settings, profiles, outfits and packing lists. Keep personal data private.
2. Save the encrypted artifact ZIP from the [private workflow](https://github.com/roshanravan/WearCast/actions/runs/50102790445/artifacts/17139147098) in Downloads. From the updated repository root run the following once. Stop if any verification fails.

```powershell
./tools/open_v161_hosted_candidate.ps1 -Archive "$HOME/Downloads/encrypted-v161-device-candidate.zip"
./.gradle/android-sdk/platform-tools/adb.exe devices
```

3. For each authorized physical ARM64 device with the official earlier version installed, replace SERIAL with the corresponding device serial locally. This command installs the candidate in place and checks the launch, installed version and original installation time. Never uninstall or clear data to resolve a failure.

```powershell
./tools/check_v161_physical.ps1 -Serial SERIAL
```

4. Verify About shows 1.6.1 (13) and setup does not interrupt an upgrade. Compare all recorded data after relaunch and reboot. Check cached advice offline, native widgets, Live and widget navigation, and saved custom section order across the dashboard presets. Try all three navigation styles. On a separate clean test profile exercise interrupted setup, skip and denied permissions.
5. On Galaxy S25 Ultra and OnePlus check large text, TalkBack, Studio garment icons, collapsed and expanded Live, private lock screen, notification denial, quiet hours, Doze and reboot. On Sia Fold check both screens and posture changes. On the tablet resize the window and widget, rotate while editing a trip and check state retention.
6. Report model, Android version, page size, prior version, candidate hash, script result and pass, fail or untested per item. Include exact errors without serial numbers or personal content. Record any other regressions from the [acceptance checklist](ACCEPTANCE.md#remaining-gates). Physical results apply only to the tested APK.
