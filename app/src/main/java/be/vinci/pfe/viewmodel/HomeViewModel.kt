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
import be.vinci.pfe.model.enums.Role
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
        isInitialized = true

        viewModelScope.launch {
            Log.d("mylog", "INIT HOME VM")
            val employee = profileRepository.getCurrentEmployee()
            Log.d("mylog", "EMPLOYEE ${employee}")
            if (employee == null) {
                _errorMessage.value = "Employé non connecté"
                return@launch
            }

            // Écoute continue des congés (Flow)
            launch {
                leaveRepository.getLeavesFlow(employee.id).collect { leavesList ->
                    processLeaves(leavesList)
                }
            }

            // Rafraîchissement depuis l’API / DB
            launch {
                leaveRepository.refreshLeaves(employee.id)
            }
            // Mon équipe
            launch {
                try {
                    Log.d("mylog", "GETTING SUBORDINATES IN REPO")
                    val subordinates = profileRepository.getMySubordinates()
                    if (subordinates.size > 0) {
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
                                role = Role.EMPLOYEE // PAR DEFAUT CAR PAS IMPORTANT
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

        // Filtrage et Tri
        val filteredAndSortedLeaves = leavesListDto
            .filter { leave ->
                try {
                    if (leave.dateTo != null) {
                        val endDate = LocalDate.parse(leave.dateTo, formatter)
                        !endDate.isBefore(today) // Garde si Date Fin >= Aujourd'hui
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
        _allocations.value = extractAllocations(leavesListDto)
    }
    private fun extractAllocations(leaves: List<LeaveDto>): List<Allocation> {
        return leaves
            .filter { it.typeName != null }
            .groupBy { it.typeName }
            .map { (type, list) ->
                var tot: Int = list.first().totalAlloc
                if (tot == 0) {
                    tot = list.first().numberOfDays?.toInt() ?: 0
                }
                Allocation(
                    type!!,
                    list.first().remainingAlloc,
                    tot
                )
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