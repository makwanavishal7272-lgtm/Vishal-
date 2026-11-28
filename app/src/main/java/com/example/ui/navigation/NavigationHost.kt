package com.example.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.core.LocalizedCopy

/**
 * Type-safe sealed class representing every top-level screen destination in Vishal AI Agent.
 */
sealed class AppScreen(
    val route: String,
    val testTag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    data object Home : AppScreen(
        route = ROUTE_HOME,
        testTag = "nav_home",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home
    )

    data object Assistant : AppScreen(
        route = ROUTE_ASSISTANT,
        testTag = "nav_assistant",
        selectedIcon = Icons.Filled.SmartToy,
        unselectedIcon = Icons.Outlined.SmartToy
    )

    data object Creator : AppScreen(
        route = ROUTE_CREATOR,
        testTag = "nav_creator",
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome
    )

    data object Saved : AppScreen(
        route = ROUTE_SAVED,
        testTag = "nav_saved",
        selectedIcon = Icons.Filled.Bookmark,
        unselectedIcon = Icons.Outlined.BookmarkBorder
    )

    data object Settings : AppScreen(
        route = ROUTE_SETTINGS,
        testTag = "nav_settings",
        selectedIcon = Icons.Filled.Settings,
        unselectedIcon = Icons.Outlined.Settings
    )

    fun label(copy: LocalizedCopy): String = when (this) {
        Home -> copy.navHome
        Assistant -> copy.navAssistant
        Creator -> copy.navCreator
        Saved -> copy.navSaved
        Settings -> copy.navSettings
    }

    companion object {
        const val ROUTE_HOME = "home"
        const val ROUTE_ASSISTANT = "assistant"
        const val ROUTE_CREATOR = "creator"
        const val ROUTE_SAVED = "saved"
        const val ROUTE_SETTINGS = "settings"
        const val ROUTE_AVATAR = "avatar"
        const val ROUTE_AVATAR_VIDEO = "avatar_video"

        val topLevelDestinations: List<AppScreen> = listOf(
            Home,
            Assistant,
            Creator,
            Saved,
            Settings
        )

        fun fromRoute(route: String?): AppScreen = when (route) {
            ROUTE_ASSISTANT -> Assistant
            ROUTE_CREATOR -> Creator
            ROUTE_SAVED -> Saved
            ROUTE_SETTINGS -> Settings
            else -> Home
        }
    }
}

/**
 * Navigates cleanly to a top-level [AppScreen] destination using Jetpack Navigation Compose
 * single-top and state restoration semantics.
 */
fun NavHostController.navigateToScreen(screen: AppScreen) {
    if (currentDestination?.route == screen.route) return
    navigate(screen.route) {
        popUpTo(graph.findStartDestination().id) {
            saveState = true
        }
        launchSingleTop = true
        restoreState = true
    }
}

/**
 * Central Jetpack Navigation Compose [NavHost] hosting Home, AI Assistant, Creator, Saved,
 * and Settings screens.
 */
@Composable
fun NavigationHost(
    navController: NavHostController,
    homeContent: @Composable () -> Unit,
    assistantContent: @Composable () -> Unit,
    creatorContent: @Composable () -> Unit,
    savedContent: @Composable () -> Unit,
    settingsContent: @Composable () -> Unit,
    avatarContent: @Composable () -> Unit = {},
    avatarVideoContent: @Composable () -> Unit = avatarContent,
    modifier: Modifier = Modifier
) {
    NavHost(
        navController = navController,
        startDestination = AppScreen.Home.route,
        modifier = modifier
            .fillMaxSize()
            .testTag("navigation_host"),
        enterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
        exitTransition = { fadeOut(animationSpec = tween(durationMillis = 140)) },
        popEnterTransition = { fadeIn(animationSpec = tween(durationMillis = 180)) },
        popExitTransition = { fadeOut(animationSpec = tween(durationMillis = 140)) }
    ) {
        composable(route = AppScreen.Home.route) {
            homeContent()
        }
        composable(route = AppScreen.Assistant.route) {
            assistantContent()
        }
        composable(route = AppScreen.Creator.route) {
            creatorContent()
        }
        composable(route = AppScreen.Saved.route) {
            savedContent()
        }
        composable(route = AppScreen.Settings.route) {
            settingsContent()
        }
        composable(route = AppScreen.ROUTE_AVATAR) {
            avatarContent()
        }
        composable(route = AppScreen.ROUTE_AVATAR_VIDEO) {
            avatarVideoContent()
        }
    }
}
