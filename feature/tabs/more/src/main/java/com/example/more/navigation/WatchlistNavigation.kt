package com.example.entertainment.more.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.entertainment.more.WatchlistScreen
import kotlinx.serialization.Serializable

@Serializable
data object WatchlistRoute

fun NavGraphBuilder.watchlistScreen(modifier: Modifier = Modifier) {
    composable<WatchlistRoute> { WatchlistScreen(modifier = modifier) }
}
