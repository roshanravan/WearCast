package com.wearcast.app

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.ColorUtils
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class WidgetLayout(val label: String, val size: String) {
    LEGACY("Original", "4×2"), MINIMAL("Minimal", "2×2"), LAYERS("Clothing Layers", "4×2"),
    PLANNER("Daily Planner", "4×3"), DASHBOARD("Detailed Dashboard", "4×4"), AMOLED("AMOLED", "4×2"),
    TRANSPARENT("Transparent Compact", "4×1"), CYCLING("Cycling", "4×2"), HIKING("Hiking", "4×2"),
    WEATHER("Compact Weather", "3×2"), WIND("Wind Intelligence", "4×2"), ATMOSPHERE("Atmospheric Conditions", "4×2"),
    PRECIPITATION("Rain & Snow", "4×2"), AIR("Air Quality", "3×2"), SOLAR("Sun & Daylight", "4×2"), MOON("Moon Intelligence", "4×2"), WEATHER_FORECAST("Weather Forecast", "4×3"), CUSTOM_WEATHER("Custom Weather", "4×3"), ENVIRONMENTAL("Environmental Advisory", "4×3")
}

data class WidgetConfig(
    val location: String,
    val activity: ActivityProfile,
    val layout: WidgetLayout,
    val fahrenheit: Boolean,
    val detail: DisplayMode,
    val bg: Int,
    val fg: Int,
    val font: Float,
    val adviceMode: RecommendationMode = RecommendationMode.ACTIVITY_WINDOW,
    val customFields: List<String> = defaultSnapshotChoices
) {
    fun save(prefs: SharedPreferences, id: Int) {
        write(prefs.edit(), id).apply()
    }

    private fun write(editor: SharedPreferences.Editor, id: Int): SharedPreferences.Editor {
        val key = "widget:$id:"
        return editor.putString(key+"location", location).putString(key+"activity", activity.name)
            .putString(key+"layout", layout.name).putBoolean(key+"f", fahrenheit).putString(key+"detail", detail.name)
            .putInt(key+"bg", bg).putInt(key+"fg", fg).putFloat(key+"font", font)
            .putString(key+"adviceMode", adviceMode.name).putString(key+"weatherFields", customFields.joinToString("|"))
    }

    companion object {
        const val LIVE = "live"
        const val DEFAULT = "default"
        const val FOLLOW_APP = "follow-app"

        internal fun restore(prefs: SharedPreferences, oldIds: IntArray, newIds: IntArray) {
            val pairs = oldIds.zip(newIds).filter { (old, new) ->
                old > 0 && new > 0 && old != new
            }
            val savedKeys = prefs.all.keys
            val copies = pairs.mapNotNull { (old, new) ->
                if (savedKeys.any { it.startsWith("widget:$old:") }) new to read(prefs, old) else null
            }
            if (copies.isEmpty()) return
            val editor = prefs.edit()
            for ((old, _) in pairs) savedKeys.filter { it.startsWith("widget:$old:") }.forEach(editor::remove)
            for ((new, config) in copies) config.write(editor, new)
            editor.apply()
        }

        fun read(prefs: SharedPreferences, id: Int): WidgetConfig {
            val key = "widget:$id:"
            return WidgetConfig(
                prefs.getString(key+"location", FOLLOW_APP) ?: FOLLOW_APP,
                ActivityProfile.entries.firstOrNull { it.name == prefs.getString(key+"activity", null) } ?: ActivityProfile.EVERYDAY,
                WidgetLayout.entries.firstOrNull { it.name == prefs.getString(key+"layout", null) } ?: WidgetLayout.LEGACY,
                prefs.getBoolean(key+"f", prefs.getBoolean("fahrenheit", true)),
                DisplayMode.entries.firstOrNull { it.name == prefs.getString(key+"detail", null) } ?: DisplayMode.BALANCED,
                prefs.getInt(key+"bg", prefs.getInt("widgetBg", 0xFF173B57.toInt())),
                prefs.getInt(key+"fg", prefs.getInt("widgetFg", -1)),
                prefs.getFloat(key+"font", prefs.getFloat("widgetSize", 14f)).coerceIn(10f, 24f),
                RecommendationMode.from(prefs.getString(key+"adviceMode", null)),
                prefs.getString(key+"weatherFields", null)?.split("|")?.filter { name -> snapshotMeasurements.any { it.key == name } }?.distinct()?.take(6)?.takeIf { it.isNotEmpty() } ?: defaultSnapshotChoices
            )
        }
    }
}

