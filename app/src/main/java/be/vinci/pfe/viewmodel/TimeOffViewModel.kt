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

    // --- Mapping type -> couleur ---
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

    fun clearError() {
        _error.value = null
    }

    suspend fun loadAllData() {
        try {
            _loading.value = true

            val employeesResult = profileRepository.getAllSubordinates()
            val typesResult = leaveTypeRepository.getAllLeaveTypes()
            val timeOffsResult = leaveRepository.getAllLeaves()

            _employees.value = employeesResult
            _leaveTypes.value = typesResult
            _timeOffs.value = timeOffsResult.sortedByDescending { it.id }

            // Assigner les couleurs aux types
            assignColorsToTypes(typesResult.map { it.name ?: "Unknown" })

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

    // --------------------
    // Compute rights correctly
    // --------------------
    private fun computeRightsAfterAction(
        leave: LeaveDto,
        validationType: String,
        isHR: Boolean
    ): LeaveDto {

        val requiresDoubleValidation = validationType == "both"

        val canApprove = when (leave.state) {
            "confirm" -> true
            "validate1" -> !requiresDoubleValidation || isHR
            "refuse" -> true
            else -> false
        }

        val canRefuse = when (leave.state) {
            "confirm", "validate1" -> true
            "validate" -> !requiresDoubleValidation || isHR
            "refuse" -> true
            else -> false
        }

        val canValidate = when {
            !requiresDoubleValidation && leave.state == "confirm" -> isHR
            requiresDoubleValidation && leave.state == "validate1" -> isHR
            else -> false
        }

        return leave.copy(
            canApprove = canApprove,
            canValidate = canValidate,
            canRefuse = canRefuse
        )
    }


    // --------------------
    // Approve
    // --------------------
    suspend fun approve(timeOffId: Int): Boolean {
        return try {
            _loading.value = true

            val leave = _timeOffs.value.firstOrNull { it.id == timeOffId }
                ?: throw IllegalStateException("Leave not found locally")
            val leaveType = _leaveTypes.value.firstOrNull { it.id == leave.typeId }
                ?: throw IllegalStateException("Leave type not found locally")

            val isHR = profileRepository.isCurrentUserHR()
            val requiresDoubleValidation = leaveType.validationType == "both"

            val newState = when {
                isHR || !requiresDoubleValidation -> {
                    leaveRepository.approveLeave(timeOffId)
                    "validate"
                }
                else -> {
                    if (leave.state != "validate") {
                        leaveRepository.approveLeave(timeOffId)
                        "validate1"
                    } else {
                        leaveRepository.validateLeave(timeOffId)
                        "validate"
                    }
                }
            }

            updateLocalLeave(timeOffId) {
                computeRightsAfterAction(it.copy(state = newState), leaveType.validationType!!, isHR)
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
    // Reject
    // --------------------
    suspend fun reject(timeOffId: Int): Boolean {
        return try {
            _loading.value = true

            val leave = _timeOffs.value.firstOrNull { it.id == timeOffId }
                ?: throw IllegalStateException("Leave not found locally")
            val leaveType = _leaveTypes.value.firstOrNull { it.id == leave.typeId }
                ?: throw IllegalStateException("Leave type not found locally")

            leaveRepository.refuseLeave(timeOffId)

            val isHR = profileRepository.isCurrentUserHR()
            val newState = "refuse"

            updateLocalLeave(timeOffId) {
                computeRightsAfterAction(it.copy(state = newState), leaveType.validationType!!, isHR)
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
    // Assign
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

    // --------------------
    // Update Dates
    // --------------------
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

    private fun updateLocalLeave(id: Int, transform: (LeaveDto) -> LeaveDto) {
        val updated = _timeOffs.value.map { leave ->
            if (leave.id == id) transform(leave) else leave
        }
        _timeOffs.value = updated
    }
}
