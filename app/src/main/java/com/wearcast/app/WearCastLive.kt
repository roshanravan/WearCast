package com.wearcast.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.TimePickerDialog
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.time.Instant
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.concurrent.TimeUnit
import org.json.JSONObject

private const val LIVE_CHANNEL = "wearcast_live"
private const val LIVE_ID = 61
private const val REFRESH_LIVE = "com.wearcast.app.REFRESH_LIVE"
private const val DISABLE_LIVE = "com.wearcast.app.DISABLE_LIVE"
private val refreshMinutes = listOf(15, 30, 60, 120)
private fun livePreferences(context: Context) = context.getSharedPreferences("wearcast_live", Context.MODE_PRIVATE)
private fun SharedPreferences.wantsUpdates() = getBoolean("enabled", false) || getBoolean("alerts", false) || getBoolean("env.alerts", false)

private fun notificationAllowed(context: Context) =
    Build.VERSION.SDK_INT < 33 ||
        context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

class WearCastLiveActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            REFRESH_LIVE -> WearCastLiveWorker.refresh(context, true)
            DISABLE_LIVE -> {
                livePreferences(context).edit().putBoolean("enabled", false).apply()
                WearCastLiveWorker.schedule(context)
            }
        }
    }
}

class WearCastLiveWorker(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result {
        val context = applicationContext
        val settings = livePreferences(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        if (!settings.wantsUpdates() || !notificationAllowed(context)) return Result.success()
        if (!manager.areNotificationsEnabled()) return Result.success()
        val store = PlaceStore(context)
        val target = settings.getString("city", WidgetConfig.FOLLOW_APP)
        val live = target == WidgetConfig.FOLLOW_APP && store.prefs.getString("mode", "city") == "live"
        val place = when (target) {
            WidgetConfig.FOLLOW_APP -> if (live) store.live() else store.active()
            WidgetConfig.DEFAULT -> store.default()
            else -> store.places().firstOrNull { it.id == target }
        }
        val weather = place?.let {
            val repository = WeatherRepository.get(context)
            if (inputData.getBoolean("manual",false)) {
                runCatching { repository.update(it,live,true) }.getOrElse { repository.cached(place,live) }
            } else repository.cached(it, live)
        }
        val now = Instant.now()
        val cached = weather?.cached
        val root = runCatching { JSONObject(cached?.json.orEmpty()) }.getOrNull()
        val forecast = root?.hourlyForecast(cached?.updated ?: 0)
        val reading = if (root != null && forecast != null) root.weatherForNow(forecast, now) else null
        if (place != null && reading != null && settings.getBoolean("alerts", false)) {
            val upcoming = forecast?.hours.orEmpty().filter { it.start > now && it.start <= now.plusSeconds(7200) }
            updateClothingAlerts(context, settings, manager, place, reading, now, upcoming)
        }
        if (place != null && root != null && forecast != null && settings.getBoolean("env.alerts", false)) {
            val activeAlerts = WeatherRepository.get(context).alertReading(place, fetch = false).alerts
            updateEnvironmentalAlerts(context, settings, manager, place, root, forecast, cached?.aqi ?: -1, activeAlerts, now)
        }
        if (!settings.getBoolean("enabled", false)) return Result.success()
        if (settings.getBoolean("live.quiet", false) && isWearCastQuietTime(settings, now)) {
            manager.cancel(LIVE_ID)
            return Result.success()
        }
        val useFahrenheit = when (settings.getString("units", "app")) {
            "c" -> false
            "f" -> true
            else -> store.prefs.getBoolean("fahrenheit", true)
        }
        val activity = ActivityProfile.entries.firstOrNull { it.name == settings.getString("activity", null) }
            ?: ActivityProfile.EVERYDAY
        val profile = store.prefs.getString("wardrobeProfile", WardrobeStore.DEFAULT_PROFILE) ?: WardrobeStore.DEFAULT_PROFILE
        val request = ActivityRequest(activity, sensitivity = store.prefs.getInt(temperatureSensitivityKey(profile), 0), style = store.prefs.personalStyle(profile))
        val studio = Studio.read(settings)
        val city = place?.name?.substringBefore(",").orEmpty()
        val text = if (reading != null && !reading.stale && forecast != null) {
            val catalog = MasterCatalog.get(context)
            val owned = if (studio.mode == "Custom" && studio.owned) runCatching {
                WardrobeStore(context).use { it.items(profile) }
            }.getOrDefault(emptyList()) else emptyList()
            val outfit = RecommendationEngine(catalog).recommend(request.copy(style=request.style.withWardrobe(owned, catalog.styleReference)), listOf(reading.hour))
            val aqi = freshUsAqi(cached?.aqi ?: -1, root?.optLong("wc_aqi_updated", 0) ?: 0, now)
            val h = reading.hour
            val preparation = prepareForLater(forecast, h, now, request, aqi)
            val fields = mutableMapOf<String,String>()
            outfit.items.groupBy { it.category }.forEach { (category, items) ->
                fields[garmentFields[category.ordinal]] = items.joinToString { item ->
                    if (owned.isEmpty()) outfit.label(item) else wardrobeMatch(item,owned,catalog)
                        ?.takeIf { it.exact }?.garment?.name ?: outfit.label(item)
                }
            }
            fields["Location"] = city
            fields["Weather"] = temperature(h.temperature ?: h.apparent, useFahrenheit) +
                h.apparent?.let { " · Feels ${temperature(it,useFahrenheit)}" }.orEmpty()
            val mph = store.prefs.getBoolean("wind.mph",useFahrenheit)
            h.wind?.let { fields["Wind"] = "Wind ${wind(it,mph)}" }
            h.gusts?.let { fields["Gusts"] = "Gusts ${wind(it,mph)}" }
            h.rain?.let { fields["Rain"] = "Rain ${it.toInt()}%" }
            h.humidity?.let { fields["Humidity"] = "Humidity ${it.toInt()}%" }
            h.uv?.let { fields["UV"] = "UV $it" }
            aqi?.let { fields["AQI"] = "AQI $it" }
            val envAdv = evaluateEnvironmentalAdvisory(root, forecast, cached?.aqi ?: -1, now)
            if (envAdv.severity.rank >= AdvisorySeverity.CAUTION.rank) fields["Advisory"] = envAdv.headline
            if (activity != ActivityProfile.EVERYDAY) fields["Activity"] = activity.label
            fields["Time"] = h.start.atZone(forecast.zone).format(DateTimeFormatter.ofPattern("HH:mm z"))
            fields["Source"] = weather?.choice?.sourceLabel.orEmpty()
            studio.format(fields, reading.basis.label, preparation.precautions + preparation.carry)
        } else {
            val reason = when {
                place == null -> "Choose a WearCast location"
                reading == null -> "$city · Current conditions unavailable"
                else -> "$city · Stale cached weather"
            }
            LiveText("What to Wear Now",reason,"$reason · Open WearCast and refresh.")
        }
        fun route(id: Int, name: String) = PendingIntent.getActivity(context, id,
            Intent(context, MainActivity::class.java).putExtra("liveRoute", name)
                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val open = route(LIVE_ID,"outfit")
        fun action(id: Int, action: String) = PendingIntent.getBroadcast(context, id,
            Intent(context, WearCastLiveActionReceiver::class.java).setAction(action), PendingIntent.FLAG_IMMUTABLE)
        manager.createNotificationChannel(NotificationChannel(LIVE_CHANNEL, "WearCast Live", NotificationManager.IMPORTANCE_LOW))
        val alert = Notification.Builder(context, LIVE_CHANNEL)
            .setSmallIcon(reading?.takeUnless { it.stale }?.let {
                weatherVisual(it.hour.code, it.hour.daylight).icon
            } ?: R.drawable.wc_shirt)
            .setContentTitle(text.title)
            .setContentText(text.collapsed)
            .setSubText(reading?.takeUnless { it.stale }?.basis?.label)
            .setContentIntent(open)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setOnlyAlertOnce(true)
            .setOngoing(settings.getBoolean("ongoing", true))
            .addAction(Notification.Action.Builder(null, "Refresh", action(1, REFRESH_LIVE)).build())
            .addAction(Notification.Action.Builder(null, "Open app", open).build())
            .addAction(Notification.Action.Builder(null, "Settings", route(62,"studio")).build())
        if (settings.getBoolean("expanded", true)) {
            alert.setStyle(Notification.BigTextStyle().bigText(text.expanded))
        }
        val fingerprint = listOf(text, settings.getBoolean("expanded", true), settings.getBoolean("ongoing", true)).hashCode()
        val same = manager.activeNotifications.any { it.id == LIVE_ID &&
            it.notification.extras.getInt("wearcast.payload") == fingerprint }
        if ((!same || inputData.getBoolean("test",false)) && settings.getBoolean("enabled", false)) {
            alert.addExtras(android.os.Bundle().apply { putInt("wearcast.payload",fingerprint) })
            manager.notify(LIVE_ID, alert.build())
        }
        return Result.success()
    }

    companion object {
        fun schedule(context: Context) {
            val prefs = livePreferences(context)
            val workManager = WorkManager.getInstance(context)
            if (!prefs.getBoolean("enabled", false))
                context.getSystemService(NotificationManager::class.java).cancel(LIVE_ID)
            if (!prefs.wantsUpdates()) {
                workManager.cancelUniqueWork(LIVE_CHANNEL)
                workManager.cancelUniqueWork("$LIVE_CHANNEL-now")
                return
            }
            val interval = prefs.getInt("minutes", 30).takeIf { it in refreshMinutes } ?: 30
            workManager.enqueueUniquePeriodicWork(LIVE_CHANNEL, ExistingPeriodicWorkPolicy.UPDATE,
                PeriodicWorkRequestBuilder<WearCastLiveWorker>(interval.toLong(), TimeUnit.MINUTES).build())
            refresh(context)
        }

        fun refresh(context: Context, manual: Boolean = false, test: Boolean = false) {
            if (!livePreferences(context).wantsUpdates() || !notificationAllowed(context)) return
            WorkManager.getInstance(context).enqueueUniqueWork("$LIVE_CHANNEL-now", ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<WearCastLiveWorker>().setInputData(androidx.work.workDataOf("manual" to manual, "test" to test)).build())
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WearCastLiveSettings(places: List<Place>, setup: Boolean = false) {
    val context = LocalContext.current
    val prefs = remember(context) { livePreferences(context) }
    var enabled by remember { mutableStateOf(prefs.getBoolean("enabled", false)) }
    var alerts by remember { mutableStateOf(prefs.getBoolean("alerts", false)) }
    var envAlerts by remember { mutableStateOf(prefs.getBoolean("env.alerts", false)) }
    var cooldown by remember { mutableIntStateOf(prefs.getInt("alert.cooldown", 60)) }
    var quiet by remember { mutableStateOf(prefs.getBoolean("alert.quiet", false)) }
    var liveQuiet by remember { mutableStateOf(prefs.getBoolean("live.quiet", false)) }
    var quietStart by remember { mutableIntStateOf(prefs.getInt("alert.quietStart", DEFAULT_QUIET_START)) }
    var quietEnd by remember { mutableIntStateOf(prefs.getInt("alert.quietEnd", DEFAULT_QUIET_END)) }
    var expanded by remember { mutableStateOf(prefs.getBoolean("expanded", true)) }
    var ongoing by remember { mutableStateOf(prefs.getBoolean("ongoing", true)) }
    var minutes by remember { mutableIntStateOf(prefs.getInt("minutes", 30)) }
    var city by remember { mutableStateOf(prefs.getString("city", WidgetConfig.FOLLOW_APP)) }
    var units by remember { mutableStateOf(prefs.getString("units", "app")) }
    var activity by remember {
        mutableStateOf(ActivityProfile.entries.firstOrNull { it.name == prefs.getString("activity", null) } ?: ActivityProfile.EVERYDAY)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) WearCastLiveWorker.schedule(context)
    }
    if (!setup) NotificationStudio(prefs) { WearCastLiveWorker.refresh(context) }
    Text("Uses cached advice. Refresh in the notification requests new weather. Android can delay updates or let you dismiss the notification.")
    FilterChip(enabled, {
        enabled = !enabled
        prefs.edit().putBoolean("enabled", enabled).apply()
        if (enabled && !notificationAllowed(context)) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        else WearCastLiveWorker.schedule(context)
    }, { Text("WearCast Live") })
    FilterChip(alerts, {
        alerts = !alerts
        prefs.edit().putBoolean("alerts", alerts).apply()
        if (!alerts) cancelClothingAlerts(context, prefs)
        if (alerts && !notificationAllowed(context)) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        else WearCastLiveWorker.schedule(context)
    }, { Text("Smart Clothing Alerts") })
    FilterChip(envAlerts, {
        envAlerts = !envAlerts
        prefs.edit().putBoolean("env.alerts", envAlerts).apply()
        if (!envAlerts) cancelEnvironmentalAlerts(context, prefs)
        if (envAlerts && !notificationAllowed(context)) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        else WearCastLiveWorker.schedule(context)
    }, { Text("Environmental Alerts (AQI / UV / official warnings)") })
    if ((enabled || alerts || envAlerts) && !notificationAllowed(context)) {
        Text("Notifications need permission. You can continue using WearCast without it.")
        TextButton({ permission.launch(android.Manifest.permission.POST_NOTIFICATIONS) }) { Text("Allow notifications") }
    }
    if (setup) return
    if (alerts) {
        Text("Clothing changes use cached conditions. Official weather warnings remain separate.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(30, 60, 120, 180).forEach { value ->
                FilterChip(cooldown == value, {
                    cooldown = value
                    prefs.edit().putInt("alert.cooldown", value).apply()
                }, { Text("$value min cooldown") })
            }
        }
        FilterChip(quiet, {
            quiet = !quiet
            prefs.edit().putBoolean("alert.quiet", quiet).apply()
        }, { Text("Quiet hours for clothing alerts") })
    }
    if (enabled) {
        FilterChip(liveQuiet, {
            liveQuiet = !liveQuiet
            prefs.edit().putBoolean("live.quiet", liveQuiet).apply()
            WearCastLiveWorker.refresh(context)
        }, { Text("Quiet hours for WearCast Live") })
    }
    if ((alerts && quiet) || (enabled && liveQuiet)) {
        val format = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
        fun label(minute: Int) = LocalTime.of(minute / 60, minute % 60).format(format)
        fun pick(minute: Int, change: (Int) -> Unit) {
            TimePickerDialog(context, { _, hour, part -> change(hour * 60 + part) },
                minute / 60, minute % 60, android.text.format.DateFormat.is24HourFormat(context)).show()
        }
        Text("Uses your device time. Matching start and end times disable the quiet period.")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = { pick(quietStart) {
                quietStart = it
                prefs.edit().putInt("alert.quietStart", it).apply()
                if (liveQuiet) WearCastLiveWorker.refresh(context)
            } }) { Text("Starts ${label(quietStart)}") }
            TextButton(onClick = { pick(quietEnd) {
                quietEnd = it
                prefs.edit().putInt("alert.quietEnd", it).apply()
                if (liveQuiet) WearCastLiveWorker.refresh(context)
            } }) { Text("Ends ${label(quietEnd)}") }
        }
    }
    if (enabled || alerts) {
        if (enabled) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(expanded, {
                expanded = !expanded
                prefs.edit().putBoolean("expanded", expanded).apply()
                WearCastLiveWorker.refresh(context)
            }, { Text("Expanded advice") })
            FilterChip(ongoing, {
                ongoing = !ongoing
                prefs.edit().putBoolean("ongoing", ongoing).apply()
                WearCastLiveWorker.refresh(context)
            }, { Text("Persistent where supported") })
        }
        Text("Location")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            (listOf(WidgetConfig.FOLLOW_APP to "Follow app", WidgetConfig.DEFAULT to "Default city") +
                places.map { it.id to it.name }).forEach { (key, label) ->
                FilterChip(city == key, {
                    city = key
                    prefs.edit().putString("city", key).apply()
                    WearCastLiveWorker.refresh(context)
                }, { Text(label) })
            }
        }
        Text("Units")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("app" to "Follow app", "c" to "°C", "f" to "°F").forEach { (key, label) ->
                FilterChip(units == key, {
                    units = key
                    prefs.edit().putString("units", key).apply()
                    WearCastLiveWorker.refresh(context)
                }, { Text(label) })
            }
        }
        ActivityProfileSelector(activity) {
            activity = it
            prefs.edit().putString("activity", it.name).apply()
            WearCastLiveWorker.refresh(context)
        }
        Text("Background refresh")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            refreshMinutes.forEach { value ->
                FilterChip(minutes == value, {
                    minutes = value
                    prefs.edit().putInt("minutes", value).apply()
                    WearCastLiveWorker.schedule(context)
                }, { Text("$value min") })
            }
        }
        if (enabled) Button(onClick = {
            if (!notificationAllowed(context)) permission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            else WearCastLiveWorker.refresh(context, test=true)
        }) { Text("Send test notification") }
    }
}
