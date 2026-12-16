package com.example.offbyone.core.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSerializable
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.runtime.serialization.NavKeySerializer

@Composable
fun rememberNavKey(initialKey: NavKey): MutableState<NavKey> {
    return rememberSerializable(stateSerializer = NavKeySerializer()) {
        mutableStateOf(initialKey)
    }
}

@Composable
fun rememberAppNavigationState(
    startRoute: TopLevelRoute = HomeRoute,
    topLevelRoutes: Set<TopLevelRoute> = TOP_LEVEL_DESTINATIONS.map { it.route }.toSet()
): AppNavigationState {
    val topLevelRoute = rememberNavKey(startRoute)
    val backStacks = topLevelRoutes.associateWith { key -> rememberNavBackStack(key) }
    return remember(startRoute, topLevelRoutes) {
        AppNavigationState(
            startRoute = startRoute,
            topLevelRoute = topLevelRoute,
            backStacks = backStacks
        )
    }
}

class AppNavigationState(
    val startRoute: TopLevelRoute,
    topLevelRoute: MutableState<NavKey>,
    val backStacks: Map<TopLevelRoute, NavBackStack<NavKey>>
) {
    var topLevelRoute: NavKey by topLevelRoute

    val currentRoute: NavKey?
        get() = backStacks[topLevelRoute]?.lastOrNull()

    val isTopLevelCurrent: Boolean
        get() = currentRoute is TopLevelRoute

    @Composable
    fun toDecoratedEntries(
        entryProvider: (NavKey) -> NavEntry<NavKey>
    ): List<NavEntry<NavKey>> {
        val decoratedEntries = backStacks.mapValues { (_, stack) ->
            val decorators = listOf(
                rememberSaveableStateHolderNavEntryDecorator<NavKey>(),
                rememberViewModelStoreNavEntryDecorator<NavKey>()
            )
            rememberDecoratedNavEntries(
                backStack = stack,
                entryDecorators = decorators,
                entryProvider = entryProvider
            )
        }
        return getTopLevelRoutesInUse().flatMap { decoratedEntries[it] ?: emptyList() }
    }

    private fun getTopLevelRoutesInUse(): List<NavKey> {
        return if (topLevelRoute == startRoute) {
            listOf(startRoute)
        } else {
            listOf(startRoute, topLevelRoute)
        }
    }
}

class AppNavigator(val state: AppNavigationState) {
    fun navigateToTopLevel(route: TopLevelRoute) {
        state.topLevelRoute = route
    }

    fun navigate(route: AppRoute) {
        if (route is TopLevelRoute) {
            state.topLevelRoute = route
        } else {
            val currentStack = state.backStacks[state.topLevelRoute]
            currentStack?.add(route)
        }
    }

    fun goBack() {
        val currentStack = state.backStacks[state.topLevelRoute] ?: return
        val current = currentStack.lastOrNull()
        if (current == state.topLevelRoute || currentStack.size <= 1) {
            if (state.topLevelRoute != state.startRoute) {
                state.topLevelRoute = state.startRoute
            }
        } else {
            currentStack.removeLastOrNull()
        }
    }
}
