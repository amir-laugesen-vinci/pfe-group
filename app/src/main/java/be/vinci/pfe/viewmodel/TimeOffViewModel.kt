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
import be.vinci.pfe.ui.theme.LeaveTypeColors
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
    val timeOffs: StateFlow<List<LeaveDto>> =
        leaveRepository.getAllLeavesFlow()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _employees = MutableStateFlow<List<SubordinateDto>>(emptyList())
    val employees: StateFlow<List<SubordinateDto>> = _employees

    private val _leaveTypes = MutableStateFlow<List<LeaveTypeDto>>(emptyList())
    val leaveTypes: StateFlow<List<LeaveTypeDto>> = _leaveTypes

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private var isInitialized = false

    fun initData() {
        if (isInitialized) return
        isInitialized = true
        viewModelScope.launch { loadAllData() }
    }

    fun clearError() { _error.value = null }

    // ------------------------------------------------------------
    // LOAD DATA
    // ------------------------------------------------------------
    suspend fun loadAllData() {
        try {
            _loading.value = true

            val employeesResult = profileRepository.getAllSubordinates()
            val typesResult = leaveTypeRepository.getAllLeaveTypes()
            val timeOffsResult = leaveRepository.getAllLeaves()

            _employees.value = employeesResult
            _leaveTypes.value = typesResult

            // --- assign colors via shared singleton ---
            LeaveTypeColors.assignColorsToTypes(typesResult.map { it.name ?: "Unknown" })

        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
        } finally {
            _loading.value = false
        }
    }

    // ------------------------------------------------------------
    // RIGHTS LOGIC
    // ------------------------------------------------------------
    private fun computeRightsForState(state: String?): Pair<Boolean, Boolean> {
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

            val current = timeOffs.value.firstOrNull { it.id == timeOffId }
                ?: throw IllegalStateException("Leave not found locally")

            val type = _leaveTypes.value.firstOrNull { it.id == current.typeId }
                ?: throw IllegalStateException("Leave type not found locally")

            val isHR = profileRepository.isCurrentUserHR()
            val requiresDouble = type.validationType == "both"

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

            val empId = current.employeeId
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

    // ------------------------------------------------------------
    // REJECT
    // ------------------------------------------------------------
    suspend fun reject(timeOffId: Int): Boolean {
        return try {
            _loading.value = true

            leaveRepository.refuseLeave(timeOffId)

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
