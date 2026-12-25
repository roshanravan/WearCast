package com.wearcast.app

import android.content.SharedPreferences
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt

enum class LifestylePreset(val label: String, val summary: String) {
    BALANCED("Balanced", "Preserve standard clothing recommendations"),
    MOSTLY_INDOORS("Mostly indoors", "Comfortable indoor layers plus outdoor transition protection"),
    MOSTLY_OUTDOORS("Mostly outdoors", "Sustained outdoor weather protection"),
    MOSTLY_DRIVING("Mostly driving", "Comfortable vehicle layers; keep outer protection handy for stops"),
    OFFICE_WORKER("Office worker", "Indoor workspace comfort with commute transition layers"),
    WALKING_COMMUTER("Walking commuter", "Mobility, wind and rain readiness, walking-friendly footwear"),
    PUBLIC_TRANSPORT("Public transportation", "Walk, wait outdoors, ride transit and adjust indoors"),
    FREQUENT_TRANSITIONS("Frequent indoor/outdoor transitions", "Easy-to-remove adjustable layering throughout the day"),
    OUTDOOR_WORKER("Outdoor worker", "Sustained exposure guidance; follow workplace PPE requirements"),
    CUSTOM("Custom", "Explicit outdoor exposure, indoor/vehicle climate and period preferences")
}

enum class ExposureDuration(val label: String) {
    UNKNOWN("Unknown / default"),
    BRIEF("Brief (< 30 min)"),
    MODERATE("Moderate (30 min–2 h)"),
    EXTENDED("Extended (> 2 h)")
}

enum class ClimateControl(val label: String) {
    UNKNOWN("Unknown"),
    HEATED("Heated"),
    AIR_CONDITIONED("Air-conditioned"),
    UNCONTROLLED("Uncontrolled")
}

enum class ItemPlacement(val label: String) {
    WEAR_NOW("Wear now"),
    REMOVE_INDOORS("Remove indoors"),
    CARRY_OR_PACK("Carry or pack"),
    ADD_WHEN_OUTSIDE("Add when outside"),
    OPTIONAL("Optional")
}

