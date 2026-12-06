package com.example.reviews.domain

import com.example.entertainment.core.domain.Result
import com.example.entertainment.core.domain.AppError

interface ReviewsRepo {

    suspend fun getMovieReviews(movieId: Int): Result<List<MovieReview>, AppError>
}