private val widgetDraftSaver = listSaver<WidgetConfig, Any>(
    save = { listOf(it.location, it.activity.name, it.layout.name, it.fahrenheit, it.detail.name, it.bg, it.fg, it.font, it.adviceMode.name, it.customFields.joinToString("|")) },
    restore = {
        WidgetConfig(it[0] as String, ActivityProfile.valueOf(it[1] as String), WidgetLayout.valueOf(it[2] as String),
            it[3] as Boolean, DisplayMode.valueOf(it[4] as String), it[5] as Int, it[6] as Int, it[7] as Float,
            RecommendationMode.from(it.getOrNull(8) as? String), (it.getOrNull(9) as? String)?.split("|") ?: defaultSnapshotChoices)
    }
)

class WidgetConfiguration : ComponentActivity() {
    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
        setResult(Activity.RESULT_CANCELED, result)
        val manager = AppWidgetManager.getInstance(this)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || manager.getAppWidgetInfo(id)?.provider?.packageName != packageName) {
            finish()
            return
        }
        val store = PlaceStore(this)
        val initial = WidgetConfig.read(store.prefs, id)
        val places = store.places()
        setContent {
            var config by rememberSaveable(id, stateSaver = widgetDraftSaver) { mutableStateOf(initial) }
            fun hex(value: Int) = String.format(Locale.ROOT, "%08X", value)
            var bg by rememberSaveable(id) { mutableStateOf(hex(initial.bg)) }
            var fg by rememberSaveable(id) { mutableStateOf(hex(initial.fg)) }
            fun color(value: String) = runCatching { AndroidColor.parseColor("#"+value.removePrefix("#")) }.getOrNull()
            val background = color(bg)
            val foreground = color(fg)
            val previewConfig = config.copy(font = initial.font)
            var preview by remember { mutableStateOf("WearCast") }
            LaunchedEffect(previewConfig) {
                preview = withContext(Dispatchers.IO) { WearWidget.previewText(this@WidgetConfiguration, store, previewConfig) }
            }
            WearTheme(store.prefs.getString("theme", "system") ?: "system", store.prefs.getBoolean("dynamic", false)) {
                Surface(Modifier.fillMaxSize()) {
                    Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("WearCast widget", style = MaterialTheme.typography.headlineMedium)
                        Text("Location", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            (listOf(WidgetConfig.FOLLOW_APP to "Follow app selection", WidgetConfig.DEFAULT to "Default city", WidgetConfig.LIVE to "Last known live location") +
                                places.map { it.id to it.name }).forEach { (value, label) ->
                                FilterChip(config.location == value, { config = config.copy(location = value) }, { Text(label) })
                            }
                        }
                        Text("Layout", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            WidgetLayout.entries.forEach { layout ->
                                FilterChip(config.layout == layout, {
                                    config = config.copy(layout = layout, activity = when (layout) {
                                        WidgetLayout.CYCLING -> ActivityProfile.CYCLING
                                        WidgetLayout.HIKING -> ActivityProfile.HIKING
                                        else -> config.activity
                                    })
                                    if (layout == WidgetLayout.AMOLED) { bg = "FF000000"; fg = "FFFFFFFF" }
                                    if (layout == WidgetLayout.TRANSPARENT) bg = "00000000"
                                    if (layout == WidgetLayout.LEGACY) bg = "FF173B57"
                                }, { Text("${layout.label} ${layout.size}") })
                            }
                        }
                        if (config.layout == WidgetLayout.CUSTOM_WEATHER) {
                            Text("Select up to six measurements", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                snapshotChoices.forEach { name ->
                                    val field = snapshotMeasurements.first { it.key == name }
                                    FilterChip(name in config.customFields, {
                                        val next = if (name in config.customFields) config.customFields - name else config.customFields + name
                                        if (next.size in 1..6) config = config.copy(customFields = next)
                                    }, { Text(field.label) }, enabled = name in config.customFields || config.customFields.size < 6)
                                }
                            }
                        }
                        if (config.layout !in weatherWidgetFields.keys) {
                        Text("Activity", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ActivityProfile.entries.forEach { activity ->
                                FilterChip(config.activity == activity, { config = config.copy(activity = activity) }, { Text(activity.label) }, leadingIcon = { WearIcon(activity.icon(), size = 18) })
                            }
                        }
                        }
                        if (config.layout !in setOf(WidgetLayout.TRANSPARENT, WidgetLayout.MINIMAL, WidgetLayout.PLANNER) && config.layout !in weatherWidgetFields.keys) {
                            Text("Clothing advice", style = MaterialTheme.typography.titleMedium)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RecommendationMode.entries.forEach { mode ->
                                    FilterChip(config.adviceMode == mode, { config = config.copy(adviceMode = mode) },
                                        { Text(mode.label) })
                                }
                            }
                        }
                        Text("Units and detail", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(true, false).forEach { f ->
                                FilterChip(config.fahrenheit == f, { config = config.copy(fahrenheit = f) }, { Text(if (f) "°F" else "°C") })
                            }
                            DisplayMode.entries.forEach { detail ->
                                FilterChip(config.detail == detail, { config = config.copy(detail = detail) }, { Text(detail.label) })
                            }
                        }
                        Text("Appearance", style = MaterialTheme.typography.titleMedium)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Blue" to "FF173B57", "Black" to "FF000000", "White" to "FFFFFFFF", "Clear" to "00000000")
                                .forEach { (label, value) ->
                                    FilterChip(bg == value, { bg = value }, { Text(label) }, leadingIcon = {
                                        Box(Modifier.size(16.dp).background(Color(color(value)!!), CircleShape)
                                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape))
                                    })
                                }
                        }
                        OutlinedTextField(bg, { bg = it }, label = { Text("Background RGB or ARGB") }, isError = background == null)
                        if (background != null) {
                            val alpha = AndroidColor.alpha(background)
                            Text("Background opacity · ${(alpha * 100f / 255f).roundToInt()}%")
                            Slider(alpha / 255f, { value ->
                                bg = hex((background and 0x00ffffff) or ((value * 255).roundToInt() shl 24))
                            })
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(fg == "FFFFFFFF", { fg = "FFFFFFFF" }, { Text("White text") })
                            FilterChip(fg == "FF000000", { fg = "FF000000" }, { Text("Black text") })
                        }
                        OutlinedTextField(fg, { fg = it }, label = { Text("Text RGB or ARGB") }, isError = foreground == null)
                        Text("Font size · ${config.font.toInt()} sp")
                        Slider(config.font, { config = config.copy(font = it) }, valueRange = 10f..24f)
                        Text("Preview · ${config.layout.label}", style = MaterialTheme.typography.titleMedium)
                        Surface(color = Color(background ?: initial.bg), modifier = Modifier.fillMaxWidth()) {
                            Text(preview, color = Color(foreground ?: initial.fg), fontSize = config.font.sp,
                                modifier = Modifier.padding(12.dp))
                        }
                        if (background != null && foreground != null && AndroidColor.alpha(background) == 255 &&
                            ColorUtils.calculateContrast(foreground, background) < 4.5) {
                            Text("Text may be hard to read. Choose colors with more contrast.", color = MaterialTheme.colorScheme.error)
                        } else if (background != null && AndroidColor.alpha(background) < 255) {
                            Text("Check text contrast against your launcher wallpaper.", style = MaterialTheme.typography.bodySmall)
                        }
                        TextButton(enabled = config != initial || bg != hex(initial.bg) || fg != hex(initial.fg), onClick = {
                            config = initial
                            bg = hex(initial.bg)
                            fg = hex(initial.fg)
                        }) { Text("Discard changes") }
                        Button(enabled = background != null && foreground != null, onClick = {
                            config.copy(bg = background!!, fg = foreground!!).save(store.prefs, id)
                            WearWidget.update(this@WidgetConfiguration, manager, id)
                            WidgetRefresh.schedule(this@WidgetConfiguration)
                            WidgetRefresh.enqueue(this@WidgetConfiguration, id)
                            setResult(Activity.RESULT_OK, result)
                            finish()
                        }) { Text("Save widget") }
                    }
                }
            }
        }
    }
}
