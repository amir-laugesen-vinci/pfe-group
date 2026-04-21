package be.vinci.pfe.LeaveTest

import be.vinci.pfe.service.api.LeaveTypeApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

class LeaveTypeApiServiceTest {

    private val login = System.getenv("ODOO_TEST_LOGIN") ?: ""
    private val password = System.getenv("ODOO_TEST_PASSWORD") ?: ""

    @Test
    fun testGetAllLeaveTypes() = runBlocking {
        assumeTrue("ODOO_TEST_LOGIN and ODOO_TEST_PASSWORD must be set", login.isNotBlank() && password.isNotBlank())

        val client = OdooXmlRpcClient()

        // 1) Authentification
        val uid = client.authenticate(login, password)

        println("Result uid = $uid")

        if (uid == null || uid <= 0) {
            println("❌ Auth KO (uid null ou <= 0) -> impossible de tester les types de congés")
            return@runBlocking
        }

        println("✅ Auth OK, uid = $uid")

        // 2) Service
        val leaveTypeApiService = LeaveTypeApiService(client)

        // 3) Appel
        val leaveTypes = leaveTypeApiService.getAllLeaveTypes(
            uid = uid,
            password = password
        )

        println("Nombre de types de congés = ${leaveTypes.size}")

        leaveTypes.forEach { type ->
            println(
                "Type id=${type.id}, name=${type.name}, " +
                        "timeType=${type.timeType}, color=${type.color}, " +
                        "durationType=${type.durationType}, validationType=${type.validationType}"
            )
        }

        if (leaveTypes.isNotEmpty()) {
            println("✅ Test OK, les types de congés sont bien récupérés")
        } else {
            println("⚠️ Aucun type de congé récupéré (à vérifier dans Odoo)")
        }
    }
}
