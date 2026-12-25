package com.wearcast.app

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONArray
import org.json.JSONObject

internal enum class SettingsGroup(val label: String, val store: String) {
    CITIES("Saved cities and active location", "MainActivity"), GENERAL("Appearance, units and general settings", "MainActivity"),
    WIDGETS("Widget instance settings (matching launcher IDs)", "MainActivity"),
    AI("AI provider configuration", "wardrobeAi"), RESEARCH("Product research and fallback", "productResearch"),
    NOTIFICATIONS("Notifications", "wearcast_live"), KWGT("KWGT Studio", "kustomBridge"),
    UPDATES("Update preferences", "app_updates"), ACTIVITIES("Activity defaults", "plannerDefaults"),
    MOTORCYCLE("Motorcycle setups", "motorcycle_setups"), CREDENTIALS("API credentials", "")
}

private enum class SettingType { STRING, BOOLEAN, INT, FLOAT, SET }
private val cityKeys = setOf("mode", "activePlace", "defaultPlace")
private val generalBooleans = setOf("dynamic", "fahrenheit", "notify", "weatherFallback", "weatherAlerts", "adaptive", "wind.mph", "home.icons", "home.weatherSnapshot", "type.bold", "type.contrast", "weatherDetails.animations", "home.envAdvisory")
private val generalInts = setOf("notifyMinute", "sensitivity", "widgetBg", "widgetFg")
private val generalFloats = setOf("type.body", "type.heading", "widgetSize")
private val notificationBooleans = setOf("enabled", "alerts", "env.alerts", "alert.quiet", "live.quiet", "expanded", "ongoing", "studio.icons", "studio.compact", "studio.owned")
private val notificationInts = setOf("alert.cooldown", "alert.quietStart", "alert.quietEnd", "minutes")
private val notificationStrings = setOf("city", "units", "activity", "studio.mode", "studio.order", "studio.title")
private val researchKeys = setOf("provider", "fallbacks", "endpoint", "model.GEMINI", "model.OPENAI")
private val providerIds = setOf("OPENROUTER", "GEMINI", "GROQ", "MISTRAL", "CLAUDE", "GROK", "OPENAI", "TOGETHER", "CUSTOM", "LOCAL")
private val researchIds = setOf("OFFLINE", "DIRECT", "SEARXNG", "GEMINI", "OPENAI", "AUTO")

private fun type(group: SettingsGroup, key: String): SettingType? = when (group) {
    SettingsGroup.CITIES -> if (key in cityKeys || key == "places") SettingType.STRING else null
    SettingsGroup.GENERAL, SettingsGroup.WIDGETS -> when {
        !isExportableGeneralSetting(key) -> null
        key in generalBooleans || key.startsWith("weatherAdvanced:") || key.startsWith("weatherAirAdvanced:") || key.startsWith("personalizeWardrobe.") || key.endsWith(":f") -> SettingType.BOOLEAN
        key in generalInts || key.startsWith("weatherHeading:") || key.startsWith("sensitivity.") || key.endsWith(":bg") || key.endsWith(":fg") -> SettingType.INT
        key in generalFloats || key.endsWith(":font") -> SettingType.FLOAT
        key in setOf("home.hidden", "home.folded", "weatherDetails.collapsed") -> SettingType.SET
        else -> SettingType.STRING
    }
    SettingsGroup.AI -> when {
        !isExportableAiSetting(key) -> null
        key == "enabled" -> SettingType.BOOLEAN
        key.startsWith("limit.") -> if (key.substringAfter('.') in providerIds) SettingType.INT else null
        key.startsWith("model.") -> if (validCredentialScope(key.substringAfter('.'))) SettingType.STRING else null
        key.startsWith("provider.") -> if (key.substringAfter('.') in setOf("FREE_ONLY", "PAID_ALLOWED", "LOCAL_ONLY")) SettingType.STRING else null
        key.startsWith("endpoint.") -> if (key.substringAfter('.') in setOf("CUSTOM", "LOCAL")) SettingType.STRING else null
        else -> SettingType.STRING
    }
    SettingsGroup.RESEARCH -> if (key in researchKeys) SettingType.STRING else null
    SettingsGroup.NOTIFICATIONS -> when (key) {
        in notificationBooleans -> SettingType.BOOLEAN
        in notificationInts -> SettingType.INT
        in notificationStrings -> SettingType.STRING
        "studio.hidden" -> SettingType.SET
        else -> null
    }
    SettingsGroup.KWGT -> when (key) {
        "enabled", "auto", "weather", "clothing", "weatherDetails", "forecastImperial", "forecastIcons" -> SettingType.BOOLEAN
        "adviceMode", "activity", "city.1", "city.2", "city.3" -> SettingType.STRING
        "forecastHours" -> SettingType.INT
        else -> null
    }
    SettingsGroup.UPDATES -> when (key) {
        "notifyUpdates", "autoDownload", "mobileDownloads", "chargingOnly" -> SettingType.BOOLEAN
        "frequency", "skipTag" -> SettingType.STRING
        else -> null
    }
    SettingsGroup.ACTIVITIES -> SettingType.STRING
    SettingsGroup.MOTORCYCLE -> when {
        key == "vehicles" || key.substringAfterLast('.') in setOf("vehicle", "shield", "fairing") -> SettingType.STRING
        key.substringAfterLast('.') in setOf("speed", "heading", "rest", "luggage", "elevation") -> SettingType.INT
        key.substringAfterLast('.') in setOf("grips", "seat", "clothing") -> SettingType.BOOLEAN
        else -> null
    }
    SettingsGroup.CREDENTIALS -> null
}

