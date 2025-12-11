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
    val leaveAllocations: List<LeaveAllocationDto> = emptyList(), // Liste consolidée par TYPE
    val allLeaveTypes: Map<Int, LeaveTypeDto> = emptyMap(),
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

                // 1. Rafraîchissement
                try {
                    leaveAllocationRepository.refreshAllocations(employee.id)
                    leaveRepository.refreshLeaves(employee.id)
                    leaveTypeRepository.getAllLeaveTypes()
                } catch (e: Exception) {
                    e.printStackTrace()
                }

                // 2. Récupération des données brutes
                val rawAllocations = leaveAllocationRepository.getAllocationsByEmployee(employee.id)
                val leaves = leaveRepository.getLeavesFlow(employee.id).first()
                val allTypesList = leaveTypeRepository.getAllLeaveTypes() // Tous les types possibles
                val allTypesMap = allTypesList.associateBy { it.id }

                // 3. Calcul du solde pour chaque allocation existante
                val activeAllocations = rawAllocations
                    .filter { it.state == "validate" || it.state == "validate1" }
                    .map { allocation ->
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

                // 4. CONSTRUCTION DE LA LISTE FINALE (Basée sur les TYPES)
                // Pour chaque type de congé existant dans le système...
                val consolidatedList = allTypesList.map { type ->
                    // On cherche toutes les allocations liées à ce type
                    val linkedAllocations = activeAllocations.filter { it.leaveTypeId == type.id }

                    // On somme les soldes
                    val totalRemaining = linkedAllocations.sumOf { it.numberOfDays ?: 0.0 }

                    val baseId = linkedAllocations.firstOrNull()?.id ?: 0

                    // --- LOGIQUE INTELLIGENTE ---
                    // Si 'linkedAllocations' n'est pas vide, c'est que ce type FONCTIONNE par allocation (ex: Congés payés).
                    // Donc même si totalRemaining == 0, c'est un "0" qui veut dire "Epuisé".
                    // Sinon, c'est un type libre (ex: Maladie).
                    val uiTag = if (linkedAllocations.isNotEmpty()) "has_allocation" else "no_allocation"

                    LeaveAllocationDto(
                        id = baseId,
                        employeeId = employee.id,
                        employeeName = employee.name,
                        leaveTypeId = type.id,
                        leaveTypeName = type.name,
                        numberOfDays = totalRemaining,
                        state = uiTag // <--- ON UTILISE CE CHAMP POUR LE FILTRAGE UI
                    )
                }

                // 5. Sélection par défaut
                // On essaie de prendre le premier qui a un solde positif, sinon le premier tout court
                val initialAllocation = consolidatedList.firstOrNull { (it.numberOfDays ?: 0.0) > 0 }
                    ?: consolidatedList.firstOrNull()

                val initialLeaveType = if (initialAllocation?.leaveTypeId != null) {
                    allTypesMap[initialAllocation.leaveTypeId]
                } else null

                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    currentEmployee = employee,
                    leaveAllocations = consolidatedList, // Contient TOUS les types
                    allLeaveTypes = allTypesMap,
                    selectedAllocation = initialAllocation,
                    selectedLeaveType = initialLeaveType
                )

            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(isLoading = false, error = e.message ?: "Erreur inconnue")
            }
        }
    }

    fun onAllocationSelected(allocation: LeaveAllocationDto) {
        val currentState = _uiState.value
        val associatedType = if (allocation.leaveTypeId != null) {
            currentState.allLeaveTypes[allocation.leaveTypeId]
        } else null

        _uiState.value = currentState.copy(
            selectedAllocation = allocation,
            selectedLeaveType = associatedType
        )
    }

    // ... (submitRequest reste inchangé) ...
    fun submitRequest(
        startDate: LocalDate,
        endDate: LocalDate,
        description: String,
        isHalfDay: Boolean,
        halfDayPeriod: String?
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
                    typeName = allocation.leaveTypeName
                        ?: currentState.selectedLeaveType?.name
                        ?: "Congé",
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