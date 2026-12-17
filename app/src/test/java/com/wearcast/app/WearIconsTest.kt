package com.wearcast.app

import java.io.File
import org.junit.Assert.*
import org.junit.Test

class WearIconsTest {
    private val catalog by lazy {
        val file = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first(File::isFile)
        MasterCatalog.read(file.readText())
    }

    @Test fun iconsUseStableIdsAndDistinguishLayersAndFootwear() {
        val rain = catalog.item("waterproof-shell")
        assertEquals(R.drawable.wc_rain_jacket, rain.copy(name = "Translated label").icon())
        assertEquals(R.drawable.wc_jacket, catalog.item("light-everyday-jacket").icon())
        assertEquals(R.drawable.wc_coat, catalog.item("insulated-coat").icon())
        assertEquals(R.drawable.wc_running_shoe, catalog.item("running-shoes").icon())
        assertEquals(R.drawable.wc_boot, catalog.item("hiking-boots").icon())
        assertEquals(R.drawable.wc_water_boot, catalog.item("waterproof-walking-shoes").icon())
        assertEquals(R.drawable.wc_boot, catalog.item("moto-protective-riding-boots").icon())
        assertEquals(R.drawable.wc_winter_boot, catalog.item("insulated-winter-boots").icon())
        assertNotEquals(catalog.item("sunglasses").icon(), catalog.item("cycling-helmet").icon())
        assertTrue(catalog.items.all { it.icon() != 0 })
    }

    @Test fun weatherIconsRespectIntensityAndDaylight() {
        assertNotEquals(weatherVisual(0, true).icon, weatherVisual(0, false).icon)
        assertNotEquals(weatherVisual(2, true).icon, weatherVisual(2, false).icon)
        assertEquals(3, listOf(61, 63, 65).map { weatherVisual(it).icon }.distinct().size)
        assertEquals(R.drawable.wc_freezing, weatherVisual(66).icon)
        assertNotEquals(weatherVisual(45).icon, weatherVisual(48).icon)
        assertEquals(R.drawable.wc_info, weatherVisual(null).icon)
    }

    @Test fun profilesAreDistinctAndSpecializedVariantsHaveTheirOwnIcons() {
        assertEquals(ActivityProfile.entries.size, ActivityProfile.entries.map { it.icon() }.distinct().size)
        assertNotEquals(ActivityProfile.CYCLING.icon("Road"), ActivityProfile.CYCLING.icon("Mountain"))
        assertNotEquals(ActivityProfile.WINTER_SPORTS.icon("Skiing"), ActivityProfile.WINTER_SPORTS.icon("Snowboarding"))
    }
}
