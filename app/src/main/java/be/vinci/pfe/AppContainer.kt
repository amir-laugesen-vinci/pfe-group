package be.vinci.pfe

import android.content.Context
import be.vinci.pfe.db.config.DatabaseConfig
import be.vinci.pfe.network.NetworkMonitor
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.LeaveAllocationRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.LeaveTypeRepository
import be.vinci.pfe.repository.ProfileRepository
import be.vinci.pfe.service.api.AuthApiService
import be.vinci.pfe.service.api.EmployeeApiService
import be.vinci.pfe.service.api.LeaveAllocationApiService
import be.vinci.pfe.service.api.LeaveApiService
import be.vinci.pfe.service.api.LeaveTypeApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import be.vinci.pfe.service.api.ProfileApiService
import be.vinci.pfe.service.local.SecureStorageService

class AppContainer(context: Context) {

    // Client Odoo
    private val odooClient = OdooXmlRpcClient()

    // Services API
    private val authApiService = AuthApiService(odooClient)
    private val profileApiService = ProfileApiService(odooClient)
    private val leaveApiService = LeaveApiService(odooClient)
    private val leaveTypeApiService = LeaveTypeApiService(odooClient)
    private val leaveAllocationApiService = LeaveAllocationApiService(odooClient)
    private val employeeApiService = EmployeeApiService(odooClient)




    // DB locale
    private val db = DatabaseConfig.getDatabase(context)

    // Services locaux
    private val secureStorageService = SecureStorageService(context)

    val networkMonitor = NetworkMonitor(context)

    // Repositories
    val authRepository = AuthRepository(authApiService, secureStorageService, profileApiService, db)
    val profileRepository = ProfileRepository(
        userDao = db.userDao(),
        employeeDao = db.employeeDao(),
        profileApiService = profileApiService,
        authRepository = authRepository,
        secureStorageService = secureStorageService,
        networkMonitor = networkMonitor,
        employeeApiService = employeeApiService,
        subordinateDao = db.subordinateDao()
    )
    val leaveRepository = LeaveRepository(
        leaveApiService = leaveApiService,
        authRepository = authRepository,
        employeeApiService = employeeApiService,
        profileRepository = profileRepository,
        networkMonitor = networkMonitor,
        leaveDao = db.leaveDao(),
        context = context
    )
    val leaveTypeRepository = LeaveTypeRepository(
        leaveTypeApiService = leaveTypeApiService,
        authRepository = authRepository,
        leaveTypeDao = db.leaveTypeDao(),
        networkMonitor = networkMonitor
    )
    val leaveAllocationRepository = LeaveAllocationRepository(
        leaveAllocationApiService = leaveAllocationApiService,
        authRepository = authRepository,
        networkMonitor = networkMonitor,
        leaveAllocationDao = db.leaveAllocationDao()
    )
}