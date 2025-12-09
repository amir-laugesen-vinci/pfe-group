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
                    val employer = profileRepository.getEmployeeByUserId(session.uid)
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
//                    try {
//
//
//                    }catch (e: Exception){
                        // essaye de recupere en local
//                        try {
//                            val localList = withContext(Dispatchers.IO){
//                                leaveRepository.getlocalLeave()
//                            }
//                            if (localList.isNotEmpty()) {
//                                updateUiData(localList)
//                                _uiState.update {
//                                    it.copy(error = "Mode hors ligne : Données locales affichées")
//                                }
//                            } else {
//                                // Rien en ligne, rien en local
//                                _uiState.update {
//                                    it.copy(error = "Pas de connexion et aucune donnée locale.")
//                                }
//                            }
//                        } catch (localError: Exception){
//                            _uiState.update {
//                                it.copy(error = "Pas de connexion et aucune donnée locale.")
//                            }
//                        }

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
    }

}