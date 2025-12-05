package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import be.vinci.pfe.model.dto.TimeOff
import be.vinci.pfe.model.dto.TimeOffStatus
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import be.vinci.pfe.model.dto.TimeOffHistory
import be.vinci.pfe.model.dto.TimeOffHistoryStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow


class TimeOffModifyViewModel(
    savedStateHandle: SavedStateHandle
): ViewModel() {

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
    private val TIME_OFF_ID_KEY = "timeOffId"
    private val _timeOffId: Int = checkNotNull(savedStateHandle[TIME_OFF_ID_KEY])

    private val _OneTimeOff = sampleTimeOffList.find { it.id == _timeOffId }
    private val _originalTimeOff = MutableStateFlow<TimeOffHistory?>(_OneTimeOff)

    private val _dateDebut = mutableStateOf("$")
    private val _dateFin = mutableStateOf("")
    private val _type = mutableStateOf("")
    private val _motif = mutableStateOf("")

    val dateDebut: State<String> = _dateDebut
    val dateFin: State<String> = _dateFin
    val type: State<String> = _type
    val motif: State<String> = _motif
    val originalTimeOff: StateFlow<TimeOffHistory?> = _originalTimeOff.asStateFlow()

    init {
        loadDetail()
    }
    fun loadDetail() {
        _dateDebut.value = _OneTimeOff?.startDate ?: ""
        _dateFin.value = _OneTimeOff?.endDate ?: ""
        _type.value = _OneTimeOff?.type ?: ""
        _motif.value = _OneTimeOff?.motif ?: ""
    }
    fun saveChanges() {

    }
    fun updateMotif(newMotif: String) {
        _motif.value = newMotif
    }
    fun updateType(newType: String) {
        _type.value = newType
    }
    fun updateStartDate(newDate: String) {
        _dateDebut.value = newDate
    }
    fun updateEndDate(newDate: String) {
        _dateFin.value = newDate
    }
}