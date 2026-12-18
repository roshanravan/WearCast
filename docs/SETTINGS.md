# Settings reference

**v1.6.5** · [Choose personal styles, coverage and occasions](PERSONAL_STYLE.md). Each profile can have its own preferences. The default profile supplies launcher widget clothing advice.

## Home and personalization

The top-right gear opens Settings. Search for Personalization Center for navigation, dashboard, typography, wind units and setup. Search for Notification Studio under Notifications.

[Experience and personalization guide](RELEASE_NOTES_1.6.1.md)

## Published versions

Open **Settings** from the top navigation. Changes affect the app unless the row specifies a widget or daily notification. Widget settings are opened with the widget’s gear.

| Control | Choices and behavior | Practical starting point |
| --- | --- | --- |
| Location | Search for a city or use approximate current location. Saved cities have selection buttons, a default marker, a move-up action and a delete icon that asks for confirmation. Each city keeps a separate forecast cache. | Save home and work to compare both before leaving. |
| Default city | Set one saved city as the default. Switching the visible city need not change it. Daily clothing advice uses the default city or last known live coordinates. | Set the location where you usually start the day. |
| Temperature units | Fahrenheit or Celsius. The app also displays wind in mph or km/h with this setting. Widgets have independent units. | Match the local forecast service. |
| Temperature sensitivity | Feel Cold suggests warmer layers. Normal is the baseline. Feel Warm suggests lighter layers. | Try Normal first, then change one step and compare the same forecast. |
| Dashboard detail | Simple shows essentials. Balanced adds metrics and outfit detail. Detailed adds advice in the expanded day periods. | Use Detailed before a long day away from home. |
| Appearance | Follow system, Day/light, Night/dark or AMOLED black. Wallpaper colors require Android 12 or newer. | Choose AMOLED and disable wallpaper colors if an all-black look is the priority. |
| Weather Intelligence | Set a global source, or choose **This location** for a saved-place override. **Use global preference** removes the override. Show individual models to see all eight. | Start with Automatic · Best Match. Choose a local NWS override if eligible and useful. |
| Independent fallback | Allows an eligible alternate provider when the selected service fails. Check the label for the source that supplied the data. | Enable when continuity matters and both services cover the location. |
| Official NWS warnings | Opt in to available alerts for eligible US points. Review the source and expiration. | Keep device emergency alerts enabled separately. |
| Morning notification | Optional daily advice at your chosen time. Android may require notifications permission and can delay delivery. | Choose a time before departure and check Android notification settings if it does not appear. |
| Widget appearance and data | Each widget can select layout, place, activity, units, recommendation detail, background/opacity, text color and 10–24 sp font size. | Try Minimal on a small home screen and select a specific city to keep it fixed. |
| Privacy and licenses | Read provider and data-use details. Change location and notification permissions in Android settings. | Use a saved city if you prefer to keep device location off. |
| Check for updates / About | Open the official release check or read the installed version and creator credit. | Compare the installed version with the latest stable release before sideloading. |
| GitHub updater preferences | Choose the check interval, notifications, automatic downloads, mobile-network use and charging requirement. Inspect update history. | Keep automatic downloads off if you want to initiate downloads manually. Android confirms installation. [Updater](APP_UPDATE_MANAGER.md). |
| KWGT data bridge | Select data fields and city slots, send manually or use optional refresh. Favorite item names require separate consent. | Start with public city weather and general clothing advice. [Kustom guide](KUSTOM_INTEGRATION_GUIDE.md). |
| Help & Support | Open tutorials, developer contact or a feedback draft. Review optional diagnostics before handing a draft to an external app. | Use private email when the issue includes personal information. [Support guide](V1.5_HELP_SUPPORT.md). |

[Weather coverage and caching](WEATHER_INTELLIGENCE.md) · [Widget configuration](WIDGET_GUIDE.md) · [Troubleshooting](FAQ.md)

## v1.6.0 development settings

- **Appearance → Typography** previews font family, independent heading and body sizes, weight, and contrast before applying. Widget typography stays in widget settings.
- **Notifications** configures WearCast Live and Smart Clothing Alerts. Both can opt into the device-local quiet-hours schedule. Clothing alerts have a separate cooldown.
- **Today → What to Wear Now → Activity** changes the clothing and equipment context for Today. Native widgets, WearCast Live and KWGT retain their independently selected activities.
- **Widgets and KWGT** offers current, full-day, and activity-window clothing advice where supported. Existing configurations retain their saved behavior.

[Development walkthrough](V1.6.0_USER_GUIDE.md)

## Export settings

In **Settings → Backup and restore**, choose standard JSON export or the complete password-encrypted export in v1.6.4. WearCast includes saved cities, appearance, Home layout, navigation, weather, widgets, notification settings and AI provider configuration. Only the encrypted backup includes API credentials. Choose **Import and restore settings** to restore selected groups and explicitly approve credential replacement. Use **Open inventory files** separately for wardrobe backups. [Secure backup and restore guide](SECURE_SETTINGS_BACKUP.md)
