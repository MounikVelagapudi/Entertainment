package com.example.reviews.testdata

import com.example.entertainment.core.ai.domain.AiBackend
import com.example.reviews.domain.aitake.AiTake
import com.example.reviews.domain.aitake.TrimmedReviews

/* Test data builders for AI Take: model replies, takes, trimmed input. */

fun anAiTake(
    summary: String = "Viewers found it gripping.",
    loved: String? = "pacing",
    disliked: String? = "ending",
    usedReviews: Int = 2,
    totalReviews: Int = 2,
    backend: AiBackend = AiBackend.CLOUD,
) = AiTake(
    summary = summary,
    loved = loved,
    disliked = disliked,
    usedReviews = usedReviews,
    totalReviews = totalReviews,
    backend = backend,
)

fun trimmedReviews(vararg texts: String, totalReviews: Int = texts.size) =
    TrimmedReviews(texts = texts.toList(), totalReviews = totalReviews)

/* A well-formed reply split the way a stream might split it, mid-label included. */
val WELL_FORMED_REPLY_CHUNKS = listOf(
    "SUMMARY: Viewers found it ",
    "gripping.\nLOV",
    "ED: pacing\nDISLIKED: ending",
)

fun twoReviews() = listOf(
    aReview(id = "a", content = "Loved the pacing."),
    aReview(id = "b", content = "The ending fell flat."),
)
