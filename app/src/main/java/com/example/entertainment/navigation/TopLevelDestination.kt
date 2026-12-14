package com.example.entertainment.navigation

import androidx.annotation.DrawableRes
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import com.example.entertainment.R
import com.example.entertainment.more.navigation.WatchlistRoute
import com.example.entertainment.pos.navigation.PosGraph
import com.example.entertainment.profile.navigation.ProfileRoute
import com.example.presentation.presentation.navigation.HomeRoute
import com.example.usercredentials.navigation.UserCredentialsRoute

/** Bottom-bar tabs. [route] is the tab's own route, or its nested graph. */
enum class TopLevelDestination(
    val label: String,
    @DrawableRes val icon: Int,
    val route: Any,
) {
    HOME("Home", R.drawable.ic_home, HomeRoute),
    USER_CREDENTIALS("User Credentials", R.drawable.ic_favorite, UserCredentialsRoute),
    POS("POS", R.drawable.ic_account_box, PosGraph),
    WATCHLIST("WatchList", R.drawable.ic_bookmark, WatchlistRoute),
    PROFILE("Profile", R.drawable.ic_person, ProfileRoute),
}

/* hierarchy, so a screen deep inside the POS graph still selects the POS tab. */
internal fun NavDestination?.topLevelDestination(): TopLevelDestination? =
    this?.let { destination ->
        TopLevelDestination.entries.firstOrNull { tab ->
            destination.hierarchy.any { it.hasRoute(tab.route::class) }
        }
    }

/* Each tab keeps its own back stack: switching away saves it, coming back restores it. */
internal fun NavController.navigateToTopLevel(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
