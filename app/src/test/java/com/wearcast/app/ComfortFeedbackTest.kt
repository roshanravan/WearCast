package com.wearcast.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ComfortFeedbackTest {
    @Test fun requiresRepeatedConsensusBeforeShowingARecommendation() {
        val cold = ComfortVote.COLD
        val warm = ComfortVote.WARM
        val comfortable = ComfortVote.COMFORTABLE
        assertNull(comfortSuggestion(listOf(cold, cold)))
        assertNull(comfortSuggestion(listOf(comfortable, comfortable, comfortable, warm)))
        assertEquals(cold, comfortSuggestion(listOf(cold, warm, cold, comfortable, cold)))
        assertEquals(warm, comfortSuggestion(listOf(warm, warm, warm)))
    }
}
