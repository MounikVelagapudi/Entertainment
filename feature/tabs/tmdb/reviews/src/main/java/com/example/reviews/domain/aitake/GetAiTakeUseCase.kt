package com.example.reviews.domain.aitake

import com.example.entertainment.core.ai.domain.AiTextGenerator
import com.example.entertainment.core.domain.AppError
import com.example.entertainment.core.domain.Result
import com.example.reviews.domain.MovieReview
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/* One review isn't a consensus; summarizing it just paraphrases one person. */
const val MIN_REVIEWS_FOR_AI_TAKE = 2

/**
 * Streams an [AiTake] built only from [reviews]. Each success is the take parsed from the text so far;
 * a generator error is passed through as-is.
 * Callers should check [canSummarize] first.
 */
class GetAiTakeUseCase @Inject constructor(
    private val generator: AiTextGenerator,
    private val trimmer: ReviewTrimmer,
    private val promptBuilder: AiTakePromptBuilder,
    private val parser: AiTakeParser,
) {

    fun canSummarize(reviews: List<MovieReview>): Boolean =
        reviews.count { it.content.isNotBlank() } >= MIN_REVIEWS_FOR_AI_TAKE

    operator fun invoke(reviews: List<MovieReview>): Flow<Result<AiTake, AppError>> = flow {
        val trimmed = trimmer.trim(reviews)
        var text = ""
        generator.generate(promptBuilder.build(trimmed)).collect { chunk ->
            when (chunk) {
                is Result.Success -> {
                    text += chunk.data
                    emit(Result.Success(trimmed.toTake(text)))
                }
                is Result.Error -> emit(Result.Error(chunk.error))
                is Result.Failure -> emit(Result.Failure(chunk.failure))
            }
        }
    }

    private fun TrimmedReviews.toTake(text: String): AiTake {
        val parsed = parser.parse(text)
        return AiTake(
            summary = parsed.summary,
            loved = parsed.loved,
            disliked = parsed.disliked,
            usedReviews = texts.size,
            totalReviews = totalReviews,
            backend = generator.backend,
        )
    }
}
