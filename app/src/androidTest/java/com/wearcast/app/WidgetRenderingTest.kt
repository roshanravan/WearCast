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
    fun restoredWidgetIdsKeepIndependentLocationUnitsAndAppearance() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefs = context.getSharedPreferences("widget-restore-instrumentation", 0)
        try {
            val original = WidgetConfig.read(prefs, 101)
            val first = original.copy(location = "first-city", layout = WidgetLayout.MINIMAL, fahrenheit = false)
            val second = original.copy(location = "second-city", layout = WidgetLayout.HIKING, fg = Color.YELLOW, font = 19f)
            first.save(prefs, 101)
            second.save(prefs, 102)
            original.save(prefs, 200)

            WidgetConfig.restore(prefs, intArrayOf(101, 102, 203), intArrayOf(102, 103, 204))

            assertEquals(first, WidgetConfig.read(prefs, 102))
            assertEquals(second, WidgetConfig.read(prefs, 103))
            assertEquals(original, WidgetConfig.read(prefs, 200))
            assertTrue(prefs.all.keys.none { it.startsWith("widget:101:") || it.startsWith("widget:204:") })
        } finally {
            context.deleteSharedPreferences("widget-restore-instrumentation")
        }
    }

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
                val density = context.resources.displayMetrics.density
                view.measure(View.MeasureSpec.makeMeasureSpec((250 * density).toInt(), View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec((116 * density).toInt(), View.MeasureSpec.EXACTLY))
                view.layout(0, 0, view.measuredWidth, view.measuredHeight)
                val text = view.findViewById<TextView>(R.id.widget_text)
                assertEquals(Color.YELLOW, text.currentTextColor)
                assertTrue(text.text.toString(), text.text.contains(place.name))
                assertTrue(text.text.toString(), text.text.contains("50"))
                if (layout == WidgetLayout.DASHBOARD) assertTrue(text.text.toString(), text.text.contains("10 mph"))
                for (id in listOf(R.id.widget_refresh, R.id.widget_settings)) {
                    val action = view.findViewById<View>(id)
                    assertNotNull(action)
                    assertTrue("$layout action width", action.width >= (48 * density).toInt())
                    assertTrue("$layout action height", action.height >= (48 * density).toInt())
                    assertTrue("$layout action label", action.contentDescription.isNotBlank())
                }
            }
        }
    }

    @Test
    fun staleActivityWidgetRequestsRefreshBeforeShowingClothingAdvice() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val store = PlaceStore(context)
        val config = WidgetConfig.read(store.prefs, -100).copy(layout = WidgetLayout.HIKING)
        val place = Place("Fixture city", 40.7, -74.0)
        val cache = CachedWeather("""{"current":{"temperature_2m":10}}""", -1, 1)
        val views = WearWidget.views(context, store, 20_100, config, place, cache)
        instrumentation.runOnMainSync {
            val text = views.apply(context, FrameLayout(context)).findViewById<TextView>(R.id.widget_text).text
            assertTrue(text.toString(), text.contains("Stale"))
            assertTrue(text.toString(), text.contains("Refresh for clothing advice"))
        }
    }
}