data class LifestyleProfile(
    val id: String = WardrobeStore.DEFAULT_PROFILE,
    val preset: LifestylePreset = LifestylePreset.BALANCED,
    val exposureBucket: ExposureDuration = ExposureDuration.UNKNOWN,
    val optionalMinutes: Int? = null,
    val outsideStops: Boolean = false,
    val commuteSegments: Boolean = false,
    val indoorClimate: ClimateControl = ClimateControl.UNKNOWN,
    val vehicleClimate: ClimateControl = ClimateControl.UNKNOWN,
    val optionalIndoorTempC: Double? = null,
    val preferRemovable: Boolean = false,
    val heatedSeats: Boolean = false,
    val perPeriodExposure: Map<String, ExposureDuration> = emptyMap(),
    val updatedAt: Long = 0L,
    val schemaVersion: Int = 1
) {
    val isLegacyDefault: Boolean
        get() = preset == LifestylePreset.BALANCED &&
            exposureBucket == ExposureDuration.UNKNOWN &&
            optionalMinutes == null &&
            !outsideStops &&
            !commuteSegments &&
            indoorClimate == ClimateControl.UNKNOWN &&
            vehicleClimate == ClimateControl.UNKNOWN &&
            optionalIndoorTempC == null &&
            !preferRemovable &&
            !heatedSeats &&
            perPeriodExposure.isEmpty()

    fun effectiveExposure(periodKey: String? = null): ExposureDuration {
        val period = periodKey?.let { perPeriodExposure[it] }?.takeUnless { it == ExposureDuration.UNKNOWN }
        if (period != null) return period
        if (exposureBucket != ExposureDuration.UNKNOWN) return exposureBucket
        optionalMinutes?.let { mins ->
            return when {
                mins < 30 -> ExposureDuration.BRIEF
                mins <= 120 -> ExposureDuration.MODERATE
                else -> ExposureDuration.EXTENDED
            }
        }
        return when (preset) {
            LifestylePreset.MOSTLY_INDOORS, LifestylePreset.MOSTLY_DRIVING -> ExposureDuration.BRIEF
            LifestylePreset.OFFICE_WORKER, LifestylePreset.PUBLIC_TRANSPORT,
            LifestylePreset.WALKING_COMMUTER, LifestylePreset.FREQUENT_TRANSITIONS -> ExposureDuration.MODERATE
            LifestylePreset.MOSTLY_OUTDOORS, LifestylePreset.OUTDOOR_WORKER -> ExposureDuration.EXTENDED
            LifestylePreset.BALANCED, LifestylePreset.CUSTOM -> ExposureDuration.UNKNOWN
        }
    }

    fun effectiveIndoorClimate(): ClimateControl = when {
        indoorClimate != ClimateControl.UNKNOWN -> indoorClimate
        preset in setOf(LifestylePreset.MOSTLY_INDOORS, LifestylePreset.OFFICE_WORKER) -> ClimateControl.HEATED
        else -> ClimateControl.UNKNOWN
    }

    fun effectiveVehicleClimate(): ClimateControl = when {
        vehicleClimate != ClimateControl.UNKNOWN -> vehicleClimate
        preset == LifestylePreset.MOSTLY_DRIVING -> ClimateControl.HEATED
        else -> ClimateControl.UNKNOWN
    }

    fun encode(): String {
        val obj = JSONObject()
            .put("schema", schemaVersion)
            .put("preset", preset.name)
            .put("exposure", exposureBucket.name)
            .put("outsideStops", outsideStops)
            .put("commuteSegments", commuteSegments)
            .put("indoorClimate", indoorClimate.name)
            .put("vehicleClimate", vehicleClimate.name)
            .put("preferRemovable", preferRemovable)
            .put("heatedSeats", heatedSeats)
            .put("updatedAt", updatedAt)
        optionalMinutes?.let { obj.put("minutes", it.coerceIn(1, 1440)) }
        optionalIndoorTempC?.takeIf { it.isFinite() && it in 5.0..40.0 }?.let { obj.put("indoorTempC", it) }
        if (perPeriodExposure.isNotEmpty()) {
            val map = JSONObject()
            perPeriodExposure.forEach { (k, v) -> if (k in validPeriods) map.put(k, v.name) }
            if (map.length() > 0) obj.put("periods", map)
        }
        return obj.toString()
    }

    companion object {
        val validPeriods = listOf("morning", "afternoon", "evening")

        fun decode(profileId: String, raw: String?): LifestyleProfile {
            if (raw.isNullOrBlank()) return LifestyleProfile(id = profileId)
            return runCatching {
                val obj = JSONObject(raw)
                if (obj.optInt("schema", 1) != 1) return LifestyleProfile(id = profileId)
                val preset = LifestylePreset.entries.firstOrNull { it.name == obj.optString("preset") }
                    ?: LifestylePreset.BALANCED
                val exposure = ExposureDuration.entries.firstOrNull { it.name == obj.optString("exposure") }
                    ?: ExposureDuration.UNKNOWN
                val indoor = ClimateControl.entries.firstOrNull { it.name == obj.optString("indoorClimate") }
                    ?: ClimateControl.UNKNOWN
                val vehicle = ClimateControl.entries.firstOrNull { it.name == obj.optString("vehicleClimate") }
                    ?: ClimateControl.UNKNOWN
                val minutes = if (obj.has("minutes") && !obj.isNull("minutes"))
                    obj.optInt("minutes", -1).takeIf { it in 1..1440 } else null
                val indoorTemp = if (obj.has("indoorTempC") && !obj.isNull("indoorTempC"))
                    obj.optDouble("indoorTempC", Double.NaN).takeIf { it.isFinite() && it in 5.0..40.0 } else null
                val periodsObj = obj.optJSONObject("periods")
                val periods = buildMap {
                    if (periodsObj != null) {
                        for (period in validPeriods) {
                            val value = ExposureDuration.entries.firstOrNull { it.name == periodsObj.optString(period) }
                            if (value != null && value != ExposureDuration.UNKNOWN) put(period, value)
                        }
                    }
                }
                LifestyleProfile(
                    id = profileId,
                    preset = preset,
                    exposureBucket = exposure,
                    optionalMinutes = minutes,
                    outsideStops = obj.optBoolean("outsideStops", false),
                    commuteSegments = obj.optBoolean("commuteSegments", false),
                    indoorClimate = indoor,
                    vehicleClimate = vehicle,
                    optionalIndoorTempC = indoorTemp,
                    preferRemovable = obj.optBoolean("preferRemovable", false),
                    heatedSeats = obj.optBoolean("heatedSeats", false),
                    perPeriodExposure = periods,
                    updatedAt = obj.optLong("updatedAt", 0L).coerceAtLeast(0L),
                    schemaVersion = 1
                )
            }.getOrDefault(LifestyleProfile(id = profileId))
        }

        fun isValidJson(raw: String): Boolean {
            if (raw.length > 4096) return false
            return runCatching {
                val obj = JSONObject(raw)
                obj.optInt("schema", 0) == 1 &&
                    LifestylePreset.entries.any { it.name == obj.optString("preset") }
            }.getOrDefault(false)
        }
    }
}

