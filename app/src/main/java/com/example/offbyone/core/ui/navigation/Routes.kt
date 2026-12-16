package com.example.offbyone.core.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AppRoute : NavKey

@Serializable
sealed interface TopLevelRoute : AppRoute

@Serializable
data object HomeRoute : TopLevelRoute

@Serializable
data object LearnRoute : TopLevelRoute

@Serializable
data object PracticeRoute : TopLevelRoute

@Serializable
data object ProfileRoute : TopLevelRoute

@Serializable
data class WorkspaceRoute(
    val slug: String,
    val mockSessionId: Long? = null
) : AppRoute

@Serializable
data class PatternSprintRoute(
    val drillId: String? = null
) : AppRoute

@Serializable
data class ParsonsRoute(
    val drillId: String? = null
) : AppRoute

@Serializable
data class MockSessionRoute(
    val sessionId: Long? = null,
    val mode: String = "STANDARD_2M"
) : AppRoute

data class TopLevelDestination(
    val route: TopLevelRoute,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val contentDescription: String
)

val TOP_LEVEL_DESTINATIONS: List<TopLevelDestination> = listOf(
    TopLevelDestination(
        route = HomeRoute,
        label = "Home",
        icon = Icons.Outlined.Home,
        selectedIcon = Icons.Filled.Home,
        contentDescription = "Home tab"
    ),
    TopLevelDestination(
        route = LearnRoute,
        label = "Learn",
        icon = Icons.Outlined.AccountTree,
        selectedIcon = Icons.Filled.AccountTree,
        contentDescription = "Learn roadmaps tab"
    ),
    TopLevelDestination(
        route = PracticeRoute,
        label = "Practice",
        icon = Icons.Outlined.Code,
        selectedIcon = Icons.Filled.Code,
        contentDescription = "Practice problems and drills tab"
    ),
    TopLevelDestination(
        route = ProfileRoute,
        label = "Profile",
        icon = Icons.Outlined.Person,
        selectedIcon = Icons.Filled.Person,
        contentDescription = "Profile, mocks, analytics and backup tab"
    )
)
