# WearCast v1.6.0 — Weather-Adaptive Clothing and Equipment Intelligence

WearCast v1.6.0 adds current clothing advice, a daily clothing timeline, and new ways to see recommendations on Android. The signed APK passed all six official upgrade baselines on the hosted 16 KiB emulator. On a Galaxy S25 Ultra, it upgraded WearCast in place, and the owner confirmed their existing data remained intact.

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

The GitHub APK uses package `com.wearcast.app`, version `1.6.0` (12), with Android 10 as the minimum. The official APK uses the permanent signing certificate and upgrades compatible WearCast installations in place. Optional provider fields depend on location and source. Live and alert timing depends on Android background scheduling. The owner verified the KWGT connection formula on the Galaxy. Portable KWGT preset export and import remain unverified. Clothing Alerts were tested with controlled conditions on emulators. Natural alert timing was not observed on the Galaxy. Samsung Galaxy Store, Google Play and F-Droid builds are deferred for this version.

[User guide](V1.6.0_USER_GUIDE.md) · [KWGT setup and formulas](KUSTOM_INTEGRATION_GUIDE.md) · [Release acceptance record](V1.6.0_DEVELOPMENT.md)

## Voluntary support

WearCast is free, open-source and ad-free. In **Settings → About and updates → About WearCast**, **Support WearCast** offers a **Support on Ko-fi** button. Donations are entirely optional and unlock no features. [Support development on Ko-fi](https://ko-fi.com/roshanravan)
