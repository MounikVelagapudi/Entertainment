package com.example.reviews.domain.aitake

class ReviewTrimmerBuilder {

    private var totalChars = 8_000
    private var charsPerReview = 1_500
    private var maxReviews = 8

    fun withTotalChars(chars: Int) = apply { totalChars = chars }

    fun withCharsPerReview(chars: Int) = apply { charsPerReview = chars }

    fun withMaxReviews(count: Int) = apply { maxReviews = count }

    fun build() = ReviewTrimmer(totalChars, charsPerReview, maxReviews)
}
