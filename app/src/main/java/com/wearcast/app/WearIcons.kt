package com.wearcast.app

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

@Composable
internal fun WearIcon(@DrawableRes resource: Int, description: String? = null, size: Int = 22, tint: Color = MaterialTheme.colorScheme.primary) {
    Icon(painterResource(resource), description, Modifier.size(size.dp), tint)
}

internal data class WeatherVisual(val label: String, @DrawableRes val icon: Int) {
    val key: String
        get() = when (icon) {
            R.drawable.wc_sun -> "clear_day"
            R.drawable.wc_moon -> "clear_night"
            R.drawable.wc_partly -> "partly_cloudy_day"
            R.drawable.wc_partly_night -> "partly_cloudy_night"
            R.drawable.wc_overcast -> "overcast"
            R.drawable.wc_fog -> "fog"
            R.drawable.wc_freezing_fog -> "freezing_fog"
            R.drawable.wc_drizzle -> "drizzle"
            R.drawable.wc_freezing -> "freezing_precipitation"
            R.drawable.wc_rain_light -> "rain_light"
            R.drawable.wc_rain -> "rain_moderate"
            R.drawable.wc_rain_heavy -> "rain_heavy"
            R.drawable.wc_snow -> "snow"
            R.drawable.wc_storm -> "thunderstorm"
            else -> "unknown"
        }
}

internal fun weatherVisual(code: Int?, daylight: Boolean? = null): WeatherVisual = when (code) {
    0 -> if (daylight == false) WeatherVisual("Clear night", R.drawable.wc_moon) else WeatherVisual("Clear", R.drawable.wc_sun)
    1 -> WeatherVisual("Mostly clear", if (daylight == false) R.drawable.wc_partly_night else R.drawable.wc_partly)
    2 -> WeatherVisual("Partly cloudy", if (daylight == false) R.drawable.wc_partly_night else R.drawable.wc_partly)
    3 -> WeatherVisual("Overcast", R.drawable.wc_overcast)
    45 -> WeatherVisual("Fog", R.drawable.wc_fog)
    48 -> WeatherVisual("Freezing fog", R.drawable.wc_freezing_fog)
    51 -> WeatherVisual("Light drizzle", R.drawable.wc_drizzle)
    53 -> WeatherVisual("Moderate drizzle", R.drawable.wc_drizzle)
    55 -> WeatherVisual("Dense drizzle", R.drawable.wc_drizzle)
    56, 57 -> WeatherVisual("Freezing drizzle", R.drawable.wc_freezing)
    61, 80 -> WeatherVisual("Light rain", R.drawable.wc_rain_light)
    63, 81 -> WeatherVisual("Moderate rain", R.drawable.wc_rain)
    65, 82 -> WeatherVisual("Heavy rain", R.drawable.wc_rain_heavy)
    66, 67 -> WeatherVisual("Freezing rain", R.drawable.wc_freezing)
    71 -> WeatherVisual("Light snow", R.drawable.wc_snow)
    73 -> WeatherVisual("Moderate snow", R.drawable.wc_snow)
    75 -> WeatherVisual("Heavy snow", R.drawable.wc_snow)
    77 -> WeatherVisual("Snow grains", R.drawable.wc_snow)
    85, 86 -> WeatherVisual("Snow showers", R.drawable.wc_snow)
    95 -> WeatherVisual("Thunderstorms", R.drawable.wc_storm)
    96, 99 -> WeatherVisual("Thunderstorms with hail", R.drawable.wc_storm)
    else -> WeatherVisual("Conditions unavailable", R.drawable.wc_info)
}

@DrawableRes
internal fun ActivityProfile.icon(variant: String? = null): Int = when (this) {
    ActivityProfile.EVERYDAY -> R.drawable.wc_home
    ActivityProfile.WALKING -> R.drawable.wc_walk
    ActivityProfile.CYCLING -> if (variant == "Mountain") R.drawable.wc_mtb else R.drawable.wc_bike
    ActivityProfile.HIKING -> R.drawable.wc_hike
    ActivityProfile.RUNNING -> R.drawable.wc_run
    ActivityProfile.CAMPING -> R.drawable.wc_camp
    ActivityProfile.FISHING -> R.drawable.wc_fish
    ActivityProfile.WINTER_SPORTS -> when (variant) {
        "Snowboarding" -> R.drawable.wc_board
        "Snowshoeing" -> R.drawable.wc_winter_boot
        else -> R.drawable.wc_ski
    }
    ActivityProfile.GOLF -> R.drawable.wc_golf
    ActivityProfile.OUTDOOR_WORK -> R.drawable.wc_work
    ActivityProfile.PHOTOGRAPHY -> R.drawable.wc_camera
    ActivityProfile.LEISURE -> R.drawable.wc_leisure
    ActivityProfile.MOTORCYCLING -> R.drawable.wc_motorcycle
}

