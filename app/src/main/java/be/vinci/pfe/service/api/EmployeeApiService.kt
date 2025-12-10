package be.vinci.pfe.service.api

import be.vinci.pfe.model.dto.SubordinateDto

//J'ai eu des crash donc j'ai touché ici, les explications sont en commentaire un peu plus bas
class EmployeeApiService(
    private val odooClient: OdooXmlRpcClient
) {
    suspend fun fetchMySubordinates(
        myEmpId: Int?,
        uid: Int,
        password: String
    ): List<SubordinateDto> {

        if (myEmpId == null) {
            return emptyList()
        }

        // Ancien code (Crash possible) : listOf("id", "child_of", ...) as List<List<Any>>
        // Nouveau code (Correct pour Odoo) : Une liste contenant une liste
        // On cherche les employés dont le 'parent_id' (manager) est 'child_of' (sous la responsabilité de) myEmpId
        val domain = listOf(
            listOf("parent_id", "child_of", myEmpId),
            // On peut ajouter ça pour exclure l'employé lui-même si besoin :
            listOf("id", "!=", myEmpId),
            listOf("active", "=", true) // Toujours bon d'exclure les archivés
        )

        return try {
            val result = odooClient.searchRead(
                uid = uid,
                password = password,
                model = "hr.employee",
                domain = domain,
                fields = listOf(
                    "id",
                    "name",
//                    "job_title" // ATTENTION, PREVENEZ AVANT D'UTILISER CE CHAMPS
                ),
            )

            val mappedList = result.map { raw ->
                SubordinateDto(
                    employeeId = raw.int("id") ?: 0,
                    name = raw.string("name") ?: "Nom inconnu",
                    jobTitle = raw.string("job_title") ?: "Poste inconnu"
                )
            }
            mappedList

        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
    suspend fun fetchAllSubordinates(
        uid: Int,
        password: String
    ): List<SubordinateDto> {

        return try {
            val result = odooClient.searchRead(
                uid = uid,
                password = password,
                model = "hr.employee",
                domain = emptyList(),
                fields = listOf(
                    "id",
                    "name",
//                    "job_title"
                ),
            )

            val mappedList = result.map { raw ->
                SubordinateDto(
                    employeeId = raw.int("id") ?: 0,
                    name = raw.string("name") ?: "Nom inconnu",
                    jobTitle = raw.string("job_title") ?: "Poste inconnu"
                )
            }
            mappedList

        } catch (e: Exception) {
            e.printStackTrace()
            emptyList()
        }
    }
}