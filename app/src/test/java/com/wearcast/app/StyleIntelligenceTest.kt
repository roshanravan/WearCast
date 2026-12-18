package com.wearcast.app

import java.io.File
import java.time.Instant
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class StyleIntelligenceTest {
    private val path = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }
    private val catalog = MasterCatalog.read(path.readText())
    private val engine = RecommendationEngine(catalog)
    private fun hour(t: Double, rain: Double = 0.0) = ForecastHour(Instant.EPOCH, t, t, rain, 5.0)
    private fun ids(p: Set<String>, t: Double = 20.0) = engine.recommend(ActivityRequest(style=p), listOf(hour(t))).items.map { it.id }

    @Test fun catalogMetadataAndReferenceAreAdditive() {
        assertEquals(797, catalog.items.size)
        assertEquals(797, catalog.items.count { it.refinement.family.isNotBlank() })
        assertEquals(17, catalog.items.sumOf { it.refinement.guidance.size })
        assertEquals(30, catalog.styleReference.fabrics.size)
        assertEquals(7, catalog.styleReference.palettes.size)
        assertEquals(setOf("upper_underlayer"), catalog.item("thermal-top").refinement.slots)
        assertEquals(setOf("lower_underlayer"), catalog.item("thermal-leggings").refinement.slots)
        assertTrue(catalog.items.none { it.style?.possibleMaterials?.any { material -> material.startsWith("Not protective") } == true })
        assertEquals("thermal-leggings", catalog.identify("thermal long johns")?.id)
        assertEquals("style-walking-sneakers", catalog.identify("walking trainers")?.id)
    }

    @Test fun referenceRankingFixturesUseProductionFiltersAndScoring() {
        val relative = "docs/development/clothing-catalog-refinement/research-pack/RANKING_REFERENCE_FIXTURES.json"
        val file = listOf(File(relative), File("../$relative")).first { it.isFile }
        val fixtures = JSONObject(file.readText()).getJSONArray("fixtures")
        fun JSONObject.labels(key: String): List<String> = optJSONArray(key)?.let { a -> (0 until a.length()).map(a::getString) }.orEmpty()
        val reference = catalog.styleReference
        for (index in 0 until fixtures.length()) {
            val fixture = fixtures.getJSONObject(index)
            val profile = fixture.getJSONObject("profile")
            val candidates = fixture.getJSONArray("candidates").let { a -> (0 until a.length()).map(a::getJSONObject) }
            val p = buildSet {
                if (profile.optString("matching") == "strict") add("strict_matching")
                add(if (profile.optString("presentation") == "all") "any_clothing" else profile.optString("presentation"))
                profile.labels("aestheticIds").forEach { add("aesthetic-$it") }
                if (profile.has("moodId")) add("mood-${profile.getString("moodId")}")
                add(if (profile.optInt("intensity") == 100) "intensity-expressive" else "intensity-zero")
                profile.labels("preferredColors").forEach { add("prefercolor-$it") }
                profile.labels("avoidedColors").forEach { add("avoidcolor-$it") }
                profile.labels("customIncludeIds").forEach { add("include-$it") }
                profile.labels("customAvoidIds").forEach { add("avoid-$it") }
                profile.labels("convenienceKeys").forEach { add("convenience-${it.removePrefix("prefer_")}") }
                candidates.forEach { c ->
                    val id = c.getString("id")
                    if (c.optBoolean("colorsConfirmed")) c.labels("colors").forEach { add("actualcolor-$it-$id") }
                    c.labels("confirmedConvenience").forEach { add("actualfeature-${it.removePrefix("prefer_")}-$id") }
                }
            }
            val actual = if (profile.optBoolean("requiredRole") && candidates.any { it.optBoolean("requiredBaseline") }) {
                candidates.filter { it.optBoolean("requiredBaseline") }.map { it.getString("id") }.sorted()
            } else candidates.filter { c ->
                listOf("weatherEligible", "sameFunction", "contextEligible", "coverageEligible", "available").all { c.optBoolean(it) } &&
                    !c.optBoolean("confirmedAvoidedProperty") && "avoid-${c.getString("id")}" !in p
            }.mapNotNull { c ->
                val original = catalog.item(c.getString("id"))
                val style = (original.style ?: GarmentStyle(emptySet(), "", emptySet(), "", "", emptySet(), emptySet(), emptySet())).copy(affinity=c.optString("affinity"))
                val candidate = original.copy(style=style, refinement=original.refinement.copy(aesthetics=c.labels("aesthetics").toSet()))
                if (!candidate.presentationEligible(p) || candidate.confirmedPreferenceConflict(p)) null
                else candidate.id to (c.optInt("existingScore") + candidate.styleBonus(p,reference))
            }.sortedWith(compareByDescending<Pair<String,Int>> { it.second }.thenBy { it.first }).map { it.first }
            assertEquals(fixture.getString("id"),fixture.labels("expectedOrder"),actual)
        }
        assertEquals(22,fixtures.length())
    }

    @Test fun actualForecastStrictMatchingAndProtectiveFallback() {
        for (presentation in listOf("men", "women", "unisex", "any_clothing", "custom")) {
            for (coverage in listOf("minimal","light","balanced","modest","full")) {
                val p = setOf(presentation, coverage, "strict_matching", "aesthetic-glam", "intensity-expressive")
                for (temp in listOf(19.0, 30.0)) {
                    val result = engine.recommend(ActivityRequest(style=p),listOf(hour(temp)))
                    assertEquals(result, engine.recommend(ActivityRequest(style=p),listOf(hour(temp))))
                    assertTrue(result.items.filter { it.style != null && it.id.startsWith("style-") && it.category in setOf(ClothingCategory.BASE, ClothingCategory.LOWER, ClothingCategory.FOOTWEAR) }.all { it.presentationEligible(p) })
                }
            }
        }
        for (profile in ActivityProfile.entries) for (variant in profile.variants) {
            val request = ActivityRequest(profile,variant)
            for (weather in listOf(emptyList(),listOf(hour(-10.0)),listOf(hour(22.0,90.0)))) {
                val previous = engine.recommend(request,weather)
                val styled = engine.recommend(request.copy(style=setOf("strict_matching","women","full","aesthetic-goth","mood-sexy_bold","intensity-expressive")),weather)
                assertEquals(previous.items,styled.items)
                assertTrue(styled.advice.containsAll(previous.advice))
            }
        }
        val cold = engine.recommend(ActivityRequest(),listOf(hour(-1.0)))
        assertTrue(cold.items.any { it.id == "everyday-trousers" })
        assertTrue(cold.items.any { it.id == "thermal-leggings" })
        assertTrue(cold.lines().any { "Thermal base-layer bottoms" in it })
    }

    @Test fun neutralAndBoundedVisualScores() {
        assertEquals(ids(emptySet()),ids(setOf("aesthetic-goth","mood-dark","intensity-zero")))
        assertEquals(ids(emptySet()),ids(setOf("prefercolor-navy","palette-classic_neutral","convenience-machine_washable")))
        assertEquals(ids(emptySet()),ids(setOf("intensity-expressive")))
        val reference = catalog.styleReference
        val counts = reference.aesthetics.associate { concept -> concept.id to catalog.items.count { concept.id in it.refinement.aesthetics } }
        assertTrue(counts.values.all { it > 0 })
        reference.aesthetics.forEach { concept ->
            val candidate = catalog.items.first { concept.id in it.refinement.aesthetics }
            assertEquals(concept.id,8,candidate.styleBonus(setOf("aesthetic-${concept.id}","intensity-expressive"),reference))
            assertEquals(0,candidate.styleBonus(setOf("aesthetic-${concept.id}","intensity-zero"),reference))
        }
        for ((mood, looks) in moodLooks) {
            val candidate = catalog.items.first { it.refinement.aesthetics.any(looks::contains) }
            assertEquals(4,candidate.styleBonus(setOf("mood-$mood","intensity-expressive"),reference))
        }
        val oxford = catalog.item("style-oxford-button-down")
        assertEquals(4,oxford.styleBonus(setOf("aesthetic-nerd_geek","aesthetic-goth","intensity-expressive"),reference))
    }

    @Test fun temporaryVibeIsIndependentOfDurablePreferencesAndDate() {
        val today = java.time.LocalDate.of(2026, 12, 18)
        val durable = setOf("men", "full", "aesthetic-classic", "intensity-subtle")
        val choices = mapOf("family" to DatedVibe(today, VibeSelection("goth", "dark", "expressive")))
        val active = choices.getValue("family").forDate(today).applyTo(durable)
        assertEquals(setOf("men","full","aesthetic-goth","mood-dark","intensity-expressive"),active)
        assertEquals(durable,choices.getValue("family").forDate(today.plusDays(1)).applyTo(durable))
        assertEquals(durable,(choices["default"]?.forDate(today) ?: VibeSelection()).applyTo(durable))
        assertEquals(durable,VibeSelection().applyTo(durable))
    }

    @Test fun actualWeatherExercisesEverySelectableLookAndMood() {
        val scenarios = listOf("balanced", "minimal", "light", "full").flatMap { coverage ->
            listOf(17.0,22.0,30.0).map { coverage to it }
        }
        val lookHits = catalog.styleReference.aesthetics.associate { concept ->
            val hits = scenarios.count { (coverage, temp) ->
                val request = ActivityRequest(style=setOf("any_clothing",coverage,"aesthetic-${concept.id}","intensity-expressive"))
                engine.recommend(request,listOf(hour(temp))).items.any { concept.id in it.refinement.aesthetics }
            }
            concept.id to hits
        }
        val moodHits = moodLooks.mapValues { (mood, looks) ->
            scenarios.count { (coverage, temp) ->
                val request = ActivityRequest(style=setOf("any_clothing",coverage,"mood-$mood","intensity-expressive"))
                engine.recommend(request,listOf(hour(temp))).items.any { it.refinement.aesthetics.any(looks::contains) }
            }
        }
        println("Real forecast aesthetic scenario hits: $lookHits")
        println("Real forecast mood scenario hits: $moodHits")
        assertTrue("No eligible outfit found for: ${lookHits.filterValues { it == 0 }}",lookHits.values.all { it > 0 })
        assertTrue("No eligible mood outfit found for: ${moodHits.filterValues { it == 0 }}",moodHits.values.all { it > 0 })
    }

    @Test fun confirmedWardrobePropertiesAndColorsOnly() {
        val reference = catalog.styleReference
        assertEquals("navy",reference.colorFamily(" Navy blue "))
        assertNull(reference.colorFamily("khaki"))
        assertNull(reference.colorFamily("tan"))
        assertNull(reference.colorFamily("black and blue"))
        val garment = WardrobeItem(profileId=WardrobeStore.DEFAULT_PROFILE,catalogId="style-chinos",name="Actual trousers",category=ClothingCategory.LOWER,
            fields=mapOf("color" to "navy blue","color_source" to "user","care" to "machine washable","care_source" to "user","quick_drying" to "yes","quick_drying_source" to "ai"))
        val preference = setOf("prefercolor-navy","convenience-machine_washable","convenience-quick_drying")
        val candidate = catalog.item("style-chinos")
        assertEquals(0,candidate.styleBonus(preference,reference))
        assertEquals(4,candidate.styleBonus(preference.withWardrobe(listOf(garment),reference),reference))
        assertEquals(0,candidate.styleBonus(preference.withWardrobe(listOf(garment.copy(availability=GarmentAvailability.LAUNDRY)),reference),reference))
        assertTrue(candidate.confirmedPreferenceConflict(setOf("avoidcolor-navy").withWardrobe(listOf(garment),reference)))
        assertFalse(candidate.confirmedPreferenceConflict(setOf("avoidcolor-navy")))
        assertEquals(setOf("aesthetic-goth","strict_matching","prefercolor-navy"),decodeStyle("aesthetic-goth,strict_matching,prefercolor-navy,mood-dark,actualcolor-navy-style-chinos,actualfeature-machine_washable-style-chinos"))
    }
}
