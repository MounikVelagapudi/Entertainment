package com.example.reviews.domain.aitake

import com.example.entertainment.core.ai.domain.AiBackend
import com.example.entertainment.core.domain.AppError

class GetAiTakeUseCaseBuilder {

    var generator = FakeAiTextGenerator()
        private set

    fun withReply(vararg chunks: String) = apply { generator.chunks = chunks.toList() }

    fun withFailure(error: Throwable, afterChunks: List<String> = emptyList()) = apply {
        generator.chunks = afterChunks
        generator.failure = error
    }

    fun withErrorResult(error: AppError, afterChunks: List<String> = emptyList()) = apply {
        generator.chunks = afterChunks
        generator.errorResult = error
    }

    fun withBackend(backend: AiBackend) = apply {
        generator = FakeAiTextGenerator(backend).also {
            it.chunks = generator.chunks
            it.failure = generator.failure
            it.errorResult = generator.errorResult
        }
    }

    fun build() = GetAiTakeUseCase(
        generator = generator,
        trimmer = ReviewTrimmer(),
        promptBuilder = AiTakePromptBuilder(),
        parser = AiTakeParser(),
    )
}
