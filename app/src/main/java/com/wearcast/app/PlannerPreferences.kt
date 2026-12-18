package com.wearcast.app

import android.content.Context
import org.json.JSONObject

internal val plannerDurations = listOf(30, 60, 120, 240, 480, 720, 1440)

internal data class PlannerDefaults(
    val activity: ActivityProfile, val variant: String, val exertion: Exertion, val minutes: Int
) {
    fun encode(): String = JSONObject().put("activity", activity.name).put("variant", variant)
        .put("exertion", exertion.name).put("minutes", minutes).toString()

    companion object {
        fun decode(raw: String?): PlannerDefaults? = runCatching {
            val prefs = JSONObject(requireNotNull(raw))
            val activity = ActivityProfile.valueOf(prefs.getString("activity"))
            val variant = prefs.getString("variant")
            val minutes = prefs.getInt("minutes")
            require(variant in activity.variants && minutes in plannerDurations)
            PlannerDefaults(activity, variant, Exertion.valueOf(prefs.getString("exertion")), minutes)
        }.getOrNull()
    }
}

internal class PlannerPreferences(context: Context, private val profile: String) {
    private val preferences = context.getSharedPreferences("plannerDefaults", Context.MODE_PRIVATE)

    fun read() = PlannerDefaults.decode(preferences.getString(profile, null))
    fun save(value: PlannerDefaults) { preferences.edit().putString(profile, value.encode()).apply() }
    fun clear() { preferences.edit().remove(profile).apply() }
}

internal data class WardrobeProfileSettings(
    val sensitivity: Int,
    val personalized: Boolean,
    val planner: PlannerDefaults?,
    val style: String? = null
) {
    fun encode(): JSONObject = JSONObject()
        .put("sensitivity", sensitivity)
        .put("style1", style)
        .put("personalized", personalized)
        .put("planner", planner?.let { JSONObject(it.encode()) } ?: JSONObject.NULL)

    companion object {
        fun decode(json: JSONObject): WardrobeProfileSettings {
            val sensitivity = json.getInt("sensitivity")
            require(sensitivity in -1..1)
            val planner = if (json.isNull("planner")) null
                else requireNotNull(PlannerDefaults.decode(json.getJSONObject("planner").toString()))
            return WardrobeProfileSettings(sensitivity, json.getBoolean("personalized"), planner, if (json.isNull("style1")) null else json.getString("style1").also { require(it.length <= 65536) })
        }
    }
}
