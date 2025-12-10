package be.vinci.pfe.repository

import androidx.lifecycle.viewModelScope
import be.vinci.pfe.db.dao.LeaveAllocationDao
import be.vinci.pfe.db.dao.LeaveDao
import be.vinci.pfe.db.entity.LeaveAllocationEntity
import be.vinci.pfe.model.dto.LeaveAllocationDto
import be.vinci.pfe.network.NetworkMonitor
import be.vinci.pfe.network.NetworkStatus
import be.vinci.pfe.service.api.LeaveAllocationApiService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

class LeaveAllocationRepository(
    private val leaveAllocationApiService: LeaveAllocationApiService,
    private val authRepository: AuthRepository,
    private val networkMonitor: NetworkMonitor,
    private val leaveAllocationDao: LeaveAllocationDao
) {

    /**
     * Récupère (uid, password) depuis le stockage sécurisé.
     */
    private fun requireAuth(): Pair<Int, String> {
        val session = authRepository.getCurrentSession()
            ?: error("Utilisateur non connecté (aucune session en local)")

        val password = authRepository.getStoredPassword()
            ?: error("Mot de passe manquant dans le stockage sécurisé")

        return session.uid to password
    }

    //TODO MAYBE UNUSED BECAUSE OF VIRTUAL REMAINING DAYS AND TOTAL DAYS-> DELETE
    /**
     * Toutes les allocations de congés pour un employé donné.
     */
    suspend fun getAllocationsByEmployee(employeeId: Int): List<LeaveAllocationDto> {
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE

        // 1. Si on est en ligne, on essaie de mettre à jour le cache
        if (isOnline) {
            try {
                val (uid, password) = requireAuth()
                val remoteAllocations = leaveAllocationApiService.getAllocationsByEmployee(
                    uid = uid,
                    password = password,
                    employeeId = employeeId
                )

                // Sauvegarde en DB
                saveToLocal(employeeId, remoteAllocations)

                // On retourne les données fraîches
                return remoteAllocations
            } catch (e: Exception) {
                // Si l'API échoue, on continue vers le cache local (fallback)
                e.printStackTrace()
            }
        }

        // 2. Si hors ligne (ou erreur API), on retourne le cache local
        return getFromLocal(employeeId)
    }
    private suspend fun saveToLocal(employeeId: Int, dtos: List<LeaveAllocationDto>) {
        val entities = dtos.map { dto ->
            LeaveAllocationEntity(
                id = dto.id,
                employeeId = dto.employeeId ?: employeeId,
                employeeName = dto.employeeName,
                leaveTypeId = dto.leaveTypeId,
                leaveTypeName = dto.leaveTypeName,
                numberOfDays = dto.numberOfDays,
                state = dto.state
            )
        }
        leaveAllocationDao.clearAllocationsForEmployee(employeeId)
        leaveAllocationDao.insertAll(entities)
    }

    private suspend fun getFromLocal(employeeId: Int): List<LeaveAllocationDto> {
        return leaveAllocationDao.getAllocationsByEmployee(employeeId).map { entity ->
            LeaveAllocationDto(
                id = entity.id,
                employeeId = entity.employeeId,
                employeeName = entity.employeeName,
                leaveTypeId = entity.leaveTypeId,
                leaveTypeName = entity.leaveTypeName,
                numberOfDays = entity.numberOfDays,
                state = entity.state
            )
        }
    }

    //TODO MAYBE UNUSED BECAUSE OF VIRTUAL REMAINING DAYS AND TOTAL DAYS-> DELETE
    /**
     * Allocations pour un employé + un type de congé.
     */
    suspend fun getAllocationsByEmployeeAndType(
        employeeId: Int,
        leaveTypeId: Int
    ): List<LeaveAllocationDto> {
        val (uid, password) = requireAuth()

        return leaveAllocationApiService.getAllocationsByEmployeeAndType(
            uid = uid,
            password = password,
            employeeId = employeeId,
            leaveTypeId = leaveTypeId
        )
    }

    /**
     * Helper pratique : somme des jours alloués pour un employé + type.
     */
    suspend fun getTotalAllocatedDaysForEmployeeAndType(
        employeeId: Int,
        leaveTypeId: Int
    ): Double {
        val allocations = getAllocationsByEmployeeAndType(employeeId, leaveTypeId)

        return allocations
            .mapNotNull { it.numberOfDays }
            .sum()
    }
}
