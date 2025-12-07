package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import be.vinci.pfe.model.dto.LeaveDto
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Date

class TimeOffViewModel : ViewModel() {

    private val _timeOffs = MutableStateFlow<List<LeaveDto>>(emptyList())
    val timeOffs: StateFlow<List<LeaveDto>> = _timeOffs.asStateFlow()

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
