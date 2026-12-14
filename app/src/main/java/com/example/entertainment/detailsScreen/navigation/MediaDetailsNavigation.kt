package com.example.entertainment.detailsScreen.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.example.entertainment.core.presentation.reusable_components.MediaSource
import com.example.entertainment.detailsScreen.MediaDetailScreen
import kotlinx.serialization.Serializable

/* Null source = push deep link, which only knows the id. */
@Serializable
data class MediaDetailsRoute(val mediaId: Int, val source: MediaSource? = null)

fun NavController.navigateToMediaDetails(mediaId: Int, source: MediaSource? = null) {
    navigate(MediaDetailsRoute(mediaId, source))
}

fun NavGraphBuilder.mediaDetailsScreen(
    onBack: () -> Unit,
    onOpenReviews: (mediaId: Int) -> Unit,
) {
    composable<MediaDetailsRoute> { entry ->
        val route = entry.toRoute<MediaDetailsRoute>()
        MediaDetailScreen(
            mediaId = route.mediaId,
            mediaSource = route.source,
            onBackClick = onBack,
            onReviewsClick = { onOpenReviews(route.mediaId) },
        )
    }
}
