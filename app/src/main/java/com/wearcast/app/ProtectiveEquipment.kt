package com.wearcast.app

import androidx.annotation.DrawableRes

const val GEAR_TAXONOMY_VERSION = "1.0.0"

enum class GearCategory(val label: String) {
    RESPIRATORY("Respiratory protection"),
    EYE_PROTECTION("Eye protection"),
    SUN_PROTECTION("Sun & UV protection"),
    HEAT_HYDRATION("Heat & hydration"),
    COLD_EXPOSURE("Cold protection"),
    WIND_RAIN("Wind & rain protection"),
    TRACTION_WINTER("Snow & ice traction"),
    VISIBILITY("Low-light visibility"),
    OUTDOOR_CONTEXT("Outdoor context")
}

enum class GearRecommendationStatus(val label: String) {
    CONDITIONAL("Conditional"),
    RECOMMENDED("Recommended"),
    OPTIONAL("Optional")
}

/**
 * Distinct environmental protective equipment taxonomy.
 * IDs use the `gear-*` prefix and never collide with or modify the 797 clothing items in catalog.json.
 */
data class GearType(
    val id: String,
    val displayName: String,
    val category: GearCategory,
    val supportedHazards: Set<String>,
    val contraindications: List<String>,
    val certificationStandard: String,
    val evidenceRefs: List<String>,
    val activationRuleIds: Set<String>,
    val why: String,
    val whenToUse: String,
    val limitations: String,
    val linkedCatalogIds: Set<String> = emptySet(),
    @DrawableRes val iconRes: Int = R.drawable.wc_protection,
    val taxonomyVersion: String = GEAR_TAXONOMY_VERSION
)

data class RecommendedGear(
    val gear: GearType,
    val status: GearRecommendationStatus,
    val reason: String,
    val whenToUse: String,
    val limitations: String,
    val ownedMatchName: String? = null
) {
    val ownershipLabel: String
        get() = if (ownedMatchName != null) "Owned option: $ownedMatchName (verify condition & label)" else "Not linked in wardrobe"
}

