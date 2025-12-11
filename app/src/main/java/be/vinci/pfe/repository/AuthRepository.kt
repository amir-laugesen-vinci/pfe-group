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
     *
     * Si OK :
     *  - si c'est un AUTRE utilisateur que le précédent -> on wipe la DB locale
     *  - on stocke les credentials
     *  - on insère le user dans la DB
     *
     * Si KO : on renvoie null et on ne touche pas à la DB locale.
     */
    suspend fun login(email: String, password: String): AuthSessionDto? {
        android.util.Log.d("AuthRepository", "login() called with email=$email")

        // On récupère l'éventuel user déjà stocké
        val previousUid = secureStorageService.getUid()
        val previousLogin = secureStorageService.getLogin()

        // Appel Odoo
        val session = authApiService.login(email, password)

        android.util.Log.d("AuthRepository", "authApiService.login() returned session=$session")

        if (session == null) {
            // Pas de login → on ne touche pas à la DB ni aux credentials
            return null
        }

        // Est-ce le même utilisateur qu'avant ?
        val isSameUser =
            previousUid != null &&
                    previousLogin != null &&
                    previousUid == session.uid &&
                    previousLogin == session.login

        // 🔴 Si ce n'est PAS le même user → on vide TOUTE la DB locale
        if (!isSameUser) {
            resetLocalData()
        }

        // On stocke les credentials du user courant
        secureStorageService.saveCredentials(
            uid = session.uid,
            login = session.login,
            password = password
        )

        // Get user infos depuis Odoo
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
     * - quand on change d'utilisateur
     * - au logout
     */
    suspend fun resetLocalData() {
        withContext(Dispatchers.IO) {
            db.clearAllTables()
        }
    }

    fun getStoredPassword(): String? = secureStorageService.getPassword()

    /**
     * Déconnexion :
     *  - wipe la DB
     *  - efface les credentials
     */
    suspend fun logout() {
        // 1) wipe DB pour être sûr qu'aucune donnée ne reste
        resetLocalData()

        // 2) clear credentials / session
        secureStorageService.clear()
    }
}