data class TodayLifestyleOverride(
    val profileId: String,
    val locationId: String,
    val zoneId: ZoneId,
    val localDate: LocalDate,
    val profile: LifestyleProfile,
    val expiresAt: Instant
) {
    fun isActive(profileId: String, locationId: String, zoneId: ZoneId, now: Instant): Boolean {
        if (this.profileId != profileId || this.locationId != locationId || this.zoneId != zoneId) return false
        val currentLocalDate = now.atZone(zoneId).toLocalDate()
        return currentLocalDate == localDate && now.isBefore(expiresAt)
    }

    companion object {
        fun forToday(
            profileId: String,
            locationId: String,
            zoneId: ZoneId,
            now: Instant,
            profile: LifestyleProfile
        ): TodayLifestyleOverride {
            val today = now.atZone(zoneId).toLocalDate()
            val endOfDay = today.plusDays(1).atStartOfDay(zoneId).toInstant()
            return TodayLifestyleOverride(profileId, locationId, zoneId, today, profile.copy(id = profileId), endOfDay)
        }
    }
}

data class ExposureSegment(
    val start: Instant,
    val end: Instant,
    val zoneId: ZoneId,
    val context: String,
    val activity: ActivityProfile = ActivityProfile.EVERYDAY,
    val optionalDurationMinutes: Int? = null,
    val confidence: String = "User-specified schedule"
)

data class ResolvedLifestyle(
    val effective: LifestyleProfile,
    val isOverride: Boolean,
    val scopeNote: String
)

data class PlannedGarment(
    val item: CatalogItem,
    val displayName: String,
    val placement: ItemPlacement,
    val reason: String
)

data class LifestyleOutfitPlan(
    val baseOutfit: Outfit,
    val resolved: ResolvedLifestyle,
    val garments: List<PlannedGarment>,
    val notes: List<String>,
    val changedFromLegacy: Boolean
) {
    fun byPlacement(placement: ItemPlacement): List<PlannedGarment> = garments.filter { it.placement == placement }

    fun summaryLines(): List<String> = buildList {
        if (!changedFromLegacy) {
            addAll(baseOutfit.lines())
            return@buildList
        }
        for (placement in ItemPlacement.entries) {
            val group = byPlacement(placement)
            if (group.isNotEmpty()) {
                add("${placement.label} · ${group.joinToString { it.displayName }}")
            }
        }
    }
}

internal fun lifestylePrefsKey(profileId: String = WardrobeStore.DEFAULT_PROFILE): String = "lifestyle1.$profileId"

internal fun SharedPreferences.lifestyleProfile(profileId: String = WardrobeStore.DEFAULT_PROFILE): LifestyleProfile =
    LifestyleProfile.decode(profileId, getString(lifestylePrefsKey(profileId), null))

internal fun SharedPreferences.saveLifestyleProfile(profile: LifestyleProfile) {
    val editor = edit()
    if (profile.isLegacyDefault) editor.remove(lifestylePrefsKey(profile.id))
    else editor.putString(lifestylePrefsKey(profile.id), profile.encode())
    editor.apply()
}

