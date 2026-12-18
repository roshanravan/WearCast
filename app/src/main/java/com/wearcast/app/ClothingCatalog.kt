package com.wearcast.app

import android.content.Context
import org.json.JSONObject

enum class ClothingCategory { BASE, MIDDLE, OUTER, LOWER, FOOTWEAR, SOCKS, ACCESSORY, EQUIPMENT }
enum class EquipmentRole { ESSENTIAL, CONDITIONAL, COMFORT }

data class CatalogItem(
    val id: String,
    val name: String,
    val category: ClothingCategory,
    val subcategory: String,
    val role: EquipmentRole,
    val uses: Set<String>,
    val properties: Map<String, String?>,
    val style: GarmentStyle? = null,
    val refinement: ClothingRefinement = ClothingRefinement()
) {
    fun matches(request: ActivityRequest) =
        request.profile.name in uses || "${request.profile.name}/${request.variant}" in uses
}

interface ClothingCatalog {
    val items: List<CatalogItem>
    val styleReference: StyleReference get() = StyleReference()
    fun item(id: String): CatalogItem
}

private class OfflineCatalog(override val items: List<CatalogItem>, override val styleReference: StyleReference) : ClothingCatalog {
    private val byId = items.associateBy(CatalogItem::id)
    init {
        require(byId.size == items.size)
        val validUses = ActivityProfile.entries.flatMap { p -> listOf(p.name) + p.variants.map { "${p.name}/$it" } }.toSet()
        require(items.all { it.id.matches(Regex("[a-z0-9]+(-[a-z0-9]+)*")) && it.name.isNotBlank() && it.subcategory.isNotBlank() && it.uses.all(validUses::contains) })
        require(ActivityProfile.entries.all { p -> p.variants.all { variant ->
            val matches = items.filter { it.matches(ActivityRequest(p, variant)) }
            listOf(ClothingCategory.BASE, ClothingCategory.LOWER, ClothingCategory.FOOTWEAR).all { category ->
                matches.any { it.category == category }
            }
        } })
    }
    override fun item(id: String) = byId.getValue(id)
}

object MasterCatalog {
    @Volatile private var loaded: ClothingCatalog? = null

    fun get(context: Context): ClothingCatalog = loaded ?: synchronized(this) {
        loaded ?: read(context.assets.open("catalog.json").bufferedReader().use { it.readText() }).also { loaded = it }
    }

    internal fun read(json: String): ClothingCatalog {
        val root = JSONObject(json)
        require(root.getInt("schema") == 1)
        val items = root.getJSONArray("items")
        return OfflineCatalog((0 until items.length()).map { index ->
            val row = items.getJSONObject(index)
            val uses = row.getJSONArray("uses")
            CatalogItem(row.getString("id"), row.getString("name"),
                ClothingCategory.valueOf(row.getString("category")), row.getString("subcategory"),
                EquipmentRole.valueOf(row.getString("role")),
                (0 until uses.length()).map(uses::getString).toSet(),
                listOf("insulation", "breathability", "moisture", "wind", "water", "layering", "intensity", "exposure",
                    "weather", "uv", "upf", "quick_drying", "reflectivity", "traction")
                    .associateWith { if (row.isNull(it)) null else row.getString(it) }, row.optJSONObject("style")?.garmentStyle(),
                row.optJSONObject("refinement")?.clothingRefinement() ?: ClothingRefinement())
        }, root.optJSONObject("style_reference")?.styleReference() ?: StyleReference())
    }
}

data class Outfit(val items: List<CatalogItem>, val advice: List<String>, val presentation: ClothingPresentation = ClothingPresentation.NEUTRAL) {
    fun label(item: CatalogItem): String = item.clothingLabel(presentation)
    fun rows(): List<Pair<ClothingCategory, String>> = items.groupBy { it.category }.entries.sortedBy { it.key.ordinal }.map { (category, matches) ->
        val label = when (category) {
            ClothingCategory.BASE -> "Base"
            ClothingCategory.MIDDLE -> "Middle"
            ClothingCategory.OUTER -> "Outer"
            ClothingCategory.LOWER -> "Lower body"
            ClothingCategory.FOOTWEAR -> "Footwear"
            ClothingCategory.SOCKS -> "Socks"
            ClothingCategory.ACCESSORY -> "Accessories"
            ClothingCategory.EQUIPMENT -> "Equipment"
        }
        category to ("$label · " + matches.joinToString(", ") { this.label(it) + if (it.role == EquipmentRole.ESSENTIAL) " (essential)" else "" })
    }

