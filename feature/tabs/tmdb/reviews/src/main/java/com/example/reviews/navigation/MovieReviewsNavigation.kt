package com.example.reviews.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.reviews.presentation.MovieReviewsScreen
import kotlinx.serialization.Serializable

@Serializable
data class MovieReviewsRoute(val movieId: Int)

fun NavController.navigateToMovieReviews(movieId: Int) {
    navigate(MovieReviewsRoute(movieId)) { launchSingleTop = true }
}

fun NavGraphBuilder.movieReviewsScreen(onBack: () -> Unit) {
    composable<MovieReviewsRoute> { entry ->
        MovieReviewsScreen(movieId = entry.toRoute<MovieReviewsRoute>().movieId, onBackClick = onBack)
    }
}
