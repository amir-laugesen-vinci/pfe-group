package be.vinci.pfe.AuthTest

import be.vinci.pfe.model.dto.AuthSessionDto
import be.vinci.pfe.service.api.AuthApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import junit.framework.TestCase.assertNotNull
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

class OdooAuthServiceTest {

    @Test
    fun testLoginWithEnvCredentials() = runBlocking {
        val login = System.getenv("ODOO_TEST_LOGIN") ?: ""
        val password = System.getenv("ODOO_TEST_PASSWORD") ?: ""
        assumeTrue("ODOO_TEST_LOGIN and ODOO_TEST_PASSWORD must be set", login.isNotBlank() && password.isNotBlank())

        val client = OdooXmlRpcClient()
        val authApiService = AuthApiService(client)

        val session = authApiService.login(login, password)

        println("Session = ${session?.uid} for login ${session?.login}")

        assertNotNull("Login should succeed", session)
    }

}
