package be.vinci.pfe.repository

import be.vinci.pfe.model.dto.LeaveTypeDto
import be.vinci.pfe.service.api.LeaveTypeApiService

class LeaveTypeRepository(
    private val leaveTypeApiService: LeaveTypeApiService,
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
     * Retourne la liste de tous les types de congés.
     */
    suspend fun getAllLeaveTypes(): List<LeaveTypeDto> {
        val (uid, password) = requireAuth()

        return leaveTypeApiService.getAllLeaveTypes(
            uid = uid,
            password = password
        )
    }
}
