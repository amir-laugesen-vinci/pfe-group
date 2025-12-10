package be.vinci.pfe.navigation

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
import be.vinci.pfe.AppContainer
import be.vinci.pfe.ui.screens.ApprovalScreen
import be.vinci.pfe.ui.screens.AssignTimeOffScreen
import be.vinci.pfe.ui.screens.HistoryScreen
import be.vinci.pfe.ui.screens.HomeScreen
import be.vinci.pfe.ui.screens.LeaveModifyScreen
import be.vinci.pfe.ui.screens.LoginScreen
import be.vinci.pfe.viewmodel.HistoryViewModelFactory
import be.vinci.pfe.ui.screens.TeamScheduleScreen
import be.vinci.pfe.ui.screens.TimeOffRequestScreen
import be.vinci.pfe.viewmodel.HomeViewModel
import be.vinci.pfe.viewmodel.HomeViewModelFactory
import be.vinci.pfe.viewmodel.LoginViewModel
import be.vinci.pfe.viewmodel.LoginViewModelFactory
import be.vinci.pfe.viewmodel.ModifyLeaveViewModel
import be.vinci.pfe.viewmodel.ModifyLeaveViewModelFactory
import be.vinci.pfe.viewmodel.TimeOffViewModel
import be.vinci.pfe.viewmodel.TimeOffRequestViewModel
import be.vinci.pfe.viewmodel.TimeOffRequestViewModelFactory
import be.vinci.pfe.viewmodel.TimeOffViewModelFactory

@SuppressLint("ViewModelConstructorInComposable")
@Composable
fun MyNavGraph(
    navController: NavHostController,
    appContainer: AppContainer
) {
    val timeOffViewModel: TimeOffViewModel = viewModel(
        factory = TimeOffViewModelFactory(
            appContainer.leaveRepository,
            appContainer.profileRepository,
            appContainer.leaveTypeRepository
        )
    )
    val sharedHomeViewModel: HomeViewModel = viewModel(
        factory = HomeViewModelFactory(
            leaveRepository = appContainer.leaveRepository,
            profileRepository = appContainer.profileRepository,
            leaveAllocationRepository = appContainer.leaveAllocationRepository
        )
    )

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        // HOME
        composable("home") {
            HomeScreen(
                paddingValues = PaddingValues(),
                navController = navController,
                viewModel = sharedHomeViewModel
            )
        }
        composable("team_schedule") {
            TeamScheduleScreen(
                navController = navController,
                viewModel = sharedHomeViewModel // ViewModel partagé
            )
        }
        // FORMULAIRE DEMANDE (Route avec arguments)
        composable(
            route = "time-off-req-form/{startDate}/{endDate}",
            arguments = listOf(
                navArgument("startDate") { type = NavType.LongType },
                navArgument("endDate") { type = NavType.LongType }
            )
        ) { backStackEntry ->
            val startDate = backStackEntry.arguments?.getLong("startDate")
            val endDate = backStackEntry.arguments?.getLong("endDate")
            val factory = TimeOffRequestViewModelFactory(
                leaveRepository = appContainer.leaveRepository,
                leaveAllocationRepository = appContainer.leaveAllocationRepository,
                profileRepository = appContainer.profileRepository,
                leaveTypeRepository = appContainer.leaveTypeRepository
            )
            val timeOffRequestViewModel: TimeOffRequestViewModel = viewModel(factory = factory)
            TimeOffRequestScreen(
                navController = navController,
                viewModel = timeOffRequestViewModel,
                startDate = startDate,
                endDate = endDate
            )
        }
        composable ("login") {
            val viewModel : LoginViewModel = viewModel(
                factory = LoginViewModelFactory(
                    appContainer.authRepository,
                    appContainer.profileRepository,
                    appContainer.networkMonitor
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