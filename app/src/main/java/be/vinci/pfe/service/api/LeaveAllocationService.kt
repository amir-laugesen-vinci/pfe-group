package be.vinci.pfe.service.api

import be.vinci.pfe.model.dto.LeaveAllocationDto

class LeaveAllocationApiService(
    private val odooClient: OdooXmlRpcClient
) {

    /**
     * Récupère toutes les allocations de congés pour un employé donné.
     * Modèle Odoo : hr.leave.allocation
     */
    suspend fun getAllocationsByEmployee(
        uid: Int,
        password: String,
        employeeId: Int
    ): List<LeaveAllocationDto> {

        // Domaine : [["employee_id", "=", employeeId]]
        val domain = listOf(
            listOf("employee_id", "=", employeeId),
            listOf("state", "=", "validate")
        )

        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.leave.allocation",
            domain = domain,
            fields = listOf(
                "id",
                "employee_id",
                "holiday_status_id",
                "number_of_days",
                "state",
                "date_from", // Utile pour savoir de quelle année il s'agit
                "date_to"
            )
        )

        return result.map { raw ->
            LeaveAllocationDto(
                id = raw.int("id")!!,
                employeeId = raw.m2oId("employee_id"),
                employeeName = raw.m2oName("employee_id"),
                leaveTypeId = raw.m2oId("holiday_status_id"),
                leaveTypeName = raw.m2oName("holiday_status_id"),
                numberOfDays = raw.double("number_of_days"),
                state = raw.string("state")
            )
        }
    }

    /**
     * Récupère les allocations pour un employé + un type de congé précis.
     * Domaine : [["employee_id", "=", employeeId], ["holiday_status_id", "=", leaveTypeId]]
     */
    suspend fun getAllocationsByEmployeeAndType(
        uid: Int,
        password: String,
        employeeId: Int,
        leaveTypeId: Int
    ): List<LeaveAllocationDto> {

        val domain = listOf(
            listOf("employee_id", "=", employeeId),
            listOf("holiday_status_id", "=", leaveTypeId)
        )

        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.leave.allocation",
            domain = domain,
            fields = listOf(
                "id",
                "employee_id",
                "holiday_status_id",
                "number_of_days",
                "state"
            )
        )

        return result.map { raw ->
            LeaveAllocationDto(
                id = raw.int("id")!!,
                employeeId = raw.m2oId("employee_id"),
                employeeName = raw.m2oName("employee_id"),
                leaveTypeId = raw.m2oId("holiday_status_id"),
                leaveTypeName = raw.m2oName("holiday_status_id"),
                numberOfDays = raw.double("number_of_days"),
                state = raw.string("state")
            )
        }
    }
}
