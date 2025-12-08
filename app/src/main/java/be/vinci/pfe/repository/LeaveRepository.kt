package be.vinci.pfe.repository

import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.dto.SubordinateDto
import be.vinci.pfe.service.api.EmployeeApiService
import be.vinci.pfe.service.api.LeaveApiService

class LeaveRepository(
    private val leaveApiService: LeaveApiService,
    private val authRepository: AuthRepository,
    private val employeeApiService: EmployeeApiService,
    private val profileRepository: ProfileRepository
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

    /**
     *  Récupère les membres de l'équipe (Subordonnés).
     */
    suspend fun getSubordinates(): List<SubordinateDto>? {
        val session = authRepository.getCurrentSession()
        val password = authRepository.getStoredPassword()
        // TODO For Kevish, add if offline, get from local db
        val myEmployee = profileRepository.getUserEmployee()
        if (myEmployee == null){
            // TODO for Gabriel => Handle error
        }
        if (session != null && password != null) {
            return employeeApiService.fetchMySubordinates(myEmployee?.userId, uid = session.uid, password = password)
        } else {
            // TODO for Gabriel => Handle error
            return null
        }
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
}


