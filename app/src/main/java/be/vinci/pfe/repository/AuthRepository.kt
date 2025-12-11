package be.vinci.pfe.repository

import be.vinci.pfe.db.AppDatabase
import be.vinci.pfe.db.entity.UserEntity
import be.vinci.pfe.model.dto.AuthSessionDto
import be.vinci.pfe.model.dto.UserDto
import be.vinci.pfe.service.api.AuthApiService
import be.vinci.pfe.service.api.ProfileApiService
import be.vinci.pfe.service.local.SecureStorageService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AuthRepository(
    private val authApiService: AuthApiService,
    private val secureStorageService: SecureStorageService,
    private val profileApiService: ProfileApiService,
    private val db: AppDatabase,
) {

    /**
     * Tente un login sur Odoo.
     * Si OK :
     *  - on reset la DB locale (pour éviter de garder les données d'un autre user)
     *  - on stocke les credentials
     *  - on insère le user dans la DB
     * Si KO : on renvoie null.
     */
    suspend fun login(email: String, password: String): AuthSessionDto? {
        android.util.Log.d("AuthRepository", "login() called with email=$email")

        val session = authApiService.login(email, password)

        android.util.Log.d("AuthRepository", "authApiService.login() returned session=$session")

        if (session == null) {
            return null
        }

        // 🔴 TRÈS IMPORTANT :
        // Nouveau login = potentiellement nouvel utilisateur
        // ⇒ on wipe complètement la DB locale pour ne garder AUCUNE donnée de l'ancien user.
        resetLocalData()

        // Stocker les credentials du NOUVEL utilisateur
        secureStorageService.saveCredentials(
            uid = session.uid,
            login = session.login,
            password = password
        )

        // Get user infos
        val user: UserDto = profileApiService.getCurrentUser(session.uid, password)

        val userInDb = UserEntity(
            session.uid,
            user.name,
            session.login,
            partnerId = user.partnerId,
            employeeId = user.employeeId
        )
        db.userDao().insertOrUpdate(userInDb)

        return session
    }

    /**
     * Récupère la session courante en local (ou null si pas connecté).
     */
    fun getCurrentSession(): AuthSessionDto? {
        val uid = secureStorageService.getUid() ?: return null
        val login = secureStorageService.getLogin() ?: return null

        return AuthSessionDto(
            uid = uid,
            login = login
        )
    }

    /**
     * Reset complet de la base locale.
     * Utilisé :
     * - au login (pour repartir sur une base propre)
     * - au logout (via logout())
     */
    suspend fun resetLocalData() {
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }
    }

    fun getStoredPassword(): String? = secureStorageService.getPassword()

    /**
     * Déconnexion :
     * - wipe la DB
     * - efface les credentials
     */
    suspend fun logout() {
        // 1) wipe DB
        resetLocalData()

        // 2) clear credentials / session
        secureStorageService.clear()
    }
}
