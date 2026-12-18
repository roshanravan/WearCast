package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject

internal enum class WardrobeAiOutcome(val label: String) {
    SUGGESTIONS("Suggestions returned"), EMPTY("No suggestions"), FAILED("Request failed"), INTERRUPTED("Interrupted"),
    AUTHENTICATION("Key or permission rejected"), BILLING("Billing limit"), RATE_LIMIT("Rate or quota limit"),
    UNSUPPORTED("Request or model rejected"), RESPONSE("Invalid response"), NETWORK("Connection failed")
}

internal class WardrobeAiRequestException(
    val outcome: WardrobeAiOutcome,
    message: String,
    val httpStatus: Int? = null
) : IllegalStateException(message)

internal fun wardrobeHttpFailure(provider: String, status: Int): WardrobeAiRequestException {
    val (outcome, explanation) = when (status) {
        401, 403 -> WardrobeAiOutcome.AUTHENTICATION to "rejected this key or its permissions."
        402 -> WardrobeAiOutcome.BILLING to "declined the request under its billing limits."
        429 -> WardrobeAiOutcome.RATE_LIMIT to "reached a rate or quota limit. Check project usage and billing, or use offline SmartScan."
        404 -> WardrobeAiOutcome.UNSUPPORTED to "could not find the requested model or API route. Check current model availability and account access."
        400, 415, 422 -> WardrobeAiOutcome.UNSUPPORTED to "rejected the request format or model. Check image and structured output support."
        else -> WardrobeAiOutcome.FAILED to "did not return a compatible response. Try a supported model or offline SmartScan."
    }
    return WardrobeAiRequestException(outcome, "$provider (HTTP $status) $explanation", status)
}

internal data class WardrobeAiUsage(
    val time: Long,
    val provider: WardrobeAiProvider,
    val mode: WardrobeAiMode,
    val outcome: WardrobeAiOutcome,
    val httpStatus: Int? = null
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
                WardrobeAiOutcome.valueOf(row.getString("outcome")),
                row.optInt("httpStatus").takeIf { it in 100..599 }
            )
        }.getOrNull()
    }
}

internal fun appendWardrobeAiUsage(encoded: String?, entry: WardrobeAiUsage): String =
    JSONArray((listOf(entry) + readWardrobeAiUsage(encoded)).take(AI_USAGE_HISTORY_LIMIT).map {
        JSONObject().put("time", it.time).put("provider", it.provider.name)
            .put("mode", it.mode.name).put("outcome", it.outcome.name)
            .put("httpStatus", it.httpStatus)
    }).toString()
