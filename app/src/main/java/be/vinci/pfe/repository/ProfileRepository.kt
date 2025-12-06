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

class ProfileRepository(
    private val userDao: UserDao,
    private val employeeDao: EmployeeDao,
    private val profileApiService: ProfileApiService,
    private val authRepository: AuthRepository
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
        val fakeEmployee = EmployeeDto(
            id = 42,
            name = "Amir Laugesen",
            workEmail = "amir.laugesen@example.com",
            mobilePhone = "+32 478 11 22 33",
            department = "IT & Digital Services",
            workPhone = "",
            manager = "",
            imageBase64 = "",
            userId = 12,
            jobId = 1,
            jobTitle = "Software Engineer"
        )
            //profileApiService.getEmployeeForCurrentUser(uid, password)

        // 2. Sauver en local
        userDao.insertOrUpdate(userDto.toEntity())
        employeeDao.insertOrUpdate(fakeEmployee.toEntity())

        // 3. Retourner l'employé courant
        return fakeEmployee
    }

    suspend fun getEmployeeById(id: Int): EmployeeDto? {
        val entity = employeeDao.getById(id) ?: return null
        return entity.toDto()
    }

    fun observeEmployeeById(id: Int): Flow<EmployeeDto?> {
        return employeeDao.observeById(id).map { it?.toDto() }
    }


    fun observeUserById(id: Int) = userDao.observeById(id).map { it?.toDto() }
}