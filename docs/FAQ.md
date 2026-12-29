# FAQ and troubleshooting

## Can I keep my usual outfit advice?

Yes. Leave the optional choices unchanged or reset personal style under Settings → Personal comfort. This preserves sensitivity, saved outfits and inventory. [Coverage and occasion examples](PERSONAL_STYLE.md).

## Development preview for v1.6.1

**Why did Today disappear?** Home includes current advice and Plan Your Day. If planning sections are hidden, choose Balanced in Personalization Center.

**Why does the notification look shorter than the example?** Android controls line limits. Enable Expanded advice, expand the notification and use Custom to remove optional fields. Check notification permission and quiet hours if nothing appears.

[Development guide](RELEASE_NOTES_1.6.1.md)

## Published versions

**Is WearCast on Google Play?** Yes — WearCast **v1.7.1 (Build 22)** is now live in **Google Play Closed Testing** (recommended for testers, with automatic Play Store updates). Join in 3 steps using the same Google account as your Google Play Store: (1) [Join the Google Group](https://groups.google.com/g/wearcast-closed-testers), (2) [Opt in as a tester](https://play.google.com/apps/testing/com.wearcast.app) (*Become a tester*), and (3) [Download WearCast on Google Play](https://play.google.com/store/apps/details?id=com.wearcast.app) (after joining and opting in, access usually takes about 5–10 minutes to propagate, occasionally longer depending on Play Store caching; confirm the same Google account is used across the Group, opt-in link, and Play Store, and refresh or force-stop Play Store if the listing hasn't updated; keep it installed for 14 days to help unlock the public release). The direct signed GitHub APK (`WearCast-v1.7.1.apk`) remains available alongside it.

**Is WearCast free?** Yes. It is Apache-2.0 licensed, ad-free, subscription-free, and its core features require no account.

**Do I need a weather API key?** No. WearCast uses keyless Open-Meteo and eligible NOAA/NWS endpoints. See their service terms before reusing the app commercially. [Sources and attribution](WEATHER_INTELLIGENCE.md)

**Can I use it offline?** Refresh the places you need before going offline. WearCast can use cached forecasts and the bundled clothing catalog. If a city has never loaded, it has no cache. Check the timestamp before acting on stale weather.

**Which source should I choose and why do forecasts differ?** Start with Automatic · Best Match. Compare direct NWS for an eligible US location or two models with shared forecast hours. Forecasts differ because of initial data, model assumptions, grid resolution and issuance time. Disagreement is a reason to plan for a range of conditions.

**What is independent fallback?** An opt-in retry through another weather provider when the selected one fails and coverage allows it. Switching between Open-Meteo models is still using one service. Review the display label to see which forecast was served.

**Why is a field blank?** Coverage, issuance and available variables depend on the source and place. Missing data differ from zero rain, gusts or warnings. Refresh, then try another eligible source if the field matters.

**Why do people get different layer suggestions?** Feel Cold, Normal and Feel Warm affect layer thresholds. Activity, intensity and exposure also matter. Try the three settings using the same forecast to see practical changes. [Settings reference](SETTINGS.md)

**How often does weather refresh?** Use the refresh icon or pull down for a manual check. Upstream model schedules and cache freshness differ. Android can delay widget updates and notifications. Check the last updated time instead of assuming a fixed background cadence.

**My widget is blank or stale.** Open WearCast, select and refresh the configured location, and return to the launcher. Use the widget gear to correct a removed city. Check the launcher size, Android data and battery settings, and the widget’s text/background contrast. [Widget guide](WIDGET_GUIDE.md)

**How is my information used?** Weather services receive the coordinates needed to fetch forecasts. Search uses place queries. Preferences and cached weather stay on the device. [Privacy policy](../PRIVACY.md)

**Can I use My Wardrobe, AI or Kustom in v1.4?** Those belong to the v1.5 development work. Stable v1.4 includes native widgets. [Roadmap](../ROADMAP.md)

**How can I get help or contribute?** For installation issues, check the version, signing channel and checksum first. For bugs and ideas, use the issue templates or contact developer Farshid Roshanravan (`roshanravan)). Include a version and steps, and remove private locations and credentials from attachments. [Public support email](mailto:roshanravan@omg.lol) · [Installation](GETTING_STARTED.md) · [Issues](https://github.com/roshanravan/WearCast/issues/new/choose) · [Contributing](../CONTRIBUTING.md)

**Why does Android show the icon and then say “App not installed”?** Android can parse the icon before checking the signer, version, installer policy and device compatibility. Check the official checksum, Samsung Auto Blocker if applicable, and any WearCast copy in another profile. [Troubleshooting and exact ADB codes](INSTALL_TROUBLESHOOTING.md)
## Do I need a cloud account or API key?

Local wardrobe, SmartScan, packing, forecast sources and core recommendations work without a WearCast account. Optional OpenRouter image recognition is experimental and requires a user-supplied key and consent for each photo. [Wardrobe guide](WARDROBE_USER_GUIDE.md).

## Can I upgrade from an older GitHub APK?

Install the signed v1.5 APK over the official app to retain settings and locations. Direct upgrades from all five previous releases passed on the acceptance emulator. [Upgrade evidence](distribution/OFFICIAL_UPGRADE_MATRIX.md) · [Installer troubleshooting](INSTALL_COMPATIBILITY_V1.4.0.md).


## Advanced Weather availability

Some measurements depend on model, cache interval, region or season. An unavailable measurement is represented by a blank or Unavailable label, not a fabricated zero. See [Advanced Weather Intelligence](ADVANCED_WEATHER.md).
