package be.vinci.pfe.service.api

import be.vinci.pfe.model.dto.AuthSessionDto

class AuthApiService(
    private val odooClient: OdooXmlRpcClient
) {

    suspend fun login(login: String, password: String): AuthSessionDto? {
        android.util.Log.d("AuthApiService", "login() called with login=$login")

        val uid = odooClient.authenticate(login, password)

        android.util.Log.d("AuthApiService", "authenticate() returned uid=$uid")

        if (uid == null) {
            return null
        }

        return AuthSessionDto(
            uid = uid,
            login = login
        )
    }

}