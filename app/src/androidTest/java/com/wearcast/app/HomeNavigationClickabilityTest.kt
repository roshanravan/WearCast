package com.wearcast.app

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/**
 * Verifies that the Home "+" (Add Location) button, header Settings icon, and primary navigation
 * remain reliably clickable on initial load, after scrolling down/up, and after navigating to
 * another tab/menu and returning to Home.
 */
class HomeNavigationClickabilityTest {

    @get:Rule
    val composeRule = createEmptyComposeRule()

    private lateinit var targetContext: Context

    @Before
    fun seedNonWizardState() {
        targetContext = InstrumentationRegistry.getInstrumentation().targetContext
        val store = PlaceStore(targetContext)
        store.prefs.edit()
            .putInt("setup.step", -1)
            .putString("mode", "city")
            .putString("theme", "light")
            .putString("navigation", "Floating")
            .commit()
        val place = Place("New York, US", 40.7128, -74.0060)
        store.savePlaces(listOf(place))
        store.prefs.edit()
            .putString("activePlace", place.id)
            .putString("defaultPlace", place.id)
            .commit()
    }

    @Test
    fun addLocationAndSettingsRemainClickableAcrossInitialScrollAndMenuTransitions() {
        ActivityScenario.launch(MainActivity::class.java).use {
            composeRule.waitForIdle()

            // 1. Initial load: "+" (Add Location) is immediately clickable and opens Locations
            composeRule.onNodeWithTag("home_add_location")
                .assertIsDisplayed()
                .assertIsEnabled()
                .performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Use current location").assertIsDisplayed()

            // Return to Home via bottom destination
            composeRule.onNodeWithText("Home").performClick()
            composeRule.waitForIdle()

            // 2. Initial load: Settings icon is immediately clickable and opens Settings directory
            composeRule.onNodeWithTag("header_settings")
                .assertIsDisplayed()
                .assertIsEnabled()
                .performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Search settings").assertIsDisplayed()

            // Return to Home
            composeRule.onNodeWithText("Home").performClick()
            composeRule.waitForIdle()

            // 3. Scroll Home content down and back up, then re-verify "+" and Settings
            composeRule.onNodeWithText("Clothing advice is general guidance.").performTouchInput {
                swipeUp()
                swipeDown()
            }
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("home_add_location")
                .assertIsDisplayed()
                .assertIsEnabled()
                .performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Use current location").assertIsDisplayed()

            // 4. Navigate to Activities -> Wardrobe -> Home, then verify "+" and Settings again
            composeRule.onNodeWithText("Activities").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Wardrobe").performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Home").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithTag("header_settings")
                .assertIsDisplayed()
                .assertIsEnabled()
                .performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Search settings").assertIsDisplayed()

            composeRule.onNodeWithText("Home").performClick()
            composeRule.waitForIdle()

            composeRule.onNodeWithContentDescription("Add a saved city")
                .assertIsDisplayed()
                .assertIsEnabled()
                .performClick()
            composeRule.waitForIdle()
            composeRule.onNodeWithText("Use current location").assertIsDisplayed()
        }
    }
}