    fun lines() = rows().map { it.second }

    fun summary() = (lines() + advice).joinToString("\n")
}

class RecommendationEngine(private val catalog: ClothingCatalog) {
    // Each engine belongs to one forecast surface. Bound the cache for long timelines.
    private val recent = LinkedHashMap<Pair<ActivityRequest,List<ForecastHour>>,Outfit>()

    @Synchronized
    fun recommend(request: ActivityRequest, hours: List<ForecastHour>): Outfit {
        if (request.style.isEmpty()) return compute(request, hours)
        val key = request.copy(style=request.style.toSet()) to hours.toList()
        recent[key]?.let { return it }
        if (recent.size >= 48) recent.remove(recent.keys.first())
        return compute(request, hours).copy(presentation = request.style.clothingPresentation()).also { recent[key] = it }
    }

    private fun compute(request: ActivityRequest, hours: List<ForecastHour>): Outfit {
        if (request.profile == ActivityProfile.MOTORCYCLING) return catalog.personalize(motorcycleOutfit(catalog, request, hours), request, null, true)
        val temperatures = hours.mapNotNull { it.apparent ?: it.temperature }
        val cold = temperatures.minOrNull()
        val warm = temperatures.maxOrNull()
        // This is a clothing preference threshold, independent of the provider's apparent temperature model.
        val comfort = cold?.plus(request.sensitivity.coerceIn(-1, 1) * 3)
        val extended = request.duration.toMinutes() >= 120
        val moving = request.exertion != Exertion.LIGHT
        val resting = request.variant in setOf("Stationary", "Spectating", "Overnight", "Cart", "Ice", "Shore")
        val exposed = request.variant in setOf("Mountain", "Winter", "Boat", "Road", "Ice")
        val coldWeather = comfort != null && comfort < 5
        val freezing = (comfort ?: 0.0) < 0 || (cold ?: 0.0) < 0 || hours.any { (it.temperature ?: 0.0) < 0 }
        val rain = hours.any { (it.rain ?: 0.0) >= 40 || it.hasPrecipitation() }
        val freezingRain = hours.any(ForecastHour::hasFreezingRain)
        val thunderstorm = hours.any(ForecastHour::hasThunderstorm)
        val sustainedRain = hours.zipWithNext().any { (first, next) ->
            first.start.plusSeconds(3600) == next.start && first.hasPrecipitation() && next.hasPrecipitation()
        }
        val heavyRain = hours.any(ForecastHour::hasHeavyRain)
        val wind = hours.any { (it.peakWind() ?: 0.0) >= 25 }
        val snow = hours.any(ForecastHour::hasSnow)
        val poorVisibility = hours.any { it.code in setOf(45, 48) || it.visibility?.let { metres -> metres in 0.0..1000.0 } == true }
        val pedestrian = request.profile in setOf(ActivityProfile.EVERYDAY, ActivityProfile.WALKING)
        val sun = hours.any { it.daylight != false && (it.uv ?: 0.0) >= 3 }
        val cycling = request.profile == ActivityProfile.CYCLING
        val running = request.profile == ActivityProfile.RUNNING
        val matched = catalog.items.filter { it.matches(request) && (it.uses.isNotEmpty()) }
        val needsHelmet = matched.any { it.subcategory == "helmet" && it.role == EquipmentRole.ESSENTIAL }
        val variantUse = "${request.profile.name}/${request.variant}"
        val items = buildList {
            for (category in listOf(ClothingCategory.BASE, ClothingCategory.LOWER, ClothingCategory.FOOTWEAR, ClothingCategory.SOCKS)) {
                (matched.firstOrNull { it.category == category && variantUse in it.uses }
                    ?: matched.firstOrNull { it.category == category })?.let { add(it) }
            }
            fun addItem(id: String) { add(catalog.item(id)) }
            fun replace(category: ClothingCategory, id: String) {
                removeAll { it.category == category }
                addItem(id)
            }
            if (coldWeather && request.profile != ActivityProfile.WINTER_SPORTS) {
                if (request.profile in setOf(ActivityProfile.EVERYDAY, ActivityProfile.WALKING)) {
                    replace(ClothingCategory.BASE, "thermal-top")
                } else addItem("thermal-top")
            }
            if (request.profile == ActivityProfile.EVERYDAY && comfort != null && comfort >= 26) replace(ClothingCategory.LOWER, "shorts")
            if (freezing) addItem("thermal-leggings")
            if (comfort != null && comfort < (if (moving && !resting) 9 else 15)) addItem("fleece-midlayer")
            if (comfort != null && comfort in 15.0..<20.0 && (!moving || request.profile == ActivityProfile.GOLF))
                addItem(if (request.profile == ActivityProfile.GOLF) "golf-vest" else "light-sweater")
            if (freezing && request.profile != ActivityProfile.WINTER_SPORTS) addItem(if (moving && comfort!! > -15) "packable-insulated-jacket" else "insulated-coat")
            if (cycling && comfort != null && comfort < 14) {
                addItem("arm-warmers")
                if (comfort < 8) replace(ClothingCategory.LOWER, "cycling-tights") else addItem("leg-warmers")
                if (comfort < 5 || rain) addItem("shoe-covers")
                addItem("cycling-gloves")
            }
            if (running && comfort != null && comfort < 12) replace(ClothingCategory.LOWER, "running-tights")
            if (rain) {
                addItem(when (request.profile) {
                    ActivityProfile.CYCLING -> "cycling-rain-jacket"
                    ActivityProfile.GOLF -> "breathable-waterproof-golf-jacket"
                    ActivityProfile.OUTDOOR_WORK -> "work-rain-jacket"
                    else -> "waterproof-shell"
                })
                if (extended) addItem("waterproof-overtrousers")
            } else if (wind || (cycling && comfort != null && comfort < 18)) {
                addItem(when {
                    cycling -> "wind-vest"
                    running -> "ventilated-running-shell"
                    else -> "wind-resistant-shell"
                })
            } else if (comfort != null && comfort in 0.0..<16.0 && (!moving || exposed)) {
                addItem("light-everyday-jacket")
            }
            if (!snow && !freezingRain && (heavyRain || sustainedRain) && pedestrian) {
                replace(ClothingCategory.FOOTWEAR, "waterproof-walking-shoes")
            } else if (rain && !snow && request.profile == ActivityProfile.HIKING &&
                none { it.category == ClothingCategory.FOOTWEAR && variantUse in it.uses }) replace(ClothingCategory.FOOTWEAR, "water-resistant-trail-footwear")
            if (request.profile == ActivityProfile.CAMPING && comfort != null && comfort >= 22 && !rain) addItem("camp-sandals")
            if ((snow || freezingRain && pedestrian) && !cycling && !running &&
                request.profile !in setOf(ActivityProfile.WINTER_SPORTS, ActivityProfile.OUTDOOR_WORK) &&
                none { it.category == ClothingCategory.FOOTWEAR && variantUse in it.uses }) replace(ClothingCategory.FOOTWEAR, "insulated-winter-boots")
            if (freezingRain && request.profile == ActivityProfile.HIKING) addItem("traction-suited-to-terrain")
            if (poorVisibility && (pedestrian || cycling || running)) addItem("reflective-vest")
            if (none { it.category == ClothingCategory.SOCKS }) addItem(if (coldWeather) "warm-socks" else "lightweight-socks")
            if (coldWeather) {
                if (!needsHelmet) addItem("warm-hat")
                addItem(if (request.profile == ActivityProfile.OUTDOOR_WORK) "insulated-work-gloves" else "insulated-gloves")
            }
            if (sun) {
                if (!coldWeather && !needsHelmet) addItem("sun-hat")
                addItem("sunglasses")
                addItem("sunscreen")
            }
            addAll(matched.filter {
                it.role == EquipmentRole.ESSENTIAL ||
                    (it.category in setOf(ClothingCategory.ACCESSORY, ClothingCategory.EQUIPMENT) &&
                        it.id !in setOf("arm-warmers", "leg-warmers", "cycling-gloves", "camera-rain-cover") &&
                        when (it.properties["weather"]) {
                            "cold" -> coldWeather
                            "wet" -> rain
                            "sun" -> sun
                            "dark" -> hours.any { hour -> hour.daylight == false }
                            "insects" -> comfort != null && comfort >= 15 && extended
                            else -> true
                        } &&
                        (extended || variantUse in it.uses || it.category == ClothingCategory.ACCESSORY)) ||
                    (it.id == "camera-rain-cover" && rain) ||
                    (variantUse in it.uses && it.category == ClothingCategory.OUTER) ||
                    (request.profile == ActivityProfile.WINTER_SPORTS && it.category == ClothingCategory.OUTER)
            })
        }.distinctBy { it.id }
        val advice = buildList {
            if (thunderstorm) add("Thunderstorms are indicated. Check official alerts and plan indoor shelter.")
            if (freezingRain) add("Freezing rain is indicated. Check ice and route advisories before going out.")
            if (poorVisibility) add("Visibility may be reduced. Reassess your route and use suitable visibility equipment.")
            if (rain && pedestrian && !thunderstorm && !freezingRain) {
                if (wind) add("Use the rain shell in gusts instead of relying on an umbrella.")
                else if (!heavyRain && hours.filter(ForecastHour::hasPrecipitation).takeIf { it.isNotEmpty() }
                        ?.all { it.peakWind()?.let { speed -> speed < 25.0 } == true } == true)
                    add("A compact umbrella is an option for calm, lighter rain.")
            }
            if (cold == null) add("Forecast temperature unavailable. Check conditions before choosing layers.")
            if (cold != null && warm != null && warm - cold >= 8) add("Use removable layers for the temperature swing.")
            if (moving) add("Start in breathable layers and keep a dry layer for breaks.")
            if (resting && (coldWeather || extended)) add("Keep insulation accessible for low-movement periods.")
            if (exposed && wind) add("Choose layers for exposed sections and reassess conditions locally.")
            if (request.variant in setOf("Winter", "Mountain", "Ice") || request.profile == ActivityProfile.WINTER_SPORTS)
                add("Check local terrain, ice or snow reports and any applicable official advisories before setting out.")
            if (extended && (coldWeather || rain)) add("Pack a dry change for a long outing.")
            if (hours.any { (it.humidity ?: 0.0) >= 80 && (it.temperature ?: it.apparent ?: 0.0) >= 20 }) add("Humid conditions favor quick-drying, ventilated fabrics.")
            if (cycling && (wind || coldWeather)) add("Pack a wind layer for exposed riding and descents.")
            if (hours.any { it.daylight == false } && request.profile != ActivityProfile.EVERYDAY) add("Carry lighting and make yourself visible in low light.")
            if (sun) add("Check sunglasses for a UV400 or 99–100% UVA/UVB label. Tint and polarization alone do not establish UV protection.")
            if (needsHelmet && coldWeather) add("Use head coverage only if it is compatible with your helmet and preserves its fit.")
            if (sun && (coldWeather || needsHelmet)) add("Plan shade and cover exposed skin while using the recommended headwear.")
            if (cold != null && cold <= -20) add("Very cold conditions. Limit exposure and cover exposed skin.")
            if (warm != null && warm >= 35) add("Plan shade, water and breaks during high heat.")
            if (request.profile == ActivityProfile.OUTDOOR_WORK) add("Follow the protective equipment requirements for your task and worksite.")
        }
        return catalog.personalize(Outfit(items, advice), request, comfort, rain || snow || wind || thunderstorm || freezingRain || poorVisibility || temperatures.size != hours.size || cold == null, cold != null && cold < 15)
    }
}
