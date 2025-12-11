package be.vinci.pfe.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import be.vinci.pfe.model.dto.Allocation
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.model.dto.LeaveAllocationDto
import be.vinci.pfe.repository.LeaveAllocationRepository
import be.vinci.pfe.model.enums.Role
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.LeaveTypeRepository
import be.vinci.pfe.repository.ProfileRepository
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter

class HomeViewModel(
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository,
    private val leaveAllocationRepository: LeaveAllocationRepository,
    private val leaveTypeRepository: LeaveTypeRepository
) : ViewModel() {

    // --- Structures de données ---
    data class EmployeeSchedule(
        val employee: EmployeeDto,
        val leaves: List<LeaveDto>
    )

    // --- ÉTATS UI ---
    private val _allocations = MutableStateFlow<List<Allocation>>(emptyList())
    val allocations = _allocations.asStateFlow()
    private var rawAllocations: List<LeaveAllocationDto> = emptyList()
    private val _timeOffs = MutableStateFlow<List<LeaveDto>>(emptyList())
    val timeOffs = _timeOffs.asStateFlow()

    private val _teamMembers = MutableStateFlow<List<EmployeeDto>>(emptyList())
    val teamMembers = _teamMembers.asStateFlow()

    private val _teamSchedules = MutableStateFlow<List<EmployeeSchedule>>(emptyList())
    val teamSchedules = _teamSchedules.asStateFlow()

    private val _viewedEmployee = MutableStateFlow<EmployeeDto?>(null)
    val viewedEmployee = _viewedEmployee.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private var currentUser: EmployeeDto? = null

    private var areFlowsStarted = false

    fun initData() {
        // [CORRECTION] 1. Lancer le chargement des types IMMÉDIATEMENT (Indépendant de l'employé)
        viewModelScope.launch {
            try {
                // Cela permet de mettre en cache les types dès l'arrivée sur la Home
                // Si on est en ligne, ça enregistre en DB. Si offline, ça ne fait rien (mais c'est pas grave)
                Log.d("HomeVM", "Tentative de pré-chargement des Types de Congés...")
                leaveTypeRepository.getAllLeaveTypes()
                Log.d("HomeVM", "Types de congés chargés/cachés avec succès")
            } catch (e: Exception) {
                Log.e("HomeVM", "Erreur lors du pré-chargement des types de congés", e)
            }
        }

        // [CORRECTION] 2. Charger les données liées à l'employé ensuite
        viewModelScope.launch {
            val employee = profileRepository.getCurrentEmployee()

            if (employee == null) {
                Log.e("HomeVM", "Impossible de charger les données : Employé non trouvé localement.")
                return@launch
            }

            currentUser = employee

            // --- ÉCOUTE CONTINUE ---
            if (!areFlowsStarted) {
                areFlowsStarted = true
                launch {
                    leaveRepository.getLeavesFlow(employee.id).collect { leavesList ->
                        processLeaves(leavesList)
                    }
                }
            }

            // --- RAFRAÎCHISSEMENT ---

            // Refresh Allocations (Solde)
            launch {
                try {
                    leaveAllocationRepository.refreshAllocations(employee.id)
                    rawAllocations = leaveAllocationRepository.getAllocationsByEmployee(employee.id)

                    if (_timeOffs.value.isNotEmpty()) {
                        _allocations.value = calculateRealAllocations(_timeOffs.value, rawAllocations)
                    }
                } catch (e: Exception) {
                    Log.e("HomeVM", "Erreur refresh allocations", e)
                }
            }

            // Refresh Congés (API -> DB)
            launch {
                leaveRepository.refreshLeaves(employee.id)
            }

            // Mon équipe
            launch {
                try {
                    val subordinates = profileRepository.getMySubordinates()
                    if (subordinates.isNotEmpty()) {
                        _teamMembers.value = subordinates.map { sub ->
                            EmployeeDto(
                                id = sub.employeeId,
                                name = sub.name,
                                jobTitle = sub.jobTitle,
                                workEmail = null,
                                workPhone = null,
                                mobilePhone = null,
                                manager = null,
                                department = null,
                                imageBase64 = null,
                                userId = null,
                                jobId = null,
                                isManager = true,
                                leaveManagerId = 0,
                                role = Role.EMPLOYEE
                            )
                        }
                    }
                } catch (e: Exception) {
                    _errorMessage.value = "Erreur chargement équipe"
                }
            }
        }
    }

    private fun processLeaves(leavesListDto: List<LeaveDto>) {
        val today = LocalDate.now()
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        _allocations.value = calculateRealAllocations(leavesListDto, rawAllocations)

        // Filtre pour l'affichage de la liste "Recent Requests"
        val filteredAndSortedLeaves = leavesListDto
            .filter { leave ->
                try {
                    if (leave.dateTo != null) {
                        val endDate = LocalDate.parse(leave.dateTo, formatter)
                        !endDate.isBefore(today)
                    } else {
                        false
                    }
                } catch (e: Exception) {
                    false
                }
            }
            .sortedBy { leave ->
                try {
                    LocalDate.parse(leave.dateFrom, formatter)
                } catch (e: Exception) {
                    LocalDate.MAX
                }
            }

        _timeOffs.value = filteredAndSortedLeaves
        _errorMessage.value = null
    }

    private fun calculateRealAllocations(
        leaves: List<LeaveDto>,
        allocations: List<LeaveAllocationDto>
    ): List<Allocation> {

        val validAllocations = allocations.filter {
            (it.state == "validate" || it.state == "validate1") && (it.numberOfDays ?: 0.0) > 0.0
        }

        if (validAllocations.isEmpty()) return emptyList()

        return validAllocations.map { allocation ->
            val typeId = allocation.leaveTypeId

            val daysTaken = leaves
                .filter { leave ->
                    leave.typeId == typeId &&
                            (leave.state == "confirm" || leave.state == "validate" || leave.state == "validate1")
                }
                .sumOf { it.numberOfDays ?: 0.0 }

            val total = allocation.numberOfDays ?: 0.0
            val remaining = total - daysTaken

            Allocation(
                type = allocation.leaveTypeName ?: "Autre",
                remaining = remaining,
                total = total
            )
        }
    }

    fun loadTeamSchedule() {
        viewModelScope.launch {
            try {
                val members = _teamMembers.value
                if (members.isEmpty()) return@launch

                val schedules = mutableListOf<EmployeeSchedule>()

                members.forEach { member ->
                    val leaves = leaveRepository.getLeavesByEmployee(member.id)
                    schedules.add(EmployeeSchedule(member, leaves))
                }
                _teamSchedules.value = schedules

            } catch (e: Exception) {
                _errorMessage.value = "Error loading schedule: ${e.message}"
            }
        }
    }

    fun switchCalendarTo(targetEmployee: EmployeeDto?) {
        _viewedEmployee.value = targetEmployee
        val targetId = targetEmployee?.id ?: currentUser?.id
        if (targetId != null) {
            viewModelScope.launch { fetchLeavesFor(targetId) }
        }
    }

    private suspend fun fetchLeavesFor(employeeId: Int) {
        try {
            _errorMessage.value = null
            val leavesListDto = leaveRepository.getLeavesByEmployee(employeeId)
            val today = LocalDate.now()
            val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

            val processedLeaves = leavesListDto
                .filter { leave ->
                    try {
                        if (leave.dateTo != null) {
                            val endDate = LocalDate.parse(leave.dateTo, formatter)
                            !endDate.isBefore(today.minusMonths(3))
                        } else false
                    } catch (e: Exception) { false }
                }
                .sortedByDescending { leave ->
                    try { LocalDate.parse(leave.dateFrom, formatter) } catch (e: Exception) { LocalDate.MIN }
                }

            _timeOffs.value = processedLeaves
        } catch (e: Exception) {
            _errorMessage.value = "Error syncing leaves: ${e.message}"
            _timeOffs.value = emptyList()
        }
    }
}