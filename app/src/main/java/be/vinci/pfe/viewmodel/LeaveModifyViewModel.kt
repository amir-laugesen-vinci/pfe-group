package be.vinci.pfe.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.states.ModifyState
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.Instant
import java.time.format.DateTimeFormatter

class ModifyLeaveViewModel(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
    private val leaveRepository: LeaveRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val leaveId: Int = checkNotNull(savedStateHandle["leaveId"])
    private val _uiState = MutableStateFlow(ModifyState())
    val uiState: StateFlow<ModifyState> = _uiState.asStateFlow()
    private var currentLeave: LeaveDto? = null

    init {
        loadCurrentLeave()
    }

    private fun loadCurrentLeave() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }
            try {
                val session = withContext(Dispatchers.IO) {
                authRepository.getCurrentSession()
                }
                if (session != null) {
                    val employer = profileRepository.getEmployeeByUserId(session.uid)
                    if (employer != null) {
                        val remoteList = withContext(Dispatchers.IO) {
                            leaveRepository.getLeavesByEmployee(employer.id)
                        }
                        currentLeave = remoteList.find { leaveDto -> leaveDto.id == leaveId }
                    } else {
                        _uiState.update {
                            it.copy(error = "Aucune fiche employé trouvée pour cet utilisateur.")
                        }
                    }
                }else {

                }
                if (currentLeave != null && currentLeave!!.dateFrom != null && currentLeave!!.dateTo != null) {

                    val startDate = LocalDate.parse(currentLeave!!.dateFrom)
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant()
                        .toEpochMilli()

                    val endDate = LocalDate.parse(currentLeave!!.dateTo)
                        .atStartOfDay(ZoneOffset.UTC)
                        .toInstant()
                        .toEpochMilli()

                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            initialStartDate = startDate,
                            initialEndDate = endDate,
                            currentLeave = currentLeave
                        )
                    }
                } else {
                    _uiState.update {
                        it.copy(isLoading = false, error = "Impossible de récupérer les détails du congé.")
                    }
                }
            } catch (e: Exception){
                _uiState.update {
                    it.copy(isLoading = false, error = e.localizedMessage ?: "Erreur de chargement")
                }
            }
        }
    }

    fun saveNewDates(startDateMillis: Long?, endDateMillis: Long?) {
        if (startDateMillis == null || endDateMillis == null ) {
            _uiState.update { it.copy(error = "Veuillez sélectionner une période valide.") }
            return
        }
        val originalLeave = currentLeave
        if (originalLeave == null) {
            _uiState.update { it.copy(error = "Erreur : Données du congé non chargées.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            try {
                val formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

                val newStartStr = Instant.ofEpochMilli(startDateMillis)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate()
                    .format(formatter)

                val newEndStr = Instant.ofEpochMilli(endDateMillis)
                    .atZone(ZoneOffset.UTC)
                    .toLocalDate()
                    .format(formatter)

                // 4. Vérification date passée (optionnel, mais conseillé)
                if (LocalDate.parse(newStartStr).isBefore(LocalDate.now())) {
                    _uiState.update { it.copy(isLoading = false, error = "Vous ne pouvez pas modifier un congé passé.") }
                    return@launch
                }
                val success = withContext(Dispatchers.IO) {
                    leaveRepository.updateLeave(
                        originalLeave.id,
                        originalLeave.employeeId,
                        originalLeave.typeId,
                        newStartStr,
                        newEndStr,
                        originalLeave.name,
                        originalLeave.department
                    )
                }

                if (success) {
                    _uiState.update { it.copy(isLoading = false, isSuccess = true) }
                } else {
                    _uiState.update { it.copy(isLoading = false, error = "Échec de la modification (API).") }
                }

            } catch (e: Exception) {
                _uiState.update {
                    it.copy(isLoading = false, error = e.localizedMessage ?: "Erreur lors de la sauvegarde")
                }
            }
        }
    }
}