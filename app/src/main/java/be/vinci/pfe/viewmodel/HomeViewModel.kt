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
import androidx.compose.ui.graphics.Color
import be.vinci.pfe.ui.theme.LeaveTypeColors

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

    // 1. CHANGEMENT CRITIQUE : On expose l'utilisateur courant en StateFlow pour l'UI
    private val _currentUser = MutableStateFlow<EmployeeDto?>(null)
    val currentUser = _currentUser.asStateFlow()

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

    private var initializedForUserId: Int? = null

    val typeColorMap: Map<String, Color> get() = LeaveTypeColors.typeColorMap

    private fun assignColorsToTypes(types: List<String>) {
        LeaveTypeColors.assignColorsToTypes(types)
    }

    // ------------------------------------------------------------
    // INIT
    // ------------------------------------------------------------
    fun initData() {
        viewModelScope.launch {
            // 1. On récupère l'employé courant (lié à la session actuelle)
            val employee = profileRepository.getCurrentEmployee() ?: return@launch

            // On utilise userId si dispo, sinon l'id d'employé
            val currentUserId = employee.userId ?: employee.id

            // 2. Si on a déjà initialisé ce ViewModel pour CE user → on ne refait rien
            if (initializedForUserId == currentUserId) {
                return@launch
            }

            // 3. Nouveau user → on marque comme initialisé pour lui
            initializedForUserId = currentUserId

            // (Optionnel mais propre : reset visuel pour éviter un clignotement d'ancien user)
            _currentUser.value = null
            _allocations.value = emptyList()
            rawAllocations = emptyList()
            _timeOffs.value = emptyList()
            _teamMembers.value = emptyList()
            _teamSchedules.value = emptyList()
            _viewedEmployee.value = null
            _errorMessage.value = null

            try {
                // 4. Chargement des types de congés (utile une fois mais pas grave si re-appelé)
                leaveTypeRepository.getAllLeaveTypes()
            } catch (e: Exception) {
                Log.e("HomeVM", "Erreur types", e)
            }

            // 5. On met à jour l'utilisateur courant
            _currentUser.value = employee

            // 6. On charge les données pour CET employé
            launch { refreshAllocationsInternal(employee.id) }
            launch { refreshLeavesInternal(employee.id) }
            launch { loadTeamInternal() }
        }
    }
    fun resetForLogout() {
        initializedForUserId = null
        _currentUser.value = null
        _allocations.value = emptyList()
        rawAllocations = emptyList()
        _timeOffs.value = emptyList()
        _teamMembers.value = emptyList()
        _teamSchedules.value = emptyList()
        _viewedEmployee.value = null
        _errorMessage.value = null
    }




    private suspend fun refreshAllocationsInternal(employeeId: Int) {
        try {
            leaveAllocationRepository.refreshAllocations(employeeId)
            rawAllocations = leaveAllocationRepository.getAllocationsByEmployee(employeeId)

            if (_timeOffs.value.isNotEmpty()) {
                _allocations.value = calculateRealAllocations(_timeOffs.value, rawAllocations)
            }
        } catch (e: Exception) {
            Log.e("HomeVM", "Alloc error", e)
        }
    }

    private suspend fun refreshLeavesInternal(employeeId: Int) {
        try {
            leaveRepository.refreshLeaves(employeeId)
            val leaves = leaveRepository.getLeavesByEmployee(employeeId)
            processLeaves(leaves)
        } catch (e: Exception) {
            Log.e("HomeVM", "Leaves error", e)
        }
    }

    private suspend fun loadTeamInternal() {
        try {
            Log.d("mylog", "GETTING SUBORDINATES IN REPO")
            val subordinates = profileRepository.getMySubordinates()

            if (subordinates.isNotEmpty()) {
                // 3. Utilisation de _currentUser.value?.id pour le filtre
                val currentId = _currentUser.value?.id

                _teamMembers.value = subordinates
                    .filter { it.employeeId != currentId } // Filtre appliqué ici
                    .map { sub ->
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

    // ------------------------------------------------------------
    // PROCESS LEAVES
    // ------------------------------------------------------------
    private fun processLeaves(leavesListDto: List<LeaveDto>) {
        val today = LocalDate.now()
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        _allocations.value = calculateRealAllocations(leavesListDto, rawAllocations)

        val typeNames = leavesListDto.map { it.typeName ?: "Unknown" }
        assignColorsToTypes(typeNames)

        if (_viewedEmployee.value != null) {
            return
        }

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

    // ------------------------------------------------------------
    // REMAINDER OF FILE
    // ------------------------------------------------------------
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
        // Si targetEmployee est null, on revient sur currentUser
        val targetId = targetEmployee?.id ?: _currentUser.value?.id

        if (targetId != null) {
            viewModelScope.launch {
                fetchLeavesFor(targetId)
                refreshAllocationsInternal(targetId)
            }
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
                    try {
                        LocalDate.parse(leave.dateFrom, formatter)
                    } catch (e: Exception) {
                        LocalDate.MIN
                    }
                }

            _timeOffs.value = processedLeaves
        } catch (e: Exception) {
            _errorMessage.value = "Error syncing leaves: ${e.message}"
            _timeOffs.value = emptyList()
        }
    }
}