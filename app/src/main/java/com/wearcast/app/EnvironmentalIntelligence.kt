package com.wearcast.app

import android.content.SharedPreferences
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId
import kotlin.math.floor
import kotlin.math.roundToInt

const val ENVIRONMENTAL_RULES_VERSION = "1.7.0-2026-12-25"
const val ENVIRONMENTAL_DISCLAIMER =
    "WearCast provides informational clothing, weather and environmental planning guidance based on available forecasts and public guidance. It does not provide medical advice or guarantee safety. Follow official local advisories and consult a qualified professional for individual medical concerns."

enum class MeasurementKind(val label: String) {
    OBSERVATION("Station observation"),
    FORECAST("Modeled forecast"),
    DERIVED("Derived calculation")
}

enum class AvailabilityReason(val label: String) {
    AVAILABLE("Available"),
    DISABLED("Optional data disabled"),
    STALE("Cached data is stale"),
    OUT_OF_REGION("Outside provider coverage"),
    MISSING("Unavailable in cached response"),
    UNSUPPORTED("Unsupported by selected model"),
    INVALID("Invalid or out-of-range value")
}

data class EnvironmentalMeasurement<T>(
    val fieldId: String,
    val value: T?,
    val units: String,
    val validFrom: Instant?,
    val validTo: Instant?,
    val issuedAt: Instant?,
    val fetchedAt: Instant?,
    val source: String,
    val kind: MeasurementKind,
    val indexStandard: String = "",
    val averagingPeriod: String = "",
    val availability: AvailabilityReason,
    val freshnessLabel: String,
    val geographicScope: String,
    val attribution: String
) {
    val isUsable: Boolean get() = availability == AvailabilityReason.AVAILABLE && value != null
}

enum class AqiScheme(val label: String) {
    US_EPA("US AQI (EPA / AirNow)"),
    EU_EAQI("European AQI (EEA / CAMS)")
}

enum class UsAqiCategory(
    val label: String,
    val shortLabel: String,
    val minValue: Int,
    val maxValue: Int,
    val colorHex: Long
) {
    GOOD("Good", "Good", 0, 50, 0xFF54B873),
    MODERATE("Moderate", "Moderate", 51, 100, 0xFFE0C448),
    UNHEALTHY_FOR_SENSITIVE("Unhealthy for Sensitive Groups", "Sensitive groups", 101, 150, 0xFFE69B50),
    UNHEALTHY("Unhealthy", "Unhealthy", 151, 200, 0xFFE56D60),
    VERY_UNHEALTHY("Very Unhealthy", "Very unhealthy", 201, 300, 0xFF9B78C9),
    HAZARDOUS("Hazardous", "Hazardous", 301, Int.MAX_VALUE, 0xFF9C4160);

    companion object {
        fun from(aqi: Int?): UsAqiCategory? {
            if (aqi == null || aqi < 0) return null
            return entries.firstOrNull { aqi in it.minValue..it.maxValue }
        }
    }
}

enum class EuAqiCategory(
    val label: String,
    val minValue: Double,
    val maxExclusive: Double,
    val colorHex: Long
) {
    GOOD("Good", 0.0, 20.0, 0xFF50F0E6),
    FAIR("Fair", 20.0, 40.0, 0xFF50CCAA),
    MODERATE("Moderate", 40.0, 60.0, 0xFFF0E641),
    POOR("Poor", 60.0, 80.0, 0xFFFF5050),
    VERY_POOR("Very poor", 80.0, 100.0, 0xFF960032),
    EXTREMELY_POOR("Extremely poor", 100.0, Double.POSITIVE_INFINITY, 0xFF7D2181);

    companion object {
        fun from(eaqi: Double?): EuAqiCategory? {
            if (eaqi == null || !eaqi.isFinite() || eaqi < 0.0) return null
            return entries.firstOrNull { eaqi >= it.minValue && eaqi < it.maxExclusive }
        }
    }
}

enum class DominantPollutant(val label: String, val isParticulate: Boolean, val isGas: Boolean) {
    PM2_5("PM2.5 (fine particles)", true, false),
    PM10("PM10 (coarse particles)", true, false),
    OZONE("Ozone (O₃)", false, true),
    NO2("Nitrogen dioxide (NO₂)", false, true),
    SO2("Sulphur dioxide (SO₂)", false, true),
    CO("Carbon monoxide (CO)", false, true),
    MULTIPLE("Multiple pollutants tied", false, false),
    UNKNOWN("Dominant pollutant unknown", false, false)
}

enum class UvCategory(val label: String, val colorHex: Long) {
    LOW("Low (0–2)", 0xFF78C893),
    MODERATE("Moderate (3–5)", 0xFFE7CB78),
    HIGH("High (6–7)", 0xFFEFB766),
    VERY_HIGH("Very High (8–10)", 0xFFED8373),
    EXTREME("Extreme (11+)", 0xFF9B78C9);

    companion object {
        fun from(uv: Double?): UvCategory? {
            if (uv == null || !uv.isFinite() || uv < 0.0) return null
            val rounded = uv.roundToInt()
            return when {
                rounded <= 2 -> LOW
                rounded <= 5 -> MODERATE
                rounded <= 7 -> HIGH
                rounded <= 10 -> VERY_HIGH
                else -> EXTREME
            }
        }
    }
}

enum class EnvironmentalAudience(val label: String, val summary: String, val isMinor: Boolean = false) {
    GENERAL_ADULT("General adult (default)", "Standard adult informational planning guidance"),
    INFANT_UNDER_2("Infant / toddler (under 2)", "Strict no-mask safety rule; clean indoor air priority", true),
    CHILD_TEEN("Child / teen (2–17)", "Caregiver exposure-reduction priority; no auto-assigned adult respirators", true),
    OLDER_ADULT("Older adult", "Sensitive group for particulate and ozone advisories"),
    PREGNANCY("Pregnancy", "Sensitive group guidance for fine smoke/particulate and ozone events"),
    POLLUTION_SENSITIVE("Heart / lung sensitivity", "Public EPA/EEA sensitive-group planning awareness (informational only — not medical advice or diagnosis)"),
    OUTDOOR_ATHLETE("Outdoor athlete", "High-exertion outdoor planning and timing adjustments"),
    OUTDOOR_WORKER("Outdoor worker", "Sustained outdoor exposure caveats; follow workplace safety rules"),
    CAREGIVER_FAMILY("Caregiver / family", "Household planning considering mixed-age outdoor exposure")
}

enum class AdvisorySeverity(val label: String, val rank: Int) {
    INSUFFICIENT_DATA("Insufficient data", 0),
    FAVORABLE("Favorable based on available conditions", 1),
    CAUTION("Use caution", 2),
    REDUCE_EXPOSURE("Reduce outdoor exposure or intensity", 3),
    CONSIDER_INDOORS("Consider indoors or postponement", 4),
    AVOID_OR_OFFICIAL_ALERT("Avoid dangerous activity / follow official alerts", 5)
}

