# Kustom Option A development test

On December 10, 2026, KWGT 3.82b619510aosp on an Android 15 emulator displayed a cached WearCast temperature in its live formula preview. The manually gated Android instrumentation test reads the active location from WearCast's local forecast cache and sends just the temperature to `org.kustom.widget`. The cache used a recorded Open-Meteo response for New York. The probe made no weather request and sent no wardrobe or credential data.

1. Install the official KWGT test edition and add an empty KWGT widget on the test launcher.
2. Create a blank preset, add a Text item, and open its formula editor.
3. Set the formula to `$br(wearcast_trial,temp_c)$`. Its value is empty until the probe runs.
4. Load a public forecast into the WearCast development app cache. Install its instrumentation APK.
5. Run the manual probe from the Android development harness.

```sh
adb shell am instrument -w -e class com.wearcast.app.KustomReceptionProbe \
  -e kustomReception manual com.wearcast.app.test/androidx.test.runner.AndroidJUnitRunner
```

The editor displayed `4.1` from the cached response. [Verified formula preview](screenshots/v1.5/kustom-option-a-formula.png).

This test establishes package-targeted variable reception for one build and one field. It does not establish multi-city, automatic refresh, battery or reboot behavior, revoked sharing, other KWGT editions, preset import compatibility or a production integration. [Kustom official broadcasts](https://docs.kustom.rocks/docs/developers/send_variables_broadcast/) · [Official downloads](https://docs.kustom.rocks/docs/downloads/download-kwgt/).

See the [draft variable reference](KUSTOM_VARIABLE_REFERENCE.md) for the opt-in manual bridge in the development app. The receiving-widget result above applies only to the Option A probe.

## Configurable bridge launcher prototype

On the same Android 15 emulator and KWGT AOSP build, a blank KWGT 4×2 widget with a single Text layer rendered **WearCast 4.1 C** on the launcher after sending the slot-one array from WearCast’s **KWGT data bridge**. The first render started with an empty variable. The launcher result establishes actual reception of `temp_c` from the app’s array broadcast, separately from the earlier single-field probe.

To reproduce the minimal original prototype, add a KWGT 4×2 widget, create a blank preset, add a Text layer, enter `WearCast $br(wearcast1,temp_c)$ C`, then save both the formula and the widget. Open WearCast, enable KWGT sharing, choose an existing cached city for slot 1 and send. The Android test profile granted KWGT notification permission. [Verified launcher render](screenshots/v1.5/kustom-option-b-launcher.png)

A second saved layout used `WearCast $br(wearcast1,temp_f)$ F - $br(wearcast1,base)$` with general outfit advice enabled. The Android launcher rendered **WearCast 39.38 F - Long-sleeve shirt**. [Verified weather and clothing prototype](screenshots/v1.5/kustom-option-b-clothing-launcher.png)

For editor-only layout experiments, use a vertical stack with individual Text layers. The detailed outfit design can show `$br(wearcast1,base)$`, `$br(wearcast1,middle)$`, `$br(wearcast1,outer)$` and `$br(wearcast1,footwear)$`. The outdoor design can show `$br(wearcast1,activity)$`, `$br(wearcast1,equipment)$` and `$br(wearcast1,precautions)$`. A two-city design can use the `city` and `temp_c` fields from slots 1 and 2. Enable general advice for clothing and activity fields. These designs are editor recipes. Portable preset export/import and other layouts have not been verified.

The emulator export retry used KWGT's **Main Storage** setting and Android's folder picker to grant access to a dedicated test directory. After confirming **Use it**, Main Storage displayed `WearCastKustomTest`. **Export Preset** from the working weather-and-clothing layout returned to the editor without a file in that directory. This was reproduced from the root of the layout. Test portability with a KWGT installation that produces a genuine `.kwgt` export, then import it in a separate installation. [Official preset import guidance](https://docs.kustom.rocks/docs/faq/faq_kwgt/).

A second attempt recreated and saved the formula in the official KWGT 3.81 AOSP build on a separate Android 15 tablet emulator. Main Storage confirmed `WearCastTestKustom` after the Android storage grant. Export again returned to the editor and produced no file in that test directory. The same layout on that tablet rendered **WearCast 64.4 F - Long-sleeve shirt** after sending the synthetic New York slot. Disabling the bridge cleared the two values in the same launcher widget. [Tablet launcher capture](screenshots/v1.5/development/raw-screenshots/kwgt-381-tablet-launcher.png).

Kustom documents the AOSP edition as usable without Pro, while importing another person's preset in its standard edition requires Pro. WearCast's native widgets and the manual formulas remain available independently of a portable preset. [Official AOSP variants](https://docs.kustom.rocks/docs/downloads/download-kwgt/) · [Kustom import licensing](https://docs.kustom.rocks/docs/general_information/cracked_free/).

### Private-variable receiver test

On December 10, 2026, WearCast’s GitHub debug edition on Android 15 shared the synthetic favorite **Fleece midlayer** after the tester selected **Preview favorite wardrobe items → Share once**. KWGT 3.82b619510aosp displayed the name for `$br(wearcast_wardrobe,favorites)$`. After **Clear shared wardrobe items**, the same formula preview was empty. These screenshots show the receiver’s editor. They cover manual clearing on this version of KWGT. [Received name](screenshots/v1.5/kustom-private-favorite-preview.png) · [Cleared value](screenshots/v1.5/kustom-private-favorite-cleared.png).

## Recreate the weather and clothing widget

1. Add a blank KWGT 4×2 widget and open the editor.
2. Add two Text layers. Open the formula editor for each layer and paste its line below.
3. Save the widget. In WearCast, open **Settings → Widgets and KWGT → KWGT data bridge**, enable sharing, choose a cached city for slot 1, enable general advice, and select **Send cached data**.
4. Return to your launcher. Compare the displayed temperature and base layer with the cached WearCast forecast.

```text
$br(wearcast1,city)$  $br(wearcast1,temp_c)$ °C
$br(wearcast1,base)$
```

For a second city, add a separate Text layer with `$br(wearcast2,city)$  $br(wearcast2,temp_c)$ °C`, then configure and send slot 2. If advice is empty, check whether general advice is enabled and the cache is current. If the temperature is empty, confirm the slot number and send cached data again. The formulas are editable recipes. A portable `.kwgt` file still requires a successful export and an import on a separate installation. [Variable reference](KUSTOM_VARIABLE_REFERENCE.md) · [Verified launcher prototype](screenshots/v1.5/kustom-option-b-clothing-launcher.png)

## Copy a ready-made text template

1. In the bridge, select a city slot and open **Formula library → Templates**.
2. Choose **City weather**, **Weather and layers**, **Outdoor activity** or **Two cities**, then select **Copy template**.
3. In KWGT, add one Text item. Open its formula editor and paste the full template, including line breaks. Save the Text item and the widget.
4. In WearCast, select the matching city and tap **Send cached data**. Enable general advice for layers or activity output. For **Two cities**, set up and send slots 1 and 2.

The **Variables** tab copies individual fields, including Fahrenheit, wind, source and freshness. To display favorite garment names, copy the wardrobe formula and separately choose **Share once** in the bridge. The built-in templates are paste-ready Text items. For a portable widget file, export from a KWGT installation that produces a genuine preset, then use **Load Preset → Import** on a separate installation. [Official KWGT import steps](https://docs.kustom.rocks/docs/faq/faq_kwgt/)
