package com.wearcast.app

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import androidx.work.*
import java.util.concurrent.TimeUnit

class WidgetRefresh(context: Context, parameters: WorkerParameters) : Worker(context, parameters) {
    override fun doWork(): Result {
        val context = applicationContext
        val manager = AppWidgetManager.getInstance(context)
        val store = PlaceStore(context)
        val requested = inputData.getInt("widget", -1)
        val ids = manager.getAppWidgetIds(ComponentName(context, WearWidget::class.java))
        val targets = mutableMapOf<Pair<String, Boolean>, Place>()
        for (id in ids) {
            if (requested >= 0 && requested != id) continue
            val config = WidgetConfig.read(store.prefs, id)
            val live = WearWidget.isLive(store, config)
            val place = WearWidget.place(store, config) ?: continue
            val key = if (live) "live:"+place.id else place.id
            if (requested >= 0 || System.currentTimeMillis() - store.cache(key).updated >= WeatherService.STALE_MILLIS) {
                targets[key to live] = place
            }
        }
        for ((key, place) in targets) {
            runCatching {
                val raw = WeatherService.forecast(place.lat, place.lon)
                val air = runCatching { WeatherService.airQuality(place.lat, place.lon) }.getOrDefault(-1)
                val current = if (key.second) store.live()?.id == place.id else store.places().any { it.id == place.id }
                if (current) store.write(place, CachedWeather(raw.toString(), air.takeIf { it >= 0 } ?: store.cache(key.first).aqi, System.currentTimeMillis()), key.second)
            }
        }
        WearWidget.updateAll(context)
        return Result.success()
    }

    companion object {
        private val network = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()
        fun schedule(context: Context) {
            val work = PeriodicWorkRequestBuilder<WidgetRefresh>(3, TimeUnit.HOURS).setConstraints(network).build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("wearcast_widgets", ExistingPeriodicWorkPolicy.KEEP, work)
        }
        fun enqueue(context: Context, id: Int) {
            val work = OneTimeWorkRequestBuilder<WidgetRefresh>().setConstraints(network).setInputData(workDataOf("widget" to id)).build()
            WorkManager.getInstance(context).enqueueUniqueWork("wearcast_widget_$id", ExistingWorkPolicy.KEEP, work)
        }
        fun cancel(context: Context) = WorkManager.getInstance(context).cancelUniqueWork("wearcast_widgets")
    }
}
