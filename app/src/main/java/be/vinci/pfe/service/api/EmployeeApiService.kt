package be.vinci.pfe.service.api

import be.vinci.pfe.model.dto.SubordinateDto

class EmployeeApiService (
    private val odooClient: OdooXmlRpcClient
) {
    suspend fun fetchMySubordinates(
        myEmpId: Int?,
        uid: Int,
        password: String
    ): List<SubordinateDto> {
        val domain = listOf(
            "id", "child_of", listOf(myEmpId)
        )
        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.employee",
            domain = domain as List<List<Any>>,
            fields = listOf(
                "id",
                "name",
                "job_title"
            ),
        )
        return result.map { raw ->
            SubordinateDto(
                employeeId = raw.int("id") ?: 0,
                name = raw.string("name") ?: "error",
                jobTitle = raw.string("job_title") ?: "error"
            )
        }
    }
}