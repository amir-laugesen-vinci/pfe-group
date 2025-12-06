package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.repository.LeaveRepository
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

class TimeOffViewModel(
    private val repository: LeaveRepository
) : ViewModel() {

    private val _timeOffs = MutableStateFlow<List<LeaveDto>>(emptyList())
    val timeOffs: StateFlow<List<LeaveDto>> = _timeOffs

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error

    init {
        loadAllTimeOffs()
    }

    fun loadAllTimeOffs() {
        viewModelScope.launch {
            try {
                _loading.value = true

                val result: List<LeaveDto> = repository.getAllLeaves()
                _timeOffs.value = result

            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _loading.value = false
            }
        }
    }

    fun approve(timeOffId: Int) {
        viewModelScope.launch {
            try {
                _loading.value = true
                repository.approveLeave(timeOffId)
                loadAllTimeOffs()
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _loading.value = false
            }
        }
    }

    fun reject(timeOffId: Int) {
        viewModelScope.launch {
            try {
                _loading.value = true
                repository.refuseLeave(timeOffId)
                loadAllTimeOffs()
            } catch (e: Exception) {
                _error.value = e.message
            } finally {
                _loading.value = false
            }
        }
    }

}
