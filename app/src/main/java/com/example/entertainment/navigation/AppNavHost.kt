package com.example.entertainment.navigation

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.example.entertainment.detailsScreen.navigation.mediaDetailsScreen
import com.example.entertainment.detailsScreen.navigation.navigateToMediaDetails
import com.example.entertainment.more.navigation.watchlistScreen
import com.example.entertainment.pos.navigation.posGraph
import com.example.entertainment.profile.navigation.profileScreen
import com.example.presentation.presentation.navigation.HomeRoute
import com.example.presentation.presentation.navigation.homeScreen
import com.example.reviews.navigation.movieReviewsScreen
import com.example.reviews.navigation.navigateToMovieReviews
import com.example.usercredentials.navigation.userCredentialsScreen

/**
 * The app's only NavHost. Each feature module contributes its screens through a
 * `NavGraphBuilder` extension; this is the one place that wires them to each other.
 */
@Composable
fun AppNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    /* Tabs used to sit in an empty Scaffold; same insets, without the extra Scaffold. */
    val insets = ScaffoldDefaults.contentWindowInsets
    val tabModifier = remember(insets) { Modifier.windowInsetsPadding(insets) }

    NavHost(navController = navController, startDestination = HomeRoute, modifier = modifier) {
        homeScreen(
            onOpenDetails = { id, source -> navController.navigateToMediaDetails(id, source) },
            modifier = tabModifier,
        )
        userCredentialsScreen(modifier = tabModifier)
        posGraph(navController = navController, modifier = tabModifier)
        watchlistScreen(modifier = tabModifier)
        profileScreen(modifier = tabModifier)

        mediaDetailsScreen(
            onBack = { navController.popBackStack() },
            onOpenReviews = { id -> navController.navigateToMovieReviews(id) },
        )
        movieReviewsScreen(onBack = { navController.popBackStack() })
    }
}
