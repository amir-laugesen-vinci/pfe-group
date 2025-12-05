package be.vinci.pfe.service.api

import be.vinci.pfe.model.dto.LeaveTypeDto

class LeaveTypeApiService(
    private val odooClient: OdooXmlRpcClient
) {

    /**
     * Récupère tous les types de congés (hr.leave.type).
     */
    suspend fun getAllLeaveTypes(
        uid: Int,
        password: String
    ): List<LeaveTypeDto> {

        val result = odooClient.searchRead(
            uid = uid,
            password = password,
            model = "hr.leave.type",
            domain = emptyList(), // pas de filtre
            fields = listOf(
                "id",
                "name",
                "time_type",
                "color",
                "request_unit",     // duration type
                "leave_validation_type"
            )
        )

        return result.map { raw ->
            LeaveTypeDto(
                id = raw.int("id")!!,
                name = raw.string("name") ?: "",
                timeType = raw.string("time_type"),
                color = raw.int("color"),
                durationType = raw.string("request_unit"),
                validationType = raw.string("leave_validation_type")
            )
        }
    }
}
