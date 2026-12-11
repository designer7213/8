package com.mino.pooltrainer.ui

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

@Composable
fun AppNav() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "dashboard") {
        composable("dashboard") {
            DashboardScreen(
                onTraining = { nav.navigate("training") },
                onActivate = { nav.navigate("activate") },
                onSettings = { nav.navigate("settings") },
            )
        }
        composable("activate") { ActivateScreen(onBack = { nav.popBackStack() }) }
        composable("settings") { SettingsScreen(onBack = { nav.popBackStack() }) }
        composable("training") { TrainingScreen() }
    }
}
