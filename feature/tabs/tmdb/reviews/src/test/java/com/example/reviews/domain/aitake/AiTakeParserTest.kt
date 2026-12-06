package com.example.reviews.domain.aitake

import org.junit.Assert.assertEquals
import org.junit.Test

class AiTakeParserTest {

    private val parser = AiTakeParserBuilder().build()

    @Test
    fun `parses all three labelled sections`() {
        val parsed = parser.parse("SUMMARY: Tense and well acted.\nLOVED: pacing, score\nDISLIKED: ending")

        assertEquals(ParsedTake(summary = "Tense and well acted.", loved = "pacing, score", disliked = "ending"), parsed)
    }

    @Test
    fun `partial stream with only the summary so far`() {
        val parsed = parser.parse("SUMMARY: Tense and")

        assertEquals(ParsedTake(summary = "Tense and", loved = null, disliked = null), parsed)
    }

    @Test
    fun `reply without labels becomes the summary`() {
        val parsed = parser.parse("  Viewers mostly liked it.  ")

        assertEquals(ParsedTake(summary = "Viewers mostly liked it.", loved = null, disliked = null), parsed)
    }

    @Test
    fun `none mentioned becomes null`() {
        val parsed = parser.parse("SUMMARY: Mixed.\nLOVED: none mentioned.\nDISLIKED: None mentioned")

        assertEquals(ParsedTake(summary = "Mixed.", loved = null, disliked = null), parsed)
    }

    @Test
    fun `markdown bold around labels is ignored`() {
        val parsed = parser.parse("**SUMMARY:** Good.\n**LOVED:** cast\n**DISLIKED:** length")

        assertEquals(ParsedTake(summary = "Good.", loved = "cast", disliked = "length"), parsed)
    }

    @Test
    fun `labels are matched case-insensitively`() {
        val parsed = parser.parse("Summary: Good.\nLoved: cast\nDisliked: length")

        assertEquals(ParsedTake(summary = "Good.", loved = "cast", disliked = "length"), parsed)
    }
}
