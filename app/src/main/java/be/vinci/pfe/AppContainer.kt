
import android.content.Context
import be.vinci.pfe.db.config.DatabaseConfig
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.ProfileRepository
import be.vinci.pfe.service.api.AuthApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import be.vinci.pfe.service.api.ProfileApiService
import be.vinci.pfe.service.local.SecureStorageService

class AppContainer(context: Context) {

    // Client Odoo
    private val odooClient = OdooXmlRpcClient()

    // Services API
    private val authApiService = AuthApiService(odooClient)
    private val profileApiService = ProfileApiService(odooClient)

    // DB locale
    private val db = DatabaseConfig.getDatabase(context)

    // Services locaux
    private val secureStorageService = SecureStorageService(context)

    // Repositories
    val authRepository = AuthRepository(authApiService, secureStorageService)
    val profileRepository = ProfileRepository(
        userDao = db.userDao(),
        employeeDao = db.employeeDao(),
        profileApiService = profileApiService
    )
}