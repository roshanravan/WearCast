package com.wearcast.app

import java.io.File
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import org.junit.Assert.*
import org.junit.Test

class CatalogTest {
    @Test fun styleCatalogAndStableRecognition() {
        assertEquals(797, catalog.items.size)
        assertEquals("style-balaclava", catalog.identify("Balaclava")?.id)
        assertEquals(setOf("women"),decodeStyle("women,known-vegan-id,occasion-travel,ready-id"))
        assertEquals(508, catalog.items.count { it.style != null })
        assertEquals("style-crewneck-sweatshirt", catalog.identify("Tommy Hilfiger Mens Midweight Crewneck Sweatshirt")?.id)
        assertEquals("style-half-zip-pullover-sweatshirt", catalog.identify("Columbia Hart Mountain II Half-Zip pullover sweatshirt")?.id)
        assertNull(catalog.identify("Black biker fashion jacket")?.id?.takeIf { it.startsWith("moto-") })
        assertTrue(catalog.items.filter { it.id.startsWith("style-") }.all { it.uses.isEmpty() && it.properties.values.all { v -> v == null } })
    }

    @Test fun presetsAndPresentationAreDeterministic() {
        for (coverage in listOf("minimal","light","balanced","modest","full")) {
            for (affinity in listOf("unisex","men","women","any_clothing","custom")) {
                val request = ActivityRequest(style=setOf(coverage,affinity,"style_casual","style_smart_casual"))
                val hours = listOf(hour(31.0, uv=6.0))
                val result = engine.recommend(request,hours)
                assertEquals(result, engine.recommend(request,hours))
                assertTrue(result.items.any { it.id == "sunscreen" })
                for (slot in listOf("upper_primary","lower_primary"))
                    assertEquals(1,result.items.count { it.style?.slots?.contains(slot) == true })
                assertFalse(result.items.any { it.style?.context?.let { c -> c != "everyday" } == true })
            }
        }
    }

    @Test fun officeEveningAndStrictFallback() {
        fun suggest(vararg tags: String) = engine.recommend(ActivityRequest(style=tags.toSet()),listOf(hour(19.0)))
        val evening = suggest("women","occasion-evening")
        assertTrue(evening.items.any { it.style?.slots?.size == 2 })
        assertFalse(evening.items.any { it.category == ClothingCategory.LOWER })
        assertTrue(suggest("men","occasion-office").items.any { "chinos" in it.id })
        assertTrue(suggest("keep-head_hair").advice.any { "Coverage unconfirmed" in it })
        val full = engine.recommend(ActivityRequest(style=setOf("full")),listOf(hour(32.0)))
        assertTrue(full.advice.any { "Long sleeves" in it })
        assertFalse(full.items.any { it.category == ClothingCategory.MIDDLE })
    }

    @Test fun specializedAndHazardRequirementsArePreserved() {
        for (profile in ActivityProfile.entries) for (variant in profile.variants) {
            val request = ActivityRequest(profile,variant)
            for (hours in listOf(emptyList(),listOf(hour(-10.0)),listOf(hour(23.0,90.0)),listOf(hour(28.0)))) {
                val baseline = engine.recommend(request,hours)
                val styled = engine.recommend(request.copy(style=setOf("minimal","women","occasion-beach")),hours)
                assertTrue(styled.items.containsAll(baseline.items.filter { it.role == EquipmentRole.ESSENTIAL }))
                assertTrue(styled.advice.containsAll(baseline.advice))
                if (profile !in setOf(ActivityProfile.EVERYDAY,ActivityProfile.LEISURE,ActivityProfile.WALKING) ||
                    hours.firstOrNull()?.temperature != 28.0) assertEquals(baseline.items,styled.items)
            }
        }
    }

