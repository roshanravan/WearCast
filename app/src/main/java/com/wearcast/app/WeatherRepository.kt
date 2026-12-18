package com.wearcast.app

import android.content.Context
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ExecutionException
import java.util.concurrent.FutureTask
import org.json.JSONArray
import org.json.JSONObject

data class WeatherSnapshot(val cached: CachedWeather, val choice: WeatherChoice, val fallback: Boolean = false) {
    val available get() = cached.json.isNotBlank()
    fun age(now: Long) = now - cached.updated
    fun fresh(now: Long) = available && cached.updated > 0 && age(now) < ttl(choice)
}
private fun ttl(choice: WeatherChoice) = if (choice.vendor == WeatherVendor.NWS || choice.regional) 60 * 60 * 1000L else WeatherService.STALE_MILLIS
data class AlertReading(val alerts: List<OfficialAlert>, val available: Boolean, val fetched: Long = 0)

class WeatherRepository private constructor(private val store: PlaceStore, private val context: Context) {
    private val transport = WeatherHttp()
    private val providers = listOf(OpenMeteoProvider(transport) { place -> store.prefs.getBoolean("weatherAdvanced:${place.id}", false) }, NwsProvider(transport, advancedEnabled = { place -> store.prefs.getBoolean("weatherAdvanced:${place.id}", false) })).associateBy(WeatherProvider::vendor)
    private val alerts: AlertProvider = NwsAlerts(transport)
    private val aqProvider: AirQualityProvider = OpenMeteoAirQuality(transport) { place -> store.prefs.getBoolean("weatherAirAdvanced:${place.id}", false) }
    private val selection = WeatherSelection(store)
    private val inFlight = mutableMapOf<String, FutureTask<Any>>()

    fun preferred(place: Place) = selection.preferred(place)
    fun primary(place: Place) = selection.primary(place)
    fun requestCount(vendor: WeatherVendor) = transport.requestsToday(vendor)

    private fun key(place: Place, live: Boolean) = if (live) "live:${place.id}" else place.id
    private fun prefix(place: Place, live: Boolean, choice: WeatherChoice) = "weather:${key(place, live)}:source:${choice.id}"

    private fun stored(place: Place, live: Boolean, choice: WeatherChoice,
                       displayCache: CachedWeather? = null, displaySource: String? = null): WeatherSnapshot {
        val prefix = prefix(place, live, choice)
        val raw = store.prefs.getString(prefix, "").orEmpty()
        if (raw.isNotBlank()) return WeatherSnapshot(CachedWeather(raw, -1, store.prefs.getLong("$prefix:updated", 0)), choice)
        val legacy = displayCache ?: store.cache(key(place, live))
        val source = displaySource ?: runCatching { JSONObject(legacy.json).optString("wc_source") }.getOrNull().orEmpty()
        return if (legacy.json.isNotBlank() && (source == choice.id || source.isEmpty() && choice == WeatherRegistry.best))
            WeatherSnapshot(legacy, choice)
        else WeatherSnapshot(CachedWeather("", -1, 0), choice)
    }

    fun cached(place: Place, live: Boolean = false): WeatherSnapshot {
        val choice = primary(place)
        val previous = store.cache(key(place, live))
        val root = runCatching { JSONObject(previous.json) }.getOrNull()
        val requested = stored(place, live, choice, previous, root?.optString("wc_source").orEmpty())
        val previousSource = WeatherRegistry.choice(root?.optString("wc_source")) ?: WeatherRegistry.best
        val previousSnapshot = WeatherSnapshot(previous, previousSource, root?.optBoolean("wc_fallback") == true)
        val sameFallback = root?.optString("wc_requested_source") == choice.id &&
            previousSnapshot.fallback && store.prefs.getBoolean("weatherFallback", false) &&
            previousSnapshot.fresh(System.currentTimeMillis()) && !requested.fresh(System.currentTimeMillis())
        val display = if (sameFallback || !requested.available && previousSnapshot.available) previousSnapshot else requested
        return display.withAir(place, live, false).withoutDisabledDetails(place)
    }

