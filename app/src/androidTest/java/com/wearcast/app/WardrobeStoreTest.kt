package com.wearcast.app

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

class WardrobeStoreTest {
    @Test
    fun profileSettingsAreOptionalAndInvalidSettingsPreventInventoryImport() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val database = "wardrobe-test-${UUID.randomUUID()}.db"
        try {
            WardrobeStore(context, database).use { store ->
                val source = store.addProfile("Source")
                val dest = store.addProfile("Destination")
                val ordinary = store.export(source.id)
                val settings = WardrobeProfileSettings(-1, true,
                    PlannerDefaults(ActivityProfile.EVERYDAY, ActivityProfile.EVERYDAY.variants.first(),
                        Exertion.entries.first(), 60))
                val backup = store.export(source.id, settings = settings)
                var received: WardrobeProfileSettings? = null
                store.restore(dest.id, ordinary) { received = it }
                assertEquals(null, received)
                store.restore(dest.id, backup) { received = it }
                assertEquals(settings, received)
                val invalid = backup.replace("\"sensitivity\": -1", "\"sensitivity\": -9")
                assertThrows(IllegalArgumentException::class.java) { store.restore(dest.id, invalid) }
            }
        } finally {
            context.deleteDatabase(database)
        }
    }

    @Test
    fun restoreIsAtomicIdempotentAndProfileScoped() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val firstName = "wardrobe-test-${UUID.randomUUID()}.db"
        val secondName = "wardrobe-test-${UUID.randomUUID()}.db"
        try {
            WardrobeStore(context, firstName).use { source ->
                WardrobeStore(context, secondName).use { target ->
                    val sourceProfile = source.addProfile("Source")
                    val destination = target.addProfile("Destination")
                    val unrelated = target.addProfile("Unrelated")
                    val item = WardrobeItem(profileId = sourceProfile.id, name = "Rain shell",
                        category = ClothingCategory.OUTER, favorite = true, quantity = 2,
                        fields = mapOf("care" to "Hand wash", "care_source" to "label_ocr",
                            "color" to "Blue", "color_source" to "product_page", "size" to "L"))
                    source.save(item)
                    source.saveOutfit(sourceProfile.id, "Rain setup", setOf(item.id))
                    val backup = source.export(sourceProfile.id)

                    assertEquals(1, target.restore(destination.id, backup))
                    assertEquals(0, target.restore(destination.id, backup))
                    assertEquals(0, target.restore(unrelated.id, backup))
                    assertEquals(item.copy(profileId = destination.id), target.items(destination.id).single())
                    assertTrue(target.items(unrelated.id).isEmpty())
                    assertEquals(listOf(item.id), target.outfits(destination.id).single().itemIds)
                    assertTrue(target.outfits(unrelated.id).isEmpty())
                    assertThrows(IllegalArgumentException::class.java) {
                        target.saveOutfit(unrelated.id, "Cannot access", setOf(item.id))
                    }
                    assertThrows(IllegalArgumentException::class.java) {
                        target.restore(destination.id, backup.replace("\"quantity\": 2", "\"quantity\": 100"))
                    }
                    assertEquals(1, target.items(destination.id).size)
                    target.delete(unrelated.id, item.id)
                    assertEquals(1, target.items(destination.id).size)
                    target.delete(destination.id, item.id)
                    assertTrue(target.items(destination.id).isEmpty())
                    assertTrue(target.outfits(destination.id).single().itemIds.isEmpty())
                }
            }
        } finally {
            context.deleteDatabase(firstName)
            context.deleteDatabase(secondName)
        }
    }
}
