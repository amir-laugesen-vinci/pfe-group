package be.vinci.pfe.repository

import be.vinci.pfe.db.dao.EmployeeDao
import be.vinci.pfe.db.dao.UserDao
import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.model.dto.UserDto
import be.vinci.pfe.model.mapper.toDto
import be.vinci.pfe.model.mapper.toEntity
import be.vinci.pfe.service.api.ProfileApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.service.local.SecureStorageService

class ProfileRepository(
    private val userDao: UserDao,
    private val employeeDao: EmployeeDao,
    private val profileApiService: ProfileApiService,
    private val authRepository: AuthRepository,
    private val secureStorageService: SecureStorageService
) {
    suspend fun getAllEmployees(): List<EmployeeDto> {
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
        // 1. Récupérer côté Odoo
        val userDto: UserDto = profileApiService.getCurrentUser(uid, password)
        val employee = profileApiService.getEmployeeForCurrentUser(uid, password)

        // 2. Sauver en local
        userDao.insertOrUpdate(userDto.toEntity())
        employeeDao.insertOrUpdate(employee.toEntity())

        // Save isManager in sharedPrefs
        secureStorageService.saveIsManager(employee.isManager)

        // 3. Retourner l'employé courant
        return employee
    }

    suspend fun getEmployeeById(id: Int): EmployeeDto? {
        val entity = employeeDao.getById(id) ?: return null
        return entity.toDto()
    }

    fun getIsManager(): Boolean {
        return secureStorageService.getIsManager()
    }

    fun observeEmployeeById(id: Int): Flow<EmployeeDto?> {
        return employeeDao.observeById(id).map { it?.toDto() }
    }


    fun observeUserById(id: Int) = userDao.observeById(id).map { it?.toDto() }
}