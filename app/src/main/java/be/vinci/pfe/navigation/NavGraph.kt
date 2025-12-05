package be.vinci.pfe.navigation

import AppContainer
import TimeOffRequestScreen
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import be.vinci.pfe.ui.screens.HomeScreen
import be.vinci.pfe.ui.screens.LoginScreen
import be.vinci.pfe.viewmodel.LoginViewModel
import be.vinci.pfe.viewmodel.LoginViewModelFactory
import be.vinci.pfe.viewModel.HomeViewModel

@Composable
fun MyNavGraph(navController: NavHostController, appContainer : AppContainer) {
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
    }
}