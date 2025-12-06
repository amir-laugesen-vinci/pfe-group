package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.dto.TimeOffHistory
import be.vinci.pfe.model.dto.TimeOffHistoryStatus
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.LeaveRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class HistoryState(
    val timeOffs: List<LeaveDto> = emptyList(),
    val filteredTimeOffs: List<LeaveDto> = emptyList(),
    val selectedFilter: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)

class HistoryViewModel(
    private val authRepository: AuthRepository,
    private val leaveRepository: LeaveRepository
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
                    val historyList = withContext(Dispatchers.IO){
                        leaveRepository.getLeavesByEmployee(session.uid)
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            timeOffs = historyList,
                            filteredTimeOffs = historyList
                        )
                    }
                }else{
                    _uiState.update { it.copy(isLoading = false, error = "utilisateur non connecter") }
                }
            } catch (e: Exception){
                _uiState.update {
                    it.copy(isLoading = false, error = e.localizedMessage ?: "Erreur inconnu")
                }
            }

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

}