object ProtectiveEquipmentCatalog {
    val items: List<GearType> = listOf(
        GearType(
            id = "gear-respirator-n95",
            displayName = "NIOSH-approved N95 particulate respirator",
            category = GearCategory.RESPIRATORY,
            supportedHazards = setOf("pm2_5", "pm10", "wildfire_smoke", "airborne_dust"),
            contraindications = listOf(
                "Never for infants or toddlers under age 2.",
                "NIOSH does not approve child-sized respirators; do not auto-assign adult respirators to minors.",
                "Does not filter gases (ozone, NO2, SO2, CO) or oxygen-deficient atmospheres.",
                "Do not use as a substitute for official evacuation or shelter-in-place instructions.",
                "Consult a clinician before use if you have heart or lung conditions."
            ),
            certificationStandard = "NIOSH-approved N95 (two headbands, tight facial seal); P100 is a higher-filtration particulate alternative; FFP2/FFP3 apply under European EN 149 where regionally certified.",
            evidenceRefs = listOf(
                "https://www.cdc.gov/niosh/bulletin/2023/wildfire-smoke.html",
                "https://www.cdc.gov/niosh/ppe/php/community-respirators-masks/index.html",
                "https://www.cdc.gov/wildfires/safety/how-to-safely-stay-safe-during-a-wildfire.html"
            ),
            activationRuleIds = setOf("AQ-PM-USG-ADULT", "AQ-PM-UNHEALTHY-ADULT", "AQ-PM-VERY-UNHEALTHY-ADULT", "AQ-PM-EU-POOR-ADULT"),
            why = "Verified elevated fine particulate matter (PM2.5/PM10) when outdoor adult exposure cannot be avoided.",
            whenToUse = "Only during unavoidable outdoor particulate exposure; staying indoors with clean filtered air remains the primary precaution.",
            limitations = "Requires a tight facial seal (facial hair breaks the seal); cloth and surgical masks are not equivalent for fine smoke particles. Adds breathing and heat load; stop and move indoors if dizzy or short of breath. Occupational use requires an employer respiratory protection program.",
            iconRes = R.drawable.wc_respirator
        ),
        GearType(
            id = "gear-protective-eyewear",
            displayName = "Wrap-around protective eyewear",
            category = GearCategory.EYE_PROTECTION,
            supportedHazards = setOf("wildfire_smoke", "airborne_dust", "high_wind", "pollen"),
            contraindications = listOf("Does not replace evacuation or respiratory precautions in heavy smoke."),
            certificationStandard = "Verify impact or wrap-around coverage per manufacturer instructions.",
            evidenceRefs = listOf("https://www.cdc.gov/wildfires/safety/how-to-safely-stay-safe-during-a-wildfire.html"),
            activationRuleIds = setOf("AQ-SMOKE-DUST-EYE", "POLLEN-EYE", "WIND-EYE"),
            why = "Helps shield eyes from wind-blown dust, smoke irritation, or airborne pollen.",
            whenToUse = "When outdoors in dusty, windy, smoky, or high-pollen conditions.",
            limitations = "Standard eyeglasses leave side gaps; eyewear does not filter inhaled air.",
            linkedCatalogIds = setOf("sunglasses", "cycling-glasses", "snow-goggles"),
            iconRes = R.drawable.wc_glasses
        ),
        GearType(
            id = "gear-uv-sunglasses",
            displayName = "UV400 / 99–100% UVA+UVB sunglasses",
            category = GearCategory.SUN_PROTECTION,
            supportedHazards = setOf("uv_moderate", "uv_high", "uv_very_high", "uv_extreme"),
            contraindications = listOf("Check lens label; dark tint or polarization alone does not confirm UV protection."),
            certificationStandard = "UV400 or 99–100% UVA and UVB protection label.",
            evidenceRefs = listOf("https://www.epa.gov/sunsafety/learn-about-uv-index"),
            activationRuleIds = setOf("UV-MODERATE", "UV-HIGH", "UV-VERY-HIGH", "UV-EXTREME"),
            why = "Protects eyes from ultraviolet exposure during daylight hours.",
            whenToUse = "Outdoors whenever UV index is 3 or higher, or around reflective snow, water, or sand.",
            limitations = "WearCast cannot inspect your sunglasses; verify the UV rating on the product label.",
            linkedCatalogIds = setOf("sunglasses", "cycling-glasses", "polarized-glasses"),
            iconRes = R.drawable.wc_glasses
        ),
        GearType(
            id = "gear-sun-hat-upf",
            displayName = "Wide-brimmed sun hat & verified UPF clothing",
            category = GearCategory.SUN_PROTECTION,
            supportedHazards = setOf("uv_moderate", "uv_high", "uv_very_high", "uv_extreme"),
            contraindications = listOf("Check helmet compatibility for cycling or snow sports."),
            certificationStandard = "Verified UPF garment rating or tightly woven fabric; shade remains primary.",
            evidenceRefs = listOf("https://www.epa.gov/sunsafety/learn-about-uv-index"),
            activationRuleIds = setOf("UV-MODERATE", "UV-HIGH", "UV-VERY-HIGH", "UV-EXTREME"),
            why = "Reduces direct ultraviolet exposure on face, neck, and skin.",
            whenToUse = "During daylight when UV index reaches 3+, especially 10 AM–4 PM.",
            limitations = "Do not assume unrated thin fabrics provide UPF protection; combine with shade.",
            linkedCatalogIds = setOf("sun-hat", "sun-sleeves"),
            iconRes = R.drawable.wc_cap
        ),
        GearType(
            id = "gear-sunscreen",
            displayName = "Broad-spectrum sunscreen (SPF 30+)",
            category = GearCategory.SUN_PROTECTION,
            supportedHazards = setOf("uv_moderate", "uv_high", "uv_very_high", "uv_extreme"),
            contraindications = listOf("Informational gear reminder only; check product label and pediatric guidance for infants."),
            certificationStandard = "Broad-spectrum UVA/UVB sunscreen per regional labeling.",
            evidenceRefs = listOf("https://www.epa.gov/sunsafety/learn-about-uv-index"),
            activationRuleIds = setOf("UV-MODERATE", "UV-HIGH", "UV-VERY-HIGH", "UV-EXTREME"),
            why = "Helps protect exposed skin during elevated UV periods.",
            whenToUse = "Before outdoor exposure when UV index is 3+ and reapply every 2 hours or after sweating/swimming.",
            limitations = "Informational guidance only; does not calculate personal burn time or replace shade.",
            linkedCatalogIds = setOf("sunscreen"),
            iconRes = R.drawable.wc_uv
        ),
        GearType(
            id = "gear-hydration-bottle",
            displayName = "Drinking water bottle",
            category = GearCategory.HEAT_HYDRATION,
            supportedHazards = setOf("heat_caution", "heat_high", "extended_outdoor"),
            contraindications = listOf("Informational hydration reminder; not medical fluid dosing advice."),
            certificationStandard = "Standard reusable water bottle or hydration pack.",
            evidenceRefs = listOf("https://www.weather.gov/safety/heat"),
            activationRuleIds = setOf("HEAT-CAUTION", "HEAT-HIGH"),
            why = "Supports hydration during warm weather or sustained outdoor activity.",
            whenToUse = "Carry when outdoor temperatures or heat index are elevated or outings are prolonged.",
            limitations = "Water alone does not prevent heat illness; seek shade, rest, and reduce exertion in high heat.",
            linkedCatalogIds = setOf("water-bottle", "water-bottles", "insulated-water-bottle", "hydration-belt", "hydration-vest"),
            iconRes = R.drawable.wc_bottle
        ),
        GearType(
            id = "gear-cooling-towel",
            displayName = "Breathable shade & cooling towel",
            category = GearCategory.HEAT_HYDRATION,
            supportedHazards = setOf("heat_high"),
            contraindications = listOf("Never substitutes for moving to air-conditioned shelter during extreme heat warnings."),
            certificationStandard = "General comfort accessory.",
            evidenceRefs = listOf("https://www.weather.gov/safety/heat"),
            activationRuleIds = setOf("HEAT-HIGH"),
            why = "Aids evaporative comfort during hot conditions when paired with rest and shade.",
            whenToUse = "During high heat when outdoor time cannot be moved to cooler hours.",
            limitations = "Effectiveness drops in very high humidity; reduce exertion and monitor for heat exhaustion symptoms.",
            iconRes = R.drawable.wc_heat
        ),
        GearType(
            id = "gear-cold-extremities",
            displayName = "Insulated gloves, warm footwear & thermal face covering",
            category = GearCategory.COLD_EXPOSURE,
            supportedHazards = setOf("cold_freezing", "extreme_cold", "wind_chill"),
            contraindications = listOf("A thermal neck gaiter or scarf is NOT respiratory filtration for air pollution."),
            certificationStandard = "General cold-weather protective clothing.",
            evidenceRefs = listOf("https://www.weather.gov/safety/cold-wind-chill-chart"),
            activationRuleIds = setOf("COLD-FREEZING", "COLD-EXTREME"),
            why = "Protects fingers, toes, and exposed skin against freezing temperatures and wind chill.",
            whenToUse = "When temperatures or wind chill drop near or below freezing.",
            limitations = "Thermal face coverings do not filter fine smoke particles or gases; limit exposure in severe cold.",
            linkedCatalogIds = setOf("insulated-gloves", "insulated-work-gloves", "neck-gaiter", "insulated-winter-boots"),
            iconRes = R.drawable.wc_mitten
        ),
        GearType(
            id = "gear-wind-shell",
            displayName = "Wind-resistant outer shell",
            category = GearCategory.WIND_RAIN,
            supportedHazards = setOf("high_wind"),
            contraindications = listOf("Avoid exposed areas or tall trees during severe wind gusts or warnings."),
            certificationStandard = "General wind-resistant garment.",
            evidenceRefs = listOf("https://www.weather.gov/safety/wind"),
            activationRuleIds = setOf("WIND-STRONG", "WIND-GALE"),
            why = "Blocks convective heat loss and blowing debris during gusty wind.",
            whenToUse = "When sustained winds or gusts are elevated.",
            limitations = "Does not make hazardous high-wind exposure safe.",
            linkedCatalogIds = setOf("wind-resistant-shell", "wind-vest", "ventilated-running-shell"),
            iconRes = R.drawable.wc_windbreaker
        ),
        GearType(
            id = "gear-waterproof-shell",
            displayName = "Waterproof shell & rain footwear",
            category = GearCategory.WIND_RAIN,
            supportedHazards = setOf("rain", "heavy_rain"),
            contraindications = listOf("Do not rely on an umbrella in strong gusts or thunderstorms."),
            certificationStandard = "Verify waterproof seams/membrane; water-resistant finishes can soak through in sustained rain.",
            evidenceRefs = listOf("https://www.weather.gov/safety/flood"),
            activationRuleIds = setOf("PRECIP-RAIN", "PRECIP-HEAVY"),
            why = "Keeps core layers and feet dry during precipitation.",
            whenToUse = "When rain is active or forecast along your outing.",
            limitations = "Does not protect against flooding or lightning; check official advisories.",
            linkedCatalogIds = setOf("waterproof-shell", "waterproof-overtrousers", "waterproof-walking-shoes", "cycling-rain-jacket", "work-rain-jacket"),
            iconRes = R.drawable.wc_rain_jacket
        ),
        GearType(
            id = "gear-winter-traction",
            displayName = "Winter footwear & terrain traction aids",
            category = GearCategory.TRACTION_WINTER,
            supportedHazards = setOf("snow", "freezing_rain", "ice"),
            contraindications = listOf("Traction devices do not guarantee safe footing on glare ice or steep terrain."),
            certificationStandard = "Match traction device to surface (urban ice cleats vs trail microspikes).",
            evidenceRefs = listOf("https://www.weather.gov/safety/winter"),
            activationRuleIds = setOf("PRECIP-SNOW", "PRECIP-ICE"),
            why = "Improves footing on snow-covered or icy surfaces.",
            whenToUse = "When snow accumulation, freezing rain, or sub-freezing wet surfaces are forecast.",
            limitations = "Remove metal spikes indoors and on smooth tile; postpone travel during freezing rain advisories.",
            linkedCatalogIds = setOf("traction-suited-to-terrain", "insulated-winter-boots"),
            iconRes = R.drawable.wc_boot_traction
        ),
        GearType(
            id = "gear-visibility-reflective",
            displayName = "Reflective layer & headlamp / personal light",
            category = GearCategory.VISIBILITY,
            supportedHazards = setOf("low_visibility", "darkness"),
            contraindications = listOf("Verify batteries and visibility placement before starting."),
            certificationStandard = "General high-visibility or reflective personal gear; workplace high-vis requires ANSI/ISO standards.",
            evidenceRefs = listOf("https://www.weather.gov/safety/fog"),
            activationRuleIds = setOf("VIS-LOW", "VIS-DARK"),
            why = "Increases personal visibility to others and illuminates routes in fog or darkness.",
            whenToUse = "When visibility is reduced (≤ 1 km / fog) or outdoor travel extends after sunset.",
            limitations = "Does not replace cautious routing away from low-visibility traffic.",
            linkedCatalogIds = setOf("reflective-vest", "headlamp", "front-and-rear-lights", "visibility-gear"),
            iconRes = R.drawable.wc_headlamp
        )
    )

    private val byId = items.associateBy { it.id }

    fun gear(id: String): GearType = byId.getValue(id)

    fun allIds(): Set<String> = byId.keys

    /**
     * Checks whether the user has a READY wardrobe item linked to a non-respiratory gear type.
     * Never infers PPE certification or respirator ownership automatically.
     */
    internal fun findOwnedMatch(gear: GearType, owned: List<WardrobeItem>?): String? {
        if (owned.isNullOrEmpty() || gear.linkedCatalogIds.isEmpty()) return null
        if (gear.category == GearCategory.RESPIRATORY) return null
        return owned.firstOrNull { item ->
            item.availability == GarmentAvailability.READY && item.catalogId != null && item.catalogId in gear.linkedCatalogIds
        }?.name
    }
}
