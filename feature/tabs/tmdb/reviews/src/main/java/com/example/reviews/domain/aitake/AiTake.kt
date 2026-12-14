package com.example.reviews.domain.aitake

import com.example.entertainment.core.ai.domain.AiBackend

data class AiTake(
    val summary: String,
    val loved: String?,
    val disliked: String?,
    val usedReviews: Int,
    val totalReviews: Int,
    val backend: AiBackend,
)

data class TrimmedReviews(
    val texts: List<String>,
    val totalReviews: Int,
)
