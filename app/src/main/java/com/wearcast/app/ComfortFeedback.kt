package com.wearcast.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.floor

internal enum class ComfortVote(val label: String) {
    COLD("Too cold"),
    SLIGHTLY_COLD("Slightly cold"),
    COMFORTABLE("Comfortable"),
    SLIGHTLY_WARM("Slightly warm"),
    WARM("Too warm")
}

internal fun comfortContext(request: ActivityRequest, hours: List<ForecastHour>, items: List<CatalogItem>): String? {
    val apparent = hours.mapNotNull { it.apparent ?: it.temperature }.minOrNull() ?: return null
    val temperature = hours.mapNotNull { it.temperature }.minOrNull()
    val wind = hours.mapNotNull { it.gusts ?: it.wind }.maxOrNull()
    val humidity = hours.mapNotNull { it.humidity }.maxOrNull()
    val rain = hours.mapNotNull { it.rain }.maxOrNull()
    fun band(value: Double?, width: Int) = value?.let { floor(it / width).toInt().toString() } ?: "unknown"
    return listOf(request.profile.name, request.variant, request.exertion.name,
        (request.duration.toMinutes() / 60).toString(), request.sensitivity.toString(),
        band(apparent, 5), band(temperature, 5), band(wind, 15), band(humidity, 25), band(rain, 40),
        items.map(CatalogItem::id).sorted().joinToString(",")).joinToString("|")
}

internal class ComfortHistory(context: Context, private val profile: String) {
    private val prefs = context.getSharedPreferences("comfortFeedback", Context.MODE_PRIVATE)
    private val enabledKey = "$profile.enabled"
    private val historyKey = "$profile.history"

    var enabled: Boolean
        get() = prefs.getBoolean(enabledKey, false)
        set(value) { prefs.edit().putBoolean(enabledKey, value).apply() }

    private fun entries(): List<Pair<String, ComfortVote>> = runCatching {
        val array = JSONArray(prefs.getString(historyKey, "[]"))
        (0 until array.length()).map {
            val record = array.getJSONObject(it)
            record.getString("conditions") to ComfortVote.valueOf(record.getString("vote"))
        }
    }.getOrDefault(emptyList())

    fun count() = entries().size

    fun voteCounts(): Map<ComfortVote, Int> = entries().groupingBy { it.second }.eachCount()

    fun record(conditions: String, vote: ComfortVote) {
        if (!enabled) return
        val records = (entries() + (conditions to vote)).takeLast(60)
        prefs.edit().putString(historyKey, JSONArray(records.map { (key, value) ->
            JSONObject().put("conditions", key).put("vote", value.name)
        }).toString()).apply()
    }

    fun suggestion(conditions: String): ComfortVote? =
        if (enabled) comfortSuggestion(entries().filter { it.first == conditions }.takeLast(5).map { it.second })
        else null

    fun reset() { prefs.edit().remove(historyKey).apply() }
    fun removeProfile() { prefs.edit().remove(historyKey).remove(enabledKey).apply() }
}

internal fun comfortSuggestion(votes: List<ComfortVote>): ComfortVote? {
    val cold = votes.count { it == ComfortVote.COLD || it == ComfortVote.SLIGHTLY_COLD }
    val warm = votes.count { it == ComfortVote.WARM || it == ComfortVote.SLIGHTLY_WARM }
    return when {
        cold >= 3 && cold * 2 > votes.size -> ComfortVote.COLD
        warm >= 3 && warm * 2 > votes.size -> ComfortVote.WARM
        else -> null
    }
}
