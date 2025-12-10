package be.vinci.pfe.service.api

import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.model.dto.UserDto

@Suppress("UNCHECKED_CAST")
class ProfileApiService(
    private val odooClient: OdooXmlRpcClient
) {

    /**
     * Récupère le User Odoo (res.users) pour un uid donné.
     * @param uid uid retourné par authenticate
     * @param password le mot de passe utilisé pour authenticate
     */
    suspend fun getCurrentUser(uid: Int, password: String): UserDto {
        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "res.users",
            domain = listOf(listOf("id", "=", uid)),
            fields = listOf("id", "name", "login", "partner_id", "employee_id", "all_group_ids")
        )

        val raw = result.firstOrNull()
            ?: error("User with id $uid not found in Odoo")

        val gIds = raw["all_group_ids"] as Array<*>

        return UserDto(
            id = raw.int("id")!!,
            name = raw.string("name") ?: "",
            login = raw.string("login") ?: "",
            partnerId = raw.m2oId("partner_id"),
            employeeId = raw.m2oId("employee_id"),
            allGroupIds = gIds.toList().filterIsInstance<Int>()
        )
    }

    /**
     * Récupère un employé Odoo (hr.employee) par son id.
     * @param uid uid Odoo de l'utilisateur connecté
     * @param password mot de passe utilisé pour authenticate
     * @param employeeId id de hr.employee
     */
    suspend fun getEmployeeById(
        uid: Int,
        password: String,
        employeeId: Int
    ): EmployeeDto {
        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.employee",
            domain = listOf(listOf("id", "=", employeeId)),
            fields = listOf(
                "id",
                "name",
                "work_email",
                "work_phone",
                "mobile_phone",
                "image_1920",
                "user_id",
                "parent_id",      // ✅ manager (m2o) = parent_id
                "department_id",   // ✅ département (m2o)
                "child_ids",
                "leave_manager_id"
            )
        )

        val raw = result.firstOrNull()
            ?: error("Employee with id $employeeId not found in Odoo")

        // Check if is manager
        val childIds = result.firstOrNull()?.get("child_ids") as Array<*>
        val firstChild = childIds.firstOrNull()

        return EmployeeDto(
            id = raw.int("id")!!,
            name = raw.string("name") ?: "",
            workEmail = raw.string("work_email"),
            workPhone = raw.string("work_phone"),
            mobilePhone = raw.string("mobile_phone"),
            imageBase64 = raw.string("image_1920"),
            userId = raw.m2oId("user_id"),
            manager = raw.m2oName("parent_id"),
            department = raw.m2oName("department_id"),
            jobId = raw.m2oId("job_id"),
            jobTitle = raw.m2oName("job_id"),
            isManager = firstChild != null,
            leaveManagerId = raw.m2oId("leave_manager_id") ?: -1,
            role = null
        )
    }

    /**
     * Récupère tous les employés (hr.employee).
     */
    suspend fun getAllEmployees(
        uid: Int,
        password: String
    ): List<EmployeeDto> {
        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.employee",
            domain = emptyList<Any>() as List<List<Any>>, // aucun filtre -> tous les employés
            fields = listOf(
                "id",
                "name",
                "work_email",
                "work_phone",
                "mobile_phone",
                "image_1920",
                "user_id",
                "parent_id",      // manager
                "department_id",   // département
                "job_id",          // poste
                "child_ids"
            )
        )

        // Check if is manager
        val childIds = result.firstOrNull()?.get("child_ids") as Array<*>
        val firstChild = childIds.firstOrNull()

        return result.map { raw ->
            EmployeeDto(
                id = raw.int("id")!!,
                name = raw.string("name") ?: "",
                workEmail = raw.string("work_email"),
                workPhone = raw.string("work_phone"),
                mobilePhone = raw.string("mobile_phone"),
                manager = raw.m2oName("parent_id"),
                department = raw.m2oName("department_id"),
                imageBase64 = raw.string("image_1920"),
                userId = raw.m2oId("user_id"),
                jobId = raw.m2oId("job_id"),
                jobTitle = raw.m2oName("job_id"),
                isManager = firstChild != null,
                leaveManagerId = raw.m2oId("leave_manager_id") ?: -1,
                role = null
            )
        }
    }

    /**
     * Helper pratique : récupère l'employé lié au user courant
     * en se basant sur res.users.employee_id.
     */
    suspend fun getEmployeeForCurrentUser(
        uid: Int,
        password: String
    ): EmployeeDto {
        val user = getCurrentUser(uid, password)
        val employeeId = user.employeeId
            ?: error("User ${user.id} has no employee_id linked in Odoo")

        return getEmployeeById(uid, password, employeeId)
    }
}
