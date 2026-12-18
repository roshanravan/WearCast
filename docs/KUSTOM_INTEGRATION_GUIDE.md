# Kustom Option A development test

With v1.6.5 the opt-in clothing fields use the default profile. A one-piece outfit can leave the lower value empty. Use the existing outfit formula from KWGT Studio for the complete set. No style or profile preference keys were added. [Details](PERSONAL_STYLE.md).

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

When repeating the opt-in Android dispatch probe, seed the isolated debug profile with the current UTC timestamp. A stale fixture suppresses advice, so enabling general advice on that fixture does not change the broadcast revision. The current-mode test verifies dispatch revisions and cache behavior. Use the widget itself to verify that KWGT renders the values.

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

## KWGT Studio in v1.5.1

The owner confirmed manual weather and clothing reception with the official v1.5.0 GitHub edition on a Samsung Galaxy S25 Ultra. The launcher showed blank values until **Send cached data** was tapped. This result covers that manual path. Automatic reception and preset portability were not tested on the Samsung device.

On the Android 15 emulator with KWGT 3.82b619510aosp installed, all three configured slots dispatched, identical cached payloads were skipped, a category change refreshed the revisions, and a missing cache dispatched empty fields. Disabling automatic synchronization suppressed the next dispatch. Android delivered the boot broadcast after the synthetic profile was unlocked, and WearCast recorded a new slot dispatch before the app was opened. This verifies emulator dispatch. A launcher check is still required to confirm receiving-side rendering after boot.

The emulator walkthrough copied a template and an individual temperature expression. Pasting the temperature expression into an isolated text field returned the exact WearCast formula from Android’s clipboard.

The lifecycle follow-up disabled the KWGT package in the isolated test profile, confirmed no dispatch attempt while disabled, and observed a fresh dispatch after re-enabling it. Android 15 delivers a boot broadcast when a force-stopped app is reopened. WearCast includes Android's boot count in the cache revision, so repeated broadcasts during the same boot no longer resend unchanged data. An actual reboot changed the boot count and produced a dispatch before WearCast opened. [Android 15 stopped-state behavior](https://developer.android.com/about/versions/15/behavior-changes-all#stopped-state)

[Studio connection screen](screenshots/v1.5.1/development/raw-screenshots/kwgt-studio-connection.png) · [Formula builder and copy action](screenshots/v1.5.1/development/raw-screenshots/kwgt-studio-copy.png) · [Existing KWGT launcher result](screenshots/v1.5/kustom-option-b-clothing-launcher.png)

1. Add a blank KWGT widget to the launcher and resize its frame. Tap it, add a **Text** item and open the formula editor.
2. Open **WearCast → Settings → Widgets and KWGT → Open KWGT Studio**. Enable sharing, choose a slot and saved city, and enable the data categories you want.
3. Select **Copy test formula** and paste it into KWGT. Save both the formula and widget. In WearCast, tap **Test KWGT connection**. If the widget says **WearCast connected**, confirm that result in Studio. Android dispatch and visible reception are different checks.
4. Open **Formula library**. In **Variables**, choose a slot and units, then search by name or filter by category. Use the cached preview and select **Copy formula**. The optional unit label adds a suffix such as °F or mph.
5. Paste the expression into your KWGT Text item and save. Select **Send cached data** if the widget remains blank, then compare the slot and units. Expand **Connection diagnostics** for the selected city, forecast age and last city broadcast. Expand the city value preview only if you want to inspect the proposed payload.

Automatic synchronization starts on first opt-in unless an existing explicit preference is present. Configured slots use city caches after setup, changes to categories, successful refreshes, foreground resume and device startup. WearCast checks the receiver package before sending and uses the package installation timestamps and outgoing values to avoid repeating an unchanged broadcast. Reopening WearCast after installing or replacing KWGT lets it detect the receiver. The bridge does not schedule additional weather requests. Clearing categories or turning off sharing requests clearing for the affected data. KWGT may retain copies independently.

## Templates and custom layout

| Templates | Suggested starting size |
| --- | --- |
| Minimal temperature, Compact current weather | 2 × 1 or 3 × 1 |
| Daily clothing, Smart layering, Equipment and precautions, Personal wardrobe favorites, Weather intelligence and freshness | 4 × 2 |
| Detailed weather dashboard, Weather and clothing dashboard, Outdoor activity planner, Cycling preparation, Hiking preparation, Motorcycling preparation | 4 × 3 |
| Two-city weather comparison, Three-city weather comparison | 4 × 2 or 4 × 3 |
| Comprehensive WearCast | 4 × 4 |

