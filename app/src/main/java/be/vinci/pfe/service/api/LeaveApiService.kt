package be.vinci.pfe.service.api

import android.util.Log
import be.vinci.pfe.model.dto.Allocation
import be.vinci.pfe.model.dto.LeaveDto

class LeaveApiService(
    private val odooClient: OdooXmlRpcClient
) {

    /**
     * Récupère tous les congés (hr.leave).
     */
    suspend fun getAllLeaves(
        uid: Int,
        password: String
    ): List<LeaveDto> {
        // Domain vide = pas de filtre, on récupère tout.
        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.leave",
            domain = emptyList(), // adapte au même format que dans ton ProfileApiService
            fields = listOf(
                "id",
                "name",
                "employee_id",
                "holiday_status_id",
                "state",
                "request_date_from",
                "request_date_to",
                "number_of_days",
                "max_leaves",
                "virtual_remaining_leaves",
                "can_validate",
                "can_refuse",
                "can_approve"
            )
        )

        return result.map { raw ->
            LeaveDto(
                id = raw.int("id")!!,
                name = raw.string("name"),
                employeeId = raw.m2oId("employee_id"),
                employeeName = raw.m2oName("employee_id"),
                typeId = raw.m2oId("holiday_status_id"),
                typeName = raw.m2oName("holiday_status_id"),
                state = raw.string("state"),
                dateFrom = raw.string("request_date_from"),
                dateTo = raw.string("request_date_to"),
                numberOfDays = raw.double("number_of_days"),
                department = raw.string("department"),
                totalAlloc = raw.int("max_leaves") ?: 0,
                remainingAlloc = raw.int("virtual_remaining_leaves") ?: 0,
                canApprove = raw["can_approve"] as Boolean,
                canRefuse = raw["can_refuse"] as Boolean,
                canValidate = raw["can_validate"] as Boolean
            )
        }
    }

    /**
     * Récupère les congés pour un employé donné (hr.employee.id).
     */
    suspend fun getLeavesByEmployee(
        uid: Int,
        password: String,
        employeeId: Int
    ): List<LeaveDto> {

        // Domaine Odoo classique : [["employee_id", "=", employeeId]]
        val domain = listOf(
            listOf("employee_id", "=", employeeId)
        )

        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.leave",
            domain = domain,
            fields = listOf(
                "id",
                "name",
                "employee_id",
                "holiday_status_id",
                "state",
                "request_date_from",
                "request_date_to",
                "number_of_days",
                "max_leaves",
                "virtual_remaining_leaves",
                "can_validate",
                "can_refuse",
                "can_approve"
            )
        )

        return result.map { raw ->
            LeaveDto(
                id = raw.int("id")!!,
                name = raw.string("name"),
                employeeId = raw.m2oId("employee_id"),
                employeeName = raw.m2oName("employee_id"),
                typeId = raw.m2oId("holiday_status_id"),
                typeName = raw.m2oName("holiday_status_id"),
                state = raw.string("state"),
                dateFrom = raw.string("request_date_from"),
                dateTo = raw.string("request_date_to"),
                numberOfDays = raw.double("number_of_days"),
                department = raw.string("department"),
                totalAlloc = raw.int("max_leaves") ?: 0,
                remainingAlloc = raw.int("virtual_remaining_leaves") ?: 0,
                canApprove = raw["can_approve"] as Boolean,
                canRefuse = raw["can_refuse"] as Boolean,
                canValidate = raw["can_validate"] as Boolean
            )
        }
    }

    /**
     * Récupérer un congé par id
     */
    suspend fun getLeaveById(
        uid: Int,
        password: String,
        leaveId: Int
    ): LeaveDto {
        val domain = listOf(
            listOf("id", "=", leaveId)
        )

        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.leave",
            domain = domain,
            fields = listOf(
                "id",
                "name",
                "employee_id",
                "holiday_status_id",
                "state",
                "request_date_from",
                "request_date_to",
                "number_of_days",
                "max_leaves",
                "virtual_remaining_leaves",
                "can_validate",
                "can_refuse",
                "can_approve"
            )
        )

        val raw = result.firstOrNull()
        if (raw == null) throw error("Could not find the leave of id ${leaveId}")
        return LeaveDto(
            id = raw.int("id")!!,
            name = raw.string("name"),
            employeeId = raw.m2oId("employee_id"),
            employeeName = raw.m2oName("employee_id"),
            typeId = raw.m2oId("holiday_status_id"),
            typeName = raw.m2oName("holiday_status_id"),
            state = raw.string("state"),
            dateFrom = raw.string("request_date_from"),
            dateTo = raw.string("request_date_to"),
            numberOfDays = raw.double("number_of_days"),
            department = raw.string("department"),
            totalAlloc = raw.int("max_leaves") ?: 0,
            remainingAlloc = raw.int("virtual_remaining_leaves") ?: 0,
            canApprove = raw["can_approve"] as Boolean,
            canRefuse = raw["can_refuse"] as Boolean,
            canValidate = raw["can_validate"] as Boolean
        )
    }

    // ----------------------------------------------------------------
    //  ACTIONS : approuver, refuser, annuler, supprimer, ajouter
    // ----------------------------------------------------------------

    /**
     * Approuve un congé (hr.leave.action_approve).
     */
    suspend fun approveLeave(
        uid: Int,
        password: String,
        leaveId: Int
    ): Boolean {
        val result = odooClient.callMethod(
            uid = uid,
            password = password,
            model = "hr.leave",
            method = "action_approve",
            args = listOf(listOf(leaveId)) // [[id]]
        )

        return (result as? Boolean) ?: true
    }

    suspend fun validateLeave(
        uid: Int,
        password: String,
        leaveId: Int
    ): Boolean {
        val result = odooClient.callMethod(
            uid = uid,
            password = password,
            model = "hr.leave",
            method = "action_validate",
            args = listOf(listOf(leaveId))
        )

        return (result as? Boolean) ?: true
    }

    /**
     * Refuse un congé (hr.leave.action_refuse).
     */
    suspend fun refuseLeave(
        uid: Int,
        password: String,
        leaveId: Int
    ): Boolean {
        val result = odooClient.callMethod(
            uid = uid,
            password = password,
            model = "hr.leave",
            method = "action_refuse",
            args = listOf(listOf(leaveId))
        )

        return (result as? Boolean) ?: true
    }

    /**
     * Annule un congé (hr.leave.action_cancel).
     */
    suspend fun cancelLeave(
        uid: Int,
        password: String,
        leaveId: Int
    ): Boolean {
        val result = odooClient.callMethod(
            uid = uid,
            password = password,
            model = "hr.leave",
            method = "action_cancel",
            args = listOf(listOf(leaveId))
        )

        return (result as? Boolean) ?: true
    }

    /**
     * Supprime un congé (hr.leave.unlink).
     */
    suspend fun deleteLeave(
        uid: Int,
        password: String,
        leaveId: Int
    ): Boolean {
        val result = odooClient.callMethod(
            uid = uid,
            password = password,
            model = "hr.leave",
            method = "unlink",
            args = listOf(listOf(leaveId))
        )

        // unlink renvoie true si OK
        return (result as? Boolean) ?: false
    }

    /**
     * Crée un nouveau congé (hr.leave.create) et renvoie son id.
     */
    suspend fun createLeave(
        uid: Int,
        password: String,
        employeeId: Int,
        typeId: Int,
        dateFrom: String,   // ex: "2025-12-10"
        dateTo: String,     // ex: "2025-12-12"
        name: String,
        isHalfDay: Boolean,
        halfDayPeriod: String?
    ): Int {
        val values = mapOf(
            "employee_id" to employeeId,
            "holiday_status_id" to typeId,
            "request_date_from" to dateFrom,
            "request_date_to" to dateTo,
            "name" to name
        )
        Log.d("mylog", "ADDING LEAVE IN API ${values}")
        return try {
            val result = odooClient.callMethod(
                uid = uid,
                password = password,
                model = "hr.leave",
                method = "create",
                args = listOf(values)
            )
            Log.d("mylog", "LEAVE ADDED ${result.toString()}")

            (result as? Int)
                ?: error("Impossible de récupérer l'id du nouveau congé")
        } catch (e: Exception) {
            Log.e("mylog", "ERROR CREATING LEAVE: ${e.message}", e)
            e.printStackTrace()
            throw e  // Re-throw to be caught by caller
        }
    }

    /**
     * Met à jour un congé via hr.leave.write.
     *
     * Seuls les paramètres non nuls sont envoyés à Odoo.
     * Odoo refusera lui-même la modif si le congé est déjà approuvé.
     */
    suspend fun updateLeave(
        uid: Int,
        password: String,
        leaveId: Int,
        employeeId: Int? = null,
        typeId: Int? = null,
        dateFrom: String? = null,
        dateTo: String? = null,
        name: String? = null,
        department: String? = null
    ): Boolean {

        // On ne met dans le map que les champs non nuls
        val values = mutableMapOf<String, Any>()

        if (employeeId != null) {
            values["employee_id"] = employeeId
        }
        if (typeId != null) {
            values["holiday_status_id"] = typeId
        }
        if (dateFrom != null) {
            values["request_date_from"] = dateFrom
        }
        if (dateTo != null) {
            values["request_date_to"] = dateTo
        }
        if (name != null) {
            values["name"] = name
        }
        if (department != null) {
            values["department"] = department
        }

        if (values.isEmpty()) {
            // Rien à modifier → on considère que c'est "OK"
            return true
        }

        val result = odooClient.callMethod(
            uid = uid,
            password = password,
            model = "hr.leave",
            method = "write",
            args = listOf(
                listOf(leaveId), // [id]
                values           // dict des champs à mettre à jour
            )
        )

        // write renvoie un booléen
        return (result as? Boolean) ?: false
    }

}
