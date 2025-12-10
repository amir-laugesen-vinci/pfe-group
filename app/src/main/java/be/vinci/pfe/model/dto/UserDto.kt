package be.vinci.pfe.model.dto

/**
 * Représente un user Odoo (res.users).
 *
 * Champs Odoo utilisés :
 *  - id
 *  - name
 *  - login
 *  - partner_id (m2o vers res.partner)
 *  - employee_id (m2o vers hr.employee)
 */
data class UserDto(
    val id: Int,            // res.users.id
    val name: String,       // res.users.name
    val login: String,      // res.users.login (souvent l'email utilisé pour se connecter)
    val partnerId: Int?,    // res.users.partner_id[0]
    val employeeId: Int?,    // res.users.employee_id[0]
    val allGroupIds: List<Int>? // contains user security groups, to check if HR
)