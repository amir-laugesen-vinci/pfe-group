package be.vinci.pfe.viewmodel

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.dto.LeaveTypeDto
import be.vinci.pfe.model.dto.SubordinateDto
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.LeaveTypeRepository
import be.vinci.pfe.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TimeOffViewModel(
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository,
    private val leaveTypeRepository: LeaveTypeRepository
) : ViewModel() {

    // --- State ---
    // OBSERVE the local DB flow as source of truth
    val timeOffs: StateFlow<List<LeaveDto>> =
        leaveRepository.getAllLeavesFlow() // <--- doit exister dans ton repo (Flow depuis la DB)
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _employees = MutableStateFlow<List<SubordinateDto>>(emptyList())
    val employees: StateFlow<List<SubordinateDto>> = _employees

    private val _leaveTypes = MutableStateFlow<List<LeaveTypeDto>>(emptyList())
    val leaveTypes: StateFlow<List<LeaveTypeDto>> = _leaveTypes

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private val _typeColorMap = mutableMapOf<String, Color>()
    val typeColorMap: Map<String, Color> get() = _typeColorMap

    private val typeColors = listOf(
        Color(0xFF2196F3), Color(0xFFFF9800), Color(0xFF4CAF50), Color(0xFF9C27B0),
        Color(0xFFFFC107), Color(0xFFF44336), Color(0xFF00BCD4), Color(0xFFE91E63),
        Color(0xFF3F51B5), Color(0xFF8BC34A), Color(0xFFFF5722), Color(0xFF607D8B),
        Color(0xFFCDDC39), Color(0xFF9E9E9E), Color(0xFF673AB7), Color(0xFF00FF00),
        Color(0xFFFF00FF), Color(0xFF00FFFF)
    )

    private var isInitialized = false

    fun initData() {
        if (isInitialized) return
        isInitialized = true
        viewModelScope.launch { loadAllData() }
    }

    fun clearError() { _error.value = null }

    // ------------------------------------------------------------
    // LOAD DATA (remote -> local sync or populate caches)
    // ------------------------------------------------------------
    suspend fun loadAllData() {
        try {
            _loading.value = true

            val employeesResult = profileRepository.getAllSubordinates()
            val typesResult = leaveTypeRepository.getAllLeaveTypes()
            // IMPORTANT : on récupère depuis le repo (remote) puis on s'attend
            // que le repo synchronise/insère dans la DB locale si nécessaire.
            val timeOffsResult = leaveRepository.getAllLeaves()

            // keep local copies for UI controls (types, employees)
            _employees.value = employeesResult
            _leaveTypes.value = typesResult

            // assign colors map for types
            assignColorsToTypes(typesResult.map { it.name ?: "Unknown" })
            // NOTE: actual list shown in UI comes from the DB flow `timeOffs`
            // so we don't overwrite it here (avoid replacing DB source)
        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
        } finally {
            _loading.value = false
        }
    }

    private fun assignColorsToTypes(types: List<String>) {
        _typeColorMap.clear()
        types.forEachIndexed { index, type ->
            _typeColorMap[type] = typeColors[index % typeColors.size]
        }
    }

    // ------------------------------------------------------------
    // RIGHTS LOGIC (UI decisions)
    // ------------------------------------------------------------
    private fun computeRightsForState(state: String?): Pair<Boolean, Boolean> {
        // return Pair(canApprove, canRefuse)
        return when (state) {
            "confirm", "validate1" -> Pair(true, true)
            "validate" -> Pair(false, true)
            "refuse" -> Pair(true, false)
            else -> Pair(false, false)
        }
    }

    // ------------------------------------------------------------
    // APPROVE
    // ------------------------------------------------------------
    suspend fun approve(timeOffId: Int): Boolean {
        return try {
            _loading.value = true

            // read current leave from local flow snapshot
            val current = timeOffs.value.firstOrNull { it.id == timeOffId }
                ?: throw IllegalStateException("Leave not found locally")

            // find type (we need validationType)
            val type = _leaveTypes.value.firstOrNull { it.id == current.typeId }
                ?: throw IllegalStateException("Leave type not found locally")

            val isHR = profileRepository.isCurrentUserHR()
            val requiresDouble = type.validationType == "both"

            // call API
            val newState = when {
                isHR || !requiresDouble -> {
                    leaveRepository.approveLeave(timeOffId)
                    "validate"
                }
                current.state != "validate" -> {
                    leaveRepository.approveLeave(timeOffId)
                    "validate1"
                }
                else -> {
                    leaveRepository.validateLeave(timeOffId)
                    "validate"
                }
            }

            // optimistic UI update: update DB-backed view by calling repository to refresh local DB for that employee
            // first update immediate local representation so UI is snappy
            // (we don't have direct write to DB here so call repository refresh)
            // If your repo exposes a refresh by employee, use it; else fallback to loadAllData()
            val empId = current.employeeId
            if (empId != null) {
                try {
                    leaveRepository.refreshLeaves(empId) // <-- should refresh local DB from remote for that employee
                } catch (_: Exception) {
                    // fallback to full reload
                    loadAllData()
                }
            } else {
                // fallback full reload
                loadAllData()
            }

            true
        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            false
        } finally {
            _loading.value = false
        }
    }

    // ------------------------------------------------------------
    // REJECT
    // ------------------------------------------------------------
    suspend fun reject(timeOffId: Int): Boolean {
        return try {
            _loading.value = true

            // call API
            leaveRepository.refuseLeave(timeOffId)

            // refresh only the concerned employee's leaves in local DB
            val current = timeOffs.value.firstOrNull { it.id == timeOffId }
            val empId = current?.employeeId
            if (empId != null) {
                try {
                    leaveRepository.refreshLeaves(empId)
                } catch (_: Exception) {
                    loadAllData()
                }
            } else {
                loadAllData()
            }

            true
        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            false
        } finally {
            _loading.value = false
        }
    }

    // --------------------
    // ASSIGN
    // --------------------
    suspend fun assign(
        employeeId: Int,
        typeId: Int,
        startDate: String,
        endDate: String,
        title: String
    ): Boolean {
        return try {
            _loading.value = true

            val typeName = _leaveTypes.value.find { it.id == typeId }?.name ?: "Leave"

            leaveRepository.createLeave(
                employeeId = employeeId,
                typeId = typeId,
                dateFrom = startDate,
                dateTo = endDate,
                name = title.ifBlank { typeName },
                typeName = typeName
            )

            try {
                leaveRepository.refreshLeaves(employeeId)
            } catch (_: Exception) {
                loadAllData()
            }

            true
        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            false
        } finally {
            _loading.value = false
        }
    }

    // ------------------------------------------------------------
    // UPDATE DATES
    // ------------------------------------------------------------
    suspend fun updateDates(leaveId: Int, newStart: String, newEnd: String): Boolean {
        return try {
            _loading.value = true

            val ok = leaveRepository.updateLeave(
                leaveId = leaveId,
                dateFrom = newStart,
                dateTo = newEnd
            )

            if (!ok) {
                _error.value = "Server error while updating dates."
                return false
            }

            // refresh local DB for that leave's employee
            val current = timeOffs.value.firstOrNull { it.id == leaveId }
            current?.employeeId?.let {
                leaveRepository.refreshLeaves(it)
            } ?: loadAllData()

            true
        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            false
        } finally {
            _loading.value = false
        }
    }
}
