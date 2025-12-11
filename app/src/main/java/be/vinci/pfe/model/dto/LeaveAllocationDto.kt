package be.vinci.pfe.model.dto

/**
 * Représente une allocation de congé (hr.leave.allocation),
 * c-à-d le lien entre un type de congé, un employé et une quantité.
 */
data class LeaveAllocationDto(
    val id: Int,
    val employeeId: Int?,
    val employeeName: String?,
    val leaveTypeId: Int?,
    val leaveTypeName: String?,
    val numberOfDays: Double?,  // quantité allouée
    val state: String?          // ex: "validate", "draft", ...
)