    fun update(place: Place, live: Boolean = false, force: Boolean = false): WeatherSnapshot {
        val requested = preferred(place)
        val primary = primary(place)
        val now = System.currentTimeMillis()
        val old = stored(place, live, primary)
        val fallbackEnabled = store.prefs.getBoolean("weatherFallback", false)
        val previous = cached(place, live)
        val selected = if (!force && old.fresh(now)) old else {
            runCatching { fetch(place, live, primary, force) }.getOrElse {
                val alternative = WeatherFallback.secondary(primary, place, fallbackEnabled)
                when {
                    old.fresh(now) -> old
                    alternative != null -> runCatching { fetch(place, live, alternative, false) }.getOrNull()
                        ?.copy(fallback = true) ?: listOf(old, previous).filter { it.available }.maxByOrNull { it.cached.updated } ?: old
                    old.available -> old
                    else -> previous
                }
            }
        }
        val fallback = selected.fallback || selected.choice != requested
        val withAir = selected.copy(fallback = fallback).withAir(place, live, true, force)
        if (!withAir.available) return withAir
        val root = JSONObject(withAir.cached.json)
        root.put("wc_fallback", fallback).put("wc_requested_source", primary.id)
        val snapshot = withAir.copy(cached = withAir.cached.copy(json = root.toString())).withoutDisabledDetails(place)
        store.write(place, snapshot.cached, live)
        if (!live) runCatching { updateKustomFromCache(context, place, store.cache(place.id)) }
        WearCastLiveWorker.refresh(context)
        return snapshot
    }

    private fun WeatherSnapshot.withoutDisabledDetails(place: Place): WeatherSnapshot {
        if (!available || !cached.json.contains("wc_advanced_hourly") && !cached.json.contains("wc_air_details") && !cached.json.contains("wc_lightning_15")) return this
        val root = JSONObject(cached.json)
        if (!store.prefs.getBoolean("weatherAdvanced:${place.id}", false)) { root.remove("wc_advanced_hourly"); root.remove("wc_lightning_15") }
        if (!store.prefs.getBoolean("weatherAirAdvanced:${place.id}", false)) root.remove("wc_air_details")
        return copy(cached = cached.copy(json = root.toString()))
    }

    private fun fetch(place: Place, live: Boolean, choice: WeatherChoice, force: Boolean): WeatherSnapshot {
        val now = System.currentTimeMillis()
        val old = stored(place, live, choice)
        if (!force && old.fresh(now)) return old
        return once(prefix(place, live, choice)) {
            val second = stored(place, live, choice)
            if (second.available && (second.fresh(System.currentTimeMillis()) && !force || second.cached.updated > old.cached.updated)) return@once second
            val response = providers.getValue(choice.vendor).forecast(place, choice)
            val fetched = System.currentTimeMillis()
            val root = response.payload
            val hours = root.hourlyForecast(fetched).hours
            val instant = Instant.ofEpochMilli(fetched)
            require(hours.any { it.start.plusSeconds(3600).isAfter(instant) && (it.temperature != null || it.apparent != null) }) {
                "Forecast contains no upcoming temperatures"
            }
            root.put("wc_version", 1).put("wc_source", choice.id).put("wc_issued", response.issued?.toString())
                .put("wc_requested_lat", place.lat).put("wc_requested_lon", place.lon)
            val value = CachedWeather(root.toString(), -1, fetched)
            val prefix = prefix(place, live, choice)
            if (live || store.places().any { it.id == place.id }) {
                store.prefs.edit().putString(prefix, value.json).putLong("$prefix:updated", fetched).apply()
            }
            WeatherSnapshot(value, choice)
        }
    }

    private fun WeatherSnapshot.withAir(place: Place, live: Boolean, fetch: Boolean, force: Boolean = false): WeatherSnapshot {
        val key = "weather:${key(place, live)}:air"
        val timestamp = store.prefs.getLong("$key:updated", 0)
        val prior = store.prefs.getInt(key, -1)
        val advancedAir = store.prefs.getBoolean("weatherAirAdvanced:${place.id}", false)
        val cachedDetails = if (advancedAir) runCatching { JSONObject(store.prefs.getString("$key:details", "").orEmpty()) }.getOrNull() else null
        val old = if (prior >= 0) AirQualityReading(prior, timestamp, details = cachedDetails) else null
        val now = System.currentTimeMillis()
        val air = if (!fetch || (!force || !advancedAir) && now - timestamp < WeatherService.STALE_MILLIS) old else runCatching {
            once(key) {
                val read = aqProvider.at(place)
                store.prefs.edit().putInt(key, read.value).putLong("$key:updated", read.fetched)
                    .putString("$key:details", read.details?.toString()).apply()
                read
            }
        }.getOrNull() ?: old
        if (!available) return this
        if (air == null) return copy(cached = cached.copy(json = JSONObject(cached.json).apply { remove("wc_air_details") }.toString()))
        val root = JSONObject(cached.json).put("wc_aqi_updated", air.fetched).put("wc_aqi_source", air.source)
        if (advancedAir && air.details != null) root.put("wc_air_details", air.details) else root.remove("wc_air_details")
        return copy(cached = cached.copy(json = root.toString(), aqi = air.value))
    }

