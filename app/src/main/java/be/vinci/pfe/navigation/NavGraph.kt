package be.vinci.pfe.navigation

import be.vinci.pfe.AppContainer
import be.vinci.pfe.ui.screens.TimeOffRequestScreen
import android.annotation.SuppressLint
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
import be.vinci.pfe.ui.screens.HomeScreen
import be.vinci.pfe.ui.screens.LoginScreen
import be.vinci.pfe.viewmodel.HomeViewModel
import be.vinci.pfe.viewmodel.LoginViewModel
import be.vinci.pfe.viewmodel.LoginViewModelFactory
import be.vinci.pfe.viewmodel.TimeOffViewModel

@SuppressLint("ViewModelConstructorInComposable")
@Composable
fun MyNavGraph(navController: NavHostController, appContainer: AppContainer) {
    val timeOffViewModel: TimeOffViewModel = viewModel()

    NavHost(navController = navController, startDestination = "login") {

        // LOGIN
        composable("login") {
            val viewModel: LoginViewModel = viewModel(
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

        // HOME
        // HOME
        composable("home") {
            // 1. On instancie la Factory avec les dépendances nécessaires
            val factory = be.vinci.pfe.viewmodel.HomeViewModelFactory(
                leaveRepository = appContainer.leaveRepository,
                authRepository = appContainer.authRepository,
                profileRepository = appContainer.profileRepository
            )

            // 2. On utilise la fonction 'viewModel()' qui va utiliser la Factory
            // pour créer (ou récupérer s'il existe déjà) le ViewModel.
            val homeViewModel: be.vinci.pfe.viewmodel.HomeViewModel = viewModel(factory = factory)

            // 3. On passe l'instance officielle du ViewModel à l'écran
            HomeScreen(
                paddingValues = PaddingValues(),
                navController = navController,
                viewModel = homeViewModel
            )
        }

        // FORMULAIRE DEMANDE (Route avec arguments)
        composable(
            route = "time-off-req-form/{startDate}/{endDate}",
            arguments = listOf(
                navArgument("startDate") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val startDate = backStackEntry.arguments?.getLong("startDate")
            val endDate = backStackEntry.arguments?.getLong("endDate")
            TimeOffRequestScreen(navController = navController, startDate = startDate, endDate = endDate)
        }

        // AUTRES ÉCRANS
        composable("approval") {
            ApprovalScreen(navController = navController, vm = timeOffViewModel)
        }
        composable("assign-time-off") {
            AssignTimeOffScreen(navController = navController, timeOffViewModel = timeOffViewModel)
        }
    }
}