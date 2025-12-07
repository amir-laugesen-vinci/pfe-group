package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.states.LoginState
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class LoginViewModel(
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _state = MutableStateFlow(LoginState())
    val state: StateFlow<LoginState> = _state

    // Événements one-shot (navigation -> Home)
    sealed class LoginNavigation {
        data class ToHome(val employeeId: Int) : LoginNavigation()
    }

    private val _navigation = MutableSharedFlow<LoginNavigation>()
    val navigation: SharedFlow<LoginNavigation> = _navigation

    fun onEmailChanged(value: String) {
        _state.value = _state.value.copy(email = value, errorMessage = null)
    }

    fun onPasswordChanged(value: String) {
        _state.value = _state.value.copy(password = value, errorMessage = null)
    }

    fun onLoginClicked() {
        val email = _state.value.email.trim()
        val password = _state.value.password

        if (email.isBlank() || password.isBlank()) {
           setError("Email et mot de passe requis")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(isLoading = true, errorMessage = null)

            // 1) Login Odoo via AuthRepository
            val session = authRepository.login(email, password)

            if (session == null) {
                setError("Identifiants invalides")
                return@launch
            }

            // 2) Sync user + employé via ProfileRepository
            val employeeDto = try {
                profileRepository.syncCurrentUserAndEmployee(
                    uid = session.uid,
                    password = password
                )
            } catch (e: Exception) {
                setError("Erreur lors de la synchronisation du profil")
                return@launch
            }

            // 3) OK -> maj state + navigation
            _state.value = _state.value.copy(
                isLoading = false,
                isLoggedIn = true,
                isManager = employeeDto.isManager
            )

//            _navigation.emit(
//                LoginNavigation.ToHome(employeeId = employeeDto.id)
//            )
        }
    }
    private fun setError(message: String) {
        _state.value = _state.value.copy(
            isLoading = false,
            errorMessage = message
        )
    }
}