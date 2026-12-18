package com.wearcast.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.roundToInt

data class Place(val name: String, val lat: Double, val lon: Double) {
    val id = "${(lat * 10000).roundToInt()}:${(lon * 10000).roundToInt()}"
}

data class CachedWeather(val json: String, val aqi: Int, val updated: Long)

class PlaceStore internal constructor(val prefs: SharedPreferences) {
    constructor(context: Context) : this(context.getSharedPreferences("MainActivity", Context.MODE_PRIVATE))

    init {
        synchronized(PlaceStore::class.java) { migrate() }
    }

    fun places(): List<Place> {
        val array = runCatching { JSONArray(prefs.getString("places", "[]")) }.getOrElse { JSONArray() }
        return (0 until array.length()).mapNotNull { index ->
            val row = array.optJSONObject(index) ?: return@mapNotNull null
            place(row.optString("name"), row.number("lat"), row.number("lon"))
        }.distinctBy(Place::id)
    }

    fun savePlaces(places: List<Place>) {
        val array = JSONArray(places.map { JSONObject().put("name", it.name).put("lat", it.lat).put("lon", it.lon) })
        prefs.edit().putString("places", array.toString()).apply()
    }

    private fun place(name: String?, lat: Double?, lon: Double?): Place? {
        if (name.isNullOrBlank() || lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) return null
        return Place(name, lat, lon)
    }

    private fun storedPlace(name: String?, lat: String, lon: String) =
        place(name, prefs.getString(lat, null)?.toDoubleOrNull(), prefs.getString(lon, null)?.toDoubleOrNull())

    fun live(): Place? = storedPlace("Current location", "liveLat", "liveLon")
    fun default(): Place? = default(places())
    fun active(): Place? = active(places())

    internal fun default(places: List<Place>): Place? =
        places.firstOrNull { it.id == prefs.getString("defaultPlace", null) } ?: places.firstOrNull()

    internal fun active(places: List<Place>): Place? =
        places.firstOrNull { it.id == prefs.getString("activePlace", null) } ?: default(places)
    fun cache(key: String): CachedWeather {
        val prefix = "weather:$key"
        return CachedWeather(prefs.getString(prefix, "") ?: "", prefs.getInt("$prefix:aqi", -1), prefs.getLong("$prefix:updated", 0))
    }

    fun write(place: Place, cached: CachedWeather, live: Boolean = false) = synchronized(PlaceStore::class.java) {
        if (!live && places().none { it.id == place.id }) return@synchronized
        val key = "weather:${if (live) "live:${place.id}" else place.id}"
        if (prefs.getLong("$key:updated", 0) > cached.updated) {
            val existing = runCatching { JSONObject(prefs.getString(key, "").orEmpty()).optString("wc_source") }.getOrNull()
            val incoming = runCatching { JSONObject(cached.json).optString("wc_source") }.getOrNull()
            if (existing == incoming) return@synchronized
        }
        prefs.edit().apply {
            putString(key, cached.json)
            putInt("$key:aqi", cached.aqi)
            putLong("$key:updated", cached.updated)
            if (live) {
                val old = this@PlaceStore.live()?.id
                if (old != null && old != place.id) {
                    remove("weather:live:$old")
                    remove("weather:live:$old:aqi")
                    remove("weather:live:$old:updated")
                    prefs.all.keys.filter { it.startsWith("weather:live:$old:source:") || it.startsWith("weather:live:$old:air") ||
                        it == "weather:alerts:$old" || it == "weather:alerts:$old:updated" }.forEach(::remove)
                }
                putString("liveLat", place.lat.toString())
                putString("liveLon", place.lon.toString())
            }
        }.apply()
    }

    fun remove(place: Place) = synchronized(PlaceStore::class.java) {
        val key = "weather:${place.id}"
        val edit = prefs.edit().remove(key).remove("$key:aqi").remove("$key:updated").remove("weatherPreference:${place.id}").remove("weatherAdvanced:${place.id}").remove("weatherAirAdvanced:${place.id}").remove("weatherHeading:${place.id}")
        prefs.all.keys.filter { it.startsWith("$key:source:") || it.startsWith("$key:air") ||
            it == "weather:alerts:${place.id}" || it == "weather:alerts:${place.id}:updated" }.forEach(edit::remove)
        edit.apply()
    }

    internal fun setWeatherDetailPreference(place: Place, live: Boolean, group: String, enabled: Boolean) = synchronized(PlaceStore::class.java) {
        require(group in setOf("weatherAdvanced", "weatherAirAdvanced"))
        val prefix = "weather:${if (live) "live:${place.id}" else place.id}"
        val editor = prefs.edit().putBoolean("$group:${place.id}", enabled)
        if (!enabled) {
            val field = if (group == "weatherAdvanced") "wc_advanced_hourly" else "wc_air_details"
            prefs.all.entries.filter { (key, value) -> (key == prefix || key.startsWith("$prefix:source:")) && value is String }
                .forEach { (key, value) -> runCatching { JSONObject(value as String) }.getOrNull()?.let { data ->
                    if (data.has(field) || group == "weatherAdvanced" && data.has("wc_lightning_15")) {
                        data.remove(field)
                        if (group == "weatherAdvanced") data.remove("wc_lightning_15")
                        editor.putString(key, data.toString())
                    }
                } }
            if (group == "weatherAirAdvanced") editor.remove("$prefix:air:details")
        }
        editor.apply()
    }

    private fun migrate() {
        if (prefs.getInt("placeSchema", 0) >= 1) return
        val old = places()
        val selected = storedPlace(prefs.getString("savedCity", null) ?: prefs.getString("city", null), "lat", "lon")
        val all = (old + listOfNotNull(selected)).distinctBy(Place::id)
        savePlaces(all)
        val defaultName = prefs.getString("defaultCity", null)
        val default = all.firstOrNull { it.name == defaultName } ?: selected ?: all.firstOrNull()
        val globalName = prefs.getString("city", null)
        val global = CachedWeather(prefs.getString("data", "") ?: "", prefs.getInt("aqi", -1), prefs.getLong("updated", 0))
        all.forEach { place ->
            val key = "forecast:${place.name}"
            val json = prefs.getString(key, null)
            val canUseGlobal = selected?.id == place.id && globalName == place.name
            if (json != null && all.count { it.name == place.name } == 1) {
                write(place, CachedWeather(json, prefs.getInt("$key:aqi", -1), prefs.getLong("$key:updated", 0)))
            } else if (canUseGlobal && global.json.isNotBlank()) write(place, global)
        }
        val live = live()
        if (live != null && globalName in setOf("Current location", "Last known location") && global.json.isNotBlank())
            write(live, global, live = true)
        prefs.edit().putString("defaultPlace", default?.id).putString("activePlace", selected?.id ?: default?.id)
            .putInt("placeSchema", 1).apply()
    }
}
