package be.vinci.pfe.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.states.HistoryState
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.ProfileRepository
import be.vinci.pfe.ui.theme.LeaveTypeColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.threeten.bp.Instant
import org.threeten.bp.LocalDate
import org.threeten.bp.ZoneOffset
import org.threeten.bp.format.DateTimeFormatter

class HistoryViewModel(
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(HistoryState())
    val uiState: StateFlow<HistoryState> = _uiState.asStateFlow()

    init {
        observeLocalLeaves()
    }

    private fun observeLocalLeaves() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val employee = profileRepository.getCurrentEmployee()
            if (employee == null) {
                _uiState.update { it.copy(isLoading = false, error = "Employé non trouvé ou non connecté.") }
                return@launch
            }

            leaveRepository.getLeavesFlow(employee.id).collect { localLeaves ->
                // ⚡ Assigner les couleurs à tous les types présents
                LeaveTypeColors.assignColorsToTypes(localLeaves.mapNotNull { it.typeName }.distinct())

                _uiState.update { currentState ->
                    currentState.copy(
                        isLoading = false,
                        timeOffs = localLeaves,
                        filteredTimeOffs = applyFilter(localLeaves, currentState.selectedFilter),
                        error = null
                    )
                }
            }
        }
    }

    fun onDeleteClick(leave: LeaveDto) {
        viewModelScope.launch {
            // On reset le message d'erreur éventuel
            _uiState.update { it.copy(error = null) }

            try {
                val success = withContext(Dispatchers.IO) {
                    leaveRepository.deleteLeave(leave.id)
                }

                if (!success) {
                    _uiState.update {
                        it.copy(
                            error = "Impossible de supprimer ce congé (êtes-vous connecté ?)"
                        )
                    }
                }
                // Pas besoin de toucher à la liste localement :
                // getLeavesFlow() est branché sur Room et se mettra à jour
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        error = e.localizedMessage ?: "Erreur lors de la suppression du congé."
                    )
                }
            }
        }
    }


    fun filteredByStatus(status: String?) {
        _uiState.update { currentState ->
            currentState.copy(
                selectedFilter = status,
                filteredTimeOffs = applyFilter(currentState.timeOffs, status)
            )
        }
    }

    fun clearFilter() {
        filteredByStatus(null)
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) }
            try {
                val employee = profileRepository.getCurrentEmployee()
                if (employee != null) {
                    leaveRepository.refreshLeaves(employee.id)
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(error = "Impossible de synchroniser : ${e.localizedMessage}") }
            } finally {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun onEditClick(leave: LeaveDto) {
        Log.d("mylog", "ON EDIT CLICKED FOR ${leave.name} ${leave.id}")
        val startDate = try {
            leave.dateFrom?.let { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
        } catch (e: Exception) { null }

        val endDate = try {
            leave.dateTo?.let { LocalDate.parse(it).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }
        } catch (e: Exception) { null }

        _uiState.update {
            it.copy(
                editingLeave = leave,
                modStartDate = startDate,
                modEndDate = endDate,
                modError = null,
                isModLoading = false,
                isModSuccess = false
            )
        }
    }

    fun onDatesChanged(start: Long?, end: Long?) {
        _uiState.update { it.copy(modStartDate = start, modEndDate = end) }
    }

    fun dismissPopup() {
        _uiState.update { it.copy(editingLeave = null) }
    }

    fun saveModification() {
        val currentState = _uiState.value
        val leave = currentState.editingLeave ?: return
        val startMillis = currentState.modStartDate
        val endMillis = currentState.modEndDate

        if (startMillis == null || endMillis == null) {
            _uiState.update { it.copy(modError = "Veuillez sélectionner des dates.") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isModLoading = true, modError = null) }
            try {
                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
                val newStartStr =
                    Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).format(formatter)
                val newEndStr =
                    Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).format(formatter)

                if (LocalDate.parse(newStartStr).isBefore(LocalDate.now())) {
                    _uiState.update {
                        it.copy(
                            isModLoading = false,
                            modError = "Impossible de modifier vers le passé."
                        )
                    }
                    return@launch
                }
                val success = withContext(Dispatchers.IO) {
                    leaveRepository.updateLeave(
                        leave.id, leave.employeeId, leave.typeId,
                        newStartStr, newEndStr, leave.name, leave.department
                    )
                }

                if (success) {
                    _uiState.update {
                        it.copy(
                            isModLoading = false,
                            isModSuccess = true,
                            editingLeave = null
                        )
                    }
                    refresh()
                } else {
                    _uiState.update {
                        it.copy(
                            isModLoading = false,
                            modError = "Erreur lors de la sauvegarde API."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isModLoading = false, modError = e.localizedMessage) }
            }
        }
    }

    private fun applyFilter(list: List<LeaveDto>, status: String?): List<LeaveDto> {
        return if (status == null) {
            list
        } else {
            list.filter { it.state == status }
        }
    }
}
