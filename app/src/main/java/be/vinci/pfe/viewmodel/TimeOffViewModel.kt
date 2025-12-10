package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.dto.LeaveTypeDto
import be.vinci.pfe.model.dto.SubordinateDto
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.LeaveTypeRepository
import be.vinci.pfe.repository.ProfileRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class TimeOffViewModel(
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository,
    private val leaveTypeRepository: LeaveTypeRepository
) : ViewModel() {

    // --- State ---
    private val _timeOffs = MutableStateFlow<List<LeaveDto>>(emptyList())
    val timeOffs: StateFlow<List<LeaveDto>> = _timeOffs

    private val _employees = MutableStateFlow<List<SubordinateDto>>(emptyList())
    val employees: StateFlow<List<SubordinateDto>> = _employees

    private val _leaveTypes = MutableStateFlow<List<LeaveTypeDto>>(emptyList())
    val leaveTypes: StateFlow<List<LeaveTypeDto>> = _leaveTypes

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    private var isInitialized = false

    /**
     * Loads initial data only once.
     */
    fun initData() {
        if (isInitialized) return
        isInitialized = true

        viewModelScope.launch { loadAllData() }
    }

    /**
     * Clears the current error message.
     */
    fun clearError() {
        _error.value = null
    }

    /**
     * Loads employees, time-off types and all leaves.
     */
    suspend fun loadAllData() {
        try {
            _loading.value = true

            val employeesResult = profileRepository.getAllSubordinates()
            val typesResult = leaveTypeRepository.getAllLeaveTypes()
            val timeOffsResult = leaveRepository.getAllLeaves()

            _employees.value = employeesResult
            _leaveTypes.value = typesResult
            _timeOffs.value = timeOffsResult.sortedByDescending { it.id }

        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
        } finally {
            _loading.value = false
        }
    }

    /**
     * Approves a time-off request.
     * Applies business logic:
     *  - canApprove → false
     *  - canValidate → true
     *  - canRefuse → true
     */
    suspend fun approve(timeOffId: Int): Boolean {
        return try {
            _loading.value = true

            val leave = _timeOffs.value.firstOrNull { it.id == timeOffId }
                ?: throw IllegalStateException("Leave not found locally")
            val leaveType = _leaveTypes.value.firstOrNull { it.id == leave.typeId }
                ?: throw IllegalStateException("Leave type not found locally")

            val requiresDoubleValidation = leaveType.validationType == "both"
            val isHR = profileRepository.isCurrentUserHR()

            if (!requiresDoubleValidation || isHR) {
                leaveRepository.approveLeave(timeOffId)
                updateLocalLeave(timeOffId) {
                    it.copy(state = "validate", canApprove = false, canValidate = false)
                }
            } else {
                when (leave.state) {
                    "draft", "confirm" -> {
                        leaveRepository.approveLeave(timeOffId)
                        updateLocalLeave(timeOffId) {
                            it.copy(state = "validate1", canApprove = false, canValidate = true)
                        }
                    }
                    "validate1" -> {
                        leaveRepository.validateLeave(timeOffId)
                        updateLocalLeave(timeOffId) {
                            it.copy(state = "validate", canApprove = false, canValidate = false)
                        }
                    }
                }
            }

            true
        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            false
        } finally {
            _loading.value = false
        }
    }



    /**
     * Rejects a time-off request.
     * Business rules:
     *  - canRefuse → false
     *  - canApprove → true
     */
    suspend fun reject(timeOffId: Int): Boolean {
        return try {
            _loading.value = true

            leaveRepository.refuseLeave(timeOffId)

            updateLocalLeave(timeOffId) { leave ->
                leave.copy(
                    canRefuse = false,
                    canApprove = true,
                    state = "refuse"
                )
            }

            true

        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            false
        } finally {
            _loading.value = false
        }
    }

    /**
     * Assigns a new time-off request.
     */
    suspend fun assign(
        employeeId: Int,
        typeId: Int,
        startDate: String,
        endDate: String,
        title: String
    ): Boolean {
        return try {
            _loading.value = true
            leaveRepository.createLeave(employeeId, typeId, startDate, endDate, title)
            loadAllData()
            true

        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            false
        } finally {
            _loading.value = false
        }
    }

    /**
     * Updates the dates of an existing leave request.
     */
    suspend fun updateDates(
        leaveId: Int,
        newStart: String,
        newEnd: String
    ): Boolean {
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

            // Update local copy with the values we just sent.
            updateLocalLeave(leaveId) { leave ->
                leave.copy(
                    dateFrom = newStart,
                    dateTo = newEnd
                )
            }

            true

        } catch (e: Exception) {
            _error.value = e.message ?: "Unknown error"
            false
        } finally {
            _loading.value = false
        }
    }


    // --------------------------------------------------------------------
    // Internal helper
    // --------------------------------------------------------------------

    /**
     * Updates a single leave in the local list.
     */
    private fun updateLocalLeave(id: Int, transform: (LeaveDto) -> LeaveDto) {
        val updated = _timeOffs.value.map { leave ->
            if (leave.id == id) transform(leave) else leave
        }
        _timeOffs.value = updated
    }
}
