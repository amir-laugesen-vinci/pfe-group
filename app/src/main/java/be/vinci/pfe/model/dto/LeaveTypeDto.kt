package be.vinci.pfe.model.dto

/**
 * Représente un type de congé Odoo (hr.leave.type).
 */
data class LeaveTypeDto(
    val id: Int,
    val name: String,
    val timeType: String?,     // ex: "leave", "other"
    val color: Int?,           // couleur Odoo (index)
    val durationType: String?, // duration: ex "day", "half_day", "hour" (request_unit)
    val validationType: String?
)
