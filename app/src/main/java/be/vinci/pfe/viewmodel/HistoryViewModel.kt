package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import be.vinci.pfe.model.dto.TimeOffHistory
import be.vinci.pfe.model.dto.TimeOffHistoryStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class HistoryState(
    val timeOffs: List<TimeOffHistory> = emptyList(),
    val filteredTimeOffs: List<TimeOffHistory> = emptyList(),
    val selectedFilter: TimeOffHistoryStatus? = null,
    val isLoading: Boolean = false,
    val error: String? = null
)


class HistoryViewModel: ViewModel() {

    private val sampleTimeOffList: List<TimeOffHistory> = listOf(
        TimeOffHistory(
            id = 1,
            type = "Congé payé",
            startDate = "15-01-2024",
            endDate = "20-01-2024",
            status = TimeOffHistoryStatus.APPROVED,
            askAt = "01-01-2024",
            motif = "Vacances d'hiverdsjvnzvzjnzvz" +
                    "zvjduvzbjvznvnnvznvkenrv" +
                    "cjzebvbzubzbevzbjvbzvz" +
                    "zkuzbvuzbbzibizbnr" +
                    "vkeuzbubzubuzrbnz" +
                    "vzjvuzbvuzbuvbzivnzr" +
                    "zkfvuzebuozbovbzoifbiez"
        ),
        TimeOffHistory(
            id = 2,
            type = "Congé payé",
            startDate = "15-01-2024",
            endDate = "20-01-2024",
            status = TimeOffHistoryStatus.APPROVED,
            askAt = "01-01-2024",
            motif = "Vacances d'hiver"
        ),
        TimeOffHistory(
            id = 3,
            type = "Congé payé",
            startDate = "15-01-2024",
            endDate = "20-01-2024",
            status = TimeOffHistoryStatus.APPROVED,
            askAt = "01-01-2024",
            motif = "Vacances d'hiver"
        ),
        TimeOffHistory(
            id = 1,
            type = "Congé payé",
            startDate = "15-01-2024",
            endDate = "20-01-2024",
            status = TimeOffHistoryStatus.APPROVED,
            askAt = "01-01-2024",
            motif = "Vacances d'hiver"
        ),
        TimeOffHistory(
            id = 4,
            type = "Congé payé",
            startDate = "15-01-2024",
            endDate = "20-01-2024",
            status = TimeOffHistoryStatus.APPROVED,
            askAt = "01-01-2024",
            motif = "Vacances d'hiver"
        ),
        TimeOffHistory(
            id = 5,
            type = "Congé maladie",
            startDate = "10-02-2024",
            endDate = "12-02-2024",
            status = TimeOffHistoryStatus.PENDING,
            askAt = "09-02-2024",
            motif = null
        ),
        TimeOffHistory(
            id = 6,
            type = "RTT",
            startDate = "05-03-2024",
            endDate = null,
            status = TimeOffHistoryStatus.REFUSED,
            askAt = "20-02-2024",
            motif = "Pont du weekend"
        )
    )
    private val _uiState = MutableStateFlow(HistoryState(
        timeOffs = sampleTimeOffList,
        filteredTimeOffs = sampleTimeOffList
    ))
    val uiState: StateFlow<HistoryState> = _uiState.asStateFlow()


    fun filteredByStatus(status: TimeOffHistoryStatus?) {
        var currentState = _uiState.value
        val filteredList = if (status == null) {
            currentState.timeOffs
        } else {
            currentState.timeOffs.filter { it.status == status }
        }
        _uiState.value = currentState.copy(
            filteredTimeOffs = filteredList,
            selectedFilter = status
        )
    }

    fun clearFilter() {
        filteredByStatus(null)
    }

}