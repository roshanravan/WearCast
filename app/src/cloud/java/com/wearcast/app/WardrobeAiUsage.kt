package com.wearcast.app

import org.json.JSONArray
import org.json.JSONObject

internal enum class WardrobeAiOutcome(val label: String) {
    SUGGESTIONS("Suggestions returned"), EMPTY("No suggestions"), FAILED("Request failed"), INTERRUPTED("Interrupted"),
    AUTHENTICATION("Key or permission rejected"), BILLING("Billing restriction"), RATE_LIMIT("Rate or quota limit"),
    QUOTA("API quota exhausted"), THROTTLED("Rate limit"),
    UNSUPPORTED("Request or model rejected"), MODEL_UNAVAILABLE("Unsupported or unavailable model/API route"), INVALID_REQUEST("Invalid request"),
    RESPONSE("Invalid response"), NETWORK("Connection failed")
}

internal class WardrobeAiRequestException(
    val outcome: WardrobeAiOutcome,
    message: String,
    val httpStatus: Int? = null
) : IllegalStateException(message)

internal fun wardrobeHttpFailure(provider: String, status: Int, body: JSONObject? = null): WardrobeAiRequestException {
    // Only structured provider codes and quota identifiers affect classification. Never retain or display error bodies or messages.
    val error = body?.optJSONObject("error")
    val details = error?.optJSONArray("details") ?: JSONArray()
    val codes = buildSet {
        error?.optString("code")?.let(::add)
        error?.optString("type")?.let(::add)
        for (index in 0 until details.length()) {
            val detail = details.optJSONObject(index) ?: continue
            if (detail.optString("@type") == "type.googleapis.com/google.rpc.ErrorInfo") add(detail.optString("reason"))
        }
    }
    val quotaIds = buildList {
        for (index in 0 until details.length()) {
            val detail = details.optJSONObject(index) ?: continue
            if (detail.optString("@type") != "type.googleapis.com/google.rpc.QuotaFailure") continue
            val violations = detail.optJSONArray("violations") ?: continue
            for (entry in 0 until violations.length()) violations.optJSONObject(entry)?.optString("quotaId")?.let(::add)
        }
    }
    val outcome = when {
        codes.any { it in setOf("billing_not_enabled", "billing_hard_limit_reached", "BILLING_DISABLED", "BILLING_NOT_ENABLED") } || status == 402 -> WardrobeAiOutcome.BILLING
        codes.any { it in setOf("invalid_api_key", "API_KEY_INVALID", "API_KEY_SERVICE_BLOCKED") } || status in setOf(401, 403) -> WardrobeAiOutcome.AUTHENTICATION
        codes.any { it in setOf("model_not_found", "unsupported_model", "model_deprecated", "MODEL_NOT_FOUND", "MODEL_DEPRECATED") } || status == 404 -> WardrobeAiOutcome.MODEL_UNAVAILABLE
        codes.any { it in setOf("insufficient_quota", "quota_exceeded", "QUOTA_EXCEEDED") } || quotaIds.any { it.contains("PerDay", true) || it.contains("PerMonth", true) } -> WardrobeAiOutcome.QUOTA
        codes.any { it in setOf("rate_limit_exceeded", "RATE_LIMIT_EXCEEDED") } || quotaIds.any { it.contains("PerMinute", true) || it.contains("PerSecond", true) } -> WardrobeAiOutcome.THROTTLED
        status == 429 -> WardrobeAiOutcome.RATE_LIMIT
        status in setOf(400, 415, 422) -> WardrobeAiOutcome.INVALID_REQUEST
        else -> WardrobeAiOutcome.FAILED
    }
    val explanation = when (outcome) {
        WardrobeAiOutcome.AUTHENTICATION -> "rejected this key or its permissions."
        WardrobeAiOutcome.BILLING -> "reported a billing restriction. Check your own API project billing settings."
        WardrobeAiOutcome.QUOTA -> "reported exhausted API quota. Check the project's model and tool limits."
        WardrobeAiOutcome.THROTTLED -> "reported a request rate limit. Wait before making another request."
        WardrobeAiOutcome.RATE_LIMIT -> "reported a rate or quota limit without distinguishing which. Check project usage and billing."
        WardrobeAiOutcome.MODEL_UNAVAILABLE -> "could not use the requested model or API route. Check current model availability, deprecation and account access."
        WardrobeAiOutcome.INVALID_REQUEST -> "rejected the request format. Check the model's supported inputs and output format."
        else -> "did not return a compatible response. Try offline SmartScan."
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
