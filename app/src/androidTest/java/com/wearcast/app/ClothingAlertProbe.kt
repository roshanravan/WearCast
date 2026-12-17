package com.wearcast.app

import android.app.Notification
import android.app.NotificationManager
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

class ClothingAlertProbe {
    @Test fun quietHoursSuppressDeliveryAndAdvanceTheBaseline() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        assumeTrue(InstrumentationRegistry.getArguments().getString("clothingAlerts") == "fixture")
        val context = instrumentation.targetContext
        check(android.os.Build.HARDWARE in setOf("ranchu", "goldfish"))
        val manager = context.getSystemService(NotificationManager::class.java)
        check(manager.areNotificationsEnabled()) { "Enable notification permission on the isolated fixture." }
        val prefs = context.getSharedPreferences("clothing-alert-probe", 0)
        val place = Place("Fixture city", 40.7, -74.0)
        val zone = ZoneId.systemDefault()
        val night = LocalDate.of(2026, 1, 12).atTime(LocalTime.of(23, 0)).atZone(zone).toInstant()
        fun reading(temp: Double) = CurrentWeather(ForecastHour(night, temp, temp, null, null, code = 0),
            CurrentWeatherBasis.HOURLY, false)
        fun notifications() = manager.activeNotifications.filter { it.notification.channelId == "wearcast_clothing_alerts" }
        try {
            cancelClothingAlerts(context, prefs)
            prefs.edit().putBoolean("alerts", true).putBoolean("alert.quiet", true).commit()
            updateClothingAlerts(context, prefs, manager, place, reading(5.0), night)
            updateClothingAlerts(context, prefs, manager, place, reading(27.0), night.plusSeconds(60))
            assertEquals(2, prefs.getInt("alert.band", -1))
            assertTrue(notifications().isEmpty())

            val morning = night.plusSeconds(9 * 3600)
            updateClothingAlerts(context, prefs, manager, place, reading(27.0), morning)
            assertTrue(notifications().isEmpty())
            updateClothingAlerts(context, prefs, manager, place, reading(5.0), morning.plusSeconds(60))
            val posted = checkNotNull((1..40).firstNotNullOfOrNull {
                notifications().singleOrNull()?.notification ?: run {
                    // The notification service posts asynchronously on older Android versions.
                    Thread.sleep(50)
                    null
                }
            }) { "The clothing alert was not delivered within two seconds." }
            assertEquals(Notification.VISIBILITY_PRIVATE, posted.visibility)
            assertTrue(posted.extras.getCharSequence(Notification.EXTRA_TEXT).toString().contains("cooler"))
            updateClothingAlerts(context, prefs, manager, place, reading(27.0), morning.plusSeconds(120))
            assertEquals(0, prefs.getInt("alert.band", -1))
        } finally {
            cancelClothingAlerts(context, prefs)
            context.deleteSharedPreferences("clothing-alert-probe")
        }
    }
}
