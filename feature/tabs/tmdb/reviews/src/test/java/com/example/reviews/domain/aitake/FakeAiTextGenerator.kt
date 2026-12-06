package com.example.reviews.domain.aitake

import com.example.entertainment.core.ai.domain.AiBackend
import com.example.entertainment.core.ai.domain.AiRequest
import com.example.entertainment.core.ai.domain.AiTextGenerator
import com.example.entertainment.core.domain.AppError
import com.example.entertainment.core.domain.Result
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/* Emits scripted chunks, then optionally an error item or a throw. Keeps the last request so tests can check the prompt. */
class FakeAiTextGenerator(
    override val backend: AiBackend = AiBackend.CLOUD,
) : AiTextGenerator {

    var chunks: List<String> = emptyList()
    var failure: Throwable? = null
    var errorResult: AppError? = null
    var lastRequest: AiRequest? = null
        private set
    var calls = 0
        private set

    override fun generate(request: AiRequest): Flow<Result<String, AppError>> {
        lastRequest = request
        calls++
        val script = chunks
        val error = failure
        val errorItem = errorResult
        return flow {
            script.forEach { emit(Result.Success(it)) }
            errorItem?.let { emit(Result.Error(it)) }
            error?.let { throw it }
        }
    }
}
