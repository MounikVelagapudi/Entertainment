package com.example.popular.domain

import com.example.entertainment.core.domain.Resource
import com.example.entertainment.core.domain.Result
import com.example.entertainment.core.domain.AppError
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class PopularMovieUseCase @Inject constructor(
    private val popularMoviesRepo: PopularMoviesRepo
) {
     fun observe(): Flow<Resource<PopularMoviesDomainModel>> =
        popularMoviesRepo.observePopularMovies()

    suspend fun refresh(page: Int): Result<PopularMoviesDomainModel, AppError> =
        popularMoviesRepo.refreshPopularMovies(page)

    /* Detail-screen lookup by id, independent of the network. */
    suspend fun getById(id: Int): PopularMovie? = popularMoviesRepo.getById(id)

}