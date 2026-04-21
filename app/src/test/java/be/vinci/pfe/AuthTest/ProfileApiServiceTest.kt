package be.vinci.pfe.AuthTest

import be.vinci.pfe.service.api.AuthApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import be.vinci.pfe.service.api.ProfileApiService
import be.vinci.pfe.model.dto.AuthSessionDto
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Assert.*
import org.junit.Test

class ProfileApiIntegrationTest {
    private val login = System.getenv("ODOO_TEST_LOGIN") ?: ""
    private val password = System.getenv("ODOO_TEST_PASSWORD") ?: ""

    @Test
    fun `test getCurrentUser and getEmployeeForCurrentUser with real Odoo`() = runBlocking {
        assumeTrue("ODOO_TEST_LOGIN and ODOO_TEST_PASSWORD must be set", login.isNotBlank() && password.isNotBlank())

        // GIVEN
        val odooClient = OdooXmlRpcClient()
        val authApiService = AuthApiService(odooClient)
        val profileApiService = ProfileApiService(odooClient)

        // WHEN - authentification
        val session: AuthSessionDto? = authApiService.login(login, password)

        // THEN - login doit réussir
        assertNotNull("Login should succeed", session)
        session!!

        // WHEN - récupérer le user Odoo (res.users)
        val userDto = profileApiService.getCurrentUser(
            uid = session.uid,
            password = password
        )

        // THEN - vérifier quelques champs basiques
        assertEquals("login should match", login, userDto.login)
        assertTrue("user id should be > 0", userDto.id > 0)

        // WHEN - récupérer l'employé lié au user courant
        val employeeDto = profileApiService.getEmployeeForCurrentUser(
            uid = session.uid,
            password = password
        )

        // THEN - vérifier la cohérence user <-> employee
        assertNotNull("employee should not be null", employeeDto)
        if (userDto.employeeId != null) {
            assertEquals(
                "employeeId from user must equal employee.id",
                userDto.employeeId,
                employeeDto.id
            )
        }
    }
    @Test
    fun testGetAllEmployees() = runBlocking {
        assumeTrue("ODOO_TEST_LOGIN and ODOO_TEST_PASSWORD must be set", login.isNotBlank() && password.isNotBlank())

        val client = OdooXmlRpcClient()

        // 1) Authentification
        val uid = client.authenticate(login, password)

        println("Result uid = $uid")

        if (uid == null || uid <= 0) {
            println("❌ Auth KO (uid null ou <= 0) -> impossible de tester getAllEmployees")
            return@runBlocking
        }

        println("✅ Auth OK, uid = $uid")

        // 2) Service
        val profileApiService = ProfileApiService(client)

        // 3) Appel à getAllEmployees
        val employees = profileApiService.getAllEmployees(
            uid = uid,
            password = password
        )

        println("Nombre d'employés récupérés = ${employees.size}")

        // 4) Affichage des premiers employés pour vérification
        employees.take(20).forEach { emp ->
            println(
                "Employee id=${emp.id}, name=${emp.name}, " +
                        "email=${emp.workEmail}, workPhone=${emp.workPhone}, mobile=${emp.mobilePhone}, " +
                        "manager=${emp.manager}, department=${emp.department}, userId=${emp.userId}," +
                        " jobId=${emp.jobId}, jobTitle=${emp.jobTitle}, "
            )
        }

        if (employees.isNotEmpty()) {
            println("✅ Test OK, la liste des employés est bien récupérée")
        } else {
            println("⚠️ Aucun employé récupéré (à vérifier dans Odoo)")
        }
    }
}
