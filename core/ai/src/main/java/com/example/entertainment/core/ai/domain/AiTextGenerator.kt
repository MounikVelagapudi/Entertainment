package com.example.entertainment.core.ai.domain

import com.example.entertainment.core.domain.AppError
import com.example.entertainment.core.domain.Result
import kotlinx.coroutines.flow.Flow

/**
 * Generates text from a prompt. Implementations decide where the model runs (cloud or on-device).
 */
interface AiTextGenerator {

    /** Streams the response as [Result.Success] text chunks, in order; a failure ends the stream as one error item. */
    fun generate(request: AiRequest): Flow<Result<String, AppError>>

    /** Where this generator runs, for the UI's backend label. */
    val backend: AiBackend
}

data class AiRequest(
    val prompt: String,
    val systemInstruction: String? = null,
    val temperature: Float = 0.4f,
    val topK: Int = 40,
    val maxOutputTokens: Int = 512,
)

enum class AiBackend { CLOUD, ON_DEVICE }
