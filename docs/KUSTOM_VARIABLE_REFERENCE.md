# KWGT variable reference

Open **Formula library → Variables** for copyable expressions for the city-slot and wardrobe variables. Choose a slot in the bridge before opening the library. The wardrobe formulas always use their separate namespace. The library works before you enable sharing and copies formula text only.

Open **Settings → Widgets and KWGT → Open KWGT Studio**. Sharing starts disabled. Enable it, choose a slot and a saved city, and select the data categories. If **Automatic synchronization** is off, select **Send cached data**. Slot namespaces are `wearcast1`, `wearcast2` and `wearcast3`. The separate connection test uses `$br(wearcast_test,status)$`.

| Category | Variables |
| --- | --- |
| Contract and freshness | `version`, `updated_epoch`, `freshness` |
| Weather | `city`, `temp_c`, `feels_c`, `high_c`, `low_c`, `temp_f`, `feels_f`, `high_f`, `low_f`, `weather_code`, `wind_kmh`, `gust_kmh`, `wind_mph`, `gust_mph`, `rain_chance`, `humidity`, `uv`, `aqi`, `provider`, `units` |
| General clothing and activity | `base`, `middle`, `outer`, `lower`, `footwear`, `socks`, `accessories`, `weather_protection`, `outfit`, `activity`, `duration_minutes`, `equipment`, `precautions` |
| v1.6.0 mode and timing | `advice_mode`, `advice_epoch` |
| v1.6.0 condition and artwork | `weather_condition`, `weather_icon` |
| v1.6.0 preparation | `carry`, `weather_precautions`, `rain_protection`, `uv_protection`, `clothing_timeline` |

The new v1.6.0 variables retain the same namespaces. For example, `$br(wearcast1,weather_icon)$` yields a stable text key such as `clear_night` or `rain_moderate`. It does not contain an image. `$br(wearcast1,carry)$` and `$br(wearcast1,weather_precautions)$` apply in current and full-day modes. `$br(wearcast1,clothing_timeline)$` is multiline text in the city's local time and is available in Full day mode. The separate `precautions` variable retains the outfit engine's existing advice.

The weather field suffix identifies Celsius, Fahrenheit, km/h or mph. Timestamps are Unix seconds. Empty values mean unavailable or not shared. A stale cache can send weather with `freshness=stale`, while outfit fields are cleared. The status records when Android was asked to send a broadcast. Confirm reception in KWGT. **Send when selected cities refresh** reuses existing cache updates and does not schedule extra weather requests. Send each configured slot once or select its city before relying on automatic publication.

Use **Preview favorite wardrobe items** to inspect up to eight favorite item names for the active profile. **Share once** sends these names as `$br(wearcast_wardrobe,favorites)$` with a separate `version` variable. Automatic sends are limited to the city slots. Wardrobe changes, profile switches, disabling the bridge, and **Clear shared wardrobe items** request clearing the wardrobe variables. KWGT may retain its own copies and launcher content can be publicly visible.

The test edition of KWGT received a synthetic favorite and displayed an empty value after an explicit clear. Portable preset import and the remaining lifecycle clearing paths still require verification. [Kustom test evidence](KUSTOM_INTEGRATION_GUIDE.md) · [Kustom broadcast protocol](https://docs.kustom.rocks/docs/developers/send_variables_broadcast/)


## v1.6.6 registry

[The complete v1.6.6 formula and template reference](V1.6.6_KWGT_REFERENCE.md) provides every new city-slot key, unit, formula and recipe alongside the stable legacy contract.
