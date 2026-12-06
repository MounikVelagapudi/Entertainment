package com.example.entertainment.detailsScreen

import com.example.popular.domain.PopularMovieUseCase
import com.example.toprated.domain.TopRatedMovie
import com.example.toprated.domain.TopRatedUseCase
import com.example.trending.domain.TrendingUseCase
import io.mockk.coEvery
import io.mockk.mockk

class MediaDetailsViewModelBuilder {

    /* Every cache misses unless a test says otherwise. */
    val popularUseCase = mockk<PopularMovieUseCase> { coEvery { getById(any()) } returns null }
    val topRatedUseCase = mockk<TopRatedUseCase> { coEvery { getById(any()) } returns null }
    val trendingUseCase = mockk<TrendingUseCase> { coEvery { getById(any()) } returns null }

    /* null = nothing cached for that id. */
    fun withCachedTopRated(id: Int, movie: TopRatedMovie?) = apply {
        coEvery { topRatedUseCase.getById(id) } returns movie
    }

    fun build() = MediaDetailsViewModel(
        popularMovieUseCase = popularUseCase,
        getTopRatedUseCase = topRatedUseCase,
        getTrendingUseCase = trendingUseCase,
    )
}
