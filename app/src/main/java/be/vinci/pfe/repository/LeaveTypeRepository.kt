package be.vinci.pfe.repository

import android.util.Log
import be.vinci.pfe.model.dto.LeaveTypeDto
import be.vinci.pfe.service.api.LeaveTypeApiService
import be.vinci.pfe.db.dao.LeaveTypeDao
import be.vinci.pfe.db.entity.LeaveTypeEntity

class LeaveTypeRepository(
    private val leaveTypeApiService: LeaveTypeApiService,
    private val authRepository: AuthRepository,
    private val leaveTypeDao: LeaveTypeDao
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
        val types = leaveTypeApiService.getAllLeaveTypes(
            uid = uid,
            password = password
        )

        var index : Int = 0;

        while(index < types.size) {
            Log.d("mylog", "INSERTING LEAVE TYPE ${index} / ${types.size}")
            val type : LeaveTypeDto = types.get(index)
            val entity : LeaveTypeEntity = LeaveTypeEntity(
                id = type.id,
                name = type.name,
                timeType = type.timeType,
                color = type.color,
                durationType = type.durationType,
                validationType = type.validationType
            )
            leaveTypeDao.insertOrUpdate(entity)
            index++;
        }

        return leaveTypeApiService.getAllLeaveTypes(
            uid = uid,
            password = password
        )
    }
}
