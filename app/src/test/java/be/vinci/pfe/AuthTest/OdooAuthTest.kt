package be.vinci.pfe.AuthTest

import be.vinci.pfe.service.api.OdooXmlRpcClient
import kotlinx.coroutines.runBlocking
import org.junit.Test

class OdooAuthTest {

    @Test
    fun testAuthenticateWithChristopheCredentials() = runBlocking {
        val client = OdooXmlRpcClient()

        val login = "c.relais@atl.be"
        val password = "Mdp.123"

        val uid = client.authenticate(login, password)

        println("Result uid = $uid")

        if (uid != null && uid > 0) {
            println("✅ Auth OK, uid = $uid")
        } else {
            println("❌ Auth KO (uid null ou <= 0)")
        }
    }
}