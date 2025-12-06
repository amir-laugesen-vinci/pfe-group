package be.vinci.pfe.service.api

import be.vinci.pfe.model.dto.AuthSessionDto

class AuthApiService(
    private val odooClient: OdooXmlRpcClient
) {

    suspend fun login(login: String, password: String): AuthSessionDto? {

        val uid = odooClient.authenticate(login, password)

        if (uid == null) {
            return null
        }

        return AuthSessionDto(
            uid = uid,
            login = login
        )
    }

}