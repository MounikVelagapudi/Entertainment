package com.example.reviews.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.entertainment.core.domain.APIError
import com.example.entertainment.core.domain.APIFailure
import com.example.entertainment.core.domain.AiError
import com.example.entertainment.core.domain.NetworkError
import com.example.entertainment.core.domain.Result
import com.example.entertainment.core.domain.AppError
import com.example.reviews.domain.GetMovieReviewsUseCase
import com.example.reviews.domain.MovieReview
import com.example.reviews.domain.aitake.AiTake
import com.example.reviews.domain.aitake.GetAiTakeUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

@HiltViewModel
class MovieReviewsViewModel @Inject constructor(
    private val getMovieReviews: GetMovieReviewsUseCase,
    private val getAiTake: GetAiTakeUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow<MovieReviewsUiState>(MovieReviewsUiState.Loading)
    val uiState: StateFlow<MovieReviewsUiState> = _uiState.asStateFlow()

    private val _aiTakeState = MutableStateFlow<AiTakeUiState>(AiTakeUiState.Hidden)
    val aiTakeState: StateFlow<AiTakeUiState> = _aiTakeState.asStateFlow()

    private var movieId: Int? = null
    private var loadJob: Job? = null
    private var aiTakeJob: Job? = null

    /* Idempotent per movieId -- the screen's LaunchedEffect re-runs after rotation. */
    fun load(movieId: Int) {
        if (this.movieId == movieId) return
        this.movieId = movieId
        fetch(movieId)
    }

    fun retry() {
        movieId?.let { fetch(it) }
    }

    /* User-triggered, never automatic: each call costs quota. Also serves as retry and regenerate. */
    fun generateAiTake() {
        val reviews = (_uiState.value as? MovieReviewsUiState.Success)?.reviews ?: return
        if (!getAiTake.canSummarize(reviews)) return
        aiTakeJob?.cancel()
        _aiTakeState.value = AiTakeUiState.Streaming(take = null)
        aiTakeJob = viewModelScope.launch {
            var latest: AiTake? = null
            var failed = false
            getAiTake(reviews)
                .onCompletion { cause ->
                    /* Cancellation (new request, VM cleared) must not overwrite the newer state. */
                    if (cause != null || failed) return@onCompletion
                    _aiTakeState.value = latest
                        ?.takeIf { it.summary.isNotBlank() }
                        ?.let { AiTakeUiState.Done(it) }
                        ?: AiTakeUiState.Error(AI_TAKE_EMPTY_MESSAGE)
                }
                .catch { _aiTakeState.value = AiTakeUiState.Error(AI_TAKE_ERROR_MESSAGE) }
                .collect { result ->
                    when (result) {
                        is Result.Success -> {
                            latest = result.data
                            _aiTakeState.value = AiTakeUiState.Streaming(result.data)
                        }
                        is Result.Error -> {
                            failed = true
                            _aiTakeState.value = AiTakeUiState.Error(result.error.toAiTakeMessage())
                        }
                        is Result.Failure -> {
                            failed = true
                            _aiTakeState.value = AiTakeUiState.Error(result.failure.toAiTakeMessage())
                        }
                    }
                }
        }
    }

    private fun fetch(movieId: Int) {
        loadJob?.cancel()
        aiTakeJob?.cancel()
        _uiState.value = MovieReviewsUiState.Loading
        _aiTakeState.value = AiTakeUiState.Hidden
        loadJob = viewModelScope.launch {
            val state = when (val result = getMovieReviews(movieId)) {
                is Result.Success ->
                    if (result.data.isEmpty()) MovieReviewsUiState.Empty
                    else MovieReviewsUiState.Success(result.data)

                is Result.Error -> MovieReviewsUiState.Error(result.error.toMessage())
                is Result.Failure -> MovieReviewsUiState.Error(result.failure.toMessage())
            }
            _uiState.value = state
            if (state is MovieReviewsUiState.Success) {
                _aiTakeState.value =
                    if (getAiTake.canSummarize(state.reviews)) AiTakeUiState.Idle(state.reviews.size)
                    else AiTakeUiState.NotEnoughReviews
            }
        }
    }
}

internal const val AI_TAKE_ERROR_MESSAGE = "Couldn't create a summary right now."
internal const val AI_TAKE_EMPTY_MESSAGE = "The AI didn't return a summary. Try again."
internal const val AI_TAKE_DISABLED_MESSAGE = "AI summaries aren't available right now."
internal const val AI_TAKE_QUOTA_MESSAGE = "AI summary limit reached. Try again later."
internal const val AI_TAKE_BLOCKED_MESSAGE = "These reviews can't be summarized."

private fun AppError.toAiTakeMessage(): String = when (this) {
    AiError.ServiceDisabled -> AI_TAKE_DISABLED_MESSAGE
    AiError.QuotaExceeded -> AI_TAKE_QUOTA_MESSAGE
    AiError.Blocked -> AI_TAKE_BLOCKED_MESSAGE
    else -> AI_TAKE_ERROR_MESSAGE
}

private fun AppError.toMessage(): String = when (this) {
    NetworkError.NoInternetError, NetworkError.ConnectionError -> "No internet connection"
    NetworkError.TimeoutError -> "Request timed out"
    /* Server message can be the raw unparsed body (TMDB's error shape differs), so show the code only. */
    is APIError -> "Couldn't load reviews ($code)"
    is APIFailure -> "Couldn't load reviews ($code)"
    else -> "Couldn't load reviews"
}

sealed interface MovieReviewsUiState {
    data object Loading : MovieReviewsUiState
    data class Success(val reviews: List<MovieReview>) : MovieReviewsUiState
    data object Empty : MovieReviewsUiState
    data class Error(val message: String) : MovieReviewsUiState
}

sealed interface AiTakeUiState {
    /* Reviews not loaded yet, or failed: no card. */
    data object Hidden : AiTakeUiState
    data object NotEnoughReviews : AiTakeUiState
    data class Idle(val reviewCount: Int) : AiTakeUiState
    /* take is null until the first chunk lands. */
    data class Streaming(val take: AiTake?) : AiTakeUiState
    data class Done(val take: AiTake) : AiTakeUiState
    data class Error(val message: String) : AiTakeUiState
}
