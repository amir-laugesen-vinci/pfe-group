package be.vinci.pfe.repository

import android.util.Log
import be.vinci.pfe.db.dao.LeaveTypeDao
import be.vinci.pfe.model.dto.LeaveTypeDto
import be.vinci.pfe.model.mapper.toDto
import be.vinci.pfe.model.mapper.toEntity
import be.vinci.pfe.network.NetworkMonitor
import be.vinci.pfe.network.NetworkStatus
import be.vinci.pfe.service.api.LeaveTypeApiService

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
     * * Logique :
     * 1. Si EN LIGNE : Récupère depuis l'API -> Sauvegarde en DB locale -> Retourne la liste.
     * 2. Si HORS LIGNE : Récupère depuis la DB locale -> Retourne la liste.
     */
    suspend fun getAllLeaveTypes(): List<LeaveTypeDto> {
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE

        return if (isOnline) {
            try {
                Log.d("LeaveTypeRepo", "Fetching Leave Types from API")
                val (uid, password) = requireAuth()

                // 1. Appel API
                val apiTypes = leaveTypeApiService.getAllLeaveTypes(
                    uid = uid,
                    password = password
                )

                // 2. Sauvegarde en local (Cache)
                if (apiTypes.isNotEmpty()) {
                    leaveTypeDao.insertOrUpdate(apiTypes.map { it.toEntity() })
                }

                // 3. Retourner les données API
                apiTypes

            } catch (e: Exception) {
                Log.e("LeaveTypeRepo", "Error fetching from API, falling back to local DB", e)
                // En cas d'erreur API (timeout, etc.), on fallback sur la DB locale
                leaveTypeDao.getAllTypes().map { it.toDto() }
            }
        } else {
            Log.d("LeaveTypeRepo", "Fetching Leave Types from Local DB (Offline)")
            // Récupération purement locale
            leaveTypeDao.getAllTypes().map { it.toDto() }
        }
    }

    /**
     * Récupère un type spécifique par son ID (depuis la DB locale).
     */
    suspend fun getLeaveTypeById(id: Int): LeaveTypeDto? {
        val entity = leaveTypeDao.getTypeById(id)
        return entity?.toDto()
    }
}