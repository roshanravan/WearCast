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

    @Test fun combinesReportsInTheSameDirectionWithoutCountingNeutralOrOpposingVotes() {
        val slightlyCold = ComfortVote.SLIGHTLY_COLD
        val slightlyWarm = ComfortVote.SLIGHTLY_WARM
        val comfortable = ComfortVote.COMFORTABLE
        assertEquals(ComfortVote.COLD,
            comfortSuggestion(listOf(slightlyCold, ComfortVote.COLD, slightlyCold, slightlyWarm, comfortable)))
        assertEquals(ComfortVote.WARM,
            comfortSuggestion(listOf(slightlyWarm, ComfortVote.WARM, slightlyWarm)))
        assertNull(comfortSuggestion(listOf(slightlyWarm, ComfortVote.WARM, slightlyCold, comfortable)))
    }
}
