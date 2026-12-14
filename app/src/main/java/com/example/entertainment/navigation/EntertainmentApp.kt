package com.example.entertainment.navigation

import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffoldDefaults
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteType
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.entertainment.detailsScreen.navigation.navigateToMediaDetails
import com.example.presentation.presentation.performance.TrackJank

/** App shell: navigation bar/rail for the tabs, hidden on screens pushed on top of them. */
@PreviewScreenSizes
@Composable
fun EntertainmentApp(
    pushMediaId: String? = null,
    onPushHandled: () -> Unit = {},
) {
    val navController = rememberNavController()

    /* Attached once at the app root -- covers every screen, not just Home. */
    TrackJank()

    /* Detail route takes an Int, so drop anything that isn't one. */
    LaunchedEffect(pushMediaId) {
        val id = pushMediaId ?: return@LaunchedEffect
        id.toIntOrNull()?.let { navController.navigateToMediaDetails(it) }
        onPushHandled()
    }

    val backStackEntry by navController.currentBackStackEntryAsState()
    val destination = backStackEntry?.destination
    val currentTab = destination.topLevelDestination()
    /* destination is null for the first frame; keep the bar so it doesn't flicker in. */
    val showTabs = destination == null || currentTab != null

    NavigationSuiteScaffold(
        layoutType = if (showTabs) {
            NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo(currentWindowAdaptiveInfo())
        } else {
            NavigationSuiteType.None
        },
        navigationSuiteItems = {
            TopLevelDestination.entries.forEach { tab ->
                item(
                    icon = { Icon(painterResource(tab.icon), contentDescription = tab.label) },
                    label = { Text(tab.label) },
                    selected = tab == currentTab,
                    onClick = { navController.navigateToTopLevel(tab) },
                )
            }
        },
    ) {
        AppNavHost(navController = navController)
    }
}
