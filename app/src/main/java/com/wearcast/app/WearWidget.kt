package com.wearcast.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.TypedValue
import android.widget.RemoteViews
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import org.json.JSONObject

class WearWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        updateWidgets(context, manager, ids)
        WidgetRefresh.schedule(context)
    }

    override fun onDisabled(context: Context) { WidgetRefresh.cancel(context) }

    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        WidgetConfig.restore(PlaceStore(context).prefs, oldWidgetIds, newWidgetIds)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val prefs = PlaceStore(context).prefs
        val editor = prefs.edit()
        for (id in ids) prefs.all.keys.filter { it.startsWith("widget:$id:") }.forEach(editor::remove)
        editor.apply()
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, WearWidget::class.java))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        } else if (intent.action == REFRESH) {
            val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1)
            val manager = AppWidgetManager.getInstance(context)
            if (id in manager.getAppWidgetIds(ComponentName(context, WearWidget::class.java))) WidgetRefresh.enqueue(context, id)
        } else super.onReceive(context, intent)
    }

    companion object {
        private const val REFRESH = "com.wearcast.app.REFRESH_WIDGET"
        private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

        fun place(store: PlaceStore, config: WidgetConfig): Place? = when (config.location) {
            WidgetConfig.LIVE -> store.live()
            WidgetConfig.FOLLOW_APP -> if (isLive(store, config)) store.live() else store.active()
            WidgetConfig.DEFAULT -> store.default()
            else -> store.places().firstOrNull { it.id == config.location }
        }

        fun isLive(store: PlaceStore, config: WidgetConfig) =
            config.location == WidgetConfig.LIVE ||
                config.location == WidgetConfig.FOLLOW_APP && store.prefs.getString("mode", "city") == "live"

        fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            updateWidgets(context, manager, manager.getAppWidgetIds(ComponentName(context, WearWidget::class.java)))
        }

        fun update(context: Context, manager: AppWidgetManager, id: Int) {
            updateWidgets(context, manager, intArrayOf(id))
        }

        private fun updateWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            val store = PlaceStore(context)
            val caches = mutableMapOf<Pair<String, Boolean>, CachedWeather>()
            for (id in ids) {
                val config = WidgetConfig.read(store.prefs, id)
                val place = place(store, config)
                val live = isLive(store, config)
                val cache = place?.let {
                    caches.getOrPut(it.id to live) { WeatherRepository.get(context).cached(it, live).cached }
                }
                manager.updateAppWidget(id, views(context, store, id, config, place, cache))
            }
        }

        internal fun views(context: Context, store: PlaceStore, id: Int, config: WidgetConfig,
            place: Place?, cache: CachedWeather?): RemoteViews {
            val layout = when (config.layout) {
                WidgetLayout.LEGACY -> R.layout.wear_widget
                WidgetLayout.MINIMAL -> R.layout.wear_widget_minimal
                WidgetLayout.LAYERS -> R.layout.wear_widget_layers
                WidgetLayout.PLANNER -> R.layout.wear_widget_planner
                WidgetLayout.DASHBOARD -> R.layout.wear_widget_dashboard
                WidgetLayout.AMOLED -> R.layout.wear_widget_amoled
                WidgetLayout.TRANSPARENT -> R.layout.wear_widget_transparent
                WidgetLayout.CYCLING -> R.layout.wear_widget_cycling
                WidgetLayout.HIKING -> R.layout.wear_widget_hiking
                in weatherWidgetFields.keys -> R.layout.wear_widget_dashboard
                else -> R.layout.wear_widget_dashboard
            }
            val views = RemoteViews(context.packageName, layout)
            views.setInt(R.id.widget_root, "setBackgroundColor", config.bg)
            views.setTextColor(R.id.widget_text, config.fg)
            listOf(R.id.widget_refresh, R.id.widget_settings).forEach { views.setInt(it, "setColorFilter", config.fg) }
            views.setTextViewTextSize(R.id.widget_text, TypedValue.COMPLEX_UNIT_SP, config.font)
            if (config.layout == WidgetLayout.DASHBOARD) views.setViewVisibility(R.id.widget_condition, android.view.View.GONE)
            views.setTextViewText(R.id.widget_text, render(context, store, config, place, cache) { visual ->
                views.setImageViewResource(R.id.widget_condition, visual.icon)
                views.setInt(R.id.widget_condition, "setColorFilter", config.fg)
                views.setContentDescription(R.id.widget_condition, visual.label)
                views.setViewVisibility(R.id.widget_condition, android.view.View.VISIBLE)
            })
            fun Intent.forWidget() = putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            views.setOnClickPendingIntent(R.id.widget_text, PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP).forWidget(), FLAGS))
            views.setOnClickPendingIntent(R.id.widget_settings, PendingIntent.getActivity(context, id, Intent(context, WidgetConfiguration::class.java).forWidget(), FLAGS))
            views.setOnClickPendingIntent(R.id.widget_refresh, PendingIntent.getBroadcast(context, id, Intent(context, WearWidget::class.java).setAction(REFRESH).forWidget(), FLAGS))
            return views
        }

        internal fun previewText(context: Context, store: PlaceStore, config: WidgetConfig): String {
            val selected = place(store, config)
            val cache = selected?.let { WeatherRepository.get(context).cached(it, isLive(store, config)).cached }
            return render(context, store, config, selected, cache)
        }

        private fun render(context: Context, store: PlaceStore, config: WidgetConfig, place: Place?, cache: CachedWeather?,
                           onVisual: (WeatherVisual) -> Unit = {}): String {
            if (place == null) return "WearCast · Choose a location"
            val root = runCatching { JSONObject(cache?.json.orEmpty()) }.getOrNull()
                ?: return "${place.name}\nForecast unavailable"
            val now = Instant.now()
            val forecast = root.hourlyForecast(cache?.updated ?: 0)
            val current = root.optJSONObject("current")
            val adviceMode = if (config.layout in setOf(WidgetLayout.TRANSPARENT, WidgetLayout.MINIMAL, WidgetLayout.PLANNER))
                RecommendationMode.ACTIVITY_WINDOW else config.adviceMode
            val nowWeather = if (adviceMode == RecommendationMode.CURRENT_NOW) root.weatherForNow(forecast, now) else null
            val temp = temperature(if (adviceMode == RecommendationMode.CURRENT_NOW) nowWeather?.hour?.temperature
                else current?.number("temperature_2m"), config.fahrenheit)
            val feels = temperature(if (adviceMode == RecommendationMode.CURRENT_NOW) nowWeather?.hour?.apparent
                else current?.number("apparent_temperature"), config.fahrenheit)
            val windKmh = if (adviceMode == RecommendationMode.CURRENT_NOW) nowWeather?.hour?.wind
                else current?.number("wind_speed_10m")
            val time = forecast.updated?.atZone(forecast.zone)?.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
            val stale = forecast.isStale(now)
            if (config.layout == WidgetLayout.DASHBOARD && !stale) {
                val visual = if (adviceMode == RecommendationMode.CURRENT_NOW) {
                    nowWeather?.hour?.code?.let { weatherVisual(it, nowWeather.hour.daylight) }
                } else current?.number("weather_code")?.let { code ->
                    weatherVisual(code.toInt(), current.number("is_day")?.let { it == 1.0 })
                }
                if (visual != null) onVisual(visual)
            }
            val freshness = if (stale) "Stale" else "Updated"
            val source = WeatherRegistry.choice(root.optString("wc_source"))?.vendor?.label ?: WeatherVendor.OPEN_METEO.label
            val stamp = (if (time == null) "Age unknown" else "$freshness $time") + " · " + source +
                (nowWeather?.let { " · ${it.basis.label}" } ?: "")
            val name = place.name.substringBefore(",")
            if (config.layout in weatherWidgetFields.keys) {
                val reading = root.weatherForNow(forecast, now)?.hour
                val details = weatherDetailValues(root, forecast, cache?.aqi ?: -1, now)
                val visual = weatherVisual(reading?.code, reading?.daylight)
                onVisual(visual)
                val metricKeys = if (config.layout == WidgetLayout.CUSTOM_WEATHER) config.customFields else weatherWidgetFields.getValue(config.layout)
                val imperial = mapOf("dewpoint_c" to "dewpoint_f", "precip_mm" to "precip_in", "snow_depth_cm" to "snow_depth_in", "visibility_km" to "visibility_mi", "pressure_msl_hpa" to "pressure_msl_inhg")
                val metrics = metricKeys.mapNotNull { key ->
                    val displayKey = if (config.fahrenheit) imperial[key] ?: key else key
                    weatherDetailFields.firstOrNull { it.key == displayKey }?.let { "${it.label} · ${it.formatted(details)}" }
                }
                val forecastLines = if (config.layout == WidgetLayout.WEATHER_FORECAST) forecast.hours.filter { it.start >= now }.take(4).map {
                    "${it.start.atZone(forecast.zone).format(DateTimeFormatter.ofPattern("HH:mm"))} · ${temperature(it.temperature, config.fahrenheit)}"
                } else emptyList()
                return (listOf("$name · ${temperature(reading?.temperature, config.fahrenheit)}", visual.label) + metrics + forecastLines + stamp).joinToString("\n")
            }
            if (config.layout == WidgetLayout.TRANSPARENT) return "$name · $temp · $stamp"
            if (config.layout == WidgetLayout.MINIMAL) return "$name\n$temp\n$stamp"
            if (stale && config.layout != WidgetLayout.PLANNER) {
                return "$name · $temp\nFeels $feels · $stamp\nRefresh for clothing advice"
            }
            val request = ActivityRequest(config.activity, sensitivity = store.prefs.getInt("sensitivity", 0), style = store.prefs.personalStyle())
            val outfit by lazy(LazyThreadSafetyMode.NONE) {
                val hours = adviceMode.hours(forecast, nowWeather, now, request)
                if (hours.isEmpty() && adviceMode != RecommendationMode.ACTIVITY_WINDOW) Outfit(emptyList(), emptyList())
                else RecommendationEngine(MasterCatalog.get(context)).recommend(request, hours)
            }
            val layers by lazy(LazyThreadSafetyMode.NONE) {
                outfit.lines().take(when (config.detail) {
                    DisplayMode.SIMPLE -> 2
                    DisplayMode.BALANCED -> 3
                    DisplayMode.DETAILED -> 6
                })
            }
            val adviceLabel = when (adviceMode) {
                RecommendationMode.ACTIVITY_WINDOW -> null
                RecommendationMode.CURRENT_NOW -> if (nowWeather == null) "Current conditions unavailable" else adviceMode.label
                RecommendationMode.FULL_DAY -> adviceMode.label
            }
            val lines = when (config.layout) {
                WidgetLayout.PLANNER -> {
                    val date = now.atZone(forecast.zone).toLocalDate()
                    val today = forecast.byLocalDay()[date].orEmpty()
                    ClothingPeriod.entries.map { period ->
                        val value = today.filter { ClothingPeriod.at(it.start.atZone(forecast.zone).hour) == period }
                            .mapNotNull { it.apparent }.minOrNull()
                        "${period.label} · ${temperature(value, config.fahrenheit)}"
                    }
                }
                WidgetLayout.DASHBOARD -> listOf("Wind · ${windKmh?.let {
                    if (config.fahrenheit) "${(it / 1.609344).toInt()} mph" else "${it.toInt()} km/h"
                } ?: "Unavailable"}",
                    "US AQI · ${cache?.aqi?.takeIf { it >= 0 } ?: "Unavailable"}") + layers
                WidgetLayout.CYCLING, WidgetLayout.HIKING -> {
                    val window = ActivityPlanner.assess(forecast, request, now, now)
                    val gear = outfit.items.filter { it.role == EquipmentRole.ESSENTIAL }.take(2).joinToString(" · ") { it.name }
                    val cue = if (config.detail == DisplayMode.DETAILED)
                        window?.concerns?.firstOrNull() ?: window?.reasons?.firstOrNull() else null
                    val middle = (listOfNotNull(adviceLabel, gear.takeIf(String::isNotBlank), cue) +
                        if (adviceLabel == null) emptyList() else layers.take(2)).joinToString("\n")
                    return listOf("$name · ${config.activity.label} · $temp", middle, stamp)
                        .filter(String::isNotBlank).joinToString("\n")
                }
                else -> layers
            }
            val activity = if (config.activity == ActivityProfile.EVERYDAY) "" else " · ${config.activity.label}"
            return (listOfNotNull("$name$activity · $temp", "Feels $feels · $stamp", adviceLabel) + lines).joinToString("\n")
        }
    }
}


internal val weatherWidgetFields = mapOf(
    WidgetLayout.WEATHER to emptyList<String>(),
    WidgetLayout.WIND to listOf("wind_ms", "gust_ms", "wind_dir_cardinal"),
    WidgetLayout.ATMOSPHERE to listOf("pressure_msl_hpa", "dewpoint_c", "cloud_cover_pct"),
    WidgetLayout.PRECIPITATION to listOf("precip_mm", "snow_depth_cm", "visibility_km"),
    WidgetLayout.AIR to listOf("aqi_us", "aq_provider"),
    WidgetLayout.SOLAR to listOf("sunrise_local", "sunset_local", "daylight_seconds"),
    WidgetLayout.MOON to listOf("moon_phase", "moon_illumination_pct", "moonrise_local", "moonset_local"),
    WidgetLayout.WEATHER_FORECAST to emptyList(), WidgetLayout.CUSTOM_WEATHER to emptyList()
)