Choose **Templates**, select a design, review the required sharing category, then select **Copy complete formula**. Paste into one KWGT Text item. For Cycling, Hiking or Motorcycling, select that activity in the bridge before sending. The multi-city layouts need each referenced slot to be set up. The wardrobe template requires **Share once** in Studio. A copied formula contains no garment names.

Choose **Builder** to add fields one at a time from any city slot. Move a field up or remove it, choose a unit system, and adjust labels, line breaks, section headings, separators and missing-value markers. Temperature and wind can use the raw value or zero, one or two decimal places. See the cached preview, then copy the complete formula. To style two columns independently, copy one set of fields for the first Text item, then adjust the selection and copy the second set into another item. [Kustom math formula reference](https://docs.kustom.rocks/docs/reference/functions/mu/)

## Wrap long recommendations in KWGT

- In the KWGT Text item, choose **Type → Fixed Width** and fit the Width inside the launcher widget. Allow several lines for outfit and safety advice with **Max Lines** when available. Use one line for temperature or provider labels if the widget is narrow.
- Set font size and alignment in the Text item. For separate spacing or styling, put individual Text items into a vertical Stack Group and adjust their padding. To create columns, use horizontal placement with a separate Text item or group in each column.
- Resize the launcher widget before adjusting **Layer → Scale**. Preview the largest outfit and equipment values you expect, then save and check the actual launcher display. Use a compact template if text still overflows.

The formula sets text content and explicit breaks. Width, automatic wrapping, spacing, font, alignment and widget scale are KWGT settings. The controls can differ by edition and version. [Fixed-width and line-limit example](https://forum.kustom.rocks/t/how-do-i-make-a-sliding-text/13016) · [Kustom sizing tips](https://docs.kustom.rocks/docs/faq/faq_kwgt/) · [Stack and overlap groups](https://docs.kustom.rocks/docs/general_information/groups_explained/)

Formatted fields suppress their label and unit suffix when the receiver has no value. Choose **Dashes for missing** if you prefer a visible placeholder in a template or builder layout. Zero is a valid reading, including for rain probability, temperature and air quality.

## Portable presets

For a genuine exported file, open **Load Preset → Import** on a second installation and verify that it renders after sending the same slots. Standard KWGT may require Pro for third-party preset import. Kustom provides separate AOSP downloads. The tested AOSP installations rendered the bridge formulas, but the export attempts did not produce a portable file. The 16 Studio templates can be pasted directly into Text items while this check is pending. [Official import instructions](https://docs.kustom.rocks/docs/faq/faq_kwgt/) · [Official AOSP downloads](https://docs.kustom.rocks/docs/downloads/download-kwgt/) · [Import licensing](https://docs.kustom.rocks/docs/general_information/cracked_free/)

A follow-up shared-storage inventory on four development emulators found no `.kwgt` or `.kwgt.zip` file. Package disable and recovery tests used the installed 3.82 AOSP receiver and did not establish export or import support.

## Recommendation modes in v1.6.0 development

With general clothing sharing enabled, select **Activity window**, **What to Wear Now** or **Full day**. Activity window remains the default for existing configurations. Choose daily advice for packing ahead, or current advice to see clothing based on the weather sample covering the current instant. Use the `advice_mode` variable to label the mode in KWGT. For slot 1, the formula is `$br(wearcast1, advice_mode)$`; substitute `wearcast2` or `wearcast3` for the other slots. Automatic dispatch remains opt-in and cache-only. Missing or stale current advice is cleared. Receiver verification and portable presets remain open. [Development evidence](V1.6.0_DEVELOPMENT.md)

Search for **Normalized weather icon** in the Formula library. The cached preview shows a value such as `overcast`. Copy the formula into a KWGT Text item to check the key, or use the key in a KWGT formula to select your artwork. [Genuine formula library capture](screenshots/v1.6.0/development/raw-screenshots/kwgt-normalized-weather-formula.png) · [Variable reference and timeline examples](KUSTOM_VARIABLE_REFERENCE.md)

Current-mode weather formulas use the temperature, wind and condition code from the same sample used for current outfit advice. General outfit advice uses the default profile’s comfort preference. [Development evidence](V1.6.0_DEVELOPMENT.md)


## Advanced Weather sharing

The [Advanced Weather guide](ADVANCED_WEATHER.md#kwgt-studio) and [full formula reference](V1.6.6_KWGT_REFERENCE.md) explain opt-in scalar sharing, weather-only mode, indexed forecast horizons, unit selection and weather templates. The online builder uses the same registry.
