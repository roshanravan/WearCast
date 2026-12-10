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
