package be.vinci.pfe.viewModel // ou votre package

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow // <--- L'IMPORT MANQUANT EST ICI
import be.vinci.pfe.model.dto.Allocation
import be.vinci.pfe.model.dto.TimeOff
import be.vinci.pfe.model.dto.TimeOffStatus
import java.util.Date

class HomeViewModel : ViewModel() {
    private val _allocations = MutableStateFlow<List<Allocation>>(emptyList())
    val allocations = _allocations.asStateFlow() // Maintenant ça marche !

    private val _timeOffs = MutableStateFlow<List<TimeOff>>(emptyList())
    val timeOffs = _timeOffs.asStateFlow()



    init {
        loadData()
    }

    fun loadData() {
        // Simulation de chargement
        _allocations.value = listOf(
            Allocation("Congés Payés", 12, 25, "#2196F3"),
            Allocation("Maladie", 5, 10, "#FF9800")
        )

        _timeOffs.value = listOf(
            TimeOff(1, "Congés Payés", Date(), Date(), TimeOffStatus.APPROVED, "2 jours", "Sample Employee"),
            TimeOff(2, "Télétravail", Date(), Date(), TimeOffStatus.PENDING, "1 jour", "Sample Employee"),
            TimeOff(1, "Congés Payés", Date(), Date(), TimeOffStatus.APPROVED, "2 jours", "Sample Employee"),
            TimeOff(2, "Télétravail", Date(), Date(), TimeOffStatus.PENDING, "1 jour", "Sample Employee")
        )
    }
}