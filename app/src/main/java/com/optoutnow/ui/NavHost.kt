package com.optoutnow.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.optoutnow.ui.screens.BrokersScreen
import com.optoutnow.ui.screens.DashboardScreen
import com.optoutnow.ui.screens.OnboardingScreen
import com.optoutnow.ui.screens.SettingsScreen
import com.optoutnow.ui.screens.SetupScreen

sealed class Screen(val route: String) {
    object Onboarding : Screen("onboarding")
    object Setup : Screen("setup")
    object Dashboard : Screen("dashboard")
    object Brokers : Screen("brokers")
    object Settings : Screen("settings")
}

@Composable
fun OptOutNowNavHost(
    navController: NavHostController = rememberNavController()
) {
    val viewModel: MainViewModel = hiltViewModel()
    val isOnboardingComplete by viewModel.isOnboardingComplete.collectAsState(initial = null)

    // Wait until we know onboarding state
    val startDestination = when (isOnboardingComplete) {
        null -> return  // Still loading
        false -> Screen.Onboarding.route
        true -> Screen.Dashboard.route
    }

    NavHost(navController = navController, startDestination = startDestination) {
        composable(Screen.Onboarding.route) {
            OnboardingScreen(
                onFinished = { navController.navigate(Screen.Setup.route) }
            )
        }
        composable(Screen.Setup.route) {
            SetupScreen(
                onSetupComplete = {
                    navController.navigate(Screen.Dashboard.route) {
                        popUpTo(Screen.Onboarding.route) { inclusive = true }
                    }
                }
            )
        }
        composable(Screen.Dashboard.route) {
            DashboardScreen(
                onViewBrokers = { navController.navigate(Screen.Brokers.route) },
                onSettings = { navController.navigate(Screen.Settings.route) }
            )
        }
        composable(Screen.Brokers.route) {
            BrokersScreen(
                onBack = { navController.popBackStack() }
            )
        }
        composable(Screen.Settings.route) {
            SettingsScreen(
                onBack = { navController.popBackStack() }
            )
        }
    }
}
