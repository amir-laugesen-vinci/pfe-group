package be.vinci.pfe.navigation

import TimeOffRequestScreen
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import be.vinci.pfe.ui.screens.HomeScreen
import be.vinci.pfe.ui.screens.ApprovalScreen
import be.vinci.pfe.ui.screens.AssignTimeOffScreen

@Composable
fun MyNavGraph(navController: NavHostController) {
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            HomeScreen(
                paddingValues = PaddingValues.Zero,
                navController = navController
            )
        }
        composable("time-off-req-form/{selectedDate}") { backStackEntry ->
            val selectedDate = backStackEntry.arguments?.getLong("selectedDate")
            TimeOffRequestScreen(
                navController = navController,
                dateMillis = selectedDate
            )
        }
        composable("approval") {
            ApprovalScreen(navController = navController)
        }
        composable("assign-time-off") {
            AssignTimeOffScreen(navController = navController)
        }
    }
}