package com.example.offbyone

import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.example.offbyone.core.ui.navigation.AppNavigator
import com.example.offbyone.core.ui.navigation.HomeRoute
import com.example.offbyone.core.ui.navigation.LearnRoute
import com.example.offbyone.core.ui.navigation.MockSessionRoute
import com.example.offbyone.core.ui.navigation.ParsonsRoute
import com.example.offbyone.core.ui.navigation.PatternSprintRoute
import com.example.offbyone.core.ui.navigation.PracticeRoute
import com.example.offbyone.core.ui.navigation.ProfileRoute
import com.example.offbyone.core.ui.navigation.TOP_LEVEL_DESTINATIONS
import com.example.offbyone.core.ui.navigation.WorkspaceRoute
import com.example.offbyone.core.ui.navigation.rememberAppNavigationState
import com.example.offbyone.core.ui.theme.OffByOneTheme
import com.example.offbyone.core.ui.theme.ThemeMode
import com.example.offbyone.feature.drills.ParsonsScreen
import com.example.offbyone.feature.drills.PatternSprintScreen
import com.example.offbyone.feature.home.HomeScreen
import com.example.offbyone.feature.learn.LearnScreen
import com.example.offbyone.feature.mock.MockSessionScreen
import com.example.offbyone.feature.practice.PracticeScreen
import com.example.offbyone.feature.profile.ProfileScreen
import com.example.offbyone.feature.workspace.WorkspaceScreen
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            val mainViewModel: AppMainViewModel = hiltViewModel()
            val rootState by mainViewModel.uiState.collectAsStateWithLifecycle()
            OffByOneAppRoot(
                themeMode = rootState.themeMode,
                codeFontSizeSp = rootState.codeFontSizeSp
            )
        }
    }
}

@Composable
fun OffByOneAppRoot(
    themeMode: ThemeMode = ThemeMode.DARK,
    codeFontSizeSp: Int = 14
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !useDark
                controller.isAppearanceLightNavigationBars = !useDark
            }
        }
    }

    OffByOneTheme(
        themeMode = themeMode,
        codeFontSizeSp = codeFontSizeSp
    ) {
        val navigationState = rememberAppNavigationState(startRoute = HomeRoute)
        val navigator = remember(navigationState) { AppNavigator(navigationState) }
        val haptics = LocalHapticFeedback.current

        Scaffold(
            contentWindowInsets = WindowInsets(0.dp),
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (navigationState.isTopLevelCurrent) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 0.dp
                        ) {
                            TOP_LEVEL_DESTINATIONS.forEach { destination ->
                                val selected = navigationState.topLevelRoute == destination.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        navigator.navigateToTopLevel(destination.route)
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) destination.selectedIcon else destination.icon,
                                            contentDescription = destination.contentDescription
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = destination.label,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                                            ),
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            val entryProvider = entryProvider<NavKey> {
                entry<HomeRoute> {
                    HomeScreen(
                        contentPadding = innerPadding,
                        onOpenProblem = { slug, apiId ->
                            navigator.navigate(WorkspaceRoute(slug = slug, apiId = apiId))
                        },
                        onOpenLearn = { navigator.navigateToTopLevel(LearnRoute) },
                        onOpenPatternSprint = { navigator.navigate(PatternSprintRoute()) },
                        onOpenParsons = { navigator.navigate(ParsonsRoute()) },
                        onStartMock = { navigator.navigate(MockSessionRoute(mode = "STANDARD_2M")) }
                    )
                }
                entry<LearnRoute> {
                    LearnScreen(
                        contentPadding = innerPadding,
                        onOpenProblem = { slug, apiId ->
                            navigator.navigate(WorkspaceRoute(slug = slug, apiId = apiId))
                        }
                    )
                }
                entry<PracticeRoute> {
                    PracticeScreen(
                        contentPadding = innerPadding,
                        onOpenProblem = { slug, apiId ->
                            navigator.navigate(WorkspaceRoute(slug = slug, apiId = apiId))
                        },
                        onOpenPatternSprint = { navigator.navigate(PatternSprintRoute()) },
                        onOpenParsons = { navigator.navigate(ParsonsRoute()) }
                    )
                }
                entry<ProfileRoute> {
                    ProfileScreen(
                        contentPadding = innerPadding,
                        onStartMock = { mode -> navigator.navigate(MockSessionRoute(mode = mode)) },
                        onOpenMockSession = { id -> navigator.navigate(MockSessionRoute(sessionId = id)) },
                        onOpenProblem = { slug, apiId ->
                            navigator.navigate(WorkspaceRoute(slug = slug, apiId = apiId))
                        },
                        onOpenPatternSprint = { topic ->
                            navigator.navigate(PatternSprintRoute(topic = topic))
                        }
                    )
                }
                entry<WorkspaceRoute> { route ->
                    WorkspaceScreen(
                        slug = route.slug,
                        apiId = route.apiId,
                        mockSessionId = route.mockSessionId,
                        onBack = { navigator.goBack() },
                        onOpenProblem = { slug, apiId ->
                            navigator.navigate(WorkspaceRoute(slug = slug, apiId = apiId))
                        }
                    )
                }
                entry<PatternSprintRoute> { route ->
                    PatternSprintScreen(
                        drillId = route.drillId,
                        topic = route.topic,
                        onBack = { navigator.goBack() },
                        onOpenProblem = { slug, apiId ->
                            navigator.navigate(WorkspaceRoute(slug = slug, apiId = apiId))
                        }
                    )
                }
                entry<ParsonsRoute> { route ->
                    ParsonsScreen(
                        drillId = route.drillId,
                        topic = route.topic,
                        onBack = { navigator.goBack() },
                        onOpenProblem = { slug, apiId ->
                            navigator.navigate(WorkspaceRoute(slug = slug, apiId = apiId))
                        }
                    )
                }
                entry<MockSessionRoute> { route ->
                    MockSessionScreen(
                        sessionId = route.sessionId,
                        mode = route.mode,
                        onBack = { navigator.goBack() },
                        onOpenProblem = { slug, sessionId ->
                            navigator.navigate(WorkspaceRoute(slug = slug, mockSessionId = sessionId))
                        }
                    )
                }
            }

            NavDisplay(
                entries = navigationState.toDecoratedEntries(entryProvider),
                onBack = { navigator.goBack() }
            )
        }
    }
}