    fun alertReading(place: Place, fetch: Boolean = true): AlertReading {
        if (!store.prefs.getBoolean("weatherAlerts", false) || !WeatherRegistry.mayHaveNwsCoverage(place)) return AlertReading(emptyList(), false)
        val key = "weather:alerts:${place.id}"
        val now = Instant.now()
        val previous = store.prefs.getLong("$key:updated", 0)
        val cached = cachedAlertReading(store.prefs.getString(key, null), previous, now)
        if (cached.available || !fetch) return cached
        return runCatching {
            once(key) {
                val active = alerts.alerts(place, now)
                store.prefs.edit().putString(key, JSONArray(active.map(::writeAlert)).toString())
                    .putLong("$key:updated", now.toEpochMilli()).apply()
                AlertReading(active, true, now.toEpochMilli())
            }
        }.getOrElse { cached }
    }

    fun compare(place: Place, live: Boolean, first: WeatherChoice, second: WeatherChoice, start: Instant,
        duration: Duration, cachedOnly: Boolean = false): WeatherComparison {
        require(first != second && first.eligible(place) && second.eligible(place))
        fun comparisonSnapshot(choice: WeatherChoice): WeatherSnapshot =
            if (cachedOnly) stored(place, live, choice) else fetch(place, live, choice, false)
        val a = comparisonSnapshot(first)
        val b = comparisonSnapshot(second)
        check(a.available && b.available) { "Both selected sources need a cached forecast." }
        val firstRoot = JSONObject(a.cached.json)
        val secondRoot = JSONObject(b.cached.json)
        val now = System.currentTimeMillis()
        fun metadata(snapshot: WeatherSnapshot, root: JSONObject) = ComparisonSource(
            snapshot.cached.updated.takeIf { it > 0 }?.let(Instant::ofEpochMilli),
            parseInstant(root.optString("wc_issued")), !snapshot.fresh(now)
        )
        return ForecastComparisonEngine.compare(
            firstRoot.hourlyForecast(a.cached.updated), secondRoot.hourlyForecast(b.cached.updated),
            start, start.plus(duration), first.sourceLabel, second.sourceLabel
        ).copy(firstSource = metadata(a, firstRoot), secondSource = metadata(b, secondRoot))
    }

    fun ensemble(place: Place): List<EnsembleRange> = once("ensemble:${place.id}") {
        val path = "https://ensemble-api.open-meteo.com/v1/ensemble?latitude=${place.lat}&longitude=${place.lon}"
        val raw = transport.get("$path&hourly=temperature_2m&models=ecmwf_ifs025_ensemble&forecast_days=2&timeformat=unixtime", WeatherVendor.OPEN_METEO)
        ensembleRanges(raw, Instant.now())
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : Any> once(key: String, action: () -> T): T {
        val candidate = FutureTask<Any> { action() }
        val task = synchronized(inFlight) { inFlight.getOrPut(key) { candidate } }
        if (task === candidate) task.run()
        return try { task.get() as T }
        catch (e: ExecutionException) { throw e.cause ?: e }
        finally { synchronized(inFlight) { if (task.isDone && inFlight[key] === task) inFlight.remove(key) } }
    }

    companion object {
        @Volatile private var instance: WeatherRepository? = null
        fun get(context: Context): WeatherRepository = instance ?: synchronized(this) {
            instance ?: WeatherRepository(PlaceStore(context.applicationContext), context.applicationContext).also { instance = it }
        }
    }
}

private fun writeAlert(alert: OfficialAlert) = JSONObject().put("id", alert.id).put("title", alert.title)
    .put("issuer", alert.issuer).put("severity", alert.severity).put("effective", alert.effective?.toString())
    .put("expires", alert.expires.toString()).put("area", alert.area).put("url", alert.url).put("instructions", alert.instructions)

internal fun cachedAlertReading(payload: String?, updated: Long, now: Instant): AlertReading {
    val source = payload?.let { runCatching { JSONArray(it) }.getOrNull() }
    val alerts = source?.objects()?.mapNotNull(::readAlert).orEmpty()
    val age = now.toEpochMilli() - updated
    val complete = source != null && source.length() == alerts.size
    val fresh = updated > 0 && age in 0 until 10 * 60 * 1000L
    return AlertReading(alerts.filter { it.expires > now }, complete && fresh, updated)
}

private fun readAlert(value: JSONObject): OfficialAlert? {
    val expires = parseInstant(value.optString("expires")) ?: return null
    return OfficialAlert(value.optString("id"), value.optString("title"), value.optString("issuer"), value.optString("severity"),
        parseInstant(value.optString("effective")), expires, value.optString("area"), value.optString("url"), value.optString("instructions"))
}

internal fun JSONObject.sourceName() = WeatherRegistry.choice(optString("wc_source"))?.sourceLabel
    ?: WeatherRegistry.best.sourceLabel