@DrawableRes
internal fun CatalogItem.icon(): Int = when (id) {
    "thermal-top" -> R.drawable.wc_thermal
    "long-sleeve-shirt", "durable-work-shirt" -> R.drawable.wc_shirt
    "breathable-golf-polo" -> R.drawable.wc_polo
    "golf-vest", "wind-vest", "reflective-vest", "hydration-vest" -> R.drawable.wc_vest
    "light-everyday-jacket" -> R.drawable.wc_jacket
    "wind-resistant-shell", "ventilated-running-shell" -> R.drawable.wc_windbreaker
    "waterproof-shell", "breathable-waterproof-golf-jacket", "cycling-rain-jacket", "work-rain-jacket" -> R.drawable.wc_rain_jacket
    "packable-insulated-jacket", "insulated-snow-jacket" -> R.drawable.wc_insulated
    "insulated-coat" -> R.drawable.wc_coat
    "thermal-leggings", "cycling-tights", "running-tights", "leg-warmers" -> R.drawable.wc_leggings
    "waterproof-overtrousers", "snow-trousers", "waders" -> R.drawable.wc_rain_trousers
    "shorts", "padded-bib-shorts", "running-shorts" -> R.drawable.wc_shorts
    "hiking-boots", "task-appropriate-work-boots" -> R.drawable.wc_boot
    "wading-boots", "water-resistant-trail-footwear", "shoe-covers", "waterproof-walking-shoes" -> R.drawable.wc_water_boot
    "insulated-winter-boots", "winter-sport-boots", "insulated-hiking-boots", "insulated-fishing-boots", "snowshoes-and-poles" -> R.drawable.wc_winter_boot
    "running-shoes", "trail-running-shoes" -> R.drawable.wc_running_shoe
    "warm-socks", "thermal-work-socks", "ski-socks" -> R.drawable.wc_warm_sock
    "insulated-gloves", "insulated-work-gloves" -> R.drawable.wc_mitten
    "cycling-gloves", "touchscreen-gloves", "golf-glove" -> R.drawable.wc_glove
    "warm-hat" -> R.drawable.wc_hat
    "sun-hat" -> R.drawable.wc_cap
    "neck-gaiter", "gaiters", "arm-warmers", "sun-sleeves" -> R.drawable.wc_scarf
    "sunglasses", "cycling-glasses", "polarized-glasses", "snow-goggles" -> R.drawable.wc_glasses
    "compact-umbrella" -> R.drawable.wc_umbrella
    "cycling-helmet", "snow-sport-helmet" -> R.drawable.wc_helmet
    "daypack", "pack-cover", "dry-bag", "waterproof-camera-pack-cover" -> R.drawable.wc_pack
    "water-bottle", "water-bottles", "insulated-water-bottle" -> R.drawable.wc_bottle
    "sunscreen" -> R.drawable.wc_uv
    "tent" -> R.drawable.wc_camp
    "camera-rain-cover" -> R.drawable.wc_camera
    "snowboard" -> R.drawable.wc_board
    "skis-and-poles" -> R.drawable.wc_ski
    "navigation" -> R.drawable.wc_pin
    "front-and-rear-lights", "headlamp" -> R.drawable.wc_headlamp
    "trekking-poles" -> R.drawable.wc_hike
    "traction-suited-to-terrain" -> R.drawable.wc_boot_traction
    "visibility-gear", "moto-high-visibility-riding-gear", "moto-reflective-vest" -> R.drawable.wc_vest
    "hydration-belt", "moto-hydration-pack", "moto-drinking-water", "moto-electrolyte-supplies" -> R.drawable.wc_bottle
    "appropriate-personal-flotation-device" -> R.drawable.wc_flotation_vest
    "moto-waterproof-boot-covers" -> R.drawable.wc_water_boot
    "moto-thermal-glove-liner", "moto-waterproof-overgloves", "moto-spare-riding-gloves" -> R.drawable.wc_moto_glove
    "moto-navigation-device", "moto-motorcycle-phone-mount" -> R.drawable.wc_pin
    else -> if (id.startsWith("moto-")) when (subcategory) {
        "helmet", "eye-protection" -> R.drawable.wc_moto_helmet
        "gloves" -> R.drawable.wc_moto_glove
        "impact-protection", "protective-jacket", "protective-trousers", "riding-suit" -> R.drawable.wc_moto_armor
        "roadside", "luggage" -> R.drawable.wc_moto_luggage
        "protective-footwear" -> R.drawable.wc_boot
        "riding-socks" -> R.drawable.wc_sock
        "rain-overlayer" -> R.drawable.wc_rain_jacket
        else -> R.drawable.wc_moto_shield
    } else when (subcategory) {
        "boots" -> R.drawable.wc_boot
        "eyewear", "eye-protection" -> R.drawable.wc_glasses
        "gaiters" -> R.drawable.wc_scarf
        "gloves" -> R.drawable.wc_glove
        "headwear" -> R.drawable.wc_hat
        "helmet" -> R.drawable.wc_helmet
        "luggage" -> R.drawable.wc_pack
        "trousers" -> R.drawable.wc_trousers
        "vest" -> R.drawable.wc_vest
        else -> category.icon()
    }
}

@DrawableRes
internal fun ClothingCategory.icon(): Int = when (this) {
    ClothingCategory.BASE -> R.drawable.wc_tee
    ClothingCategory.MIDDLE -> R.drawable.wc_fleece
    ClothingCategory.OUTER -> R.drawable.wc_jacket
    ClothingCategory.LOWER -> R.drawable.wc_trousers
    ClothingCategory.FOOTWEAR -> R.drawable.wc_shoe
    ClothingCategory.SOCKS -> R.drawable.wc_sock
    ClothingCategory.ACCESSORY -> R.drawable.wc_protection
    ClothingCategory.EQUIPMENT -> R.drawable.wc_gear
}
