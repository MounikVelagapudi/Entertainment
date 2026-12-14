package com.example.presentation.presentation.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.entertainment.core.presentation.reusable_components.MediaSource
import com.example.presentation.presentation.HomeScreenContent
import kotlinx.serialization.Serializable

@Serializable
data object HomeRoute

fun NavGraphBuilder.homeScreen(
    onOpenDetails: (id: Int, source: MediaSource) -> Unit,
    modifier: Modifier = Modifier,
) {
    composable<HomeRoute> {
        HomeScreenContent(modifier = modifier, onNavigateToDetailScreen = onOpenDetails)
    }
}
