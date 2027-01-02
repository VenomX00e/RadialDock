package com.yogeshpaliyal.halo.ui.dock

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.yogeshpaliyal.halo.ui.theme.ExpressiveMotion
import com.yogeshpaliyal.halo.ui.theme.LocalReducedMotion

/**
 * Navigation host for the Compose Dock tab.
 * Supports smooth forward/back transitions respecting [LocalReducedMotion] and reports the active
 * [DockRoute] to the app shell top bar.
 */
@Composable
fun DockTabHost(
    backStack: List<DockRoute>,
    dockEnabled: Boolean,
    serviceActive: Boolean,
    ready: Boolean,
    onToggleDock: (Boolean) -> Unit,
    onOpenPermissions: () -> Unit,
    onNavigate: (DockRoute) -> Unit,
    onBack: () -> Unit,
) {
    val store = rememberDockPrefsStore()
    val reducedMotion = LocalReducedMotion.current
    val currentRoute = backStack.lastOrNull() ?: DockRoute.MAIN
    var lastDepth by remember { mutableIntStateOf(backStack.size) }
    val forward = backStack.size >= lastDepth

    LaunchedEffect(backStack.size) {
        lastDepth = backStack.size
    }

    BackHandler(enabled = backStack.size > 1) {
        onBack()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = currentRoute,
            transitionSpec = {
                if (reducedMotion) {
                    fadeIn(ExpressiveMotion.effects(true)) togetherWith fadeOut(ExpressiveMotion.effects(true))
                } else {
                    val dir = if (forward) 1 else -1
                    (slideInHorizontally(ExpressiveMotion.spatial(false)) { it / 4 * dir } +
                        fadeIn(ExpressiveMotion.effects(false))) togetherWith
                        (slideOutHorizontally(ExpressiveMotion.spatial(false)) { -it / 5 * dir } +
                            fadeOut(ExpressiveMotion.effects(false)))
                }
            },
            label = "dock_route_transition",
        ) { route ->
            when (route) {
                DockRoute.MAIN -> DockMainScreen(
                    dockEnabled = dockEnabled,
                    serviceActive = serviceActive,
                    ready = ready,
                    onToggleDock = onToggleDock,
                    onOpenPermissions = onOpenPermissions,
                    onNavigate = onNavigate,
                )
                DockRoute.APPEARANCE -> DockAppearanceScreen(store)
                DockRoute.APP_MENU -> DockAppMenuScreen(store)
                DockRoute.DOCK -> DockBehaviourScreen(store, onNavigate = onNavigate)
                DockRoute.DOCK_ELEMENTS_PORTRAIT -> DockElementsScreen(isLandscape = false, store = store)
                DockRoute.DOCK_ELEMENTS_LANDSCAPE -> DockElementsScreen(isLandscape = true, store = store)
                DockRoute.DESKTOP -> DockDesktopScreen(store)
                DockRoute.DEFAULT_APPS -> DockDefaultAppsScreen(store)
                DockRoute.KEYBOARD -> DockKeyboardScreen(store)
                DockRoute.HOT_CORNERS -> DockHotCornersScreen(store)
                DockRoute.NOTIFICATIONS -> DockNotificationsScreen(store)
                DockRoute.SOUNDS -> DockSoundsScreen(store)
                DockRoute.ADVANCED -> DockAdvancedScreen(store)
                DockRoute.HELP_ABOUT -> DockHelpAboutScreen()
            }
        }
    }
}
