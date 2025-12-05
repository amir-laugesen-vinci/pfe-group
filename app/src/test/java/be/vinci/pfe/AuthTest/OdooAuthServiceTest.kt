package be.vinci.pfe.AuthTest

import be.vinci.pfe.model.dto.AuthSessionDto
import be.vinci.pfe.service.api.AuthApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.runBlocking
import org.junit.Test

class OdooAuthServiceTest {

    @Test
    fun testLoginWithChristopheCredentials() = runBlocking {
        val client = OdooXmlRpcClient()
        val authApiService = AuthApiService(client)

        val login = "c.relais@atl.be"
        val password = "Mdp.123"

        val session = authApiService.login(login, password)

        println("Session = ${session?.uid} for login ${session?.login}")

        assertNotNull("Login should succeed", session)
    }

}