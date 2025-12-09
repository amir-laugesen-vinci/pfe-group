package be.vinci.pfe.navigation

import AppContainer
import TimeOffRequestScreen
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import be.vinci.pfe.ui.screens.ApprovalScreen
import be.vinci.pfe.ui.screens.AssignTimeOffScreen
import be.vinci.pfe.ui.screens.HistoryScreen
import be.vinci.pfe.ui.screens.HomeScreen
import be.vinci.pfe.ui.screens.LeaveModifyScreen
import be.vinci.pfe.ui.screens.LoginScreen
import be.vinci.pfe.viewmodel.HistoryViewModelFactory
import be.vinci.pfe.viewmodel.LoginViewModel
import be.vinci.pfe.viewmodel.LoginViewModelFactory
import be.vinci.pfe.viewmodel.ModifyLeaveViewModel
import be.vinci.pfe.viewmodel.ModifyLeaveViewModelFactory
import be.vinci.pfe.viewmodel.TimeOffViewModel

@Composable
fun MyNavGraph(navController: NavHostController, appContainer : AppContainer) {
    val timeOffViewModel: TimeOffViewModel = androidx.lifecycle.viewmodel.compose.viewModel()
    NavHost(navController = navController, startDestination = "login") {
        composable("home") {
            print("Hello World")
            HomeScreen(PaddingValues.Zero, navController = navController)
        }
        composable("time-off-req-form/{selectedDate}") { backStackEntry ->
            val selectedDate = backStackEntry.arguments?.getLong("selectedDate")
            TimeOffRequestScreen(navController = navController, dateMillis = selectedDate)
        }
        composable ("login") {
            val viewModel : LoginViewModel = viewModel(
                factory = LoginViewModelFactory(
                    appContainer.authRepository,
                    appContainer.profileRepository
                )
            )
            val state by viewModel.state.collectAsStateWithLifecycle()
            LoginScreen(
                state = state,
                onEmailChanged = viewModel::onEmailChanged,
                onPasswordChanged = viewModel::onPasswordChanged,
                onLoginClicked = viewModel::onLoginClicked,
                navController = navController
            )
        }
        composable("approval") {
            ApprovalScreen(
                navController = navController,
                vm = timeOffViewModel
            )
        }
        composable("assign-time-off") {
            AssignTimeOffScreen(
                navController = navController,
                timeOffViewModel = timeOffViewModel
            )
        }
        composable ("My-History") {
            HistoryScreen(navController = navController, viewModel = viewModel(
                factory = HistoryViewModelFactory(
                    appContainer.authRepository,
                    appContainer.leaveRepository,
                    appContainer.profileRepository
                )
            )
            )
        }
        composable (
            "Leave-modify/{leaveId}",
            arguments = listOf(
                navArgument("leaveId") { type = NavType.IntType }
            )
        ) {
            backStackEntry ->
                val viewModel: ModifyLeaveViewModel = viewModel(
                    factory = ModifyLeaveViewModelFactory(
                        owner = backStackEntry,
                        leaveRepository = appContainer.leaveRepository,
                        defaultArgs = backStackEntry.arguments,
                        profileRepository = appContainer.profileRepository,
                        authRepository = appContainer.authRepository
                    )
                )
            LeaveModifyScreen(
                navController = navController,
                viewModel = viewModel
            )
        }
    }
}