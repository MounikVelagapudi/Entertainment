package com.example.entertainment.profile.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.entertainment.profile.ProfileScreen
import kotlinx.serialization.Serializable

@Serializable
data object ProfileRoute

fun NavGraphBuilder.profileScreen(modifier: Modifier = Modifier) {
    composable<ProfileRoute> { ProfileScreen(modifier = modifier) }
}