private fun validatedValue(group: SettingsGroup, key: String, value: Any): Any? {
    require(key.length in 1..250 && key.none(Char::isISOControl))
    return when (type(group, key)) {
        null -> null
        SettingType.STRING -> {
            require(value is String && value.length <= 65_536 && value.none(Char::isISOControl))
            if (group == SettingsGroup.CITIES && key == "mode") require(value in setOf("city", "live"))
            if (group == SettingsGroup.GENERAL && key == "theme") require(value in setOf("system", "light", "dark", "amoled"))
            if (group == SettingsGroup.GENERAL && key == "navigation") require(value in setOf("Floating", "Classic", "Three-dot menu"))
            if (group == SettingsGroup.GENERAL && key == "weatherDetails.mode") require(value in setOf("COMPACT", "VISUAL", "PROFESSIONAL"))
            if (group == SettingsGroup.GENERAL && key.startsWith("lifestyle1.")) require(LifestyleProfile.isValidJson(value))
            if (group == SettingsGroup.ACTIVITIES) require(PlannerDefaults.decode(value) != null)
            if (group == SettingsGroup.MOTORCYCLE && key == "vehicles") {
                val names = JSONObject(value)
                require(names.length() <= 12 && names.keys().asSequence().all { id ->
                    names.get(id) is String && names.getString(id).length in 1..50
                })
            }
            if (group == SettingsGroup.AI || group == SettingsGroup.RESEARCH) {
                require(value.length <= 500)
                if (key.startsWith("endpoint.") || key == "endpoint") {
                    if (value.isNotBlank()) {
                        val url = java.net.URI(value)
                        require(url.scheme == "https" && url.host != null && url.userInfo == null && url.query == null && url.fragment == null)
                    }
                }
                if (key.startsWith("provider.") && group == SettingsGroup.AI) require(value in providerIds)
                if (key == "mode" && group == SettingsGroup.AI) require(value in setOf("FREE_ONLY", "PAID_ALLOWED", "LOCAL_ONLY"))
                if (key == "provider" && group == SettingsGroup.RESEARCH) require(value in researchIds)
                if (key == "fallbacks") require(value.split(',').filter(String::isNotBlank).all { it in researchIds && it != "AUTO" })
                if (key.startsWith("model.")) require(value.isEmpty() || Regex("[A-Za-z0-9._:/-]{1,160}").matches(value))
            }
            value
        }
        SettingType.BOOLEAN -> { require(value is Boolean); value }
        SettingType.INT -> {
            require(value is Number && value.toDouble() in Int.MIN_VALUE.toDouble()..Int.MAX_VALUE.toDouble() && value.toDouble() == value.toInt().toDouble())
            value.toInt().also {
                if (key.startsWith("limit.")) require(it in 1..999)
                if (key.startsWith("weatherHeading:")) require(it in -1..359)
                if (group == SettingsGroup.KWGT && key == "forecastHours") require(it in setOf(0, 6, 12, 24))
            }
        }
        SettingType.FLOAT -> {
            require(value is Number && value.toFloat().isFinite() && value.toFloat() in .1f..100f)
            value.toFloat()
        }
        SettingType.SET -> {
            require(value is JSONArray && value.length() <= 100)
            (0 until value.length()).map { index ->
                (value.get(index) as? String)?.also { require(it.length <= 250 && it.none(Char::isISOControl)) } ?: error("Invalid settings set")
            }.toSet()
        }
    }
}

internal class SettingsRestorePlan internal constructor(
    val groups: Map<SettingsGroup, Map<String, Any>>,
    internal val credentials: Map<String, String>
) {
    val availableGroups get() = groups.keys + if (credentials.isNotEmpty()) setOf(SettingsGroup.CREDENTIALS) else emptySet()
}

