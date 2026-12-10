package com.wearcast.app

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class MotorcycleWindshield(val label: String) {
    NONE("None"), FLYSCREEN("Small flyscreen"), PARTIAL("Partial"), TOURING("Touring"), ADJUSTABLE("Adjustable")
}

enum class MotorcycleFairing(val label: String) {
    NAKED("Naked"), PARTIAL("Partial"), FULL("Full"), TOURING("Touring")
}

data class MotorcycleSetup(
    val speedKmh: Int,
    val heading: Int? = null,
    val windshield: MotorcycleWindshield = MotorcycleWindshield.NONE,
    val fairing: MotorcycleFairing = MotorcycleFairing.NAKED,
    val heatedGrips: Boolean = false,
    val heatedSeat: Boolean = false,
    val heatedClothing: Boolean = false,
    val restMinutes: Int? = null,
    val luggageLiters: Int? = null,
    val elevationGainMeters: Int? = null
) {
    init {
        require(speedKmh in 0..160)
        require(heading == null || heading in 0..359)
        require(restMinutes == null || restMinutes in 0..1440)
        require(luggageLiters == null || luggageLiters in 0..300)
        require(elevationGainMeters == null || elevationGainMeters in 0..9000)
    }
}

internal fun suggestedMotorcycleSetup(variant: String) = MotorcycleSetup(when (variant) {
    "Highway", "Long-distance touring" -> 100
    "Off-road", "Enduro", "Motocross" -> 30
    "Weekend riding", "Sport", "Cruiser", "Adventure", "Dual-sport" -> 65
    else -> 45
})

internal data class RidingAirflow(val low: Double, val high: Double, val crosswind: Double?)

internal fun estimatedRidingAirflow(speed: Double, wind: Double, heading: Int?, windFrom: Double?): RidingAirflow {
    require(speed.isFinite() && speed >= 0 && wind.isFinite() && wind >= 0)
    if (heading == null || windFrom == null || !windFrom.isFinite()) {
        return RidingAirflow(abs(speed - wind), speed + wind, null)
    }
    // Weather direction is where the wind comes from, so a headwind adds to riding speed.
    val difference = Math.toRadians(windFrom - heading)
    val crosswind = abs(wind * sin(difference))
    val resultant = hypot(speed + wind * cos(difference), crosswind)
    return RidingAirflow(resultant, resultant, crosswind)
}

internal fun motorcycleOutfit(catalog: ClothingCatalog, request: ActivityRequest, hours: List<ForecastHour>): Outfit {
    val setup = request.motorcycle ?: suggestedMotorcycleSetup(request.variant)
    val offRoad = request.variant in setOf("Off-road", "Enduro", "Motocross")
    val longRide = request.duration.toMinutes() >= 120 || request.variant == "Long-distance touring"
    val temperatures = hours.mapNotNull { it.temperature ?: it.apparent }
    val cool = temperatures.any { it + request.sensitivity.coerceIn(-1, 1) * 3 < 12 }
    val hot = temperatures.any { it >= 28 } || hours.any { (it.apparent ?: 0.0) >= 32 }
    val wet = hours.any { (it.rain ?: 0.0) >= 40 || (it.precipitationMm ?: 0.0) > 0 ||
        it.code in setOf(51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82, 95, 96, 99) }
    val iceConcern = hours.any { it.code in setOf(56, 57, 66, 67, 71, 73, 75, 77, 85, 86) ||
        ((it.temperature ?: Double.MAX_VALUE) <= 2 && (it.rain ?: 0.0) >= 40) }
    // Heat and cold can both occur over a long ride, so keep the insulation removable.
    val essentials = listOf(
        if (offRoad) "moto-motocross-helmet" else "moto-full-face-motorcycle-helmet",
        if (offRoad) "moto-off-road-goggles" else "moto-clear-visor-or-compatible-eye-protection",
        if (hot) "moto-ventilated-armored-jacket" else "moto-armored-motorcycle-jacket",
        if (hot) "moto-ventilated-armored-trousers" else "moto-armored-motorcycle-trousers",
        if (wet) "moto-waterproof-riding-gloves" else "moto-protective-riding-gloves",
        if (offRoad) "moto-off-road-boots" else "moto-protective-riding-boots"
    )
    val options = buildList {
        add(if (cool) "moto-thermal-riding-shirt" else "moto-wicking-riding-shirt")
        add(if (cool) "moto-thermal-riding-socks" else "moto-wicking-riding-socks")
        if (cool) add("moto-insulated-riding-liner")
        if (cool && setup.heatedClothing) add("moto-heated-vest")
        if (wet) addAll(listOf("moto-one-piece-rain-oversuit", "moto-anti-fog-visor-insert"))
        if (offRoad) addAll(listOf("moto-off-road-body-armor", "moto-knee-armor"))
        if (hot || longRide) add("moto-drinking-water")
        if (longRide) addAll(listOf("moto-roadside-first-aid-kit", "moto-emergency-contact-information",
            "moto-compatible-tire-repair-kit", "moto-waterproof-document-pouch"))
        if ((setup.luggageLiters ?: 0) > 0 && wet) add("moto-motorcycle-dry-bag")
        if ((setup.luggageLiters ?: 0) > 0 && longRide) add("moto-spare-dry-clothing")
    }
    val advice = buildList {
        add("Check protective fit, condition and applicable certification on each item. Plan before departure.")
        if (hours.isEmpty()) add("No complete forecast window. Review the baseline protective gear and refresh before planning.")
        if (cool) add("Plan removable insulation and wind protection. Airflow can increase cooling, especially when clothing is wet.")
        if (hot) add("Use ventilated protective gear and plan hydration and cooling breaks.")
        if (wet) add("Prepare rain protection, a clear visor and compatible anti-fog equipment. Forecasts cannot establish road grip.")
        if (iceConcern) add("Freezing or wintry precipitation is possible. Check road reports and consider postponing.")
        if (hours.any { it.code in setOf(95, 96, 99) }) {
            add("Thunderstorms are forecast. Check local alerts and plan to delay or stop somewhere sheltered.")
        }
        if (hours.any { (it.gusts ?: it.wind ?: 0.0) >= 35 }) add("Strong gusts may affect exposed sections. Check local conditions.")
        if (hours.any { (it.visibility ?: Double.MAX_VALUE) < 1000 }) add("Low visibility is forecast. Check official guidance.")
        if (longRide) add("Plan rest stops and check that roadside equipment matches your motorcycle and tires.")
        setup.restMinutes?.takeIf { it > 0 }?.let {
            add("Planned off-bike stops total $it min. Keep a removable layer accessible for breaks.")
        }
        setup.luggageLiters?.let {
            add("Entered luggage capacity: $it L. Check packed volume, load limits and secure attachment before departure.")
        }
        setup.elevationGainMeters?.takeIf { it > 0 }?.let {
            add("Entered elevation gain: $it m. Check an additional forecast for the higher sections of the ride.")
        }
        if (cool && (setup.heatedGrips || setup.heatedSeat || setup.heatedClothing)) {
            add("Use only installed, compatible heating equipment and confirm the manufacturer's electrical limits.")
        }
        if (request.variant == "Passenger") add("Prepare separate protective gear and comfort layers for the passenger.")
    }
    return Outfit((essentials + options).distinct().map(catalog::item), advice)
}
