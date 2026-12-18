package com.wearcast.app

import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

internal data class PackingStop(val place: Place, val from: LocalDate, val through: LocalDate)
internal data class PackingActivity(val request: ActivityRequest, val stop: PackingStop? = null)
internal data class PackingTraveler(val profile: WardrobeProfile, val sensitivity: Int, val items: List<WardrobeItem>, val style: Set<String> = emptySet())
internal data class PackingRow(
    val traveler: String, val category: ClothingCategory, val name: String,
    val quantity: Int, val ready: Int, val packed: Boolean = false
)
internal data class PackingList(
    val name: String, val notes: List<String>, val rows: List<PackingRow>, val combinations: List<String>,
    val id: String = UUID.randomUUID().toString()
) {
    fun shareText() = buildString {
        appendLine(name)
        notes.forEach { appendLine(it) }
        for ((traveler, items) in rows.groupBy { it.traveler }) {
            appendLine()
            appendLine(traveler)
            items.forEach { row ->
                val shortage = (row.quantity - row.ready).coerceAtLeast(0)
                appendLine("${if (row.packed) "[x]" else "[ ]"} ${row.quantity} × ${row.name}" +
                    if (shortage > 0) " · $shortage not ready in wardrobe" else "")
            }
        }
        if (combinations.isNotEmpty()) {
            appendLine()
            appendLine("Reusable combinations")
            combinations.forEach { appendLine(it) }
        }
    }

    fun json(): JSONObject = JSONObject().put("id", id).put("name", name).put("notes", JSONArray(notes))
        .put("combinations", JSONArray(combinations))
        .put("rows", JSONArray(rows.map {
            JSONObject().put("traveler", it.traveler).put("category", it.category.name)
                .put("name", it.name).put("quantity", it.quantity).put("ready", it.ready).put("packed", it.packed)
        }))

    companion object {
        fun read(row: JSONObject) = PackingList(
            row.getString("name"), row.getJSONArray("notes").strings(),
            row.getJSONArray("rows").let { rows ->
                (0 until rows.length()).map {
                    val item = rows.getJSONObject(it)
                    PackingRow(item.getString("traveler"), ClothingCategory.valueOf(item.getString("category")),
                        item.getString("name"), item.getInt("quantity"), item.getInt("ready"), item.getBoolean("packed"))
                }
            }, row.getJSONArray("combinations").strings(), row.getString("id")
        )

        private fun JSONArray.strings() = (0 until length()).map(::getString)
    }
}

internal fun generatePackingList(
    name: String, stops: List<PackingStop>, activities: List<PackingActivity>, travelers: List<PackingTraveler>,
    laundry: Boolean, forecasts: Map<String, HourlyForecast>, catalog: ClothingCatalog, now: Instant
): PackingList {
    require(stops.isNotEmpty() && travelers.isNotEmpty())
    require(stops.all { !it.through.isBefore(it.from) && it.through.isBefore(it.from.plusDays(60)) })
    require(activities.all { it.stop == null || it.stop in stops })
    val engine = RecommendationEngine(catalog)
    val tripDays = stops.flatMap { stop ->
        generateSequence(stop.from) { it.plusDays(1).takeUnless { next -> next.isAfter(stop.through) } }.toList()
    }.distinct().size
    val combinations = mutableSetOf<String>()
    val notes = mutableListOf<String>()
    val weatherByStop = stops.map { stop ->
        val forecast = forecasts[stop.place.id]
        val hours = packingForecastHours(stop, forecast, now)
        val covered = forecast?.let { source -> hours.map { it.start.atZone(source.zone).toLocalDate() }.distinct().size } ?: 0
        val days = Duration.between(stop.from.atStartOfDay(), stop.through.plusDays(1).atStartOfDay()).toDays()
        val coverage = when {
            covered == 0 -> "No current forecast for these dates. Items are general preparation only."
            covered < days -> "Forecast hours are available on $covered of $days dates. Check forecasts again before travel."
            else -> "Available forecast hours used. Check for missing fields and recheck before travel."
        }
        val planned = activities.filter { it.stop == null || it.stop == stop }.map(PackingActivity::request)
        val activityNote = if (planned.isEmpty()) "" else " Planned: " +
            planned.joinToString { "${it.profile.label} (${it.variant})" } + "."
        notes += "${stop.place.name} · ${stop.from} to ${stop.through}. $coverage$activityNote"
        Triple(stop, hours, (listOf(ActivityRequest()) + planned).distinct())
    }
    val travelerNames = travelers.groupingBy { it.profile.name }.eachCount()
    val travelerIndices = mutableMapOf<String, Int>()
    val rows = travelers.flatMap { traveler ->
        val name = traveler.profile.name
        val label = if (travelerNames.getValue(name) == 1) name else
            "$name (${travelerIndices.merge(name, 1, Int::plus)})"
        val suggestions = weatherByStop.flatMap { (stop, hours, requests) ->
            requests.map { request ->
                val guidance = engine.recommend(request.copy(sensitivity = traveler.sensitivity, style = traveler.style.withWardrobe(traveler.items, catalog.styleReference)), hours)
                guidance.advice.filter { "Coverage unconfirmed" in it }.forEach {
                    if ("$label · $it" !in notes) notes += "$label · $it"
                }
                val clothing = guidance.items.filter { it.category !in setOf(ClothingCategory.ACCESSORY, ClothingCategory.EQUIPMENT) }
                if (clothing.isNotEmpty()) combinations += "$label · ${stop.place.name} · ${request.profile.label}: " +
                    clothing.joinToString(" + ") { guidance.label(it) }
                guidance.items
            }.flatten()
        }.distinctBy(CatalogItem::id)
        suggestions.map { item ->
            val quantity = when (item.category) {
                ClothingCategory.BASE, ClothingCategory.SOCKS -> if (laundry) minOf(tripDays, 3) else tripDays
                ClothingCategory.LOWER -> if (laundry) 1 else (tripDays + 2) / 3
                else -> 1
            }
            val ready = traveler.items.filter { it.catalogId == item.id && it.category == item.category && it.availability == GarmentAvailability.READY }
                .sumOf(WardrobeItem::quantity)
            PackingRow(label, item.category, item.clothingLabel(traveler.style.clothingPresentation()), quantity.coerceAtMost(99), ready)
        }.sortedBy { it.category }
    }
    return PackingList(name, notes, rows, combinations.toList())
}

internal fun packingForecastHours(stop: PackingStop, forecast: HourlyForecast?, now: Instant): List<ForecastHour> {
    if (forecast == null || forecast.isStale(now)) return emptyList()
    return forecast.hours.filter {
        it.start.plusSeconds(3600) > now && it.start.atZone(forecast.zone).toLocalDate() in stop.from..stop.through
    }
}
