package be.vinci.pfe.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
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

    // 1. Utilisateur courant exposé en StateFlow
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

    // Job pour observer les congés de l'utilisateur courant dans la DB locale
    private var currentUserLeavesJob: Job? = null

    val typeColorMap: Map<String, Color> get() = LeaveTypeColors.typeColorMap

    private fun assignColorsToTypes(types: List<String>) {
        LeaveTypeColors.assignColorsToTypes(types)
    }

    // ------------------------------------------------------------
    // OBSERVATION DB : congés de l'utilisateur courant
    // ------------------------------------------------------------
    private fun startObservingCurrentUserLeaves(employeeId: Int) {
        // On annule l'observation précédente si on change d'utilisateur
        currentUserLeavesJob?.cancel()

        currentUserLeavesJob = viewModelScope.launch {
            // On observe la DB locale : chaque changement (sync, offline → online) mettra l'UI à jour
            leaveRepository.getLeavesFlow(employeeId).collect { leavesFromDb ->
                processLeaves(leavesFromDb)
            }
        }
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
            val firstTimeForThisUser = initializedForUserId != currentUserId

            if (firstTimeForThisUser) {
                // Nouveau user → on marque comme initialisé pour lui
                initializedForUserId = currentUserId

                try {
                    // Types de congés : utile mais ne change pas tous les 10s
                    leaveTypeRepository.getAllLeaveTypes()
                } catch (e: Exception) {
                    Log.e("HomeVM", "Erreur types", e)
                }

                // On met à jour l'utilisateur courant
                _currentUser.value = employee

                // On charge l'équipe une fois
                launch { loadTeamInternal() }

                // 🔁 OBSERVER LES CONGÉS DE L'UTILISATEUR COURANT DANS LA DB
                startObservingCurrentUserLeaves(employee.id)
            }

            // À chaque retour sur Home : on rafraîchit depuis Odoo + allocations
            launch { refreshAllocationsInternal(employee.id) }
            launch { refreshLeavesInternal(employee.id) }
        }
    }

    private suspend fun refreshAllocationsInternal(employeeId: Int) {
        try {
            leaveAllocationRepository.refreshAllocations(employeeId)
            rawAllocations = leaveAllocationRepository.getAllocationsByEmployee(employeeId)

            _allocations.value = calculateRealAllocations(_timeOffs.value, rawAllocations)

        } catch (e: Exception) {
            Log.e("HomeVM", "Alloc error", e)
        }
    }

    private suspend fun refreshLeavesInternal(employeeId: Int) {
        try {
            // On met juste à jour la DB locale depuis Odoo.
            // L'UI sera mise à jour automatiquement via le Flow observé dans startObservingCurrentUserLeaves.
            leaveRepository.refreshLeaves(employeeId)
        } catch (e: Exception) {
            Log.e("HomeVM", "Leaves error", e)
        }
    }

    private suspend fun loadTeamInternal() {
        try {
            Log.d("mylog", "GETTING SUBORDINATES IN REPO")
            val subordinates = profileRepository.getMySubordinates()

            if (subordinates.isNotEmpty()) {
                val currentId = _currentUser.value?.id

                _teamMembers.value = subordinates
                    .filter { it.employeeId != currentId }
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
        // --- CORRECTION CRITIQUE ---
        // On vérifie D'ABORD si on est en mode "Vue Employé".
        // Si oui, on INTERDIT au flux d'arrière-plan du manager de toucher à l'écran.
        if (_viewedEmployee.value != null) {
            return
        }

        // Si on est ici, c'est qu'on est bien sur "Moi". On peut tout mettre à jour.

        // 1. Calcul des allocations (Moi)
        _allocations.value = calculateRealAllocations(leavesListDto, rawAllocations)

        // 2. Couleurs
        val typeNames = leavesListDto.map { it.typeName ?: "Unknown" }
        assignColorsToTypes(typeNames)

        // 3. Mise à jour du calendrier (Moi)
        val today = LocalDate.now()
        val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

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
