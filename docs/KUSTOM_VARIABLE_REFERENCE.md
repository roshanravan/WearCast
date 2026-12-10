# KWGT draft variable reference

Open **Settings → KWGT data bridge**. Sharing starts disabled. Enable it, choose a slot and a saved city, select the data categories, then tap **Send cached data**. Slot namespaces are `wearcast1`, `wearcast2` and `wearcast3`. For example, use `$br(wearcast1,temp_c)$` in a Text item.

| Category | Variables |
| --- | --- |
| Contract and freshness | `version`, `updated_epoch`, `freshness` |
| Weather | `city`, `temp_c`, `feels_c`, `high_c`, `low_c`, `temp_f`, `feels_f`, `high_f`, `low_f`, `weather_code`, `wind_kmh`, `gust_kmh`, `wind_mph`, `gust_mph`, `rain_chance`, `humidity`, `uv`, `aqi`, `provider`, `units` |
| General clothing and activity | `base`, `middle`, `outer`, `lower`, `footwear`, `socks`, `accessories`, `weather_protection`, `outfit`, `activity`, `duration_minutes`, `equipment`, `precautions` |

The weather field suffix identifies Celsius, Fahrenheit, km/h or mph. Timestamps are Unix seconds. Empty values mean unavailable or not shared. A stale cache can send weather with `freshness=stale`, while outfit fields are cleared. The status records when Android was asked to send a broadcast. Confirm reception in KWGT. **Send when selected cities refresh** reuses existing cache updates and does not schedule extra weather requests. Send each configured slot once or select its city before relying on automatic publication. The bridge sends no profile, wardrobe, photo or credential data. Disabling sharing requests clearing all slots. The receiver may keep its own history or display stale values until it processes a clear request.

This is an implementation checkpoint. Preset portability and private-data opt-in still require development or verification. [Kustom test evidence](KUSTOM_INTEGRATION_GUIDE.md) · [Kustom broadcast protocol](https://docs.kustom.rocks/docs/developers/send_variables_broadcast/)
