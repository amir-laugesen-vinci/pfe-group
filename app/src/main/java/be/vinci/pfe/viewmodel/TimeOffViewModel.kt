package be.vinci.pfe.viewmodel

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import be.vinci.pfe.model.dto.TimeOff
import be.vinci.pfe.model.dto.TimeOffStatus
import java.util.Calendar
import java.util.Date

class   TimeOffViewModel : ViewModel() {

    var timeOffs by mutableStateOf(listOf<TimeOff>())
        private set

    init {
        loadSampleData()
    }

    private fun dateOf(year: Int, month: Int, day: Int, hour: Int, minute: Int): Date {
        val cal = Calendar.getInstance()
        cal.set(year, month - 1, day, hour, minute, 0)
        return cal.time
    }

    fun loadSampleData() {
        timeOffs = listOf(
            TimeOff(
                id = 1,
                type = "Congés Payés",
                startDate = dateOf(2025, 12, 8, 8, 0),
                endDate = dateOf(2025, 12, 16, 17, 0),
                status = TimeOffStatus.PENDING,
                duration = "8 jours",
                employee = "Nina Baudrier"
            ),
            TimeOff(
                id = 2,
                type = "Télétravail",
                startDate = dateOf(2025, 11, 20, 9, 0),
                endDate = dateOf(2025, 11, 20, 17, 0),
                status = TimeOffStatus.APPROVED,
                duration = "1 jour",
                employee = "Marc Delvigne"
            ),
            TimeOff(
                id = 3,
                type = "Maladie",
                startDate = dateOf(2025, 9, 12, 0, 0),
                endDate = dateOf(2025, 9, 13, 0, 0),
                status = TimeOffStatus.REFUSED,
                duration = "1 jour",
                employee = "Jane Morel"
            )
        )
    }

    fun approveRequest(id: Int) {
        timeOffs = timeOffs.map {
            if (it.id == id) it.copy(status = TimeOffStatus.APPROVED) else it
        }
    }

    fun rejectRequest(id: Int) {
        timeOffs = timeOffs.map {
            if (it.id == id) it.copy(status = TimeOffStatus.REFUSED) else it
        }
    }

    fun assignTimeOff(
        type: String,
        startDate: Date,
        endDate: Date,
        duration: String,
        employee: String
    ) {
        val newId = (timeOffs.maxOfOrNull { it.id } ?: 0) + 1
        val newTimeOff = TimeOff(
            id = newId,
            type = type,
            startDate = startDate,
            endDate = endDate,
            status = TimeOffStatus.APPROVED,
            duration = duration,
            employee = employee
        )
        timeOffs = timeOffs + newTimeOff
    }
}
