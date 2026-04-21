package be.vinci.pfe.AuthTest

import be.vinci.pfe.service.api.OdooXmlRpcClient
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

class OdooAuthTest {

    @Test
    fun testAuthenticateWithEnvCredentials() = runBlocking {
        val login = System.getenv("ODOO_TEST_LOGIN") ?: ""
        val password = System.getenv("ODOO_TEST_PASSWORD") ?: ""
        assumeTrue("ODOO_TEST_LOGIN and ODOO_TEST_PASSWORD must be set", login.isNotBlank() && password.isNotBlank())

        val client = OdooXmlRpcClient()

        val uid = client.authenticate(login, password)

        println("Result uid = $uid")

        if (uid != null && uid > 0) {
            println("✅ Auth OK, uid = $uid")
        } else {
            println("❌ Auth KO (uid null ou <= 0)")
        }
    }
}
