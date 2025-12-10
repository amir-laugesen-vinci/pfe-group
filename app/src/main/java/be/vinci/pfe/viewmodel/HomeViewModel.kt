package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import be.vinci.pfe.model.dto.Allocation
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.ProfileRepository
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter

class HomeViewModel(
    private val leaveRepository: LeaveRepository,
    private val authRepository: AuthRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _allocations = MutableStateFlow<List<Allocation>>(emptyList())
    val allocations = _allocations.asStateFlow()

    private val _timeOffs = MutableStateFlow<List<LeaveDto>>(emptyList())
    val timeOffs = _timeOffs.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
            val employee = profileRepository.getCurrentEmployee()
            if (employee == null) {
                _errorMessage.value = "Employé non connecté"
                return@launch
            }
            launch {
                leaveRepository.getLeavesFlow(employee.id).collect { leavesList ->
                    processLeaves(leavesList)
                }
            }

            launch {
                leaveRepository.refreshLeaves(employee.id)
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
}