package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import be.vinci.pfe.model.dto.Allocation
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.ProfileRepository
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter

class HomeViewModel(
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    // --- Structures de données ---
    data class EmployeeSchedule(
        val employee: EmployeeDto,
        val leaves: List<LeaveDto>
    )

    // --- ÉTATS UI ---
    private val _allocations = MutableStateFlow<List<Allocation>>(emptyList())
    val allocations = _allocations.asStateFlow()

    private val _timeOffs = MutableStateFlow<List<LeaveDto>>(emptyList())
    val timeOffs = _timeOffs.asStateFlow()

    private val _teamMembers = MutableStateFlow<List<EmployeeDto>>(emptyList())
    val teamMembers = _teamMembers.asStateFlow()

    // Pour la vue Planning : Liste des employés avec leurs congés
    private val _teamSchedules = MutableStateFlow<List<EmployeeSchedule>>(emptyList())
    val teamSchedules = _teamSchedules.asStateFlow()

    private val _viewedEmployee = MutableStateFlow<EmployeeDto?>(null)
    val viewedEmployee = _viewedEmployee.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    private var currentUser: EmployeeDto? = null

    private var isInitialized = false
    fun initData() {
        if (isInitialized) return
        viewModelScope.launch {
            loadData()
        }
    }

//    init {
//        loadData()
//    }

    suspend fun loadData() {
            try {
                // 1. Utilisateur connecté
                val employee = profileRepository.getCurrentEmployee()
                if (employee == null) {
                    _errorMessage.value = "User not connected"
                    return
                }
                currentUser = employee

                // 2. Mes données
                fetchLeavesFor(currentUser!!.id)

                // 3. Mon équipe
                val subordinatesList = leaveRepository.getSubordinates(currentUser!!.id)

                if (subordinatesList != null) {
                    val mappedEmployees = subordinatesList.map { subDto ->
                        EmployeeDto(
                            id = subDto.employeeId,
                            name = subDto.name,
                            jobTitle = subDto.jobTitle,
                            workEmail = null, workPhone = null, mobilePhone = null, manager = null, department = null, imageBase64 = null, userId = null, jobId = null
                        )
                    }
                    _teamMembers.value = mappedEmployees
                }

                // 4. Allocations (Simulées)
                _allocations.value = listOf(
                    Allocation("Paid Time Off", 12, 25, "#2196F3"),
                    Allocation("Sick Leave", 5, 10, "#FF9800")
                )

            } catch (e: Exception) {
                _errorMessage.value = "Error loading data: ${e.message}"
            }

    }

    /**
     * Charge les congés de toute l'équipe pour la vue Planning.
     */
    fun loadTeamSchedule() {
        viewModelScope.launch {
            try {
                val members = _teamMembers.value
                if (members.isEmpty()) return@launch

                val schedules = mutableListOf<EmployeeSchedule>()

                // Pour chaque membre, on récupère ses congés
                // Note : Pour une grosse équipe, il vaudrait mieux une méthode API dédiée "getLeavesForTeam"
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