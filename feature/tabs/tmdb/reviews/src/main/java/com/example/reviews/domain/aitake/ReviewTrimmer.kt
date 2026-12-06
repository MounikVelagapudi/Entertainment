package com.example.reviews.domain.aitake

import com.example.reviews.domain.MovieReview
import javax.inject.Inject

/* ~4 chars per token for English, so 8k chars is roughly 2k input tokens. Rough on purpose; no tokenizer call. */
private const val DEFAULT_TOTAL_CHARS = 8_000
private const val DEFAULT_CHARS_PER_REVIEW = 1_500
private const val DEFAULT_MAX_REVIEWS = 8

/**
 * Fits reviews into the prompt budget: rated reviews first, then newest, each cut to a cap,
 * whole reviews dropped once the total budget is used.
 */
class ReviewTrimmer(
    private val totalChars: Int,
    private val charsPerReview: Int,
    private val maxReviews: Int,
) {

    @Inject
    constructor() : this(DEFAULT_TOTAL_CHARS, DEFAULT_CHARS_PER_REVIEW, DEFAULT_MAX_REVIEWS)

    fun trim(reviews: List<MovieReview>): TrimmedReviews {
        val ranked = reviews
            .filter { it.content.isNotBlank() }
            .sortedWith(compareByDescending<MovieReview> { it.rating != null }.thenByDescending { it.createdAt })

        val picked = mutableListOf<String>()
        var used = 0
        for (review in ranked) {
            if (picked.size == maxReviews) break
            val text = review.content.trim().cut(charsPerReview)
            if (used + text.length > totalChars) break
            picked += text
            used += text.length
        }
        return TrimmedReviews(texts = picked, totalReviews = reviews.size)
    }

    private fun String.cut(max: Int): String =
        if (length <= max) this else take(max).substringBeforeLast(' ') + "…"
}
