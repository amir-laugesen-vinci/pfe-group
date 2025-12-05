package be.vinci.pfe.AuthTest

import be.vinci.pfe.service.api.AuthApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import be.vinci.pfe.service.api.ProfileApiService
import be.vinci.pfe.model.dto.AuthSessionDto
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class ProfileApiIntegrationTest {

    @Test
    fun `test getCurrentUser and getEmployeeForCurrentUser with real Odoo`() = runBlocking {
        // GIVEN
        val odooClient = OdooXmlRpcClient()
        val authApiService = AuthApiService(odooClient)
        val profileApiService = ProfileApiService(odooClient)

        val login = "c.relais@atl.be"
        val password = "Mdp.123"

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
}
