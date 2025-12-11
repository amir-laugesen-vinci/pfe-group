package be.vinci.pfe.navigation

import android.annotation.SuppressLint
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.*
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
import be.vinci.pfe.ui.screens.LeaveDetailScreen
import be.vinci.pfe.ui.screens.LoginScreen
import be.vinci.pfe.ui.screens.TeamScheduleScreen
import be.vinci.pfe.ui.screens.TimeOffRequestScreen
import be.vinci.pfe.viewmodel.HistoryViewModelFactory
import be.vinci.pfe.viewmodel.HomeViewModel
import be.vinci.pfe.viewmodel.HomeViewModelFactory
import be.vinci.pfe.viewmodel.LoginViewModel
import be.vinci.pfe.viewmodel.LoginViewModelFactory
import be.vinci.pfe.viewmodel.TimeOffRequestViewModel
import be.vinci.pfe.viewmodel.TimeOffRequestViewModelFactory
import be.vinci.pfe.viewmodel.TimeOffViewModel
import be.vinci.pfe.viewmodel.TimeOffViewModelFactory

@SuppressLint("ViewModelConstructorInComposable")
@Composable
fun MyNavGraph(
    navController: NavHostController,
    appContainer: AppContainer,
    initialLeaveId: Int? = null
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
            leaveAllocationRepository = appContainer.leaveAllocationRepository,
            leaveTypeRepository = appContainer.leaveTypeRepository
        )
    )

    var pendingLeaveId by remember { mutableStateOf(initialLeaveId) }

    NavHost(
        navController = navController,
        startDestination = "login"
    ) {
        // HOME
        composable("home") {

            // Si on vient d'une notif avec un leaveId
            if (pendingLeaveId != null) {
                LaunchedEffect(pendingLeaveId) {
                    val id = pendingLeaveId
                    if (id != null) {
                        pendingLeaveId = null // éviter les boucles
                        navController.navigate("leave-detail/$id")
                    }
                }
            }

            HomeScreen(
                paddingValues = PaddingValues(),
                navController = navController,
                viewModel = sharedHomeViewModel
            )
        }

        composable("team_schedule") {
            TeamScheduleScreen(
                navController = navController,
                viewModel = sharedHomeViewModel
            )
        }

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

        composable("login") {
            val viewModel: LoginViewModel = viewModel(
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

        // 👉 NOUVELLE ROUTE : détail d'un congé
        composable(
            route = "leave-detail/{leaveId}",
            arguments = listOf(
                navArgument("leaveId") { type = NavType.IntType }
            )
        ) { backStackEntry ->
            val leaveId = backStackEntry.arguments?.getInt("leaveId") ?: -1

            LeaveDetailScreen(
                navController = navController,
                vm = timeOffViewModel,
                leaveId = leaveId
            )
        }

        composable("assign-time-off") {
            AssignTimeOffScreen(
                navController = navController,
                timeOffViewModel = timeOffViewModel
            )
        }

        composable("My-History") {
            HistoryScreen(
                navController = navController,
                viewModel = viewModel(
                    factory = HistoryViewModelFactory(
                        appContainer.leaveRepository,
                        appContainer.profileRepository
                    )
                )
            )
        }
    }
}
