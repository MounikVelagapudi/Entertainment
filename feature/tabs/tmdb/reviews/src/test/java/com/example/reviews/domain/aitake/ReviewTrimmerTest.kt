package com.example.reviews.domain.aitake

import com.example.reviews.testdata.aReview
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewTrimmerTest {

    private val given = ReviewTrimmerBuilder()

    @Test
    fun `rated reviews come first, then newest`() {
        val reviews = listOf(
            aReview(id = "old-unrated", rating = null, content = "old unrated", createdAt = "2020-01-01"),
            aReview(id = "new-unrated", rating = null, content = "new unrated", createdAt = "2024-01-01"),
            aReview(id = "old-rated", rating = 6.0, content = "old rated", createdAt = "2019-01-01"),
            aReview(id = "new-rated", rating = 9.0, content = "new rated", createdAt = "2023-01-01"),
        )

        val trimmed = given.build().trim(reviews)

        assertEquals(listOf("new rated", "old rated", "new unrated", "old unrated"), trimmed.texts)
    }

    @Test
    fun `long review is cut at a word boundary with an ellipsis`() {
        val trimmed = given.withCharsPerReview(12).build()
            .trim(listOf(aReview(content = "one two three four five")))

        assertEquals(listOf("one two…"), trimmed.texts)
    }

    @Test
    fun `stops adding reviews once the total budget would be exceeded`() {
        val reviews = listOf(
            aReview(id = "1", content = "a".repeat(40), createdAt = "2024-03-01"),
            aReview(id = "2", content = "b".repeat(40), createdAt = "2024-02-01"),
            aReview(id = "3", content = "c".repeat(40), createdAt = "2024-01-01"),
        )

        val trimmed = given.withTotalChars(100).build().trim(reviews)

        assertEquals(2, trimmed.texts.size)
        assertEquals(3, trimmed.totalReviews)
    }

    @Test
    fun `caps the number of reviews`() {
        val reviews = (1..5).map { aReview(id = "$it", content = "review $it") }

        val trimmed = given.withMaxReviews(3).build().trim(reviews)

        assertEquals(3, trimmed.texts.size)
    }

    @Test
    fun `blank reviews are skipped but still counted in the total`() {
        val reviews = listOf(aReview(id = "1", content = "  "), aReview(id = "2", content = "real"))

        val trimmed = given.build().trim(reviews)

        assertEquals(listOf("real"), trimmed.texts)
        assertEquals(2, trimmed.totalReviews)
        assertTrue(trimmed.texts.none { it.isBlank() })
    }
}
