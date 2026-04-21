package be.vinci.pfe.LeaveTest

import be.vinci.pfe.service.api.LeaveApiService
import be.vinci.pfe.service.api.OdooXmlRpcClient
import kotlinx.coroutines.runBlocking
import org.junit.Assume.assumeTrue
import org.junit.Test

class LeaveApiServiceActionsTest {

    private val login = System.getenv("ODOO_TEST_LOGIN") ?: ""
    private val password = System.getenv("ODOO_TEST_PASSWORD") ?: ""

    /**
     * Helper pour authentifier et créer le service.
     */
    private fun setupClientAndService(): Triple<OdooXmlRpcClient, LeaveApiService, Int> {
        assumeTrue("ODOO_TEST_LOGIN and ODOO_TEST_PASSWORD must be set", login.isNotBlank() && password.isNotBlank())

        val client = OdooXmlRpcClient()
        val uid = runBlocking { client.authenticate(login, password) }

        println("Result uid = $uid")

        require(uid != null && uid > 0) {
            "❌ Auth KO (uid null ou <= 0) -> impossible de tester les congés"
        }

        println("✅ Auth OK, uid = $uid")

        val leaveApiService = LeaveApiService(client)
        return Triple(client, leaveApiService, uid)
    }

    // ----------------------------------------------------
    // 1) Test lecture de la liste (getAllLeaves)
    // ----------------------------------------------------

    @Test
    fun testGetAllLeaves() = runBlocking {
        val (_, leaveApiService, uid) = setupClientAndService()

        val leaves = leaveApiService.getAllLeaves(
            uid = uid,
            password = password
        )

        println("Nombre de congés récupérés = ${leaves.size}")

        leaves.take(10).forEach { leave ->
            println(
                "Congé id=${leave.id}, " +
                        "employeeId=${leave.employeeId}, employeeName=${leave.employeeName}, " +
                        "type=${leave.typeName}, state=${leave.state}, " +
                        "from=${leave.dateFrom}, to=${leave.dateTo}, " +
                        "days=${leave.numberOfDays}, name=${leave.name}"
            )
        }

        if (leaves.isNotEmpty()) {
            println("✅ Test OK, la liste des congés est bien récupérée")
        } else {
            println("⚠️ Aucun congé récupéré (à vérifier dans Odoo)")
        }
    }

    // ----------------------------------------------------
    // 2) Approver
    // ----------------------------------------------------

    @Test
    fun testApproveLeave() = runBlocking {
        val (_, leaveApiService, uid) = setupClientAndService()

        // ⚠️ À adapter : id d'un congé en état 'confirm' dans Odoo
        val leaveIdToApprove = 32

        val ok = leaveApiService.approveLeave(
            uid = uid,
            password = password,
            leaveId = leaveIdToApprove
        )

        println("approveLeave($leaveIdToApprove) -> $ok")

        if (ok) {
            println("✅ Congé approuvé avec succès")
        } else {
            println("❌ Échec lors de l'approbation du congé")
        }
    }

    // ----------------------------------------------------
    // 3) Refuser
    // ----------------------------------------------------

    @Test
    fun testRefuseLeave() = runBlocking {
        val (_, leaveApiService, uid) = setupClientAndService()

        // ⚠️ À adapter : id d'un congé en état 'confirm'
        val leaveIdToRefuse = 30

        val ok = leaveApiService.refuseLeave(
            uid = uid,
            password = password,
            leaveId = leaveIdToRefuse
        )

        println("refuseLeave($leaveIdToRefuse) -> $ok")

        if (ok) {
            println("✅ Congé refusé avec succès")
        } else {
            println("❌ Échec lors du refus du congé")
        }
    }

    // ----------------------------------------------------
    // 4) Annuler
    // ----------------------------------------------------

    @Test
    fun testCancelLeave() = runBlocking {
        val (_, leaveApiService, uid) = setupClientAndService()

        // ⚠️ À adapter : id d'un congé existant (souvent 'confirm' ou 'validate')
        val leaveIdToCancel = 3

        val ok = leaveApiService.cancelLeave(
            uid = uid,
            password = password,
            leaveId = leaveIdToCancel
        )

        println("cancelLeave($leaveIdToCancel) -> $ok")

        if (ok) {
            println("✅ Congé annulé avec succès")
        } else {
            println("❌ Échec lors de l'annulation du congé")
        }
    }

    // ----------------------------------------------------
    // 5) Supprimer
    // ----------------------------------------------------

    @Test
    fun testDeleteLeave() = runBlocking {
        val (_, leaveApiService, uid) = setupClientAndService()

        // ⚠️ À adapter : congé en 'draft' / 'refuse' pour pouvoir le supprimer
        val leaveIdToDelete = 32

        val ok = leaveApiService.deleteLeave(
            uid = uid,
            password = password,
            leaveId = leaveIdToDelete
        )

        println("deleteLeave($leaveIdToDelete) -> $ok")

        if (ok) {
            println("✅ Congé supprimé avec succès")
        } else {
            println("❌ Échec lors de la suppression du congé")
        }
    }

    // ----------------------------------------------------
    // 6) Ajouter (create)
    // ----------------------------------------------------

    @Test
    fun testCreateLeave() = runBlocking {
        val (_, leaveApiService, uid) = setupClientAndService()

        // ⚠️ À adapter : ids qui existent dans ta base Odoo
        val employeeId = 1  // hr.employee.id
        val typeId = 1      // hr.leave type (holiday_status_id)

        val newLeaveId = leaveApiService.createLeave(
            uid = uid,
            password = password,
            employeeId = employeeId,
            typeId = typeId,
            dateFrom = "2025-12-10",
            dateTo = "2025-12-12",
            name = "Test congé via LeaveApiService",
            isHalfDay = false,
            halfDayPeriod = null
        )

        println("✅ Nouveau congé créé avec id = $newLeaveId")
    }

    @Test
    fun testUpdateLeave() = runBlocking {
        val (_, leaveApiService, uid) = setupClientAndService()

        // ⚠️ À adapter : id d'un congé qui n'est PAS encore approuvé dans ton Odoo
        val leaveIdToUpdate = 33

        // Nouvelle valeur de test
        val newName = "Modification via test JUnit"
        val newDateFrom = "2025-12-20"
        val newDateTo = "2025-12-22"

        val ok = leaveApiService.updateLeave(
            uid = uid,
            password = password,
            leaveId = leaveIdToUpdate,
            dateFrom = newDateFrom,
            dateTo = newDateTo,
            name = newName
        )

        println("updateLeave($leaveIdToUpdate) -> $ok")

        if (ok) {
            println("✅ Congé mis à jour avec succès")
        } else {
            println("❌ Échec de la mise à jour du congé (peut-être déjà approuvé ou droit insuffisant)")
        }

        // Optionnel : relire le congé pour vérifier visuellement
        val leaves = leaveApiService.getAllLeaves(
            uid = uid,
            password = password
        )

        val updated = leaves.find { it.id == leaveIdToUpdate }
        println("Congé après update = $updated")
    }
}
