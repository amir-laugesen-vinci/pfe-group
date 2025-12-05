//package be.vinci.pfe.ui
//
//import AppContainer
//import android.os.Bundle
//import androidx.activity.ComponentActivity
//import androidx.activity.compose.setContent
//import androidx.compose.runtime.LaunchedEffect
//import androidx.compose.runtime.collectAsState
//import androidx.compose.runtime.getValue
//import androidx.lifecycle.viewmodel.compose.viewModel
//import androidx.navigation.NavType
//import androidx.navigation.compose.NavHost
//import androidx.navigation.compose.composable
//import androidx.navigation.compose.rememberNavController
//import androidx.navigation.navArgument
//import be.vinci.pfe.model.states.HomeState
//import be.vinci.pfe.navigation.NavRoutes
//import be.vinci.pfe.ui.screens.HomeScreen
//import be.vinci.pfe.ui.screens.LoginScreen
//import be.vinci.pfe.viewmodel.HomeViewModel
//import be.vinci.pfe.viewmodel.HomeViewModelFactory
//import be.vinci.pfe.viewmodel.LoginViewModel
//import be.vinci.pfe.viewmodel.LoginViewModelFactory
//import kotlinx.coroutines.flow.collectLatest
//
//class MainActivity : ComponentActivity() {
//
//    private val appContainer: AppContainer by lazy {
//        AppContainer(this)
//    }
//
//    override fun onCreate(savedInstanceState: Bundle?) {
//        super.onCreate(savedInstanceState)
//
//        setContent {
//            val navController = rememberNavController()
//
//            NavHost(
//                navController = navController,
//                startDestination = NavRoutes.LOGIN
//            ) {
//                // LOGIN
//                composable(NavRoutes.LOGIN) {
//                    val loginViewModel: LoginViewModel = viewModel(
//                        factory = LoginViewModelFactory(
//                            appContainer.authRepository,
//                            appContainer.profileRepository
//                        )
//                    )
//
//                    val state by loginViewModel.state.collectAsState()
//
//                    // Navigation events (employeeId)
//                    LaunchedEffect(Unit) {
//                        loginViewModel.navigation.collectLatest { event ->
//                            when (event) {
//                                is LoginViewModel.LoginNavigation.ToHome -> {
//                                    navController.navigate("${NavRoutes.HOME}/${event.employeeId}") {
//                                        popUpTo(NavRoutes.LOGIN) { inclusive = true }
//                                    }
//                                }
//                            }
//                        }
//                    }
//
//                    LoginScreen(
//                        state = state,
//                        onEmailChanged = loginViewModel::onEmailChanged,
//                        onPasswordChanged = loginViewModel::onPasswordChanged,
//                        onLoginClicked = loginViewModel::onLoginClicked
//                    )
//                }
//
//                // HOME
//                composable(
//                    route = "${NavRoutes.HOME}/{employeeId}",
//                    arguments = listOf(
//                        navArgument("employeeId") { type = NavType.IntType }
//                    )
//                ) { backStackEntry ->
//                    val employeeId = backStackEntry.arguments?.getInt("employeeId") ?: -1
//
//                    val homeViewModel: HomeViewModel = viewModel(
//                        factory = HomeViewModelFactory(
//                            appContainer.profileRepository,
//                            employeeId
//                        )
//                    )
//
//                    val homeState: HomeState by homeViewModel.state.collectAsState()
//
//                    HomeScreen(state = homeState)
//                }
//            }
//        }
//    }
//}
