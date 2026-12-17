# WearCast v1.6.0 — Weather-Adaptive Clothing and Equipment Intelligence

Release candidate notes. The production-signed GitHub APK passed all six official upgrade baselines on the hosted 16 KiB emulator and upgraded WearCast in place on a Galaxy S25 Ultra. Publication remains pending physical feature acceptance.

- **What to Wear Now** uses timestamped local conditions and a saved activity choice. WearCast distinguishes observations, modeled conditions, and the hourly estimate covering your current time.
- **What to Carry** and **Today's Clothing Timeline** help plan for later rain, changing layers, and UV exposure. Full-day preparation remains available separately.
- **Weather protection** includes rain footwear, an umbrella option for calmer walking conditions, cold-weather layers, and label-aware matching for waterproof gear and UV-protective eyewear. Weather Precautions surfaces thunderstorm, ice, snow cover, strong wind, reduced visibility, heat, and air-quality cues as available.
- **Equipment illustrations** distinguish a headlamp, footwear traction and flotation gear. Motorcycling rain layers, visibility gear and navigation equipment use more specific catalog icons.
- **WearCast Live** can display cached current and feels-like temperatures with clothing advice. **Smart Clothing Alerts** can report changes in warmth, approaching rain, wind, freezing conditions or UV. Both can opt into quiet hours.
- **Official NWS alerts** use neutral styling when the feed reports no alerts or is unavailable. Watches, advisories and severe warnings have separate labels.
- **Typography** adds a preview for changing heading and body size, font family, weight, and text contrast. Android accessibility text scaling continues to apply.
- **Native widgets and KWGT** offer current, full-day, and activity-window advice where supported. The existing activity-window setting remains the default. KWGT formulas also expose carry cues, weather precautions, timestamps, normalized icons and the clothing timeline.

## Wardrobe, planning and continuity

The GitHub edition retains the local wardrobe, profile-scoped comfort, saved outfits, JSON backup and restore, SmartScan review flows, travel packing, multiple saved cities and multi-source forecasts. The offline clothing catalog includes 314 records for 13 activity profiles, and the native widget retains all nine layouts. Optional AI providers continue to use separate configuration and consent. Garment recognition and product imports produce editable drafts.

## Compatibility and availability

The GitHub candidate uses package `com.wearcast.app`, version `1.6.0` (12), with Android 10 as the minimum. The official APK upgrades the existing WearCast package only after signing and retention acceptance. Optional provider fields depend on location and source. Live and alert timing depends on Android background scheduling. KWGT requires a compatible receiver, with portable preset export and import still unverified. Samsung Galaxy Store, Google Play and F-Droid builds are deferred for this version.

[Development guide](V1.6.0_USER_GUIDE.md) · [KWGT setup and formulas](KUSTOM_INTEGRATION_GUIDE.md) · [Release acceptance record](V1.6.0_DEVELOPMENT.md)
