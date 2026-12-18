package com.example.offbyone.core.ui.navigation

import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation3.runtime.NavKey
import com.example.offbyone.core.ui.components.AppIcons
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
    val apiId: Int? = null,
    val mockSessionId: Long? = null
) : AppRoute

@Serializable
data class PatternSprintRoute(
    val drillId: String? = null,
    val topic: String? = null
) : AppRoute

@Serializable
data class ParsonsRoute(
    val drillId: String? = null,
    val topic: String? = null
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
        icon = AppIcons.Home,
        selectedIcon = AppIcons.HomeFilled,
        contentDescription = "Home tab"
    ),
    TopLevelDestination(
        route = LearnRoute,
        label = "Learn",
        icon = AppIcons.AccountTree,
        selectedIcon = AppIcons.AccountTreeFilled,
        contentDescription = "Learn roadmaps tab"
    ),
    TopLevelDestination(
        route = PracticeRoute,
        label = "Practice",
        icon = AppIcons.Code,
        selectedIcon = AppIcons.Code,
        contentDescription = "Practice problems and drills tab"
    ),
    TopLevelDestination(
        route = ProfileRoute,
        label = "Profile",
        icon = AppIcons.Person,
        selectedIcon = AppIcons.PersonFilled,
        contentDescription = "Profile, mocks, analytics and backup tab"
    )
)
