package be.vinci.pfe.model.states

import kotlinx.coroutines.flow.StateFlow

data class LoginState(
    val email: String = "",
    val password: String = "",
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val errorMessage: String? = null,
    val isManager: Boolean = false,
    val isOnline: Boolean = false,
    val hasActiveSession: Boolean = false
)