data class EnvironmentalRule(
    val ruleId: String,
    val sourceName: String,
    val sourceUrl: String,
    val sourceVersion: String,
    val accessDate: String,
    val jurisdiction: String,
    val standard: String,
    val inputs: String,
    val rationale: String,
    val exclusions: String,
    val missingDataBehavior: String
)

data class PollutantReading(
    val key: String,
    val label: String,
    val value: Double?,
    val unit: String,
    val subIndexUs: Double? = null,
    val subIndexEu: Double? = null,
    val contextOnly: Boolean = false,
    val note: String = ""
)

data class EnvironmentalAdvisory(
    val severity: AdvisorySeverity,
    val headline: String,
    val summary: String,
    val usAqi: EnvironmentalMeasurement<Int>,
    val usAqiCategory: UsAqiCategory?,
    val euAqi: EnvironmentalMeasurement<Double>,
    val euAqiCategory: EuAqiCategory?,
    val dominantPollutant: DominantPollutant,
    val dominantPollutantNote: String,
    val uvCategory: UvCategory?,
    val uvValue: Double?,
    val pollenReadings: Map<String, Double>,
    val pollenStatus: String,
    val pollutants: List<PollutantReading>,
    val officialAlertsActive: Boolean,
    val officialAlertTitles: List<String>,
    val audiences: Set<EnvironmentalAudience>,
    val reasons: List<String>,
    val actions: List<String>,
    val limitations: List<String>,
    val triggeredRuleIds: List<String>,
    val sourceLinks: List<Pair<String, String>>,
    val recommendedGear: List<RecommendedGear>,
    val rulesVersion: String = ENVIRONMENTAL_RULES_VERSION,
    val disclaimer: String = ENVIRONMENTAL_DISCLAIMER
) {
    val activeAqiScheme: AqiScheme?
        get() = when {
            usAqi.isUsable -> AqiScheme.US_EPA
            euAqi.isUsable -> AqiScheme.EU_EAQI
            else -> null
        }

    val activeAqiCategoryLabel: String
        get() = when {
            usAqiCategory != null -> usAqiCategory.label + if ((usAqi.value ?: 0) > 500) " (>500)" else ""
            euAqiCategory != null -> "${euAqiCategory.label} (EU)"
            else -> "Unavailable"
        }
}

object EnvironmentalRuleCatalog {
    val rules: Map<String, EnvironmentalRule> = listOf(
        EnvironmentalRule(
            ruleId = "OFFICIAL-ALERT-OVERRIDE",
            sourceName = "NOAA National Weather Service",
            sourceUrl = "https://www.weather.gov/safety/",
            sourceVersion = "NWS Active Alerts CAP/GeoJSON",
            accessDate = "2026-12-25",
            jurisdiction = "US & supported territories",
            standard = "Official NWS Alert",
            inputs = "Active unexpired NWS alerts for point",
            rationale = "Official evacuation, shelter, severe storm, flood, extreme heat, or winter warnings outrank all clothing, gear, and lifestyle advice.",
            exclusions = "Absence of alerts does not establish safety; outside NWS coverage is labeled explicitly.",
            missingDataBehavior = "Marked unavailable or outside NWS coverage."
        ),
        EnvironmentalRule(
            ruleId = "AQ-US-EPA-2024",
            sourceName = "U.S. EPA AirNow TAD",
            sourceUrl = "https://www.airnow.gov/aqi/aqi-basics/",
            sourceVersion = "EPA-454/B-24-002 (May 2024)",
            accessDate = "2026-12-25",
            jurisdiction = "United States (US AQI scale)",
            standard = "US EPA AQI (0–500+)",
            inputs = "Provider-supplied US AQI and same-scheme pollutant subindices (modeled CAMS)",
            rationale = "Categorizes US AQI into 6 bands and pairs pollutant-specific activity guidance without conflating modeled hourly forecasts with AirNow station NowCast.",
            exclusions = "Never cross-converts US AQI with European AQI; never infers dominant pollutant from raw µg/m³ magnitudes.",
            missingDataBehavior = "Returns Unavailable/Stale without assuming favorable air quality."
        ),
        EnvironmentalRule(
            ruleId = "AQ-EU-EEA-CAMS",
            sourceName = "European Environment Agency & Open-Meteo CAMS",
            sourceUrl = "https://airindex.eea.europa.eu/",
            sourceVersion = "Open-Meteo CAMS EAQI 6-band scale",
            accessDate = "2026-12-25",
            jurisdiction = "Europe (EAQI scale)",
            standard = "European AQI (0–100+)",
            inputs = "Provider-supplied european_aqi and european_aqi_* subindices",
            rationale = "Displays European AQI on its own 6-category scale (Good/Fair/Moderate/Poor/Very poor/Extremely poor) separate from US AQI.",
            exclusions = "Provider CAMS methodology may lag latest EEA threshold revisions; never applies US categories to EU numbers.",
            missingDataBehavior = "Marked disabled or unavailable when optional CAMS details are off."
        ),
        EnvironmentalRule(
            ruleId = "AQ-PM-RESPIRATOR",
            sourceName = "CDC / NIOSH Wildfire Smoke & Community Respirators",
            sourceUrl = "https://www.cdc.gov/niosh/bulletin/2023/wildfire-smoke.html",
            sourceVersion = "NIOSH 2023 Bulletin & CDC Community Guidance",
            accessDate = "2026-12-25",
            jurisdiction = "US NIOSH / EU EN 149 educational reference",
            standard = "NIOSH N95 / P100 (FFP2/FFP3 regional reference)",
            inputs = "Verified particulate dominant pollutant (PM2.5/PM10), elevated AQI, adult audience, no overriding shelter/evacuation emergency",
            rationale = "Recommends staying indoors first and conditionally offers properly fitting NIOSH-approved N95 for unavoidable adult particulate exposure.",
            exclusions = "Strictly excluded for infants under 2, never auto-assigned to minors, never recommended for gases (O3, NO2, SO2, CO) or unknown dominant pollutant, and never substitutes for evacuation/shelter.",
            missingDataBehavior = "No respirator recommended when dominant pollutant is unknown."
        ),
        EnvironmentalRule(
            ruleId = "UV-EPA-WHO",
            sourceName = "U.S. EPA / WHO UV Index",
            sourceUrl = "https://www.epa.gov/sunsafety/learn-about-uv-index",
            sourceVersion = "Global Solar UV Index",
            accessDate = "2026-12-25",
            jurisdiction = "Global",
            standard = "UV Index 0–11+",
            inputs = "Daylight flag, actual/clear-sky UV index",
            rationale = "Maps UV 0–2 Low, 3–5 Moderate, 6–7 High, 8–10 Very High, 11+ Extreme to shade, UPF clothing, sunglasses, and broad-spectrum sunscreen guidance.",
            exclusions = "No skin-type burn-time calculations or dermatological claims.",
            missingDataBehavior = "Marked unavailable if UV is missing."
        ),
        EnvironmentalRule(
            ruleId = "POLLEN-REGIONAL",
            sourceName = "Open-Meteo CAMS European Pollen",
            sourceUrl = "https://open-meteo.com/en/docs/air-quality-api",
            sourceVersion = "CAMS European Regional Domain",
            accessDate = "2026-12-25",
            jurisdiction = "Europe (seasonal)",
            standard = "Raw pollen concentration (grains/m³)",
            inputs = "Optional CAMS alder/birch/grass/mugwort/olive/ragweed counts",
            rationale = "Displays raw species counts where regionally supplied without fabricating universal low/moderate/high thresholds.",
            exclusions = "Outside Europe or out of season, missing values never mean zero pollen.",
            missingDataBehavior = "Explicitly labeled region/season unavailable."
        ),
        EnvironmentalRule(
            ruleId = "THERMAL-WIND-PRECIP",
            sourceName = "NOAA / NWS Weather Safety",
            sourceUrl = "https://www.weather.gov/safety/",
            sourceVersion = "NWS Wind Chill & Rothfusz Heat Index",
            accessDate = "2026-12-25",
            jurisdiction = "General weather safety",
            standard = "NWS domain-valid thermal & hazard thresholds",
            inputs = "Temperature, apparent temperature, wind/gusts, precipitation, snow/ice, visibility",
            rationale = "Pairs verified thermal, wind, rain, snow/ice, and visibility conditions with practical protective gear and cautious planning.",
            exclusions = "Atmospheric pressure and model CAPE/lightning potential are context-only (no headache prediction or fake thunderstorm warnings).",
            missingDataBehavior = "Missing fields flagged explicitly without assuming favorable conditions."
        )
    ).associateBy { it.ruleId }
}

