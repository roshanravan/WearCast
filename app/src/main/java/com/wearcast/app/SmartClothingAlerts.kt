package com.wearcast.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import java.time.Instant
import java.time.ZoneId

private const val ALERT_CHANNEL = "wearcast_clothing_alerts"
private const val ALERT_ID = 62
internal const val DEFAULT_QUIET_START = 22 * 60
internal const val DEFAULT_QUIET_END = 7 * 60

internal fun isQuietMinute(minute: Int, start: Int, end: Int): Boolean = when {
    start == end -> false
    start < end -> minute in start until end
    else -> minute >= start || minute < end
}

internal fun isWearCastQuietTime(prefs: SharedPreferences, now: Instant): Boolean {
    val deviceTime = now.atZone(ZoneId.systemDefault())
    return isQuietMinute(deviceTime.hour * 60 + deviceTime.minute,
        prefs.getInt("alert.quietStart", DEFAULT_QUIET_START), prefs.getInt("alert.quietEnd", DEFAULT_QUIET_END))
}

internal data class ClothingAlertState(
    val thermalBand: Int?, val wet: Boolean?, val uv: Boolean?,
    val strongWind: Boolean? = null, val freezing: Boolean? = null, val rainAhead: Boolean? = null
)

internal fun clothingAlertState(hour: ForecastHour, previous: ClothingAlertState?,
                                upcoming: List<ForecastHour> = emptyList()): ClothingAlertState {
    val value = hour.apparent ?: hour.temperature
    val band = value?.let {
        when (previous?.thermalBand) {
            0 -> if (it >= 26.0) 2 else if (it >= 12.0) 1 else 0
            2 -> if (it <= 8.0) 0 else if (it <= 22.0) 1 else 2
            else -> when {
                it <= 8.0 -> 0
                it >= 26.0 -> 2
                else -> 1
            }
        }
    }
    val wet = if (hour.code != null || hour.precipitationMm != null) hour.hasPrecipitation() else null
    val uv = if (hour.daylight == false) false else hour.uv?.let { it >= if (previous?.uv == true) 2.5 else 3.0 }
    val wind = hour.peakWind()?.let { it >= if (previous?.strongWind == true) 45.0 else 50.0 }
    val freezing = listOfNotNull(hour.temperature, hour.apparent).minOrNull()?.let {
        it <= if (previous?.freezing == true) 1.0 else 0.0
    }
    val knownUpcoming = upcoming.filter { it.rain != null || it.code != null || it.precipitationMm != null }
    val rainAhead = knownUpcoming.takeIf { it.isNotEmpty() }?.any { it.hasPrecipitation() || (it.rain ?: 0.0) >= if (previous?.rainAhead == true) 30.0 else 40.0 }
    return ClothingAlertState(band, wet, uv, wind, freezing, rainAhead)
}

internal fun clothingAlertMessages(previous: ClothingAlertState, current: ClothingAlertState): List<String> = buildList {
    if (previous.wet == false && current.wet == true) add("Conditions are wetter. Consider a rain shell and waterproof footwear.")
    if (previous.rainAhead == false && current.rainAhead == true && current.wet == false)
        add("Rain is possible soon. Pack rain protection before leaving.")
    if (previous.strongWind == false && current.strongWind == true)
        add("Strong winds are indicated. Secure loose layers and reassess exposed routes.")
    val freezingNow = previous.freezing == false && current.freezing == true
    if (freezingNow) add("Freezing conditions are indicated. Add warm layers and check for slippery surfaces.")
    if (previous.uv == false && current.uv == true) add("Use sun protection outdoors, including a hat and sunglasses.")
    val before = previous.thermalBand
    val after = current.thermalBand
    if (!freezingNow && before != null && after != null && after < before) add("It feels cooler. Consider adding a layer.")
    if (before != null && after != null && after > before) add("It feels warmer. Reassess whether you need an outer layer.")
}

@Synchronized
internal fun updateClothingAlerts(context: Context, prefs: SharedPreferences, manager: NotificationManager,
                                  place: Place, reading: CurrentWeather, now: Instant,
                                  upcoming: List<ForecastHour> = emptyList()) {
    if (!prefs.getBoolean("alerts", false) || reading.stale) return
    val sameCity = prefs.getString("alert.city", null) == place.id
    fun readFlag(key: String) = prefs.getInt(key, -1).takeIf { it >= 0 }?.let { it == 1 }
    val previous = if (sameCity) ClothingAlertState(
        prefs.getInt("alert.band", -1).takeIf { it >= 0 },
        readFlag("alert.wet"), readFlag("alert.uv"), readFlag("alert.wind"), readFlag("alert.freezing"),
        readFlag("alert.rainAhead")
    ) else null
    val hour = reading.hour
    val current = clothingAlertState(hour, previous, upcoming)
    val messages = if (previous == null) emptyList() else clothingAlertMessages(previous, current)
    val last = prefs.getLong("alert.last", 0)
    val minutes = prefs.getInt("alert.cooldown", 60).coerceIn(30, 180)
    val quiet = prefs.getBoolean("alert.quiet", false) && isWearCastQuietTime(prefs, now)
    if (!quiet && messages.isNotEmpty() && now.toEpochMilli() - last < minutes * 60_000L) return
    fun encoded(value: Boolean?) = when (value) { true -> 1; false -> 0; null -> -1 }
    prefs.edit().putString("alert.city", place.id).putInt("alert.band", current.thermalBand ?: -1)
        .putInt("alert.wet", encoded(current.wet)).putInt("alert.uv", encoded(current.uv))
        .putInt("alert.wind", encoded(current.strongWind)).putInt("alert.freezing", encoded(current.freezing))
        .putInt("alert.rainAhead", encoded(current.rainAhead)).apply()
    if (quiet || messages.isEmpty() || !prefs.getBoolean("alerts", false)) return
    manager.createNotificationChannel(NotificationChannel(ALERT_CHANNEL, "Smart Clothing Alerts", NotificationManager.IMPORTANCE_LOW))
    val open = PendingIntent.getActivity(context, ALERT_ID, Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val safety = if (hour.hasThunderstorm()) listOf("Thunderstorms are indicated. Check official alerts and seek safe shelter.") else emptyList()
    val details = safety + messages
    manager.notify(ALERT_ID, Notification.Builder(context, ALERT_CHANNEL).setSmallIcon(R.drawable.wc_shirt)
        .setContentTitle("WearCast clothing change · ${place.name}")
        .setContentText(details.first()).setStyle(Notification.BigTextStyle().bigText(details.joinToString("\n")))
        .setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(open).setAutoCancel(true).build())
    prefs.edit().putLong("alert.last", now.toEpochMilli()).apply()
}

@Synchronized
internal fun cancelClothingAlerts(context: Context, prefs: SharedPreferences) {
    context.getSystemService(NotificationManager::class.java).cancel(ALERT_ID)
    prefs.edit().remove("alert.city").remove("alert.band").remove("alert.wet").remove("alert.uv")
        .remove("alert.wind").remove("alert.freezing").remove("alert.rainAhead").remove("alert.last").apply()
}
