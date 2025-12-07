package be.vinci.pfe.repository

import be.vinci.pfe.db.dao.LeaveDao
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.mapper.toDto
import be.vinci.pfe.model.mapper.toEntity
import be.vinci.pfe.service.api.LeaveApiService

class LeaveRepository(
    private val leaveApiService: LeaveApiService,
    private val authRepository: AuthRepository,
    private val leaveDao: LeaveDao
) {

    /**
     * Récupère (uid, password) depuis le stockage sécurisé.
     * Lève une erreur si l'utilisateur n'est pas connecté.
     */
    private fun requireAuth(): Pair<Int, String> {
        val session = authRepository.getCurrentSession()
            ?: error("Utilisateur non connecté (aucune session en local)")

        val password = authRepository.getStoredPassword()
            ?: error("Mot de passe manquant dans le stockage sécurisé")

        return session.uid to password
    }

    /**
     * Tous les congés.
     */
    suspend fun getAllLeaves(): List<LeaveDto> {
        val (uid, password) = requireAuth()
        return leaveApiService.getAllLeaves(
            uid = uid,
            password = password
        )
    }

    /**
     * Congés d'un employé (hr.employee.id).
     */
    suspend fun getLeavesByEmployee(employeeId: Int): List<LeaveDto> {
        val (uid, password) = requireAuth()
        return leaveApiService.getLeavesByEmployee(
            uid = uid,
            password = password,
            employeeId = employeeId
        )
    }

    /**
     * Met à jour un congé.
     * Exemple : modifier dates, type de congé, titre, etc.
     */
    suspend fun updateLeave(
        leaveId: Int,
        employeeId: Int? = null,
        typeId: Int? = null,
        dateFrom: String? = null,
        dateTo: String? = null,
        name: String? = null,
        department: String? = null
    ): Boolean {
        val (uid, password) = requireAuth()

        return leaveApiService.updateLeave(
            uid = uid,
            password = password,
            leaveId = leaveId,
            employeeId = employeeId,
            typeId = typeId,
            dateFrom = dateFrom,
            dateTo = dateTo,
            name = name,
            department = department
        )
    }


    suspend fun approveLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        return leaveApiService.approveLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )
    }

    suspend fun refuseLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        return leaveApiService.refuseLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )
    }

    suspend fun cancelLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        return leaveApiService.cancelLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )
    }

    suspend fun deleteLeave(leaveId: Int): Boolean {
        val (uid, password) = requireAuth()
        return leaveApiService.deleteLeave(
            uid = uid,
            password = password,
            leaveId = leaveId
        )
    }

    /**
     * Crée un nouveau congé et renvoie son id.
     */
    suspend fun createLeave(
        employeeId: Int,
        typeId: Int,
        dateFrom: String,
        dateTo: String,
        name: String
    ): Int {
        val (uid, password) = requireAuth()
        return leaveApiService.createLeave(
            uid = uid,
            password = password,
            employeeId = employeeId,
            typeId = typeId,
            dateFrom = dateFrom,
            dateTo = dateTo,
            name = name
        )
    }
    suspend fun getLocalLeave(): List<LeaveDto>{
        return  leaveDao.getMyLeave().map { it.toDto() }
    }

    suspend fun refreshLeaveFromApi(id: Int): List<LeaveDto>{
        val remoteDtos = getLeavesByEmployee(id)
        val entities = remoteDtos.map { it.toEntity() }
        leaveDao.insertAll(entities)
        return remoteDtos;
    }
}


