package com.example.usercredentials.navigation

import androidx.compose.ui.Modifier
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.example.usercredentials.UserCredentialsScreen
import kotlinx.serialization.Serializable

@Serializable
data object UserCredentialsRoute

fun NavGraphBuilder.userCredentialsScreen(modifier: Modifier = Modifier) {
    composable<UserCredentialsRoute> { UserCredentialsScreen(modifier = modifier) }
}
