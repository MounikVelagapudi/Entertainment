package com.example.entertainment.core.ai.data

import com.example.entertainment.core.ai.domain.AiBackend
import com.example.entertainment.core.ai.domain.AiRequest
import com.example.entertainment.core.ai.domain.AiTextGenerator
import com.example.entertainment.core.data.networking.mapExceptionToResult
import com.example.entertainment.core.domain.AiError
import com.example.entertainment.core.domain.AppError
import com.example.entertainment.core.domain.Result
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.APINotConfiguredException
import com.google.firebase.ai.type.ContentBlockedException
import com.google.firebase.ai.type.GenerativeBackend
import com.google.firebase.ai.type.InvalidAPIKeyException
import com.google.firebase.ai.type.PermissionMissingException
import com.google.firebase.ai.type.PromptBlockedException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.ServiceDisabledException
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map

/* Gemini 2.5 models get rerouted from Dec 2026; check firebase.google.com/docs/ai-logic/models before bumping. */
private const val MODEL_NAME = "gemini-3.8-flash"

class FirebaseAiTextGenerator @Inject constructor() : AiTextGenerator {

    override val backend = AiBackend.CLOUD

    override fun generate(request: AiRequest): Flow<Result<String, AppError>> {
        /* Model is a cheap client object; building it per request lets each call pick its own config. */
        val model = Firebase.ai(backend = GenerativeBackend.googleAI()).generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                temperature = request.temperature
                topK = request.topK
                maxOutputTokens = request.maxOutputTokens
            },
            systemInstruction = request.systemInstruction?.let { content { text(it) } },
        )
        return model.generateContentStream(request.prompt)
            .map { it.text.orEmpty() }
            .filter { it.isNotEmpty() }
            .map<String, Result<String, AppError>> { Result.Success(it) }
            .catch { emit(it.toAiResult()) }
    }
}

private fun Throwable.toAiResult(): Result<String, AppError> = when (this) {
    is ServiceDisabledException,
    is APINotConfiguredException,
    is PermissionMissingException,
    is InvalidAPIKeyException -> Result.Error(AiError.ServiceDisabled)
    is QuotaExceededException -> Result.Error(AiError.QuotaExceeded)
    is PromptBlockedException, is ContentBlockedException -> Result.Error(AiError.Blocked)
    else -> mapExceptionToResult(this)
}
