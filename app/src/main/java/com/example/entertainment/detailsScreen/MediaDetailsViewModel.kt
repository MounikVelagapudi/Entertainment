package com.example.entertainment.detailsScreen

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.entertainment.core.home.MediaItem
import com.example.entertainment.core.presentation.reusable_components.MediaResults
import com.example.entertainment.core.presentation.reusable_components.MediaSource
import com.example.popular.domain.PopularMovieUseCase
import com.example.toprated.domain.TopRatedUseCase
import com.example.trending.domain.TrendingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MediaDetailsViewModel @Inject constructor(
    private val popularMovieUseCase: PopularMovieUseCase,
    private val getTopRatedUseCase: TopRatedUseCase,
    private val getTrendingUseCase: TrendingUseCase,
) : ViewModel() {

    private val mediaDetailsUiState = MutableStateFlow<MediaDetailsUiState>(MediaDetailsUiState.Loading)

    val detailsUiState = mediaDetailsUiState.asStateFlow()

    fun loadCachedData(id: Int, source: MediaSource? = null) {
        viewModelScope.launch {
            mediaDetailsUiState.value = findById(id, source)
                ?.let { MediaDetailsUiState.Success(it) }
                ?: MediaDetailsUiState.Error("Failure")
        }
    }

    /* Null source = push deep link, which only knows the id -- try every cache. */
    private suspend fun findById(id: Int, source: MediaSource?): MediaResults? = when (source) {
        MediaSource.POPULAR -> popularMovieUseCase.getById(id)
            ?.let { it.toMediaResults(MediaSource.POPULAR, it.overview) }
        MediaSource.TOPRATED -> getTopRatedUseCase.getById(id)
            ?.toMediaResults(MediaSource.TOPRATED)
        MediaSource.TRENDING -> getTrendingUseCase.getById(id)
            ?.let { it.toMediaResults(MediaSource.TRENDING, it.overview) }
        null -> MediaSource.entries.firstNotNullOfOrNull { findById(id, it) }
    }
}

private fun MediaItem.toMediaResults(source: MediaSource, overview: String? = null) = MediaResults(
    title = title,
    releaseDate = releaseDate,
    imageUrl = posterPath,
    id = id,
    ratings = voteAverage,
    overview = overview,
    mediaSource = source,
)

sealed interface MediaDetailsUiState {
    data object Loading : MediaDetailsUiState
    data class Success(val data: MediaResults) : MediaDetailsUiState
    data class Error(val error: String) : MediaDetailsUiState
}
