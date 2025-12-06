package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.model.dto.LeaveAllocationDto
import be.vinci.pfe.repository.LeaveAllocationRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter

// L'état de l'écran (UI State)
data class TimeOffRequestUiState(
    val currentEmployee: EmployeeDto? = null,
    val leaveAllocations: List<LeaveAllocationDto> = emptyList(),
    val selectedAllocation: LeaveAllocationDto? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

class TimeOffRequestViewModel(
    private val leaveAllocationRepository: LeaveAllocationRepository,
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(TimeOffRequestUiState())
    val uiState: StateFlow<TimeOffRequestUiState> = _uiState.asStateFlow()

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                // 1. Qui est connecté ?
                val employee = profileRepository.getCurrentEmployee()
                if (employee == null) {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = "Aucun employé associé trouvé.")
                    return@launch
                }

                // 2. À quoi a-t-il droit ?
                val allocations = leaveAllocationRepository.getAllocationsByEmployee(employee.id)

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    currentEmployee = employee,
                    leaveAllocations = allocations,
                    selectedAllocation = allocations.firstOrNull() // Sélectionne le premier par défaut
                )
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Erreur inconnue")
            }
        }
    }

    fun onAllocationSelected(allocation: LeaveAllocationDto) {
        _uiState.value = _uiState.value.copy(selectedAllocation = allocation)
    }

    fun submitRequest(startDate: LocalDate, endDate: LocalDate, description: String) {
        val currentState = _uiState.value
        val employee = currentState.currentEmployee ?: return
        val allocation = currentState.selectedAllocation ?: return

        viewModelScope.launch {
            _uiState.value = currentState.copy(isLoading = true, error = null)
            try {
                // Formatage pour Odoo (yyyy-MM-dd)
                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

                leaveRepository.createLeave(
                    employeeId = employee.id,
                    typeId = allocation.leaveTypeId ?: error("Type de congé invalide"),
                    dateFrom = startDate.format(formatter),
                    dateTo = endDate.format(formatter),
                    name = description.ifBlank { "Demande de congé" }
                )

                _uiState.value = currentState.copy(isLoading = false, isSuccess = true)
            } catch (e: Exception) {
                _uiState.value = currentState.copy(isLoading = false, error = "Erreur lors de l'envoi : ${e.message}")
            }
        }
    }
}