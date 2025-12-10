package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.model.dto.LeaveAllocationDto
import be.vinci.pfe.model.dto.LeaveTypeDto
import be.vinci.pfe.repository.LeaveAllocationRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.LeaveTypeRepository
import be.vinci.pfe.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter

data class TimeOffRequestUiState(
    val currentEmployee: EmployeeDto? = null,
    val leaveAllocations: List<LeaveAllocationDto> = emptyList(),
    val selectedAllocation: LeaveAllocationDto? = null,
    val selectedLeaveType: LeaveTypeDto? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false
)

class TimeOffRequestViewModel(
    private val leaveAllocationRepository: LeaveAllocationRepository,
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository,
    private val leaveTypeRepository: LeaveTypeRepository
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
                val employee = profileRepository.getCurrentEmployee()
                if (employee == null) {
                    _uiState.value = _uiState.value.copy(isLoading = false, error = "Aucun employé associé trouvé.")
                    return@launch
                }

                // 1. Rafraîchir les données
                try {
                    leaveAllocationRepository.refreshAllocations(employee.id)
                    leaveRepository.refreshLeaves(employee.id)
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                // 2. Récupérer les données brutes
                val rawAllocations = leaveAllocationRepository.getAllocationsByEmployee(employee.id)
                // AJOUT : On récupère aussi les congés pour faire le calcul
                val leaves = leaveRepository.getLeavesFlow(employee.id).first()

                // 3. CALCUL DU SOLDE RÉEL (Total - Pris)
                val calculatedAllocations = rawAllocations
                    // Filtre 1 : Uniquement les allocations validées
                    .filter { it.state == "validate" || it.state == "validate1" }
                    .map { allocation ->
                        // On calcule combien de jours ont été pris sur ce type d'allocation
                        val daysTaken = leaves
                            .filter { leave ->
                                leave.typeId == allocation.leaveTypeId &&
                                        (leave.state == "confirm" || leave.state == "validate" || leave.state == "validate1")
                            }
                            .sumOf { it.numberOfDays ?: 0.0 }

                        val total = allocation.numberOfDays ?: 0.0
                        val remaining = total - daysTaken
                        allocation.copy(numberOfDays = remaining)
                    }
                    .filter { (it.numberOfDays ?: 0.0) > 0.0 }

                val initialAllocation = calculatedAllocations.firstOrNull()
                var initialLeaveType: LeaveTypeDto? = null
                if (initialAllocation?.leaveTypeId != null) {
                    initialLeaveType = leaveTypeRepository.getLeaveTypeById(initialAllocation.leaveTypeId)
                }

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    currentEmployee = employee,
                    leaveAllocations = calculatedAllocations,
                    selectedAllocation = initialAllocation,
                    selectedLeaveType = initialLeaveType
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Erreur inconnue")
            }
        }
    }

    fun onAllocationSelected(allocation: LeaveAllocationDto) {
        viewModelScope.launch {
            // 1. Mise à jour de l'allocation
            var newState = _uiState.value.copy(selectedAllocation = allocation)

            // 2. Appel propre au Repository pour avoir les règles
            if (allocation.leaveTypeId != null) {
                val type = leaveTypeRepository.getLeaveTypeById(allocation.leaveTypeId)
                newState = newState.copy(selectedLeaveType = type)
            } else {
                newState = newState.copy(selectedLeaveType = null)
            }

            _uiState.value = newState
        }
    }

    fun submitRequest(
        startDate: LocalDate,
        endDate: LocalDate,
        description: String,
        isHalfDay: Boolean,     // Nouveau paramètre
        halfDayPeriod: String?  // Nouveau paramètre ("am" ou "pm")
    ) {
        val currentState = _uiState.value
        val employee = currentState.currentEmployee ?: return
        val allocation = currentState.selectedAllocation ?: return

        viewModelScope.launch {
            _uiState.value = currentState.copy(isLoading = true, error = null)
            try {
                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

                // On appelle le repository avec les nouveaux paramètres
                leaveRepository.createLeave(
                    employeeId = employee.id,
                    typeId = allocation.leaveTypeId ?: error("Type de congé invalide"),
                    dateFrom = startDate.format(formatter),
                    dateTo = endDate.format(formatter),
                    name = description.ifBlank { "Demande de congé" },
                    // Assurez-vous d'avoir mis à jour votre LeaveRepository pour accepter ces arguments !
                    isHalfDay = isHalfDay,
                    halfDayPeriod = halfDayPeriod
                )

                _uiState.value = currentState.copy(isLoading = false, isSuccess = true)
            } catch (e: Exception) {
                _uiState.value = currentState.copy(isLoading = false, error = "Erreur lors de l'envoi : ${e.message}")
            }
        }
    }
}