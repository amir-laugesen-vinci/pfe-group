package be.vinci.pfe.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import be.vinci.pfe.model.dto.Allocation
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.AuthRepository

// Tu auras peut-être besoin d'un formatteur de date pour convertir String -> Date

class HomeViewModel(
    private val leaveRepository: LeaveRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    private val _allocations = MutableStateFlow<List<Allocation>>(emptyList())
    val allocations = _allocations.asStateFlow()

    private val _timeOffs = MutableStateFlow<List<LeaveDto>>(emptyList())
    val timeOffs = _timeOffs.asStateFlow()

    // Ajout d'un état pour gérer les erreurs (ex: afficher "Déconnecté" dans l'UI)
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage = _errorMessage.asStateFlow()

    init {
        loadData()
    }

    fun loadData() {
        viewModelScope.launch {
                // 1. Récupération des congés via le repository
                // Note : getAllLeaves récupère TOUT. Si tu veux seulement ceux de l'employé connecté,
                // il faudra récupérer l'ID de l'employé via authRepository avant.
                val leavesListDto = leaveRepository.getLeavesByEmployee(authRepository.getCurrentSession()?.uid
                    ?: 1)

                // 2. Mapping : Conversion de LeaveDto vers TimeOff
                val mappedLeaves = leavesListDto
                    .sortedByDescending { it.dateFrom }

                _timeOffs.value = mappedLeaves
                _errorMessage.value = null // Reset erreur si succès

                // NOTE: Ton repository actuel ne semble pas avoir de méthode pour les "Allocations" (Budgets).
                // Tu devras soit l'ajouter au repo, soit garder les données mockées pour l'instant.
                _allocations.value = listOf(
                    Allocation("Congés Payés (Simulé)", 12, 25, "#2196F3"),
                    Allocation("Maladie (Simulé)", 5, 10, "#FF9800")
                )

        }
    }

}