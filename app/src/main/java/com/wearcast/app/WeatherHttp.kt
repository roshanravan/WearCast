package com.wearcast.app

import java.net.HttpURLConnection
import java.net.URL
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.Semaphore
import org.json.JSONObject

internal fun retryAfterMillis(value: String?, now: Long): Long? {
    val raw = value?.trim().orEmpty()
    raw.toLongOrNull()?.takeIf { it >= 0 }?.let { return it.coerceAtMost(604800) * 1000 }
    return runCatching {
        (ZonedDateTime.parse(raw, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant().toEpochMilli() - now)
            .coerceIn(0, 604800000)
    }.getOrNull()
}

class WeatherHttp {
    private data class Cache(val body: String, val etag: String?, val modified: String?, val expires: Long)
    private data class Budget(var hour: Long = -1, var day: Long = -1, var hourly: Int = 0, var daily: Int = 0,
        var failures: Int = 0, var retryAt: Long = 0)
    private val cache = LinkedHashMap<String, Cache>(16, 0.75f, true)
    private val budgets = WeatherVendor.entries.associateWith { Budget() }
    private val permits = Semaphore(2, true)

    fun get(url: String, vendor: WeatherVendor, force: Boolean = false): JSONObject {
        val endpoint = URL(url)
        require(endpoint.protocol == "https" && when (vendor) {
            WeatherVendor.NWS -> endpoint.host == "api.weather.gov"
            WeatherVendor.OPEN_METEO -> endpoint.host in setOf("api.open-meteo.com", "air-quality-api.open-meteo.com", "ensemble-api.open-meteo.com")
        })
        val old = synchronized(this) { cache[url] }
        val now = System.currentTimeMillis()
        if (!force && old != null && old.expires > now) return JSONObject(old.body)
        permits.acquire()
        try {
            reserve(vendor, System.currentTimeMillis())
            val connection = endpoint.openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10000
                connection.readTimeout = 12000
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.setRequestProperty("User-Agent", "WearCast/1.4.0 (https://github.com/roshanravan/WearCast/issues)")
                connection.setRequestProperty("Accept", if (vendor == WeatherVendor.NWS) "application/geo+json" else "application/json")
                old?.etag?.let { connection.setRequestProperty("If-None-Match", it) }
                old?.modified?.let { connection.setRequestProperty("If-Modified-Since", it) }
                val status = connection.responseCode
                if (status == 429 || status >= 500) {
                    backoff(vendor, connection.getHeaderField("Retry-After"))
                    error("Weather service temporarily unavailable ($status)")
                }
                val body = when {
                    status == 304 && old != null -> old.body
                    status in 200..299 -> connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                        val output = StringBuilder()
                        val buf = CharArray(8192)
                        while (true) {
                            val count = reader.read(buf)
                            if (count < 0) break
                            require(output.length + count <= 2_000_000) { "Weather response too large" }
                            output.append(buf, 0, count)
                        }
                        output.toString()
                    }
                    else -> error("Weather service returned $status")
                }
                val payload = JSONObject(body)
                val cacheControl = connection.getHeaderField("Cache-Control").orEmpty()
                val maxAge = Regex("(?:^|,)\\s*max-age=(\\d+)", RegexOption.IGNORE_CASE)
                    .find(cacheControl)?.groupValues?.get(1)?.toLongOrNull()?.coerceIn(0, 86400) ?: 0
                val expiresAt = if (cacheControl.contains("no-cache", true)) 0 else System.currentTimeMillis() + maxAge * 1000
                synchronized(this) {
                    budgets.getValue(vendor).apply { failures = 0; retryAt = 0 }
                    if (!cacheControl.contains("no-store", true)) {
                        cache[url] = Cache(body, connection.getHeaderField("ETag") ?: old?.etag,
                            connection.getHeaderField("Last-Modified") ?: old?.modified, expiresAt)
                        if (cache.size > 30) cache.remove(cache.keys.first())
                    }
                }
                return payload
            } catch (e: java.io.IOException) {
                backoff(vendor, null)
                throw e
            } finally {
                connection.disconnect()
            }
        } finally {
            permits.release()
        }
    }

    @Synchronized private fun reserve(vendor: WeatherVendor, now: Long) {
        val budget = budgets.getValue(vendor)
        check(now >= budget.retryAt) { "Provider cooldown is active" }
        val hour = now / 3600000
        val day = now / 86400000
        if (hour != budget.hour) { budget.hour = hour; budget.hourly = 0 }
        if (day != budget.day) { budget.day = day; budget.daily = 0 }
        // Local conservative budgets are lower than published Open-Meteo limits.
        check(budget.hourly < 36 && budget.daily < 160) { "Local weather request budget reached" }
        budget.hourly++
        budget.daily++
    }

    @Synchronized private fun backoff(vendor: WeatherVendor, header: String?) {
        val value = budgets.getValue(vendor)
        value.failures = (value.failures + 1).coerceAtMost(6)
        val now = System.currentTimeMillis()
        value.retryAt = now + maxOf(15000L shl (value.failures - 1), retryAfterMillis(header, now) ?: 0)
    }

    @Synchronized fun requestsToday(vendor: WeatherVendor): Int {
        val budget = budgets.getValue(vendor)
        return budget.daily.takeIf { budget.day == System.currentTimeMillis() / 86400000 } ?: 0
    }
}

