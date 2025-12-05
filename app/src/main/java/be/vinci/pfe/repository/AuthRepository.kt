package be.vinci.pfe.repository

import be.vinci.pfe.model.dto.AuthSessionDto
import be.vinci.pfe.service.api.AuthApiService
import be.vinci.pfe.service.local.SecureStorageService

class AuthRepository(
    private val authApiService: AuthApiService,
    private val secureStorageService: SecureStorageService
) {

    /**
     * Tente un login sur Odoo.
     * Si OK : on stocke les credentials localement et on renvoie la session.
     * Si KO : on renvoie null.
     */
    suspend fun login(email: String, password: String): AuthSessionDto? {
        android.util.Log.d("AuthRepository", "login() called with email=$email")

        val session = authApiService.login(email, password)

        android.util.Log.d("AuthRepository", "authApiService.login() returned session=$session")

        if (session == null) {
            return null
        }

        secureStorageService.saveCredentials(
            uid = session.uid,
            login = session.login,
            password = password
        )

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

    fun getStoredPassword(): String? = secureStorageService.getPassword()

    fun logout() {
        secureStorageService.clear()
    }
}