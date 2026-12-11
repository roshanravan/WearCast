package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject

internal enum class WardrobeAiOutcome(val label: String) {
    SUGGESTIONS("Suggestions returned"), EMPTY("No suggestions"), FAILED("Request failed"), INTERRUPTED("Interrupted")
}

internal data class WardrobeAiUsage(
    val time: Long,
    val provider: WardrobeAiProvider,
    val mode: WardrobeAiMode,
    val outcome: WardrobeAiOutcome
)

internal const val AI_USAGE_HISTORY_KEY = "usageHistory"
private const val AI_USAGE_HISTORY_LIMIT = 20

internal fun readWardrobeAiUsage(encoded: String?): List<WardrobeAiUsage> {
    val list = runCatching { JSONArray(encoded ?: "[]") }.getOrElse { return emptyList() }
    return (0 until minOf(AI_USAGE_HISTORY_LIMIT, list.length())).mapNotNull { index ->
        val row = list.optJSONObject(index) ?: return@mapNotNull null
        runCatching {
            WardrobeAiUsage(
                row.getLong("time").also { require(it > 0) },
                WardrobeAiProvider.valueOf(row.getString("provider")),
                WardrobeAiMode.valueOf(row.getString("mode")),
                WardrobeAiOutcome.valueOf(row.getString("outcome"))
            )
        }.getOrNull()
    }
}

internal fun appendWardrobeAiUsage(encoded: String?, entry: WardrobeAiUsage): String =
    JSONArray((listOf(entry) + readWardrobeAiUsage(encoded)).take(AI_USAGE_HISTORY_LIMIT).map {
        JSONObject().put("time", it.time).put("provider", it.provider.name)
            .put("mode", it.mode.name).put("outcome", it.outcome.name)
    }).toString()
