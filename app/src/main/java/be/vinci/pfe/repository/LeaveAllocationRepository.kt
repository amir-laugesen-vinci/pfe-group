package be.vinci.pfe.repository

import be.vinci.pfe.model.dto.LeaveAllocationDto
import be.vinci.pfe.service.api.LeaveAllocationApiService

class LeaveAllocationRepository(
    private val leaveAllocationApiService: LeaveAllocationApiService,
    private val authRepository: AuthRepository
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

    /**
     * Toutes les allocations de congés pour un employé donné.
     */
    suspend fun getAllocationsByEmployee(employeeId: Int): List<LeaveAllocationDto> {
        val (uid, password) = requireAuth()

        return leaveAllocationApiService.getAllocationsByEmployee(
            uid = uid,
            password = password,
            employeeId = employeeId
        )
    }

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
