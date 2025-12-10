package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.states.HistoryState
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withContext
import org.threeten.bp.Instant
import org.threeten.bp.LocalDate
import org.threeten.bp.ZoneOffset
import org.threeten.bp.format.DateTimeFormatter


class HistoryViewModel(
    private val authRepository: AuthRepository,
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository
): ViewModel(
) {
    private val _uiState = MutableStateFlow(HistoryState())
    val uiState: StateFlow<HistoryState> = _uiState.asStateFlow()

    init {
        loadUserHistory()
    }

    fun loadUserHistory(){
        viewModelScope.launch { _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val session = withContext(Dispatchers.IO) {
                    authRepository.getCurrentSession()
                }
                if (session != null) {
                    val employer = profileRepository.syncCurrentUserAndEmployee(session.uid, authRepository.getStoredPassword().toString())
                    if (employer != null) {
                        val remoteList = withContext(Dispatchers.IO){
                            leaveRepository.getLeavesByEmployee(employer.id)
                        }
                        _uiState.update {
                            it.copy(
                                timeOffs = remoteList,
                                filteredTimeOffs = remoteList,
                                error = null
                            )
                        }
                    }else{
                        _uiState.update {
                            it.copy(error = "Aucune fiche employé trouvée pour cet utilisateur.")
                        }
                    }
                }else{
                    _uiState.update { it.copy(isLoading = false, error = "utilisateur non connecter") }
                }
            } catch (e: Exception){
                _uiState.update {
                    it.copy(isLoading = false, error = e.localizedMessage ?: "Erreur inconnu")
                }
            }
            _uiState.update {it.copy(isLoading = false) }

        }
    }
    fun filteredByStatus(status: String?) {
        _uiState.update {
                i -> val filteredlist = if(status == null){
            i.timeOffs
        }else {
            i.timeOffs.filter { it.state == status }
        }
            i.copy(
                filteredTimeOffs = filteredlist,
                selectedFilter = status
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
                val session = withContext(Dispatchers.IO) { authRepository.getCurrentSession() }
                if(session != null) {
                    val freshLeaves = withContext(Dispatchers.IO) {
                        leaveRepository.getLeavesByEmployee(session.uid)
                    }
                    _uiState.update {
                        it.copy(
                            timeOffs = freshLeaves,
                            filteredTimeOffs = if (it.selectedFilter != null) {
                                freshLeaves.filter { leave -> leave.state == it.selectedFilter }
                            } else {
                                freshLeaves
                            },
                            error = null
                        )
                    }
                }
            }catch (e: Exception){
                _uiState.update { it.copy(error = "pas de connection") }
            }finally {
                _uiState.update { it.copy( isRefreshing = false) }
            }
        }
        loadUserHistory()
    }

    fun onEditClick(leave: LeaveDto) {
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
                val newStartStr = Instant.ofEpochMilli(startMillis).atZone(ZoneOffset.UTC).format(formatter)
                val newEndStr = Instant.ofEpochMilli(endMillis).atZone(ZoneOffset.UTC).format(formatter)

                if (LocalDate.parse(newStartStr).isBefore(LocalDate.now())) {
                    _uiState.update { it.copy(isModLoading = false, modError = "Impossible de modifier vers le passé.") }
                    return@launch
                }

                val success = withContext(Dispatchers.IO) {
                    leaveRepository.updateLeave(
                        leave.id, leave.employeeId, leave.typeId,
                        newStartStr, newEndStr, leave.name, leave.department
                    )
                }

                if (success) {
                    _uiState.update { it.copy(isModLoading = false, isModSuccess = true, editingLeave = null) }
                    loadUserHistory() // Recharger la liste pour voir les changements
                } else {
                    _uiState.update { it.copy(isModLoading = false, modError = "Erreur lors de la sauvegarde API.") }
                }
            } catch (e: Exception) {
                _uiState.update { it.copy(isModLoading = false, modError = e.localizedMessage) }
            }
        }
    }
}