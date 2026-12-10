package com.wearcast.app

import android.graphics.Color
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetRenderingTest {
    @Test
    fun allNineLayoutsApplyRemoteViewsAndHonorSavedAppearanceAndUnits() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val store = PlaceStore(context)
        val place = Place("Fixture city", 40.7, -74.0)
        val cache = CachedWeather(
            """{"timezone":"America/New_York","current":{"temperature_2m":10,
                "apparent_temperature":8,"wind_speed_10m":16.1}}""",
            aqi = -1, updated = System.currentTimeMillis()
        )
        assertEquals(9, WidgetLayout.entries.size)
        for ((index, layout) in WidgetLayout.entries.withIndex()) {
            val config = WidgetConfig.read(store.prefs, -100).copy(
                layout = layout, fg = Color.YELLOW, bg = Color.BLACK, fahrenheit = true
            )
            val views = WearWidget.views(context, store, 20_000 + index, config, place, cache)
            instrumentation.runOnMainSync {
                val view = views.apply(context, FrameLayout(context))
                val text = view.findViewById<TextView>(R.id.widget_text)
                assertEquals(Color.YELLOW, text.currentTextColor)
                assertTrue(text.text.toString(), text.text.contains(place.name))
                assertTrue(text.text.toString(), text.text.contains("50"))
                if (layout == WidgetLayout.DASHBOARD) assertTrue(text.text.toString(), text.text.contains("10 mph"))
                assertNotNull(view.findViewById<View>(R.id.widget_refresh))
                assertNotNull(view.findViewById<View>(R.id.widget_settings))
            }
        }
    }
}