internal fun resolveActiveLifestyle(
    durable: LifestyleProfile,
    override: TodayLifestyleOverride?,
    profileId: String,
    locationId: String,
    zoneId: ZoneId,
    now: Instant
): ResolvedLifestyle {
    if (override != null && override.isActive(profileId, locationId, zoneId, now)) {
        return ResolvedLifestyle(
            effective = override.profile,
            isOverride = true,
            scopeNote = "Today’s Lifestyle override (${override.profile.preset.label}) · expires at local midnight (${zoneId.id}); saved profile unchanged."
        )
    }
    return ResolvedLifestyle(
        effective = durable,
        isOverride = false,
        scopeNote = if (durable.isLegacyDefault) "Balanced default" else "Profile lifestyle · ${durable.preset.label}"
    )
}

/**
 * Pure deterministic Lifestyle & Exposure resolver.
 * Mandatory outdoor weather and specialist activity protection ALWAYS remain in the plan;
 * lifestyle context organizes items into Wear now / Remove indoors / Carry or pack / Add when outside / Optional
 * and explains why advice changed without weakening thermal or hazard baselines.
 */
internal fun resolveLifestyleGuidance(
    baseOutfit: Outfit,
    request: ActivityRequest,
    hours: List<ForecastHour>,
    resolved: ResolvedLifestyle,
    periodKey: String? = null
): LifestyleOutfitPlan {
    val profile = resolved.effective
    if (profile.isLegacyDefault) {
        val legacyGarments = baseOutfit.items.distinctBy { it.id }.map { item ->
            PlannedGarment(
                item = item,
                displayName = baseOutfit.label(item),
                placement = if (item.role == EquipmentRole.COMFORT && item.category in setOf(ClothingCategory.ACCESSORY, ClothingCategory.EQUIPMENT))
                    ItemPlacement.OPTIONAL else ItemPlacement.WEAR_NOW,
                reason = item.priorityLabel()
            )
        }
        return LifestyleOutfitPlan(baseOutfit, resolved, legacyGarments, emptyList(), changedFromLegacy = false)
    }

    val specialistActivity = request.profile !in setOf(ActivityProfile.EVERYDAY, ActivityProfile.WALKING, ActivityProfile.LEISURE)
    val temps = hours.mapNotNull { it.apparent ?: it.temperature }
    val cold = temps.minOrNull()
    val warm = temps.maxOrNull()
    val isCold = cold != null && cold < 10.0
    val isFreezing = cold != null && cold < 0.0
    val isWarm = warm != null && warm >= 24.0
    val hasRain = hours.any { (it.rain ?: 0.0) >= 40.0 || it.hasPrecipitation() }
    val hasWind = hours.any { (it.peakWind() ?: 0.0) >= 25.0 }
    val hasSun = hours.any { it.daylight != false && (it.uv ?: 0.0) >= 3.0 }

    val exposure = profile.effectiveExposure(periodKey)
    val indoorClimate = profile.effectiveIndoorClimate()
    val vehicleClimate = profile.effectiveVehicleClimate()
    val indoorHeated = indoorClimate == ClimateControl.HEATED || (profile.optionalIndoorTempC?.let { it >= 20.0 } == true)
    val indoorAc = indoorClimate == ClimateControl.AIR_CONDITIONED || (profile.optionalIndoorTempC?.let { it <= 20.0 } == true && isWarm)
    val vehicleHeated = vehicleClimate == ClimateControl.HEATED
    val vehicleAc = vehicleClimate == ClimateControl.AIR_CONDITIONED
    val drivingContext = profile.preset == LifestylePreset.MOSTLY_DRIVING
    val indoorContext = profile.preset in setOf(LifestylePreset.MOSTLY_INDOORS, LifestylePreset.OFFICE_WORKER)
    val transitionContext = profile.preset in setOf(
        LifestylePreset.FREQUENT_TRANSITIONS,
        LifestylePreset.PUBLIC_TRANSPORT,
        LifestylePreset.OFFICE_WORKER
    ) || profile.preferRemovable || profile.commuteSegments
    val sustainedOutdoors = profile.preset in setOf(LifestylePreset.MOSTLY_OUTDOORS, LifestylePreset.OUTDOOR_WORKER) ||
        exposure == ExposureDuration.EXTENDED

    val notes = mutableListOf<String>()
    if (resolved.isOverride) notes += resolved.scopeNote

    if (specialistActivity) {
        notes += "${request.profile.label} protection rules take priority over Daily Lifestyle presets."
        if (request.profile == ActivityProfile.MOTORCYCLING && drivingContext) {
            notes += "Driving settings never replace motorcycle protective equipment or riding exposure calculations."
        }
        val specialistGarments = baseOutfit.items.distinctBy { it.id }.map { item ->
            PlannedGarment(
                item = item,
                displayName = baseOutfit.label(item),
                placement = if (item.role == EquipmentRole.COMFORT && item.category == ClothingCategory.EQUIPMENT)
                    ItemPlacement.CARRY_OR_PACK else ItemPlacement.WEAR_NOW,
                reason = "Retained for ${request.profile.label}"
            )
        }
        return LifestyleOutfitPlan(baseOutfit, resolved, specialistGarments, notes.distinct(), changedFromLegacy = true)
    }

    val garments = baseOutfit.items.distinctBy { it.id }.map { item ->
        val label = baseOutfit.label(item)
        val isOuter = item.category == ClothingCategory.OUTER
        val isMiddle = item.category == ClothingCategory.MIDDLE
        val isColdAccessory = item.id in setOf("warm-hat", "insulated-gloves", "insulated-work-gloves", "neck-gaiter")
        val isSunGear = item.id in setOf("sun-hat", "sunglasses", "sunscreen", "sun-sleeves")
        val isRainLayer = item.properties["water"] != null || item.subcategory == "rain-overlayer" || item.id == "compact-umbrella"
        val isThermalUnder = item.id in setOf("thermal-top", "thermal-leggings")

        val (placement, reason) = when {
            item.role == EquipmentRole.ESSENTIAL ->
                ItemPlacement.WEAR_NOW to "Essential protection retained regardless of lifestyle preset."

            drivingContext && isOuter && isCold ->
                ItemPlacement.REMOVE_INDOORS to if (vehicleHeated)
                    "Remove bulky outer coat in a heated cabin; keep within reach for outdoor stops or delays."
                else "Keep outer protection ready in the vehicle for outdoor stops and cabin cooling."

            drivingContext && isColdAccessory ->
                ItemPlacement.ADD_WHEN_OUTSIDE to if (profile.heatedSeats)
                    "Keep handy for outdoor stops; heated seats do not replace cold-weather outer protection outside the car."
                else "Put on for outdoor stops or unheated vehicle intervals."

            drivingContext && isRainLayer && hasRain ->
                ItemPlacement.CARRY_OR_PACK to "Keep rain protection accessible in the vehicle for walking between stops."

            indoorContext && isOuter && (isCold || hasRain || hasWind) ->
                ItemPlacement.REMOVE_INDOORS to if (indoorHeated)
                    "Wear outdoors and remove in heated indoor spaces."
                else "Wear for outdoor transitions and remove when comfortable indoors."

            indoorContext && isColdAccessory ->
                ItemPlacement.ADD_WHEN_OUTSIDE to "Put on before stepping outside; store indoors."

            indoorContext && isMiddle && isCold && indoorHeated && exposure == ExposureDuration.BRIEF ->
                ItemPlacement.REMOVE_INDOORS to "Removable indoor/transition midlayer for heated interiors and brief outdoor stops."

            transitionContext && (isOuter || isMiddle) && (isCold || hasWind || hasRain) ->
                ItemPlacement.REMOVE_INDOORS to "Easy-to-remove layer for switching between outdoor air and indoor or transit spaces."

            (indoorContext || drivingContext) && isSunGear && hasSun ->
                ItemPlacement.ADD_WHEN_OUTSIDE to "Use when outdoors in sunlight; vehicle glass does not guarantee full UV protection."

            isRainLayer && hasRain && !sustainedOutdoors ->
                ItemPlacement.CARRY_OR_PACK to "Pack or keep accessible for wet outdoor intervals."

            isThermalUnder && isFreezing ->
                ItemPlacement.WEAR_NOW to "Retained freezing-weather base protection."

            isThermalUnder && isCold && (indoorContext || drivingContext) && exposure == ExposureDuration.BRIEF ->
                ItemPlacement.WEAR_NOW to "Outdoor cold baseline retained; choose breathable removable outer layers indoors."

            sustainedOutdoors ->
                ItemPlacement.WEAR_NOW to "Sustained outdoor exposure (${exposure.label}); keep full weather protection."

            item.role == EquipmentRole.COMFORT && item.category in setOf(ClothingCategory.ACCESSORY, ClothingCategory.EQUIPMENT) ->
                ItemPlacement.OPTIONAL to item.priorityLabel()

            else ->
                ItemPlacement.WEAR_NOW to when {
                    drivingContext -> "Comfortable base clothing for driving with outdoor layers ready."
                    indoorContext -> "Comfortable indoor primary clothing paired with outdoor transition layers."
                    profile.preset == LifestylePreset.WALKING_COMMUTER -> "Balanced for active walking and outdoor conditions."
                    profile.preset == LifestylePreset.PUBLIC_TRANSPORT -> "Layered for walking, waiting outdoors, and transit rides."
                    else -> item.priorityLabel()
                }
        }
        PlannedGarment(item, label, placement, reason)
    }

    when (profile.preset) {
        LifestylePreset.MOSTLY_DRIVING -> {
            notes += "Driving context: keep required outdoor outer layers in the cabin for stops, weather changes, or vehicle delays. A car is not guaranteed protection from extreme temperatures or air pollution."
            if (profile.outsideStops) notes += "Outdoor stops noted: keep outer coat, gloves, and suitable footwear ready."
        }
        LifestylePreset.MOSTLY_INDOORS -> {
            notes += "Mostly indoors: comfortable indoor clothing prioritized while keeping full outdoor layers ready for transitions."
        }
        LifestylePreset.OFFICE_WORKER -> {
            notes += "Office & commute: removable outer layers handle outdoor commute segments without overheating indoors."
        }
        LifestylePreset.WALKING_COMMUTER -> {
            notes += "Walking commuter: prioritize breathable layering, wind/rain coverage, and walking-friendly footwear."
        }
        LifestylePreset.PUBLIC_TRANSPORT -> {
            notes += "Public transit: dress for outdoor walking and waiting with easy-to-remove layers inside heated or crowded vehicles."
        }
        LifestylePreset.FREQUENT_TRANSITIONS -> {
            notes += "Frequent transitions: choose zippered or open-front removable layers for rapid indoor/outdoor adjustment."
        }
        LifestylePreset.MOSTLY_OUTDOORS -> {
            notes += "Mostly outdoors (${exposure.label}): sustained protection prioritized across the full exposure window."
        }
        LifestylePreset.OUTDOOR_WORKER -> {
            notes += "Outdoor work context (${exposure.label}): sustained protection prioritized. Informational planning guidance only — follow applicable workplace PPE and occupational safety requirements."
        }
        LifestylePreset.CUSTOM -> {
            notes += "Custom lifestyle: exposure ${exposure.label}, indoor ${indoorClimate.label.lowercase()}, vehicle ${vehicleClimate.label.lowercase()}."
        }
        LifestylePreset.BALANCED -> Unit
    }

    if (exposure != ExposureDuration.UNKNOWN) {
        val minsNote = profile.optionalMinutes?.let { " ($it min planned)" }.orEmpty()
        notes += "Exposure bucket: ${exposure.label}$minsNote — planning bucket only, not a medically safe exposure limit."
    }
    if (indoorAc && isWarm) {
        notes += "Air-conditioned indoor spaces noted: consider carrying a light removable layer for cool interiors."
    }
    if (vehicleAc && isWarm && drivingContext) {
        notes += "Air-conditioned vehicle noted: keep a light layer handy if cabin air feels cool."
    }
    profile.optionalIndoorTempC?.let { tempC ->
        notes += "User-entered indoor reference: ${tempC.roundToInt()} °C (${(tempC * 1.8 + 32).roundToInt()} °F) — separate from outdoor forecast."
    }
    if (profile.preferRemovable && profile.preset != LifestylePreset.FREQUENT_TRANSITIONS) {
        notes += "Removable layers preferred: prioritize easy on/off mid and outer layers."
    }

    return LifestyleOutfitPlan(
        baseOutfit = baseOutfit,
        resolved = resolved,
        garments = garments,
        notes = notes.distinct(),
        changedFromLegacy = true
    )
}
