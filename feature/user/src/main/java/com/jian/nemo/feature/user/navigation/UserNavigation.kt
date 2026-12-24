package com.jian.nemo.feature.user.navigation

import androidx.compose.ui.graphics.Color
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavOptions
import androidx.navigation.compose.composable
import com.jian.nemo.core.ui.animation.SubScreenContainer
import com.jian.nemo.feature.user.InitialSyncScreen
import com.jian.nemo.feature.user.LoginScreen


const val ROUTE_LOGIN = "login"
const val ROUTE_PROFILE = "profile"
const val ROUTE_PROFILE_SETUP = "profile_setup"
const val ROUTE_INITIAL_SYNC = "initial_sync"

fun NavController.navigateToLogin(navOptions: NavOptions? = null) {
    this.navigate(ROUTE_LOGIN, navOptions)
}

fun NavController.navigateToProfile(navOptions: NavOptions? = null) {
    this.navigate(ROUTE_PROFILE, navOptions)
}

fun NavController.navigateToProfileSetup(navOptions: NavOptions? = null) {
    this.navigate(ROUTE_PROFILE_SETUP, navOptions)
}

fun NavController.navigateToInitialSync(navOptions: NavOptions? = null) {
    this.navigate(ROUTE_INITIAL_SYNC, navOptions)
}

fun NavGraphBuilder.userGraph(
    navController: NavController,
    onLoginSuccess: (isNewUser: Boolean) -> Unit,
    onSetupComplete: () -> Unit,
    onInitialSyncComplete: () -> Unit,
    onInitialSyncLogout: () -> Unit,
    onNavigateToReLogin: () -> Unit = { navController.navigate(ROUTE_LOGIN) }
) {
    composable(ROUTE_LOGIN) {
        SubScreenContainer(backgroundColor = Color.Transparent) {
            LoginScreen(
                onNavigateToRegister = { /* redundant in current UI */ },
                onLoginSuccess = onLoginSuccess,
                onNavigateBack = if (navController.previousBackStackEntry != null) {
                    { navController.popBackStack() }
                } else {
                    null
                }
            )
        }
    }
    composable(ROUTE_PROFILE_SETUP) {
        SubScreenContainer(backgroundColor = Color.Transparent) {
            com.jian.nemo.feature.user.ProfileSetupScreen(
                onSetupComplete = {
                    // Clear setup from backstack and navigate to main
                    onSetupComplete()
                }
            )
        }
    }
    composable(ROUTE_INITIAL_SYNC) {
        SubScreenContainer(backgroundColor = Color.Transparent) {
            InitialSyncScreen(
                onSyncReady = onInitialSyncComplete,
                onLogoutSuccess = onInitialSyncLogout
            )
        }
    }
    composable(ROUTE_PROFILE) {
        SubScreenContainer(backgroundColor = Color.Transparent) {
            com.jian.nemo.feature.user.AccountManagementScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onLogoutSuccess = {
                    // Navigate to Login and clear backstack
                    navController.navigate(ROUTE_LOGIN) {
                        popUpTo(0)
                    }
                },
                onNavigateToReLogin = onNavigateToReLogin
            )
        }
    }
}
