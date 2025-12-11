package be.vinci.pfe.model.dto

import be.vinci.pfe.db.entity.SyncStatus

/**
 * Représente un congé Odoo (hr.leave).
 */
data class LeaveDto(
    val id: Int,
    val employeeId: Int?,       // hr.leave.employee_id[0]
    val employeeName: String?,  // hr.leave.employee_id[1]
    val typeId: Int?,           // hr.leave.holiday_status_id[0]
    val typeName: String?,      // hr.leave.holiday_status_id[1]
    val state: String?,         // hr.leave.state
    val dateFrom: String?,      // hr.leave.request_date_from
    val dateTo: String?,        // hr.leave.request_date_to
    val numberOfDays: Double?,  // hr.leave.number_of_days
    val name: String?,           // titre / description du congé
    val department: String?,       // hr.leave.department
    val totalAlloc: Int,
    val remainingAlloc: Int,
    val canValidate: Boolean,
    val canApprove: Boolean,
    val canRefuse: Boolean,
    val syncStatus: SyncStatus? = null
)
