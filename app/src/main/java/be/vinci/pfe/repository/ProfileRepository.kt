package be.vinci.pfe.repository

import android.util.Log
import be.vinci.pfe.db.entity.EmployeeEntity
import be.vinci.pfe.db.dao.EmployeeDao
import be.vinci.pfe.db.dao.SubordinateDao
import be.vinci.pfe.db.dao.UserDao
import be.vinci.pfe.db.entity.SubordinateEntity
import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.model.dto.SubordinateDto
import be.vinci.pfe.model.dto.UserDto
import be.vinci.pfe.model.enums.Role
import be.vinci.pfe.model.mapper.toDto
import be.vinci.pfe.model.mapper.toEntity
import be.vinci.pfe.network.NetworkMonitor
import be.vinci.pfe.network.NetworkStatus
import be.vinci.pfe.service.api.ProfileApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.service.api.EmployeeApiService
import be.vinci.pfe.service.local.SecureStorageService

class ProfileRepository(
    private val userDao: UserDao,
    private val employeeDao: EmployeeDao,
    private val profileApiService: ProfileApiService,
    private val authRepository: AuthRepository,
    private val secureStorageService: SecureStorageService,
    private val networkMonitor: NetworkMonitor,
    private val employeeApiService: EmployeeApiService,
    private val subordinateDao: SubordinateDao
) {
    suspend fun getAllEmployees(): List<EmployeeDto> { //TODO CHECK IF REALLY NEEDED TO HAVE ALL EMPLOYEES DATA
        val session = authRepository.getCurrentSession()
            ?: error("Utilisateur non connecté")
        val password = authRepository.getStoredPassword()
            ?: error("Mot de passe manquant")

        return profileApiService.getAllEmployees(
            uid = session.uid,
            password = password
        )
    }

    /**
     * Sync user + employé depuis Odoo, stocke en local
     * et retourne l'employé courant.
     */
    suspend fun syncCurrentUserAndEmployee(
        uid: Int,
        password: String
    ): EmployeeDto {
        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
        // 1. Récupérer côté Odoo
        var employeeDto: EmployeeDto

        // 2. Si online, récupérer le user et l'emp de l'api, sinon prendre du local
        if (isOnline) {
            val userDto: UserDto = profileApiService.getCurrentUser(uid, password)
            employeeDto = profileApiService.getEmployeeForCurrentUser(uid, password)
            // Check if the user is manager (eg. Victor Sommet)
            if (employeeDto.leaveManagerId == employeeDto.userId){
                employeeDto.role = Role.MANAGER
            } else if (userDto.allGroupIds?.contains(20) == true){ // 20 is the group of Time off officers
                employeeDto.role = Role.HR
            } else if (employeeDto.isManager) { // isManager is true when employee has at least one subordinate
                employeeDto.role = Role.LEAD
            } else {
                employeeDto.role = Role.EMPLOYEE
            }

            userDao.insertOrUpdate(userDto.toEntity())
            employeeDao.insertOrUpdate(employeeDto.toEntity())

            // Sauvegarder le flag manager dans les prefs
            secureStorageService.saveIsManager(employeeDto.isManager)
        } else {
            employeeDto = employeeDao.getByUserId(uid)?.toDto() ?:
                    error("User is not found locally, turn on internet to login")
        }

        // 3. Retourner l'employé courant
        return employeeDto
    }

    /**
     * Récupère l'employé associé à l'utilisateur actuellement connecté.
     *
     * Cherche d'abord dans la DB locale. Si non trouvé, fait une synchro
     * complète depuis Odoo.
     */
    suspend fun getCurrentEmployee(): EmployeeDto? { //TODO CHECK IF REALLY NEEDED, CAN PBE REPLACED WITH syncCurrentUserAndEmployee
        val session = authRepository.getCurrentSession() ?: return null
//        val password = authRepository.getStoredPassword() ?: return null
//        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
//
//        // On cherche l'employé qui a le bon user_id, mais on l'a déjà dans la db locale avec synccurrentuser
//        val allLocalEmployees = employeeDao.getAll().map { it.toDto() }
//        var currentUserEmployee = allLocalEmployees.find { it.userId == session.uid }
//
//        // Si non trouvé en local, on re-synchronise
//        if (currentUserEmployee == null) {
//            syncCurrentUserAndEmployee(session.uid, password)
//            // Et on re-tente de le trouver en local
//            val allLocalEmployeesAfterSync = employeeDao.getAll().map { it.toDto() }
//            currentUserEmployee = allLocalEmployeesAfterSync.find { it.userId == session.uid }
//        }
        val currentUserEmployee = employeeDao.getByUserId(session.uid)
        return currentUserEmployee?.toDto()
    }

    suspend fun isCurrentUserHR(): Boolean {
        val employee = getCurrentEmployee() ?: return false
        return employee.role == Role.HR
    }

    //todo maybe delete as not used
    suspend fun getEmployeeById(id: Int): EmployeeDto? {
        val entity = employeeDao.getByUserId(id) ?: return null
        return entity.toDto()
    }

    fun getIsManager(): Boolean {
        return secureStorageService.getIsManager()
    }

    // TODO DELETE AS NOT USED
    fun observeEmployeeById(id: Int): Flow<EmployeeDto?> {
        return employeeDao.observeById(id).map { it?.toDto() }
    }

    suspend fun getUserEmployee(): EmployeeEntity? {
        val userId = authRepository.getCurrentSession()?.uid
        return employeeDao.getByUserId(userId?: -1)
    }

    suspend fun getAllSubordinates(): List<SubordinateDto> {
        val session = authRepository.getCurrentSession() ?: error("User not found in local memory")
        val password = authRepository.getStoredPassword() ?: error("Password not found in local memory")

        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
        var resp: List<SubordinateDto>

        if (isOnline) {
            resp = employeeApiService.fetchAllSubordinates(session.uid, password)

            subordinateDao.insertOrUpdate(resp.map{
                SubordinateEntity(
                    employeeId = it.employeeId,
                    name = it.name,
                    jobTitle = it.jobTitle
                )
            })
        } else {
            resp = subordinateDao.getSubordinates()
        }
        return resp
    }
    suspend fun getMySubordinates(): List<SubordinateDto> {
        val session = authRepository.getCurrentSession() ?: error("User not found in local memory")
        val password = authRepository.getStoredPassword() ?: error("Password not found in local memory")

        val isOnline = networkMonitor.currentStatus() == NetworkStatus.AVAILABLE
        var resp: List<SubordinateDto>

        if (isOnline) {
            val employee = getCurrentEmployee()
            if (employee?.role == Role.HR) return getAllSubordinates()
            resp = employeeApiService.fetchMySubordinates(employee?.id, session.uid, password)

            subordinateDao.insertOrUpdate(resp.map{
                SubordinateEntity(
                    employeeId = it.employeeId,
                    name = it.name,
                    jobTitle = it.jobTitle
                )
            })
        } else {
            resp = subordinateDao.getSubordinates()
        }
        return resp
    }

    suspend fun getMySubordinatesOffline(): List<SubordinateDto> {
        return subordinateDao.getSubordinates()
    }

    suspend fun getRoleInDb(): Role? {
        val session = authRepository.getCurrentSession() ?: return Role.EMPLOYEE
        val currentUserEmployee = employeeDao.getByUserId(session.uid)
        return currentUserEmployee?.role
    }


    fun observeUserById(id: Int) = userDao.observeById(id).map { it?.toDto() }

//    suspend fun getEmployeeByUserId(userId: Int): EmployeeDto? {
//        // 1. Essayer de récupérer en local via le DAO
//        // (Assure-toi que ton EmployeeDao a bien une méthode getByUserId)
//        val localEntity = employeeDao.getByUserId(userId)
//        if (localEntity != null) {
//            return localEntity.toDto()
//        }
//
//        val password = authRepository.getStoredPassword()
//
//        if (password != null) {
//            try {
//                val remoteEmployee = profileApiService.getEmployeeForCurrentUser(userId, password)
//
//                if (remoteEmployee != null) {
//                    employeeDao.insertOrUpdate(remoteEmployee.toEntity())
//                    return remoteEmployee
//                }
//            } catch (e: Exception) {
//                e.printStackTrace()
//            }
//        }
//
//        return null
//    }
}