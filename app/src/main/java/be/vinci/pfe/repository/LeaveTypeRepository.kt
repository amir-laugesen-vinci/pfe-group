package be.vinci.pfe.repository

import android.util.Log
import be.vinci.pfe.model.dto.LeaveTypeDto
import be.vinci.pfe.service.api.LeaveTypeApiService
import be.vinci.pfe.db.dao.LeaveTypeDao
import be.vinci.pfe.model.mapper.toDto
import be.vinci.pfe.model.mapper.toEntity
import be.vinci.pfe.network.NetworkMonitor
import be.vinci.pfe.network.NetworkStatus

class LeaveTypeRepository(
    private val leaveTypeApiService: LeaveTypeApiService,
    private val authRepository: AuthRepository,
    private val leaveTypeDao: LeaveTypeDao,
    private val networkMonitor: NetworkMonitor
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
        Log.d("mylog", "GETTING MY LEAVE TYPES IN REPO")
        val (uid, password) = requireAuth()
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
        var types: List<LeaveTypeDto>
        if (isOnline) {
            val apiTypes = leaveTypeApiService.getAllLeaveTypes(
                uid = uid,
                password = password
            )
            val check = leaveTypeDao.insertOrUpdate(apiTypes.map({ it.toEntity() }))
            types = apiTypes
        } else {
            types = leaveTypeDao.getAllTypes().map{ it.toDto() }
        }

        return types
    }

    suspend fun getLeaveTypeById(id: Int): LeaveTypeDto? {
        val entity = leaveTypeDao.getTypeById(id)
        return entity?.toDto()
    }
}
