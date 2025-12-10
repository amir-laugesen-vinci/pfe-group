package be.vinci.pfe.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.EmployeeDto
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
    fun initData(){
        Log.d("mylog","INITIALISING DATA IN TO VM")
        if (isInitialized) return // Will do once
        isInitialized = true
        viewModelScope.launch {
            loadAllData()
        }
    }

//    init {
//        viewModelScope.launch {
//            loadAllData()
//        }
//    }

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

        } catch (e: Exception) {
            _error.value = e.message ?: "Erreur inconnue"
        } finally {
            _loading.value = false
        }
    }

    suspend fun approve(timeOffId: Int): Boolean {
        return try {
            _loading.value = true
            leaveRepository.approveLeave(timeOffId)
            loadAllData()
            true
        } catch (e: Exception) {
            _error.value = e.message ?: "Erreur inconnue"
            false
        } finally {
            _loading.value = false
        }
    }

    suspend fun reject(timeOffId: Int): Boolean {
        return try {
            _loading.value = true
            leaveRepository.refuseLeave(timeOffId)
            loadAllData()
            true
        } catch (e: Exception) {
            _error.value = e.message ?: "Erreur inconnue"
            false
        } finally {
            _loading.value = false
        }
    }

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
            _error.value = e.message ?: "Erreur inconnue"
            false
        } finally {
            _loading.value = false
        }
    }

    suspend fun updateDates(
        leaveId: Int,
        newStart: String,
        newEnd: String
    ): Boolean {
        return try {
            _loading.value = true

            leaveRepository.updateLeave(
                leaveId = leaveId,
                dateFrom = newStart,
                dateTo = newEnd
            )

            loadAllData()
            true

        } catch (e: Exception) {
            _error.value = e.message ?: "Erreur inconnue"
            false
        } finally {
            _loading.value = false
        }
    }
}