internal fun validateSettingsBackup(json: JSONObject, encrypted: Boolean, cloudSupported: Boolean = backupSupportsCloud): SettingsRestorePlan {
    require(json.getString("format") == "wearcast-settings" && json.get("schema") == 1)
    require(encrypted || !json.has("credentials"))
    val groups = linkedMapOf<SettingsGroup, MutableMap<String, Any>>()
    fun add(group: SettingsGroup, key: String, value: Any) {
        validatedValue(group, key, value)?.let { groups.getOrPut(group, ::linkedMapOf)[key] = it }
    }
    val general = json.getJSONObject("preferences")
    require(general.length() <= 2000)
    general.keys().forEach { key ->
        val group = when { key in cityKeys -> SettingsGroup.CITIES; key.startsWith("widget:") -> SettingsGroup.WIDGETS; else -> SettingsGroup.GENERAL }
        add(group, key, general.get(key))
    }
    if (json.has("savedCities")) {
        val raw = json.getJSONArray("savedCities")
        require(raw.length() <= 250)
        val places = (0 until raw.length()).map { i ->
            val row = raw.getJSONObject(i)
            val name = row.getString("name")
            val lat = row.getDouble("latitude")
            val lon = row.getDouble("longitude")
            require(name.isNotBlank() && name.length <= 250 && name.none(Char::isISOControl) && lat in -90.0..90.0 && lon in -180.0..180.0)
            val place = Place(name, lat, lon)
            require(row.getString("id") == place.id)
            place
        }
        require(places.distinctBy(Place::id).size == places.size)
        add(SettingsGroup.CITIES, "places", JSONArray(places.map { JSONObject().put("name", it.name).put("lat", it.lat).put("lon", it.lon) }).toString())
    }
    val sections = mapOf("ai" to SettingsGroup.AI, "productResearch" to SettingsGroup.RESEARCH,
        "notifications" to SettingsGroup.NOTIFICATIONS, "kwgt" to SettingsGroup.KWGT, "updates" to SettingsGroup.UPDATES,
        "activityDefaults" to SettingsGroup.ACTIVITIES, "motorcycleSetups" to SettingsGroup.MOTORCYCLE)
    for ((name, group) in sections) {
        if (!json.has(name)) continue
        val section = json.getJSONObject(name)
        require(section.length() <= 2000)
        section.keys().forEach { key ->
            val value = section.get(key)
            if (group == SettingsGroup.AI && !cloudSupported) return@forEach
            if (group == SettingsGroup.RESEARCH && !cloudSupported) {
                if (key.startsWith("model.")) return@forEach
                if (key == "provider" && value !in setOf("OFFLINE", "DIRECT", "SEARXNG")) {
                    add(group, key, "OFFLINE")
                    return@forEach
                }
                if (key == "fallbacks") return@forEach
            }
            add(group, key, value)
        }
    }
    val credentials = linkedMapOf<String, String>()
    if (encrypted && json.has("credentials")) {
        val section = json.getJSONObject("credentials")
        require(section.length() <= 100)
        section.keys().forEach { scope ->
            val key = section.get(scope)
            require(validCredentialScope(scope) && key is String && validBackupCredential(key))
            if (cloudSupported) credentials[scope] = key
        }
    }
    return SettingsRestorePlan(groups, credentials)
}

private fun SharedPreferences.Editor.write(key: String, value: Any?) {
    when (value) {
        null -> remove(key)
        is String -> putString(key, value)
        is Boolean -> putBoolean(key, value)
        is Int -> putInt(key, value)
        is Float -> putFloat(key, value)
        is Long -> putLong(key, value)
        is Set<*> -> putStringSet(key, value.filterIsInstance<String>().toSet())
        else -> error("Invalid preference value")
    }
}

internal fun restoreSettings(context: Context, plan: SettingsRestorePlan, selection: Set<SettingsGroup>, replaceCredentials: Boolean) {
    val changes = linkedMapOf<SharedPreferences, MutableMap<String, Any>>()
    for ((group, values) in plan.groups) {
        if (group !in selection) continue
        val prefs = context.getSharedPreferences(group.store, Context.MODE_PRIVATE)
        val destinationValues = if (group == SettingsGroup.GENERAL && values.containsKey("wardrobeProfile")) {
            val profiles = WardrobeStore(context).use { it.profiles().map { profile -> profile.id } }
            if (values["wardrobeProfile"] !in profiles) values - "wardrobeProfile" else values
        } else values
        changes.getOrPut(prefs, ::linkedMapOf).putAll(destinationValues)
    }
    if (SettingsGroup.CREDENTIALS in selection && backupSupportsCloud) {
        for ((scope, key) in plan.credentials) {
            val vault = WardrobeCloudKey(context, scope)
            if (vault.preferences.contains("cipher") && !replaceCredentials) continue
            changes.getOrPut(vault.preferences, ::linkedMapOf).putAll(vault.prepare(key))
        }
    }
    // All parsed values and destination credential ciphertexts have been prepared before any commit.
    val original = changes.mapValues { (prefs, values) -> prefs.all.filterKeys(values::containsKey) }
    val attempted = mutableListOf<SharedPreferences>()
    try {
        for ((prefs, values) in changes) {
            attempted += prefs
            val editor = prefs.edit()
            values.forEach(editor::write)
            check(editor.commit())
        }
    } catch (failure: Exception) {
        for (prefs in attempted.asReversed()) {
            val editor = prefs.edit()
            changes.getValue(prefs).keys.forEach { key -> editor.write(key, original.getValue(prefs)[key]) }
            check(editor.commit()) { "Restore rollback failed" }
        }
        throw failure
    }
}