/**
 * Validated EPA-454/B-24-002 (May 2024) PM2.5 24-hour average AQI calculator.
 * ONLY call with a verified 24-hour block average concentration in µg/m³ — NEVER with an instantaneous sample.
 */
internal fun calculateEpa2024Pm25Aqi(mean24hUgM3: Double): Int? {
    if (!mean24hUgM3.isFinite() || mean24hUgM3 < 0.0) return null
    val truncated = floor(mean24hUgM3 * 10.0) / 10.0
    data class Breakpoint(val cLo: Double, val cHi: Double, val iLo: Int, val iHi: Int)
    val table = listOf(
        Breakpoint(0.0, 9.0, 0, 50),
        Breakpoint(9.1, 35.4, 51, 100),
        Breakpoint(35.5, 55.4, 101, 150),
        Breakpoint(55.5, 125.4, 151, 200),
        Breakpoint(125.5, 225.4, 201, 300),
        Breakpoint(225.5, 325.4, 301, 500)
    )
    val bp = table.firstOrNull { truncated in it.cLo..it.cHi } ?: run {
        if (truncated > 325.4) {
            // Linear extension above 500 per EPA TAD guidance (capped reasonably for display)
            val extended = 500.0 + ((truncated - 325.4) * (200.0 / 100.0))
            return extended.roundToInt().coerceAtLeast(501)
        }
        return null
    }
    val interpolated = ((bp.iHi - bp.iLo).toDouble() / (bp.cHi - bp.cLo)) * (truncated - bp.cLo) + bp.iLo
    return interpolated.roundToInt()
}

/**
 * Determines dominant pollutant ONLY from comparable same-scheme provider subindices.
 * Never ranks raw µg/m³ across different pollutants.
 */
internal fun resolveDominantPollutant(subindices: Map<DominantPollutant, Double>): Pair<DominantPollutant, String> {
    val valid = subindices.filter { (pollutant, value) ->
        pollutant !in setOf(DominantPollutant.UNKNOWN, DominantPollutant.MULTIPLE) &&
            value.isFinite() && value >= 0.0
    }
    if (valid.isEmpty()) {
        return DominantPollutant.UNKNOWN to "Provider pollutant subindices unavailable; dominant pollutant not inferred from raw concentrations."
    }
    val maxVal = valid.values.max()
    if (maxVal <= 0.0) {
        return DominantPollutant.UNKNOWN to "All reported pollutant subindices are zero."
    }
    val leaders = valid.filterValues { kotlin.math.abs(it - maxVal) < 0.5 }.keys
    return if (leaders.size == 1) {
        val winner = leaders.first()
        winner to "Highest same-scheme subindex: ${winner.label} (${maxVal.roundToInt()})."
    } else {
        DominantPollutant.MULTIPLE to "Multiple pollutants share the highest subindex (${leaders.joinToString { it.label }})."
    }
}

internal fun audiencePrefsKey(profileId: String = WardrobeStore.DEFAULT_PROFILE): String = "envAudience.$profileId"

/**
 * Audience preferences are stored locally per profile and intentionally excluded from plain settings exports,
 * default widgets, and KWGT broadcasts to preserve personal privacy.
 */
internal fun SharedPreferences.environmentalAudiences(profileId: String = WardrobeStore.DEFAULT_PROFILE): Set<EnvironmentalAudience> {
    val raw = getString(audiencePrefsKey(profileId), null).orEmpty()
    if (raw.isBlank()) return setOf(EnvironmentalAudience.GENERAL_ADULT)
    val parsed = raw.split(',').mapNotNull { token ->
        EnvironmentalAudience.entries.firstOrNull { it.name == token }
    }.toSet()
    return parsed.ifEmpty { setOf(EnvironmentalAudience.GENERAL_ADULT) }
}

internal fun SharedPreferences.saveEnvironmentalAudiences(
    profileId: String,
    audiences: Set<EnvironmentalAudience>
) {
    val normalized = audiences.ifEmpty { setOf(EnvironmentalAudience.GENERAL_ADULT) }
    val editor = edit()
    if (normalized == setOf(EnvironmentalAudience.GENERAL_ADULT)) editor.remove(audiencePrefsKey(profileId))
    else editor.putString(audiencePrefsKey(profileId), normalized.joinToString(",") { it.name })
    editor.apply()
}

