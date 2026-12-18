# Home screen widgets

**v1.6.5** · [Choose personal styles, coverage and occasions](PERSONAL_STYLE.md). Each profile can have its own preferences. The default profile supplies launcher widget clothing advice.

![Widget layout concepts](v13-widget-concepts.svg)

Long-press an empty area of your Android home screen, open the launcher widget picker, and add WearCast. Launcher instructions vary.

In the configuration screen, choose a location, layout, activity, units and detail. Set background color or transparency, text color and font size (10–24 sp), then select **Save widget**.

| Layout | Approximate size | Suggested use |
|---|---|---|
| Original | 4×2 | Familiar weather and advice |
| Minimal | 2×2 | Small home screen |
| Clothing Layers | 4×2 | Outfit overview |
| Daily Planner | 4×3 | Day planning |
| Detailed Dashboard | 4×4 | More information |
| AMOLED | 4×2 | Black background |
| Transparent Compact | 4×1 | Wallpaper-friendly |
| Cycling | 4×2 | Ride preparation |
| Hiking | 4×2 | Trail preparation |

Add multiple widgets with independent settings. Choose Follow app selection, Default city, Last known live location or a saved city. Tap a widget to open WearCast. Refresh when necessary; background updates depend on Android and launcher restrictions.

Illustrations show design concepts, not exact rendered widgets.

[User guide](USER_GUIDE.md)

## Forecast source in v1.4

Each widget uses the source preference and cache of its configured location. See [Weather Intelligence](WEATHER_INTELLIGENCE.md).

## Genuine launcher and setup examples

| Home screen | Widget settings |
| --- | --- |
| <img src="previews/v1.3.1/widget-launcher.png" width="260" alt="Actual Android launcher showing WearCast widgets"> | <img src="previews/v1.3.1/widget-configuration.png" width="260" alt="Actual WearCast widget configuration"> |

The screenshots show the v1.3.1 visual design inherited by v1.4. The illustrated board above is a design reference. Individual screenshots for all nine layouts are still being collected.

- **Small and low clutter.** Choose Minimal or Transparent Compact and adjust text contrast against the wallpaper.
- **At-a-glance day plan.** Use Daily Planner for period detail or Detailed Dashboard for a larger panel. Increase launcher space before increasing the font.
- **Dark or transparent.** Choose AMOLED for a black presentation or reduce background opacity for wallpaper visibility. Check text readability against light sections of your wallpaper.
- **Activity and multiple cities.** Configure Cycling and Hiking separately. Add a second widget and choose a different saved city to keep home and work forecasts visible together.
- **Refresh and troubleshooting.** Tap the refresh icon for a check and the gear to change that instance. If the selected city was removed, choose a valid saved city and load its forecast in the app. If content is clipped, try larger launcher bounds or smaller text. Refresh timing depends on Android and the launcher.

[All settings](SETTINGS.md) · [FAQ](FAQ.md) · [Historical gallery](SCREENSHOT_ARCHIVE.md).

## v1.6.0 development advice modes

Outfit-capable native widget layouts can display current, full-day, or activity-window advice. Open the widget settings, choose the city and activity, and use the same inputs as Today when comparing recommendations. Fresh current conditions can use a covering hourly estimate. The existing activity-window setting remains the default. Compact weather-only layouts and Planner keep their established purpose.

[Development walkthrough](V1.6.0_USER_GUIDE.md)


## v1.6.6 native weather widgets

The [Advanced Weather guide](ADVANCED_WEATHER.md#native-weather-widgets) describes nine additional cached weather-only layouts and independent custom field configuration, retaining the original nine layouts.