    @Test fun profileSettingsRoundTripAndLegacyDefaults() {
        val legacy = WardrobeProfileSettings(-1,true,null)
        assertEquals(legacy,WardrobeProfileSettings.decode(legacy.encode()))
        val current = legacy.copy(style="full,women,style_evening")
        assertEquals(current,WardrobeProfileSettings.decode(current.encode()))
        assertTrue(isExportableGeneralSetting("style1.profile1"))
    }
    private val catalog by lazy {
        val file = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }
        MasterCatalog.read(file.readText())
    }
    private val engine by lazy { RecommendationEngine(catalog) }

    private fun hour(temp: Double, rain: Double? = 0.0, uv: Double? = 0.0) =
        ForecastHour(Instant.EPOCH, temp, temp, rain, 10.0, uv = uv)

    @Test fun clothingTimelineKeepsRepeatedHoursTogetherAndBreaksOnGaps() {
        val start = Instant.parse("2026-11-01T04:00:00Z")
        val hours = listOf(0L, 1L, 2L, 4L, 7L).map { offset ->
            hour(12.0).copy(start = start.plusSeconds(offset * 3600))
        }
        val forecast = HourlyForecast(ZoneId.of("America/New_York"), hours, start, null)
        val timeline = clothingTimeline(hours, forecast, start.plusSeconds(3600), engine, ActivityRequest())
        assertEquals(listOf(hours[1].start, hours[3].start, hours[4].start), timeline.map { it.start })
        assertEquals(listOf(ClothingPeriod.NIGHT, ClothingPeriod.NIGHT, ClothingPeriod.MORNING), timeline.map { it.period })
    }

    @Test fun sustainedRainChangesFootwearAndColdChoosesOneBaseLayer() {
        val wet = hour(4.0).copy(code = 61)
        val later = wet.copy(start = Instant.EPOCH.plusSeconds(3600))
        val outfit = engine.recommend(ActivityRequest(), listOf(wet, later))
        assertEquals(listOf("thermal-top"), outfit.items.filter { it.category == ClothingCategory.BASE }.map { it.id })
        assertEquals(listOf("waterproof-walking-shoes"), outfit.items.filter { it.category == ClothingCategory.FOOTWEAR }.map { it.id })
    }

    @Test fun warmerPreferenceKeepsFreezingProtectionAndStormAdviceComesFirst() {
        val reading = hour(-1.0).copy(code = 95)
        val outfit = engine.recommend(ActivityRequest(sensitivity = 1), listOf(reading))
        assertTrue(outfit.items.any { it.id == "thermal-leggings" })
        assertTrue(outfit.advice.first().contains("Thunderstorms"))
        assertEquals("reflective trim", catalog.item("reflective-vest").properties["reflectivity"])
        assertNull(catalog.item("sun-sleeves").properties["upf"])
    }

    @Test fun walkingRainAndHikingIceUseDifferentProtection() {
        val calmRain = hour(12.0).copy(code = 61)
        val walking = ActivityRequest(ActivityProfile.WALKING)
        assertTrue(engine.recommend(walking, listOf(calmRain)).advice.any { it.contains("umbrella is an option") })
        val exposed = engine.recommend(walking, listOf(calmRain.copy(gusts = 60.0, visibility = 500.0)))
        assertTrue(exposed.advice.any { it.contains("rain shell in gusts") })
        assertTrue(exposed.items.any { it.id == "reflective-vest" })
        val ice = calmRain.copy(code = 66, temperature = -1.0)
        assertTrue(engine.recommend(walking, listOf(ice)).items.any { it.id == "insulated-winter-boots" })
        assertTrue(engine.recommend(ActivityRequest(ActivityProfile.HIKING), listOf(ice))
            .items.any { it.id == "traction-suited-to-terrain" })
    }

    @Test fun uvProtectionRequiresAnExplicitOwnedLabelAndAppliesWhenCold() {
        val sunny = hour(1.0, uv = 3.0).copy(daylight = true)
        val outfit = engine.recommend(ActivityRequest(), listOf(sunny))
        val glasses = outfit.items.single { it.id == "sunglasses" }
        assertEquals(listOf("warm-hat"), outfit.items.filter { it.subcategory == "headwear" }.map { it.id })
        val cycling = engine.recommend(ActivityRequest(ActivityProfile.CYCLING), listOf(sunny))
        assertTrue(cycling.items.any { it.id == "cycling-helmet" })
        assertTrue(cycling.items.none { it.id in setOf("sun-hat", "warm-hat") })
        assertTrue(outfit.advice.any { "UV400" in it })
        val owned = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, catalogId = glasses.id,
            name = "Favorite glasses", category = glasses.category)
        assertNull(wardrobeMatch(glasses, listOf(owned), catalog))
        assertNull(wardrobeMatch(glasses, listOf(owned.copy(fields = mapOf("uv_rating" to "Polarized",
            "uv_rating_source" to "user"))), catalog))
        val marked = owned.copy(fields = mapOf("uv_rating" to "UV400", "uv_rating_source" to "user"))
        assertEquals(marked, wardrobeMatch(glasses, listOf(marked), catalog)?.garment)
        assertFalse(engine.recommend(ActivityRequest(), listOf(sunny.copy(daylight = false))).items.any { it.id == glasses.id })
    }

    @Test fun waterproofRecommendationKeepsGenericItemUntilOwnedGarmentIsConfirmed() {
        val shell = catalog.item("waterproof-shell")
        val garment = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, catalogId = shell.id,
            name = "My shell", category = shell.category)
        assertNull(wardrobeMatch(shell, listOf(garment), catalog))
        assertNull(wardrobeMatch(shell, listOf(garment.copy(fields = mapOf(
            "water" to "Water resistant", "water_source" to "user"))), catalog))
        assertNull(wardrobeMatch(shell, listOf(garment.copy(fields = mapOf(
            "water" to "Waterproof", "water_source" to "ai"))), catalog))
        val confirmed = garment.copy(fields = mapOf("water" to "Waterproof", "water_source" to "user"))
        assertEquals(OwnedWardrobeMatch(confirmed, true), wardrobeMatch(shell, listOf(confirmed), catalog))
    }

    @Test fun motorcycleTripInputsAddRemindersWithoutReplacingProtectiveEquipment() {
        val baseline = ActivityRequest(ActivityProfile.MOTORCYCLING)
        val setup = suggestedMotorcycleSetup(baseline.variant).copy(restMinutes = 45, luggageLiters = 28, elevationGainMeters = 500)
        val weather = listOf(hour(10.0))
        val unconfigured = engine.recommend(baseline, weather)
        val configured = engine.recommend(baseline.copy(motorcycle = setup), weather)
        assertEquals(unconfigured.items, configured.items)
        assertTrue(configured.advice.any { "45 min" in it })
        assertTrue(configured.advice.any { "28 L" in it })
        assertTrue(configured.advice.any { "500 m" in it })
    }

    @Test fun protectiveEquipmentNeedsOwnerCheckedMetadataRatherThanANameMatch() {
        val helmet = catalog.item("cycling-helmet")
        val gear = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, catalogId = helmet.id,
            name = "Helmet I own", category = helmet.category)
        assertNull(wardrobeMatch(helmet, listOf(gear), catalog))
        val imported = gear.copy(fields = mapOf("certification" to "Label text", "certification_source" to "ai"))
        assertNull(wardrobeMatch(helmet, listOf(imported), catalog))
        val checked = imported.copy(fields = imported.fields + ("certification_source" to "user"))
        assertEquals(checked, wardrobeMatch(helmet, listOf(checked), catalog)?.garment)
        val trail = catalog.item("water-resistant-trail-footwear")
        val shoe = gear.copy(catalogId = trail.id, category = trail.category)
        assertNull(wardrobeMatch(trail, listOf(shoe), catalog))
    }

    @Test fun wetTouringKeepsProtectionAndAddsLuggageAndHazardAdvice() {
        val request = ActivityRequest(ActivityProfile.MOTORCYCLING, "Long-distance touring",
            duration = Duration.ofHours(4), motorcycle = MotorcycleSetup(85, luggageLiters = 35))
        val wet = hour(1.0, rain = 90.0).copy(gusts = 45.0, visibility = 700.0, code = 66)
        val storm = wet.copy(start = Instant.EPOCH.plusSeconds(3600), code = 95)
        val outfit = engine.recommend(request, listOf(wet, storm))
        val ids = outfit.items.map { it.id }.toSet()
        assertTrue(ids.containsAll(setOf("moto-full-face-motorcycle-helmet", "moto-waterproof-riding-gloves",
            "moto-one-piece-rain-oversuit", "moto-motorcycle-dry-bag", "moto-spare-dry-clothing")))
        assertTrue(outfit.advice.any { "Freezing" in it })
        assertTrue(outfit.advice.any { "Strong gusts" in it })
        assertTrue(outfit.advice.any { "Low visibility" in it })
        assertTrue(outfit.advice.any { "Thunderstorms" in it })
    }

    @Test fun onlyReadyCatalogLinkedComfortLayersCanBeShownAsAlternatives() {
        val layer = catalog.item("fleece-midlayer")
        val alternate = layer.copy(id = "alternate-fleece", name = "Alternate fleece")
        val examples = object : ClothingCatalog {
            override val items = catalog.items + alternate
            override fun item(id: String) = items.first { it.id == id }
        }
        val garment = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, catalogId = alternate.id,
            name = alternate.name, category = alternate.category)
        assertEquals(OwnedWardrobeMatch(garment, false), wardrobeMatch(layer, listOf(garment), examples))
        assertEquals(null, wardrobeMatch(layer, listOf(garment.copy(availability = GarmentAvailability.LAUNDRY)), examples))
        assertEquals(null, wardrobeMatch(layer.copy(role = EquipmentRole.ESSENTIAL), listOf(garment), examples))
        assertEquals(null, wardrobeMatch(layer.copy(properties = layer.properties + ("water" to "waterproof")),
            listOf(garment), examples))
    }

    @Test fun manualLayerCanBeSuggestedOnlyForMatchingNonProtectiveProperties() {
        val layer = catalog.item("fleece-midlayer")
        val garment = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, name = "My fleece",
            category = layer.category, fields = mapOf("subcategory" to layer.subcategory, "insulation" to "Warm"))
        assertEquals(OwnedWardrobeMatch(garment, false), wardrobeMatch(layer, listOf(garment), catalog))
        assertNull(wardrobeMatch(layer.copy(properties = layer.properties + ("wind" to "resistant")), listOf(garment), catalog))
        assertNull(wardrobeMatch(layer.copy(uses = setOf("HIKING")), listOf(garment), catalog))
        assertNull(wardrobeMatch(layer, listOf(garment.copy(fields = garment.fields + ("insulation" to "light"))), catalog))
    }

    @Test fun publishedComfortEvidenceMaySuggestAnOwnedFleeceWithoutSafetySubstitution() {
        val layer = catalog.item("fleece-midlayer")
        val fields = mapOf("warmth" to "warm", "warmth_source" to "product_page",
            "construction" to "fleece", "construction_source" to "product_page",
            "source_url" to "https://manufacturer.example/item", "source_date" to "2026-12-10")
        val garment = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, name = "Published fleece",
            category = layer.category, fields = fields)
        assertEquals(OwnedWardrobeMatch(garment, false), wardrobeMatch(layer, listOf(garment), catalog))
        assertNull(wardrobeMatch(layer, listOf(garment.copy(fields = fields + ("warmth_source" to "ai_text"))), catalog))
        assertNull(wardrobeMatch(layer, listOf(garment.copy(fields = fields + ("warmth" to "medium"))), catalog))
        assertNull(wardrobeMatch(layer.copy(properties = layer.properties + ("water" to "waterproof")), listOf(garment), catalog))
        assertNull(wardrobeMatch(layer, listOf(garment.copy(fields = fields - "source_url")), catalog))
    }
    @Test fun ownedAlternateChecksOnlyLinkedCatalogItemsAndIgnoresStaleLinks() {
        val layer = catalog.item("fleece-midlayer")
        val alternate = layer.copy(id = "alternate-fleece", name = "Alternate fleece")
        val lookups = mutableListOf<String>()
        val linked = object : ClothingCatalog {
            override val items: List<CatalogItem> get() = error("Owned matching should not scan the catalog")
            override fun item(id: String): CatalogItem {
                lookups += id
                return if (id == alternate.id) alternate else throw NoSuchElementException(id)
            }
        }
        val garment = WardrobeItem(profileId = WardrobeStore.DEFAULT_PROFILE, catalogId = alternate.id,
            name = alternate.name, category = alternate.category)
        val stale = garment.copy(catalogId = "retired-fleece", favorite = true)
        assertEquals(OwnedWardrobeMatch(garment, false), wardrobeMatch(layer, listOf(stale, garment), linked))
        assertEquals(listOf("retired-fleece", alternate.id), lookups)
    }

    @Test fun csvEscapesColumnsAndPrefixesFormulaLikeText() {
        assertEquals("\"Blue, \"\"warm\"\"\"", wardrobeCsvCell("Blue, \"warm\""))
        assertEquals("\"' =1+1\"", wardrobeCsvCell(" =1+1"))
        assertEquals("\"'\ttext\"", wardrobeCsvCell("\ttext"))
        assertEquals("\"3\"", wardrobeCsvCell("3"))
    }

    @Test fun allProfilesAndSubtypesCoverClothingAcrossForecastRanges() {
        assertEquals(catalog.items.size, catalog.items.map { it.id }.toSet().size)
        ActivityProfile.entries.forEach { profile ->
            profile.variants.forEach { variant ->
                val request = ActivityRequest(profile, variant)
                val essentials = catalog.items.filter { it.role == EquipmentRole.ESSENTIAL && it.matches(request) }
                for (hours in listOf(emptyList(), listOf(hour(-32.0)), listOf(hour(13.0, 90.0)), listOf(hour(39.0, 0.0, 8.0)))) {
                    val items = engine.recommend(request, hours).items
                    if (profile == ActivityProfile.MOTORCYCLING) {
                        val required = setOf("helmet", "eye-protection", "protective-jacket",
                            "protective-trousers", "gloves", "protective-footwear")
                        assertEquals(required, items.filter { it.role == EquipmentRole.ESSENTIAL }.map { it.subcategory }.toSet())
                    } else assertTrue("$profile / $variant", items.containsAll(essentials))
                    assertTrue(items.any { it.category == ClothingCategory.FOOTWEAR })
                    assertTrue(items.any { it.category == ClothingCategory.LOWER })
                    assertEquals(items.size, items.distinctBy { it.id }.size)
                }
            }
        }
    }

    @Test fun protectionRespondsToRainSunAndDuration() {
        val outing = ActivityRequest(ActivityProfile.HIKING, "Mountain", duration = Duration.ofHours(3))
        val outfit = engine.recommend(outing, listOf(hour(12.0, 80.0, 5.0))).items.map { it.id }
        assertTrue(outfit.containsAll(listOf("hiking-boots", "waterproof-shell", "waterproof-overtrousers", "sunscreen", "navigation")))
    }

    @Test fun sharedEngineDistinguishesSensitivityAndExertion() {
        val easy = ActivityRequest(ActivityProfile.WALKING, sensitivity = -1)
        val weather = listOf(hour(14.0))
        assertTrue(engine.recommend(easy, weather).items.any { it.id == "fleece-midlayer" })
        assertFalse(engine.recommend(easy.copy(exertion = Exertion.INTENSE), weather).items.any { it.id == "fleece-midlayer" })
        assertFalse(engine.recommend(easy.copy(sensitivity = 1), weather).items.any { it.id == "fleece-midlayer" })
    }
    @Test fun ridingWindProtectionIsClothingAndVisibilityEquipmentStaysEssential() {
        val request = ActivityRequest(ActivityProfile.CYCLING)
        val items = engine.recommend(request, listOf(hour(12.0))).items
        assertEquals(ClothingCategory.OUTER, items.single { it.id == "wind-vest" }.category)
        assertEquals(EquipmentRole.ESSENTIAL, items.single { it.id == "front-and-rear-lights" }.role)
    }
}
