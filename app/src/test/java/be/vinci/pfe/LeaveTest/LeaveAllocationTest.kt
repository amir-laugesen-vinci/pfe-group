package be.vinci.pfe.LeaveTest

import be.vinci.pfe.service.api.LeaveAllocationApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

class LeaveAllocationApiServiceTest {

    private val login = System.getenv("ODOO_TEST_LOGIN") ?: ""
    private val password = System.getenv("ODOO_TEST_PASSWORD") ?: ""

    /**
     * Helper pour authentifier et créer le service.
     */
    private fun setupClientAndService(): Triple<OdooXmlRpcClient, LeaveAllocationApiService, Int> {
        assumeTrue("ODOO_TEST_LOGIN and ODOO_TEST_PASSWORD must be set", login.isNotBlank() && password.isNotBlank())

        val client = OdooXmlRpcClient()
        val uid = runBlocking { client.authenticate(login, password) }

        println("Result uid = $uid")

        require(uid != null && uid > 0) {
            "❌ Auth KO (uid null ou <= 0) -> impossible de tester les allocations"
        }

        println("✅ Auth OK, uid = $uid")

        val allocationService = LeaveAllocationApiService(client)
        return Triple(client, allocationService, uid)
    }

    // ----------------------------------------------------
    // 1) Allocations pour un employé
    // ----------------------------------------------------

    @Test
    fun testGetAllocationsByEmployee() = runBlocking {
        val (_, allocationService, uid) = setupClientAndService()

        // ⚠️ À adapter avec un hr.employee.id réel
        val employeeIdToTest = 1

        val allocations = allocationService.getAllocationsByEmployee(
            uid = uid,
            password = password,
            employeeId = employeeIdToTest
        )

        println("Nombre d'allocations pour employeeId=$employeeIdToTest = ${allocations.size}")

        allocations.forEach { alloc ->
            println(
                "Allocation id=${alloc.id}, " +
                        "employeeId=${alloc.employeeId}, employeeName=${alloc.employeeName}, " +
                        "leaveTypeId=${alloc.leaveTypeId}, leaveTypeName=${alloc.leaveTypeName}, " +
                        "days=${alloc.numberOfDays}, state=${alloc.state}"
            )
        }

        if (allocations.isNotEmpty()) {
            println("✅ Test OK, allocations récupérées pour l'employé $employeeIdToTest")
        } else {
            println("⚠️ Aucune allocation trouvée pour l'employé $employeeIdToTest (à vérifier dans Odoo)")
        }
    }

    // ----------------------------------------------------
    // 2) Allocations pour un employé + type de congé
    // ----------------------------------------------------

    @Test
    fun testGetAllocationsByEmployeeAndType() = runBlocking {
        val (_, allocationService, uid) = setupClientAndService()

        // ⚠️ À adapter avec des valeurs réelles dans ta base
        val employeeIdToTest = 1     // hr.employee.id
        val leaveTypeIdToTest = 1    // hr.leave.type.id (holiday_status_id)

        val allocations = allocationService.getAllocationsByEmployeeAndType(
            uid = uid,
            password = password,
            employeeId = employeeIdToTest,
            leaveTypeId = leaveTypeIdToTest
        )

        println(
            "Nombre d'allocations pour employeeId=$employeeIdToTest " +
                    "et leaveTypeId=$leaveTypeIdToTest = ${allocations.size}"
        )

        allocations.forEach { alloc ->
            println(
                "Allocation id=${alloc.id}, " +
                        "employee=${alloc.employeeName} (id=${alloc.employeeId}), " +
                        "type=${alloc.leaveTypeName} (id=${alloc.leaveTypeId}), " +
                        "days=${alloc.numberOfDays}, state=${alloc.state}"
            )
        }

        if (allocations.isNotEmpty()) {
            println("✅ Test OK, allocations récupérées pour employé+type")
        } else {
            println("⚠️ Aucune allocation trouvée pour ce couple employé/type (à vérifier dans Odoo)")
        }
    }
}
