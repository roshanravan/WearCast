package com.wearcast.app

import android.graphics.Color
import android.view.View
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import java.time.Instant
import java.time.temporal.ChronoUnit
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
        assertEquals(9, WidgetLayout.entries.count { it !in weatherWidgetFields.keys })
        for ((index, layout) in WidgetLayout.entries.filter { it !in weatherWidgetFields.keys }.withIndex()) {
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
    fun newWeatherLayoutsRenderCachedConditionsWithoutAnOutfit() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val store = PlaceStore(context)
        val now = Instant.now()
        val start = now.truncatedTo(ChronoUnit.HOURS).epochSecond
        val cache = CachedWeather("""{"timezone":"UTC","current":{"epoch_time":$start,"temperature_2m":10,"weather_code":0},"hourly":{"time":["${Instant.ofEpochSecond(start)}"],"epoch_time":[$start],"temperature_2m":[10],"dew_point_2m":[0],"wind_speed_10m":[0],"visibility":[1000]}}""", -1, now.toEpochMilli())
        val place = Place("Fixture city", 40.7, -74.0)
        assertEquals(10, weatherWidgetFields.size)
        for ((index, layout) in weatherWidgetFields.keys.withIndex()) {
            val config = WidgetConfig.read(store.prefs, -100).copy(layout = layout, fahrenheit = false)
            val views = WearWidget.views(context, store, 22_000 + index, config, place, cache)
            instrumentation.runOnMainSync {
                val text = views.apply(context, FrameLayout(context)).findViewById<TextView>(R.id.widget_text).text.toString()
                assertTrue(text, text.contains("Fixture city"))
                assertTrue(text, text.contains("10 °C"))
                assertTrue(text, !text.contains("What to Wear Now"))
            }
        }
    }

    @Test
    fun currentDashboardWidgetRendersCoveringHourInsteadOfExpiredObservation() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val store = PlaceStore(context)
        val now = Instant.now()
        val hour = now.truncatedTo(ChronoUnit.HOURS).epochSecond
        val config = WidgetConfig.read(store.prefs, -100).copy(layout = WidgetLayout.DASHBOARD,
            fahrenheit = false, adviceMode = RecommendationMode.CURRENT_NOW)
        val cache = CachedWeather("""{"timezone":"UTC",
            "current":{"epoch_time":${hour - 14400},"temperature_2m":-19,"wind_speed_10m":99},
            "hourly":{"time":["${Instant.ofEpochSecond(hour)}","${Instant.ofEpochSecond(hour + 3600)}"],
                "epoch_time":[$hour,${hour + 3600}],"temperature_2m":[12,12],"wind_speed_10m":[25,25],
                "weather_code":[48,48]}}""",
            -1, now.toEpochMilli())
        val place = Place("Fixture city", 40.7, -74.0)
        val request = ActivityRequest(config.activity, sensitivity = store.prefs.getInt("sensitivity", 0))
        val bridge = kustomValues(place, cache, { MasterCatalog.get(context) }, request,
            weather = true, clothing = true, now = now, adviceMode = config.adviceMode)
        val views = WearWidget.views(context, store, 20_101, config, place, cache)
        instrumentation.runOnMainSync {
            val rendered = views.apply(context, FrameLayout(context))
            val text = rendered.findViewById<TextView>(R.id.widget_text).text.toString()
            assertTrue(text, text.contains("12 °C"))
            assertTrue(text, text.contains("25 km/h"))
            assertTrue(text, text.contains("What to Wear Now"))
            assertEquals("12.0", bridge["temp_c"])
            assertEquals("25.0", bridge["wind_kmh"])
            assertEquals("freezing_fog", bridge["weather_icon"])
            assertEquals("Freezing fog", rendered.findViewById<View>(R.id.widget_condition).contentDescription)
            val base = checkNotNull(bridge["base"])
            assertTrue(text, base.isNotBlank() && text.contains(base))
        }
    }

    @Test
    fun thermalTerminologyMatchesActualNativeWidgetAndKustomExports() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val store = PlaceStore(context)
        val prefKey = "style1.${WardrobeStore.DEFAULT_PROFILE}"
        val previous = store.prefs.getString(prefKey, null)
        val now = Instant.now()
        val start = now.truncatedTo(ChronoUnit.HOURS).epochSecond
        val cache = CachedWeather("""{"timezone":"UTC","current":{"epoch_time":$start,"temperature_2m":-4,"apparent_temperature":-6,"weather_code":0},"hourly":{"time":["${Instant.ofEpochSecond(start)}","${Instant.ofEpochSecond(start+3600)}"],"epoch_time":[$start,${start+3600}],"temperature_2m":[-4,-4],"apparent_temperature":[-6,-6],"weather_code":[0,0]}}""",-1,now.toEpochMilli())
        val place = Place("Fixture city",40.7,-74.0)
        val config = WidgetConfig.read(store.prefs,-100).copy(layout=WidgetLayout.DASHBOARD,detail=DisplayMode.DETAILED,adviceMode=RecommendationMode.CURRENT_NOW)
        try {
            for ((presentation, label) in listOf("men" to "Long johns", "women" to "Thermal base-layer leggings", "unisex" to "Thermal base-layer bottoms")) {
                store.prefs.edit().putString(prefKey,"$presentation,strict_matching").commit()
                val request = ActivityRequest(config.activity,style=store.prefs.personalStyle())
                val bridge = kustomValues(place,cache,{ MasterCatalog.get(context) },request,true,true,now,config.adviceMode)
                assertTrue(bridge["lower"].orEmpty(),label in bridge["lower"].orEmpty())
                val views = WearWidget.views(context,store,22099,config,place,cache)
                instrumentation.runOnMainSync {
                    val text = views.apply(context,FrameLayout(context)).findViewById<TextView>(R.id.widget_text).text.toString()
                    assertTrue(text,label in text)
                    assertTrue(text,"Thermal leggings" !in text)
                }
            }
        } finally {
            store.prefs.edit().also { if (previous==null) it.remove(prefKey) else it.putString(prefKey,previous) }.commit()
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
