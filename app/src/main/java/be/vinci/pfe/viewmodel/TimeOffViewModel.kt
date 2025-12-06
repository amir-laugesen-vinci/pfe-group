package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.exoplayer.upstream.ParsingLoadable
import be.vinci.pfe.model.dto.LeaveDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Date

class TimeOffViewModel : ViewModel() {

    private val _timeOffs = MutableStateFlow<List<LeaveDto>>(emptyList())
    val timeOffs: StateFlow<List<LeaveDto>> = _timeOffs.asStateFlow()

    // Formatteur pour convertir les LocalDate en String, comme attendu par le DTO
    private val odooDateFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

    init {
        loadInitialData()
    }

    private fun loadInitialData() {
        viewModelScope.launch {
            _timeOffs.value = listOf(
                LeaveDto(
                    id = 1,
                    employeeId = 10,
                    employeeName = "John Doe",
                    typeId = 1,
                    typeName = "Congés Payés",
                    state = "PENDING",
                    dateFrom = "2025-12-22",
                    dateTo = "2025-12-26",
                    numberOfDays = 5.0,
                    name = "Vacances de Noël",
                    department = "R&D"
                ),
                LeaveDto(
                    id = 2,
                    employeeId = 12,
                    employeeName = "Jane Smith",
                    typeId = 2,
                    typeName = "Maladie",
                    state = "APPROVED",
                    dateFrom = "2025-11-10",
                    dateTo = "2025-11-10",
                    numberOfDays = 1.0,
                    name = "Grippe",
                    department = "Sales"
                )
            )
        }
    }

    fun approveRequest(id: Int) {
        _timeOffs.update { currentList ->
            currentList.map { leave ->
                if (leave.id == id) leave.copy(state = "APPROVED") else leave
            }
        }
    }

    fun rejectRequest(id: Int) {
        _timeOffs.update { currentList ->
            currentList.map { leave ->
                if (leave.id == id) leave.copy(state = "REFUSED") else leave
            }
        }
    }

    // --- BLOC CORRIGÉ ---
    // Les paramètres ont été renommés pour être plus clairs
    fun assignTimeOff(
        typeName: String,
        dateFrom: Date,
        dateTo: Date,
        employeeName: String,
        description: String,
        numberOfDays: String
    ) {
        _timeOffs.update { currentList ->
            // On cherche l'ID le plus haut pour en créer un nouveau
            val newId = (currentList.maxOfOrNull { it.id } ?: 0) + 1

            // On instancie LeaveDto en utilisant les bons noms de champs
            val newTimeOff = LeaveDto(
                id = newId,
                employeeId = null, // Pas d'ID employé pour un nouvel ajout local
                employeeName = employeeName,
                typeId = null, // Pas d'ID de type
                typeName = typeName,
                state = "PENDING", // Une nouvelle demande est toujours en attente
                dateFrom = dateFrom.toString(), // Convertir LocalDate en String
                dateTo = dateTo.toString(),   // Convertir LocalDate en String
                numberOfDays = numberOfDays.toDouble(),
                name = description,
                department = null // Pas de département connu a priori
            )
            currentList + newTimeOff
        }
    }
}