internal fun evaluateEnvironmentalAdvisory(
    root: JSONObject,
    forecast: HourlyForecast,
    rawUsAqi: Int,
    now: Instant,
    alerts: List<OfficialAlert> = emptyList(),
    audiences: Set<EnvironmentalAudience> = setOf(EnvironmentalAudience.GENERAL_ADULT),
    advancedAirEnabled: Boolean = false,
    ownedWardrobe: List<WardrobeItem>? = null,
    unavoidableOutdoors: Boolean = false
): EnvironmentalAdvisory {
    val effectiveAudiences = audiences.ifEmpty { setOf(EnvironmentalAudience.GENERAL_ADULT) }
    val hasInfant = EnvironmentalAudience.INFANT_UNDER_2 in effectiveAudiences
    val hasMinor = hasInfant || EnvironmentalAudience.CHILD_TEEN in effectiveAudiences
    val hasSensitiveGeneral = effectiveAudiences.any {
        it in setOf(
            EnvironmentalAudience.INFANT_UNDER_2,
            EnvironmentalAudience.CHILD_TEEN,
            EnvironmentalAudience.OLDER_ADULT,
            EnvironmentalAudience.PREGNANCY,
            EnvironmentalAudience.POLLUTION_SENSITIVE,
            EnvironmentalAudience.CAREGIVER_FAMILY
        )
    }
    val hasActiveOutdoor = effectiveAudiences.any {
        it in setOf(EnvironmentalAudience.OUTDOOR_ATHLETE, EnvironmentalAudience.OUTDOOR_WORKER)
    }

    val currentWeather = root.weatherForNow(forecast, now)
    val currentHour = currentWeather?.hour ?: forecast.hours.firstOrNull { it.start <= now && now < it.start.plusSeconds(3600) }
    val airUpdated = root.optLong("wc_aqi_updated", 0L)
    val airSource = root.optString("wc_aqi_source", "Open-Meteo / CAMS")
    val airAge = if (airUpdated > 0L) now.toEpochMilli() - airUpdated else Long.MAX_VALUE
    val usAqiUsableValue = rawUsAqi.takeIf { it >= 0 && airUpdated > 0L && airAge in 0..WeatherService.STALE_MILLIS }
    val usAqiAvailability = when {
        rawUsAqi < 0 && airUpdated <= 0L -> AvailabilityReason.MISSING
        rawUsAqi < 0 -> AvailabilityReason.INVALID
        airUpdated <= 0L || airAge !in 0..WeatherService.STALE_MILLIS -> AvailabilityReason.STALE
        else -> AvailabilityReason.AVAILABLE
    }
    val usAqiMeasurement = EnvironmentalMeasurement(
        fieldId = "aqi_us",
        value = usAqiUsableValue,
        units = "US AQI",
        validFrom = airUpdated.takeIf { it > 0 }?.let(Instant::ofEpochMilli),
        validTo = airUpdated.takeIf { it > 0 }?.let { Instant.ofEpochMilli(it).plusSeconds(3600) },
        issuedAt = null,
        fetchedAt = airUpdated.takeIf { it > 0 }?.let(Instant::ofEpochMilli),
        source = airSource,
        kind = MeasurementKind.FORECAST,
        indexStandard = "US EPA AQI (modeled CAMS; not AirNow station NowCast)",
        averagingPeriod = "Modeled hourly CAMS stream",
        availability = usAqiAvailability,
        freshnessLabel = when (usAqiAvailability) {
            AvailabilityReason.AVAILABLE -> "Current modeled cache"
            AvailabilityReason.STALE -> "Stale cache"
            else -> usAqiAvailability.label
        },
        geographicScope = "Global modeled grid",
        attribution = "Open-Meteo / CAMS · CC BY 4.0"
    )

    val airDetails = root.optJSONObject("wc_air_details")
    val airValid = airDetails?.optLong("valid_epoch", 0L) ?: 0L
    val freshAirDetails = airDetails?.takeIf { airValid > 0L && airValid <= now.epochSecond && now.epochSecond - airValid < 10800L }
    val euAqiRaw = freshAirDetails?.number("european_aqi")?.takeIf { it >= 0.0 }
    val euAqiAvailability = when {
        !advancedAirEnabled && airDetails == null -> AvailabilityReason.DISABLED
        airDetails == null -> AvailabilityReason.MISSING
        freshAirDetails == null -> AvailabilityReason.STALE
        euAqiRaw == null -> AvailabilityReason.MISSING
        else -> AvailabilityReason.AVAILABLE
    }
    val euAqiMeasurement = EnvironmentalMeasurement(
        fieldId = "aqi_eu",
        value = euAqiRaw,
        units = "EAQI",
        validFrom = airValid.takeIf { it > 0 }?.let(Instant::ofEpochSecond),
        validTo = airValid.takeIf { it > 0 }?.let { Instant.ofEpochSecond(it + 3600) },
        issuedAt = null,
        fetchedAt = airUpdated.takeIf { it > 0 }?.let(Instant::ofEpochMilli),
        source = airSource,
        kind = MeasurementKind.FORECAST,
        indexStandard = "European AQI (Open-Meteo CAMS 6-band definition)",
        averagingPeriod = "Modeled hourly CAMS stream",
        availability = euAqiAvailability,
        freshnessLabel = if (euAqiAvailability == AvailabilityReason.AVAILABLE) "Current modeled cache" else euAqiAvailability.label,
        geographicScope = "Global / European CAMS grid",
        attribution = "Open-Meteo / CAMS · CC BY 4.0"
    )

    val usSubindices = buildMap {
        if (freshAirDetails != null) {
            freshAirDetails.number("us_aqi_pm2_5")?.let { put(DominantPollutant.PM2_5, it) }
            freshAirDetails.number("us_aqi_pm10")?.let { put(DominantPollutant.PM10, it) }
            freshAirDetails.number("us_aqi_ozone")?.let { put(DominantPollutant.OZONE, it) }
            freshAirDetails.number("us_aqi_nitrogen_dioxide")?.let { put(DominantPollutant.NO2, it) }
            freshAirDetails.number("us_aqi_sulphur_dioxide")?.let { put(DominantPollutant.SO2, it) }
            freshAirDetails.number("us_aqi_carbon_monoxide")?.let { put(DominantPollutant.CO, it) }
        }
    }
    val euSubindices = buildMap {
        if (freshAirDetails != null) {
            freshAirDetails.number("european_aqi_pm2_5")?.let { put(DominantPollutant.PM2_5, it) }
            freshAirDetails.number("european_aqi_pm10")?.let { put(DominantPollutant.PM10, it) }
            freshAirDetails.number("european_aqi_ozone")?.let { put(DominantPollutant.OZONE, it) }
            freshAirDetails.number("european_aqi_nitrogen_dioxide")?.let { put(DominantPollutant.NO2, it) }
            freshAirDetails.number("european_aqi_sulphur_dioxide")?.let { put(DominantPollutant.SO2, it) }
        }
    }
    val (dominant, dominantNote) = when {
        usSubindices.isNotEmpty() -> resolveDominantPollutant(usSubindices)
        euSubindices.isNotEmpty() -> resolveDominantPollutant(euSubindices)
        else -> DominantPollutant.UNKNOWN to if (!advancedAirEnabled)
            "Enable additional air quality details to inspect pollutant subindices; dominant pollutant is not guessed from aggregate AQI."
        else "Provider pollutant subindices unavailable in cache; dominant pollutant not inferred from raw concentrations."
    }

    val pollutants = buildList {
        fun raw(key: String) = freshAirDetails?.number(key)
        add(PollutantReading("pm2_5", "PM2.5", raw("pm2_5"), "µg/m³", usSubindices[DominantPollutant.PM2_5], euSubindices[DominantPollutant.PM2_5], false, "Fine particles (modeled hourly)"))
        add(PollutantReading("pm10", "PM10", raw("pm10"), "µg/m³", usSubindices[DominantPollutant.PM10], euSubindices[DominantPollutant.PM10], false, "Coarse particles (modeled hourly)"))
        add(PollutantReading("ozone", "Ozone (O₃)", raw("ozone"), "µg/m³", usSubindices[DominantPollutant.OZONE], euSubindices[DominantPollutant.OZONE], false, "Ground-level gas; peaks in afternoon sunlight"))
        add(PollutantReading("nitrogen_dioxide", "NO₂", raw("nitrogen_dioxide"), "µg/m³", usSubindices[DominantPollutant.NO2], euSubindices[DominantPollutant.NO2], false, "Combustion gas"))
        add(PollutantReading("sulphur_dioxide", "SO₂", raw("sulphur_dioxide"), "µg/m³", usSubindices[DominantPollutant.SO2], euSubindices[DominantPollutant.SO2], false, "Industrial/volcanic gas"))
        add(PollutantReading("carbon_monoxide", "CO", raw("carbon_monoxide"), "µg/m³", usSubindices[DominantPollutant.CO], null, true, "Outdoor modeled gas only — not a household CO detector"))
        add(PollutantReading("dust", "Dust", raw("dust"), "µg/m³", contextOnly = true, note = "Modeled airborne mineral dust context"))
        add(PollutantReading("aerosol_optical_depth", "AOD", raw("aerosol_optical_depth"), "", contextOnly = true, note = "Column aerosol optical depth context"))
        add(PollutantReading("carbon_dioxide", "CO₂", raw("carbon_dioxide"), "ppm", contextOnly = true, note = "Atmospheric greenhouse gas context"))
        add(PollutantReading("methane", "Methane (CH₄)", raw("methane"), "µg/m³", contextOnly = true, note = "Atmospheric context only"))
        add(PollutantReading("ammonia", "Ammonia (NH₃)", raw("ammonia"), "µg/m³", contextOnly = true, note = "European CAMS context only"))
    }

    val pollenReadings = buildMap {
        if (freshAirDetails != null) {
            for ((api, label) in listOf(
                "alder_pollen" to "Alder", "birch_pollen" to "Birch", "grass_pollen" to "Grass",
                "mugwort_pollen" to "Mugwort", "olive_pollen" to "Olive", "ragweed_pollen" to "Ragweed"
            )) {
                freshAirDetails.number(api)?.takeIf { it >= 0.0 }?.let { put(label, it) }
            }
        }
    }
    val pollenStatus = when {
        !advancedAirEnabled && airDetails == null -> "Optional air & pollen data disabled. Enable in Weather Details to request regional CAMS pollen."
        freshAirDetails == null -> "Pollen cache unavailable or stale."
        pollenReadings.isEmpty() -> "Pollen unavailable for this region or season (CAMS pollen covers supported European species in season). Unavailable does not mean zero."
        pollenReadings.values.all { it == 0.0 } -> "Reported European CAMS pollen counts are 0 grains/m³ for this modeled hour."
        else -> "Modeled CAMS pollen counts available (${pollenReadings.size} species). Regional thresholds vary; consult local allergy advisories."
    }

    val usCategory = UsAqiCategory.from(usAqiMeasurement.value)
    val euCategory = EuAqiCategory.from(euAqiMeasurement.value)
    val activeAlerts = alerts.filter { it.expires.isAfter(now) }
    val severeAlert = activeAlerts.any {
        it.severity.equals("Extreme", true) || it.severity.equals("Severe", true) ||
            it.title.contains("Warning", true) || it.instructions.contains("evacuat", true) ||
            it.instructions.contains("shelter", true)
    }

    val reasons = mutableListOf<String>()
    val actions = mutableListOf<String>()
    val limitations = mutableListOf<String>()
    val triggeredRules = mutableSetOf<String>()
    val sourceLinks = linkedSetOf<Pair<String, String>>()
    val gearList = mutableListOf<RecommendedGear>()

    fun addGear(id: String, status: GearRecommendationStatus, reason: String) {
        if (gearList.any { it.gear.id == id }) return
        val type = ProtectiveEquipmentCatalog.gear(id)
        val ownedName = ProtectiveEquipmentCatalog.findOwnedMatch(type, ownedWardrobe)
        gearList += RecommendedGear(type, status, reason, type.whenToUse, type.limitations, ownedName)
    }

    var severity = if (currentHour == null && !usAqiMeasurement.isUsable && !euAqiMeasurement.isUsable && activeAlerts.isEmpty())
        AdvisorySeverity.INSUFFICIENT_DATA else AdvisorySeverity.FAVORABLE

    fun raiseSeverity(candidate: AdvisorySeverity) {
        if (candidate.rank > severity.rank) severity = candidate
    }

    // 1. Official NWS alerts ALWAYS take highest precedence.
    if (activeAlerts.isNotEmpty()) {
        triggeredRules += "OFFICIAL-ALERT-OVERRIDE"
        sourceLinks += "NOAA / NWS Safety" to "https://www.weather.gov/safety/"
        val topAlert = activeAlerts.first()
        reasons += "Active official alert: ${topAlert.title} (${topAlert.severity})."
        if (severeAlert) {
            raiseSeverity(AdvisorySeverity.AVOID_OR_OFFICIAL_ALERT)
            actions += "Follow official ${topAlert.issuer} instructions immediately. Official warnings outrank clothing, gear, and outdoor plans."
        } else {
            raiseSeverity(AdvisorySeverity.CAUTION)
            actions += "Review official ${topAlert.issuer} advisory details before going outdoors."
        }
    }

    // 2. Air Quality (US AQI evaluated strictly on EPA scale; EU AQI evaluated separately if US unavailable)
    if (usCategory != null) {
        triggeredRules += "AQ-US-EPA-2024"
        sourceLinks += "EPA AirNow AQI Basics" to "https://www.airnow.gov/aqi/aqi-basics/"
        val aqiVal = usAqiMeasurement.value!!
        val above500 = aqiVal > 500
        limitations += "US AQI ($aqiVal) is modeled by $airSource — not a live AirNow station NowCast reading."
        if (above500) limitations += "US AQI exceeds 500 (beyond standard upper scale); treat as Hazardous and follow local emergency guidance."

        when (usCategory) {
            UsAqiCategory.GOOD -> {
                reasons += "Modeled US AQI is $aqiVal (Good)."
            }
            UsAqiCategory.MODERATE -> {
                reasons += "Modeled US AQI is $aqiVal (Moderate)."
                if (hasSensitiveGeneral || dominant == DominantPollutant.PM2_5 || dominant == DominantPollutant.OZONE) {
                    raiseSeverity(AdvisorySeverity.CAUTION)
                    actions += "Unusually sensitive individuals may consider shortening prolonged or heavy outdoor exertion and watching for symptoms."
                }
            }
            UsAqiCategory.UNHEALTHY_FOR_SENSITIVE -> {
                reasons += "Modeled US AQI is $aqiVal (Unhealthy for Sensitive Groups). $dominantNote"
                when {
                    dominant.isParticulate -> {
                        sourceLinks += "EPA Particle Pollution Guide" to "https://smoke.airnow.gov/publications/activity-guides/air-quality-activity-guide-for-particle-pollution/"
                        if (hasSensitiveGeneral) {
                            raiseSeverity(AdvisorySeverity.REDUCE_EXPOSURE)
                            actions += "Particle pollution affects children, older adults, pregnant individuals, and people with heart or lung conditions: shorten outdoor activities, lower intensity, and take more breaks indoors."
                        } else {
                            raiseSeverity(AdvisorySeverity.CAUTION)
                            actions += "Elevated particulate pollution: consider lighter outdoor exertion if you notice irritation or smoke."
                        }
                    }
                    dominant == DominantPollutant.OZONE -> {
                        if (hasSensitiveGeneral || hasActiveOutdoor) {
                            raiseSeverity(AdvisorySeverity.REDUCE_EXPOSURE)
                            actions += "Ground-level ozone affects children, people with lung conditions, older adults, and active outdoor workers/athletes: move strenuous activity to morning or evening and shorten intense outdoor time."
                        } else {
                            raiseSeverity(AdvisorySeverity.CAUTION)
                            actions += "Elevated ozone: consider scheduling heavy outdoor exercise for morning or evening when ozone is typically lower."
                        }
                    }
                    dominant.isGas -> {
                        raiseSeverity(if (hasSensitiveGeneral) AdvisorySeverity.REDUCE_EXPOSURE else AdvisorySeverity.CAUTION)
                        actions += "Elevated gaseous pollution (${dominant.label}): reduce prolonged or heavy outdoor exposure and follow local air guidance. Particulate masks do not filter gases."
                    }
                    else -> {
                        raiseSeverity(if (hasSensitiveGeneral) AdvisorySeverity.REDUCE_EXPOSURE else AdvisorySeverity.CAUTION)
                        actions += "Sensitive groups should reduce prolonged or heavy outdoor exertion. Dominant pollutant is unconfirmed; do not rely on a particulate mask without verifying pollutant type."
                    }
                }
            }
            UsAqiCategory.UNHEALTHY -> {
                reasons += "Modeled US AQI is $aqiVal (Unhealthy). $dominantNote"
                raiseSeverity(if (hasSensitiveGeneral) AdvisorySeverity.CONSIDER_INDOORS else AdvisorySeverity.REDUCE_EXPOSURE)
                if (dominant == DominantPollutant.OZONE) {
                    actions += "Sensitive groups and outdoor athletes/workers should avoid prolonged or heavy outdoor exertion; everyone else should reduce intense outdoor activity and shift plans to lower-ozone morning or evening hours."
                } else if (dominant.isParticulate) {
                    actions += "Sensitive groups (including children, older adults, pregnant individuals, and people with heart/lung conditions) should avoid prolonged or heavy outdoor exertion and move activities indoors with filtered air. Everyone else should shorten and lighten outdoor activity."
                } else {
                    actions += "Everyone should reduce prolonged or heavy outdoor exertion; sensitive groups should avoid outdoor exertion and stay indoors where possible."
                }
            }
            UsAqiCategory.VERY_UNHEALTHY -> {
                reasons += "Modeled US AQI is $aqiVal (Very Unhealthy). $dominantNote"
                raiseSeverity(AdvisorySeverity.CONSIDER_INDOORS)
                actions += "Health alert: sensitive groups should avoid all physical activity outdoors; everyone else should avoid prolonged or heavy exertion and consider moving activities indoors."
            }
            UsAqiCategory.HAZARDOUS -> {
                reasons += "Modeled US AQI is $aqiVal (Hazardous). $dominantNote"
                raiseSeverity(AdvisorySeverity.AVOID_OR_OFFICIAL_ALERT)
                actions += "Emergency-level air pollution: everyone should avoid all outdoor physical activity, remain indoors in clean filtered air, and follow official local health advisories."
            }
        }

        // Audience-specific respirator & safety rules (CDC / NIOSH)
        val particulateHigh = dominant.isParticulate && usCategory.minValue >= UsAqiCategory.UNHEALTHY_FOR_SENSITIVE.minValue
        if (particulateHigh) {
            if (hasInfant) {
                actions += "Infants and toddlers under age 2 must NEVER wear masks or respirators. Keep infants indoors in clean, filtered air."
            }
            if (EnvironmentalAudience.CHILD_TEEN in effectiveAudiences) {
                actions += "Children ages 2–17: prioritize staying indoors with clean air. NIOSH does not approve child-sized respirators; do not rely on adult respirators for young children."
            }
            if (!hasInfant && !severeAlert && (effectiveAudiences.any { !it.isMinor } || effectiveAudiences == setOf(EnvironmentalAudience.GENERAL_ADULT))) {
                val shouldSuggestRespirator = unavoidableOutdoors ||
                    usCategory.minValue >= UsAqiCategory.UNHEALTHY.minValue ||
                    (usCategory == UsAqiCategory.UNHEALTHY_FOR_SENSITIVE && (hasSensitiveGeneral || hasActiveOutdoor))
                if (shouldSuggestRespirator) {
                    triggeredRules += "AQ-PM-RESPIRATOR"
                    sourceLinks += "NIOSH Wildfire Smoke Respirators" to "https://www.cdc.gov/niosh/bulletin/2023/wildfire-smoke.html"
                    addGear(
                        "gear-respirator-n95",
                        GearRecommendationStatus.CONDITIONAL,
                        "Verified ${dominant.label} elevation (US AQI $aqiVal) — conditional adult option ONLY if outdoor exposure is unavoidable. Staying indoors remains safer."
                    )
                    if (EnvironmentalAudience.POLLUTION_SENSITIVE in effectiveAudiences) {
                        actions += "If you have heart or lung conditions, consult a qualified clinician before wearing a tight-fitting respirator."
                    }
                    if (EnvironmentalAudience.OUTDOOR_WORKER in effectiveAudiences) {
                        actions += "Outdoor workers: follow your employer's occupational respiratory protection program; WearCast does not provide workplace PPE clearance."
                    }
                }
            }
            if (severeAlert) {
                limitations += "Active official warning takes precedence: a respirator does not make evacuation or shelter-in-place zones safe."
            }
            if (usCategory.minValue >= UsAqiCategory.UNHEALTHY.minValue) {
                addGear("gear-protective-eyewear", GearRecommendationStatus.OPTIONAL, "Elevated particulate levels may irritate eyes during unavoidable outdoor transit.")
            }
        } else if (dominant.isGas && usCategory.minValue >= UsAqiCategory.UNHEALTHY_FOR_SENSITIVE.minValue) {
            val gasNote = "Particulate respirators (N95/P100/FFP2) do NOT filter gases like ${dominant.label}. Reduce outdoor exposure, move strenuous plans to lower-gas hours, and follow official guidance rather than relying on a particulate mask."
            actions += gasNote
            limitations += gasNote
        }
    } else if (euCategory != null) {
        triggeredRules += "AQ-EU-EEA-CAMS"
        sourceLinks += "EEA European Air Quality Index" to "https://airindex.eea.europa.eu/"
        val eaqiVal = euAqiMeasurement.value!!
        reasons += "Modeled European AQI is ${eaqiVal.roundToInt()} (${euCategory.label}). $dominantNote"
        limitations += "European AQI uses the Open-Meteo CAMS 6-band definition, which is separate from US AQI and may differ from the latest EEA revision."
        when (euCategory) {
            EuAqiCategory.GOOD -> Unit
            EuAqiCategory.FAIR -> if (hasSensitiveGeneral) {
                raiseSeverity(AdvisorySeverity.CAUTION)
                actions += "European AQI Fair: unusually sensitive individuals may consider limiting prolonged heavy outdoor exertion."
            }
            EuAqiCategory.MODERATE -> if (hasSensitiveGeneral) {
                raiseSeverity(AdvisorySeverity.CAUTION)
                actions += "European AQI Moderate: sensitive groups should consider reducing strenuous outdoor activity."
            }
            EuAqiCategory.POOR -> {
                raiseSeverity(if (hasSensitiveGeneral) AdvisorySeverity.REDUCE_EXPOSURE else AdvisorySeverity.CAUTION)
                actions += "European AQI Poor: sensitive groups should reduce physical exertion outdoors; general adults should monitor for throat or eye irritation."
                if (dominant.isParticulate) {
                    if (hasInfant) actions += "Infants and toddlers under age 2 must NEVER wear masks or respirators. Keep infants indoors in clean, filtered air."
                    if (EnvironmentalAudience.CHILD_TEEN in effectiveAudiences) actions += "Children ages 2–17: prioritize staying indoors with clean air; do not auto-assign adult respirators."
                    if (!hasInfant && !severeAlert && effectiveAudiences.any { !it.isMinor }) {
                        triggeredRules += "AQ-PM-RESPIRATOR"
                        addGear("gear-respirator-n95", GearRecommendationStatus.CONDITIONAL, "Verified particulate elevation under European AQI Poor — consider certified FFP2/FFP3 (or NIOSH N95) only if outdoor exposure is unavoidable.")
                    }
                } else if (dominant.isGas) {
                    val gasNote = "Particulate respirators (N95/P100/FFP2) do NOT filter gases like ${dominant.label}. Reduce outdoor exposure rather than relying on a particulate mask."
                    actions += gasNote
                    limitations += gasNote
                }
            }
            EuAqiCategory.VERY_POOR -> {
                raiseSeverity(AdvisorySeverity.CONSIDER_INDOORS)
                actions += "European AQI Very Poor: reduce outdoor physical activity; sensitive groups should stay indoors where possible."
                if (dominant.isParticulate) {
                    if (hasInfant) actions += "Infants and toddlers under age 2 must NEVER wear masks or respirators. Keep infants indoors in clean, filtered air."
                    if (EnvironmentalAudience.CHILD_TEEN in effectiveAudiences) actions += "Children ages 2–17: prioritize staying indoors with clean air; do not auto-assign adult respirators."
                    if (!hasInfant && !severeAlert && effectiveAudiences.any { !it.isMinor }) {
                        triggeredRules += "AQ-PM-RESPIRATOR"
                        addGear("gear-respirator-n95", GearRecommendationStatus.CONDITIONAL, "Verified particulate elevation under European AQI Very Poor — consider certified FFP2/FFP3 (or NIOSH N95) only if outdoor exposure is unavoidable.")
                    }
                } else if (dominant.isGas) {
                    val gasNote = "Particulate respirators (N95/P100/FFP2) do NOT filter gases like ${dominant.label}. Reduce outdoor exposure rather than relying on a particulate mask."
                    actions += gasNote
                    limitations += gasNote
                }
            }
            EuAqiCategory.EXTREMELY_POOR -> {
                raiseSeverity(AdvisorySeverity.AVOID_OR_OFFICIAL_ALERT)
                actions += "European AQI Extremely Poor: avoid outdoor physical activity and follow local official health advisories."
                if (dominant.isGas) {
                    val gasNote = "Particulate respirators (N95/P100/FFP2) do NOT filter gases like ${dominant.label}. Stay indoors and follow official guidance."
                    actions += gasNote
                    limitations += gasNote
                }
            }
        }
    } else {
        limitations += when (usAqiAvailability) {
            AvailabilityReason.STALE -> "Cached air quality data is stale. Refresh for current modeled AQI; independent weather advice remains available."
            else -> "Air quality data is unavailable in the current cache. Absence of AQI data does not imply clean air."
        }
    }

    // 3. UV & Solar Protection (EPA / WHO)
    val uv = currentHour?.takeIf { it.daylight != false }?.uv
    val uvCategory = UvCategory.from(uv)
    if (uvCategory != null && uv != null) {
        triggeredRules += "UV-EPA-WHO"
        sourceLinks += "EPA UV Index Guidance" to "https://www.epa.gov/sunsafety/learn-about-uv-index"
        when (uvCategory) {
            UvCategory.LOW -> Unit
            UvCategory.MODERATE -> {
                reasons += "Moderate UV (${"%.1f".format(java.util.Locale.ROOT, uv)})."
                addGear("gear-uv-sunglasses", GearRecommendationStatus.RECOMMENDED, "Moderate UV outdoors.")
                addGear("gear-sun-hat-upf", GearRecommendationStatus.RECOMMENDED, "Shade and protective headwear advised for midday sun.")
                addGear("gear-sunscreen", GearRecommendationStatus.RECOMMENDED, "Broad-spectrum SPF 30+ on exposed skin.")
            }
            UvCategory.HIGH -> {
                raiseSeverity(AdvisorySeverity.CAUTION)
                reasons += "High UV (${"%.1f".format(java.util.Locale.ROOT, uv)})."
                actions += "High UV: seek shade between 10 AM and 4 PM, wear UV400 sunglasses, a wide-brimmed hat, protective clothing, and reapply broad-spectrum sunscreen."
                addGear("gear-uv-sunglasses", GearRecommendationStatus.RECOMMENDED, "High UV exposure.")
                addGear("gear-sun-hat-upf", GearRecommendationStatus.RECOMMENDED, "High UV — cover head, neck, and arms.")
                addGear("gear-sunscreen", GearRecommendationStatus.RECOMMENDED, "High UV — reapply every 2 hours.")
            }
            UvCategory.VERY_HIGH, UvCategory.EXTREME -> {
                raiseSeverity(AdvisorySeverity.REDUCE_EXPOSURE)
                reasons += "${uvCategory.label} UV (${"%.1f".format(java.util.Locale.ROOT, uv)})."
                actions += "${uvCategory.label} UV: minimize midday sun exposure, prioritize shade, wear UPF clothing, wide-brimmed hat, UV400 sunglasses, and broad-spectrum SPF 30+ sunscreen."
                addGear("gear-uv-sunglasses", GearRecommendationStatus.RECOMMENDED, "${uvCategory.label} UV exposure.")
                addGear("gear-sun-hat-upf", GearRecommendationStatus.RECOMMENDED, "${uvCategory.label} UV — full sun coverage advised.")
                addGear("gear-sunscreen", GearRecommendationStatus.RECOMMENDED, "${uvCategory.label} UV — frequent reapplication needed.")
            }
        }
    }

    // 4. Thermal, Wind, Rain, Snow/Ice, Visibility (NOAA / NWS)
    if (currentHour != null) {
        triggeredRules += "THERMAL-WIND-PRECIP"
        val feels = currentHour.apparent ?: currentHour.temperature
        val temp = currentHour.temperature ?: currentHour.apparent
        val wind = currentHour.peakWind() ?: 0.0
        val rainProb = currentHour.rain ?: 0.0

        if (currentHour.hasThunderstorm()) {
            raiseSeverity(AdvisorySeverity.AVOID_OR_OFFICIAL_ALERT)
            reasons += "Thunderstorms indicated in forecast."
            actions += "Move indoors during thunder or lightning; no gear substitutes for indoor shelter."
        }
        if (currentHour.hasFreezingRain()) {
            raiseSeverity(AdvisorySeverity.CONSIDER_INDOORS)
            reasons += "Freezing rain indicated."
            actions += "Icy surfaces likely; postpone non-essential travel and check local advisories."
            addGear("gear-winter-traction", GearRecommendationStatus.CONDITIONAL, "Freezing rain / ice risk if travel is unavoidable.")
        } else if (currentHour.hasSnow()) {
            raiseSeverity(AdvisorySeverity.CAUTION)
            reasons += "Snow or snow cover indicated."
            addGear("gear-winter-traction", GearRecommendationStatus.RECOMMENDED, "Snowy or slippery walking surfaces.")
        }
        if (currentHour.hasPrecipitation() || rainProb >= 40.0) {
            if (currentHour.hasHeavyRain()) raiseSeverity(AdvisorySeverity.CAUTION)
            addGear("gear-waterproof-shell", GearRecommendationStatus.RECOMMENDED, "Rain active or forecast (${rainProb.roundToInt()}% chance).")
        }
        if (wind >= 50.0) {
            raiseSeverity(AdvisorySeverity.REDUCE_EXPOSURE)
            reasons += "Strong wind or gusts (${wind.roundToInt()} km/h)."
            actions += "Strong wind: avoid exposed ridges, falling branches, and umbrella use."
            addGear("gear-wind-shell", GearRecommendationStatus.RECOMMENDED, "Strong gusts (${wind.roundToInt()} km/h).")
            addGear("gear-protective-eyewear", GearRecommendationStatus.OPTIONAL, "Blowing dust/debris protection in strong wind.")
        } else if (wind >= 25.0) {
            addGear("gear-wind-shell", GearRecommendationStatus.RECOMMENDED, "Breezy outdoor conditions (${wind.roundToInt()} km/h).")
        }
        if (feels != null && feels >= 35.0) {
            raiseSeverity(AdvisorySeverity.REDUCE_EXPOSURE)
            reasons += "High heat stress (${feels.roundToInt()} °C feels like)."
            actions += "High heat: reduce strenuous outdoor activity, rest in shade or cooled spaces, and stay hydrated."
            addGear("gear-hydration-bottle", GearRecommendationStatus.RECOMMENDED, "High heat exposure.")
            addGear("gear-cooling-towel", GearRecommendationStatus.OPTIONAL, "Evaporative comfort during high heat.")
        } else if (feels != null && feels >= 28.0) {
            raiseSeverity(AdvisorySeverity.CAUTION)
            addGear("gear-hydration-bottle", GearRecommendationStatus.RECOMMENDED, "Warm outdoor conditions.")
        }
        if ((feels != null && feels <= -20.0) || (temp != null && temp <= -20.0)) {
            raiseSeverity(AdvisorySeverity.CONSIDER_INDOORS)
            reasons += "Extreme cold (${(feels ?: temp)!!.roundToInt()} °C)."
            actions += "Extreme cold: limit exposed skin and shorten outdoor duration."
            addGear("gear-cold-extremities", GearRecommendationStatus.RECOMMENDED, "Extreme cold protection for hands, feet, and face.")
        } else if ((feels != null && feels <= 0.0) || (temp != null && temp <= 0.0)) {
            addGear("gear-cold-extremities", GearRecommendationStatus.RECOMMENDED, "Freezing conditions.")
        }
        if (currentHour.visibility?.let { it in 0.0..1000.0 } == true || currentHour.code in setOf(45, 48)) {
            raiseSeverity(AdvisorySeverity.CAUTION)
            reasons += "Reduced visibility (${currentHour.visibility?.let { "${"%.1f".format(java.util.Locale.ROOT, it / 1000.0)} km" } ?: "fog"})."
            addGear("gear-visibility-reflective", GearRecommendationStatus.RECOMMENDED, "Low visibility or fog.")
        } else if (currentHour.daylight == false) {
            addGear("gear-visibility-reflective", GearRecommendationStatus.OPTIONAL, "Low light / nighttime visibility.")
        }
    }

    // 5. Pollen (only when genuinely present)
    if (pollenReadings.isNotEmpty()) {
        triggeredRules += "POLLEN-REGIONAL"
        if (pollenReadings.values.any { it >= 30.0 }) {
            reasons += "Elevated regional CAMS pollen counts detected (${pollenReadings.entries.filter { it.value >= 30.0 }.joinToString { "${it.key} ${it.value.roundToInt()} grains/m³" }})."
            addGear("gear-protective-eyewear", GearRecommendationStatus.OPTIONAL, "Eye shielding during elevated regional pollen counts.")
        }
    }

    val headline = when {
        activeAlerts.isNotEmpty() -> activeAlerts.first().title
        usCategory != null && usCategory.minValue >= 101 -> "US AQI ${usAqiMeasurement.value} · ${usCategory.shortLabel}"
        euCategory != null && euCategory.minValue >= 60.0 -> "EU AQI ${euAqiMeasurement.value?.roundToInt()} · ${euCategory.label}"
        else -> severity.label
    }
    val summary = actions.firstOrNull() ?: reasons.firstOrNull() ?: when (severity) {
        AdvisorySeverity.INSUFFICIENT_DATA -> "Forecast and air quality data are unavailable or stale. Refresh to evaluate environmental conditions."
        else -> "No elevated environmental cautions detected in available cached data. Always check local conditions."
    }

    return EnvironmentalAdvisory(
        severity = severity,
        headline = headline,
        summary = summary,
        usAqi = usAqiMeasurement,
        usAqiCategory = usCategory,
        euAqi = euAqiMeasurement,
        euAqiCategory = euCategory,
        dominantPollutant = dominant,
        dominantPollutantNote = dominantNote,
        uvCategory = uvCategory,
        uvValue = uv,
        pollenReadings = pollenReadings,
        pollenStatus = pollenStatus,
        pollutants = pollutants,
        officialAlertsActive = activeAlerts.isNotEmpty(),
        officialAlertTitles = activeAlerts.map { it.title },
        audiences = effectiveAudiences,
        reasons = reasons.distinct(),
        actions = actions.distinct(),
        limitations = limitations.distinct(),
        triggeredRuleIds = triggeredRules.toList(),
        sourceLinks = sourceLinks.toList(),
        recommendedGear = gearList,
        rulesVersion = ENVIRONMENTAL_RULES_VERSION,
        disclaimer = ENVIRONMENTAL_DISCLAIMER
    )
}
