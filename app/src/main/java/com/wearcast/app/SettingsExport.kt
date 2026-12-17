package com.wearcast.app

import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

private val mainSettings = setOf(
    "mode", "activePlace", "defaultPlace", "theme", "dynamic", "fahrenheit", "displayMode",
    "notify", "notifyMinute", "weatherPreference", "weatherFallback", "weatherAlerts", "sensitivity", "todayActivity", "wardrobeProfile", "widgetBg", "widgetFg", "widgetSize",
    "navigation", "adaptive", "wind.mph", "home.mode", "home.order", "home.hidden", "home.folded", "home.icons",
    "type.family", "type.body", "type.heading", "type.bold", "type.hex", "type.contrast"
)

private val widgetSetting = Regex("widget:[0-9]+:(location|activity|layout|f|detail|bg|fg|font|adviceMode)")

internal fun isExportableGeneralSetting(key: String): Boolean =
    key in mainSettings || widgetSetting.matches(key) || key.startsWith("personalizeWardrobe.") ||
        key.startsWith("sensitivity.") || key.startsWith("weatherPreference:")

internal fun isExportableAiSetting(key: String): Boolean =
    key == "enabled" || key == "mode" || key.startsWith("model.") || key.startsWith("provider.") ||
        key.startsWith("endpoint.") || key.startsWith("limit.")

private fun settingsExport(context: Context): JSONObject {
    fun section(name: String, keep: (String) -> Boolean) = JSONObject(
        context.getSharedPreferences(name, Context.MODE_PRIVATE).all.filterKeys(keep)
    )

    val store = PlaceStore(context)
    val cities = JSONArray(store.places().map { place ->
        JSONObject().put("id", place.id).put("name", place.name).put("latitude", place.lat).put("longitude", place.lon)
    })
    return JSONObject().put("format", "wearcast-settings").put("schema", 1)
        .put("appVersion", BuildConfig.VERSION_NAME).put("savedCities", cities)
        .put("preferences", section("MainActivity", ::isExportableGeneralSetting))
        .put("ai", section("wardrobeAi", ::isExportableAiSetting))
        .put("notifications", section("wearcast_live") { key ->
            key in setOf("enabled", "alerts", "alert.cooldown", "alert.quiet", "live.quiet", "alert.quietStart",
                "alert.quietEnd", "expanded", "ongoing", "city", "units", "activity", "minutes",
                "studio.mode", "studio.icons", "studio.order", "studio.hidden", "studio.title", "studio.compact", "studio.owned")
        })
        .put("kwgt", section("kustomBridge") { key ->
            key in setOf("enabled", "auto", "weather", "clothing", "adviceMode", "activity", "city.1", "city.2")
        })
        .put("updates", section("app_updates") { key ->
            key in setOf("frequency", "notifyUpdates", "autoDownload", "mobileDownloads", "chargingOnly", "skipTag")
        })
        .put("activityDefaults", section("plannerDefaults") { true })
        .put("motorcycleSetups", section("motorcycle_setups") { true })
}

@Composable
internal fun SettingsExport() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var status by rememberSaveable { mutableStateOf("") }
    var writing by remember { mutableStateOf(false) }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            writing = true
            scope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        val contents = settingsExport(context).toString(2)
                        val output = context.contentResolver.openOutputStream(uri, "wt")
                            ?: throw java.io.IOException("Could not open the selected document")
                        output.bufferedWriter(Charsets.UTF_8).use { it.write(contents) }
                    }
                    status = "Settings exported."
                } catch (_: java.io.IOException) {
                    status = "Could not write the settings file."
                } catch (_: SecurityException) {
                    status = "WearCast could not access the selected file."
                } finally {
                    writing = false
                }
            }
        }
    }
    Text("Export saved settings, cities, appearance and AI provider configuration as JSON. The file can contain private locations and server addresses. API keys stay on this device.")
    OutlinedButton(onClick = { save.launch("WearCast-settings.json") }, enabled = !writing) {
        Text("Export settings")
    }
    if (status.isNotEmpty()) Text(status)
}
