package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.model.states.HomeState
import be.vinci.pfe.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class HomeViewModel(
    private val profileRepository: ProfileRepository,
    private val employeeId: Int
) : ViewModel() {

    private val _state = MutableStateFlow(HomeState())
    val state: StateFlow<HomeState> = _state

    init {
        observeEmployee()
    }

    private fun observeEmployee() {
        viewModelScope.launch {
            try {
                profileRepository
                    .observeEmployeeById(employeeId)
                    .collectLatest { employee: EmployeeDto? ->
                        _state.value = _state.value.copy(
                            isLoading = false,
                            currentEmployee = employee,
                            errorMessage = null
                        )
                    }
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    errorMessage = "Erreur lors du chargement du profil"
                )
            }
        }
    }
}