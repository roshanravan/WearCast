package com.wearcast.app

import java.io.File
import java.time.Instant
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class V168PersonalizationTest {
    private val file = listOf(File("src/main/assets/catalog.json"), File("app/src/main/assets/catalog.json")).first { it.isFile }
    private val catalog = MasterCatalog.read(file.readText())
    private val engine = RecommendationEngine(catalog)
    private fun hour(t: Double, rain: Double = 0.0, wind: Double = 5.0, code: Int? = null) = ForecastHour(Instant.EPOCH,t,t,rain,wind,code=code)
    private fun recommend(p: Set<String>, t: Double, rain: Double=0.0, activity: ActivityProfile=ActivityProfile.EVERYDAY) =
        engine.recommend(ActivityRequest(activity,style=p),listOf(hour(t,rain)))

    @Test fun thermalNamesAndTimelineAreConsistent() {
        val choices = mapOf("men" to "Long johns (men’s thermal bottoms)", "women" to "Thermal base-layer leggings", "unisex" to "Thermal base-layer bottoms", "any_clothing" to "Thermal base-layer bottoms", "custom" to "Thermal base-layer bottoms")
        for ((presentation,label) in choices) {
            val p=setOf(presentation,"strict_matching")
            val winter=recommend(p,-3.0); val mild=recommend(p,18.0)
            val thermal=winter.items.single { it.id=="thermal-leggings" }
            assertEquals(label,winter.label(thermal))
            assertTrue(winter.lines().any { label in it });assertTrue(label in winter.summary())
            assertTrue(label in layerChanges(mild,winter).first)
            assertTrue(label in layerChanges(winter,mild).second)
            assertTrue(winter.items.any { it.id=="everyday-trousers" || "everyday-trousers" in it.refinement.ordinaryColdEquivalents })
            assertEquals(setOf("lower_underlayer"),thermal.style?.slots)
        }
        assertEquals("thermal-leggings",catalog.identify("Long Johns")?.id)
        assertEquals("thermal-leggings",catalog.identify("men's thermal bottoms")?.id)
        assertEquals("thermal-top",catalog.identify("men's thermal base-layer top")?.id)
    }

    @Test fun coldOrdinaryChoicesPreserveRequiredLayers() {
        val women = recommend(setOf("women","strict_matching","occasion-office"),10.0)
        assertTrue(women.items.any { it.id=="style-long-sleeve-blouse" })
        val men = recommend(setOf("men","strict_matching","occasion-formal"),10.0)
        assertTrue(men.items.any { it.id=="style-french-cuff-dress-shirt" })
        val winter = recommend(setOf("men","strict_matching","aesthetic-dark_academia","intensity-expressive"),-5.0)
        assertTrue(winter.items.any { it.id=="style-pleated-trousers" })
        assertTrue(winter.items.any { it.id=="thermal-leggings" })
        assertTrue(winter.items.any { it.id=="thermal-top" })
        val baseline = recommend(emptySet(),-5.0)
        assertTrue(winter.items.containsAll(baseline.items.filter { it.properties.values.any { v -> v != null } && it.id!="long-sleeve-shirt" || it.role==EquipmentRole.ESSENTIAL }))
        val wet=recommend(setOf("women","strict_matching","aesthetic-goth"),10.0,90.0)
        assertEquals(recommend(emptySet(),10.0,90.0).items,wet.items)
        assertTrue(wet.items.any { it.id=="waterproof-shell" })
    }

    @Test fun combinationsKeepWeatherAndStrictPresentationRequirements() {
        val presentations=listOf("men","women","unisex","any_clothing","custom")
        val coverage=listOf("balanced","light","minimal","modest","full")
        val conditions=listOf(hour(-8.0),hour(9.0),hour(18.0),hour(33.0),hour(12.0,90.0),hour(12.0,wind=55.0),hour(-2.0,code=67))
        for (presentation in presentations) for (strict in listOf(false,true)) for (cover in coverage) for (sensitivity in -1..1) for (weather in conditions) {
            val options=setOf(presentation,cover,"aesthetic-minimalist","mood-sexy_bold") + if (strict) setOf("strict_matching") else emptySet()
            val baseRequest=ActivityRequest(sensitivity=sensitivity)
            val baseline=engine.recommend(baseRequest,listOf(weather))
            val result=engine.recommend(baseRequest.copy(style=options),listOf(weather))
            assertTrue(result.items.containsAll(baseline.items.filter { it.role==EquipmentRole.ESSENTIAL || it.id in setOf("thermal-top","thermal-leggings","fleece-midlayer","insulated-coat","packable-insulated-jacket","waterproof-shell","wind-resistant-shell","waterproof-overtrousers") }))
            if (strict) assertTrue(result.items.filter { it.id.startsWith("style-") && it.style!=null }.all { it.presentationEligible(options) })
            assertEquals(result,engine.recommend(baseRequest.copy(style=options),listOf(weather)))
        }
    }

    @Test fun confirmedPaletteAndConvenienceOptionsAreEffective() {
        val item=catalog.item("style-dress-trousers")
        for ((palette,colors) in catalog.styleReference.palettes) {
            val color=colors.first()
            assertEquals(3,item.styleBonus(setOf("palette-$palette","actualcolor-$color-${item.id}"),catalog.styleReference))
            assertEquals(0,item.styleBonus(setOf("palette-$palette"),catalog.styleReference))
        }
        for (convenience in convenienceLabels.keys) {
            val p=setOf("convenience-$convenience","actualfeature-${convenience.removePrefix("avoid_")}-${item.id}")
            if (convenience.startsWith("avoid_")) assertTrue(item.confirmedPreferenceConflict(p))
            else assertEquals(1,item.styleBonus(p,catalog.styleReference))
        }
        assertTrue(recommend(setOf("fewer"),-3.0).advice.any { "Keep required layers" in it })
        assertTrue(recommend(setOf("rain_ready"),8.0,90.0).advice.any { "rain shell" in it })
    }

    @Test fun realEngineExamplesForDocumentation() {
        data class Example(val label:String,val t:Double,val p:Set<String>,val rain:Double=0.0,val activity:ActivityProfile=ActivityProfile.EVERYDAY)
        val cases=listOf(
            Example("Men’s winter everyday",-4.0,setOf("men","strict_matching","aesthetic-dark_academia","intensity-expressive")),
            Example("Women’s winter everyday",9.0,setOf("women","strict_matching","occasion-office")),
            Example("Gender-neutral winter",-4.0,setOf("unisex","strict_matching")),
            Example("Goth / Gothic",18.0,setOf("aesthetic-goth","intensity-expressive","any_clothing")),
            Example("Nerd / Geek",18.0,setOf("aesthetic-nerd_geek","intensity-expressive","any_clothing")),
            Example("Romantic",26.0,setOf("women","aesthetic-romantic_aesthetic","intensity-expressive")),
            Example("Sexy / Bold",28.0,setOf("women","full","mood-sexy_bold","intensity-expressive")),
            Example("Minimalist",23.0,setOf("aesthetic-minimalist","intensity-expressive")),
            Example("Streetwear",24.0,setOf("aesthetic-streetwear","intensity-expressive")),
            Example("Professional office",10.0,setOf("men","strict_matching","occasion-formal")),
            Example("Relaxed weekend",25.0,setOf("mood-relaxed","intensity-expressive")),
            Example("Summer minimal coverage",31.0,setOf("women","minimal")),
            Example("Summer full coverage",31.0,setOf("women","full")),
            Example("Rainy everyday",12.0,setOf("men","strict_matching","rain_ready"),90.0),
            Example("Outdoor hiking",7.0,setOf("women","strict_matching","aesthetic-gorpcore"),0.0,ActivityProfile.HIKING),
            Example("Confirmed classic neutral palette",21.0,setOf("palette-classic_neutral","actualcolor-navy-style-dress-trousers","ready-style-dress-trousers")),
            Example("Confirmed secure pockets",10.0,setOf("convenience-secure_pockets","actualfeature-secure_pockets-style-cargo-trousers","ready-style-cargo-trousers")),
            Example("Permanent casual vs temporary Dark mood",18.0,VibeSelection(mood="dark",intensity="expressive").applyTo(setOf("style_casual")))
        )
        cases.forEach { case ->
            val result=recommend(case.p,case.t,case.rain,case.activity)
            println("V168_EXAMPLE " + JSONObject().put("scenario",case.label).put("temperature",case.t).put("rain",case.rain).put("activity",case.activity.name).put("preferences",JSONArray(case.p.sorted())).put("outfit",JSONArray(result.items.map(result::label))).put("advice",JSONArray(result.advice)).toString())
        }
    }
}
