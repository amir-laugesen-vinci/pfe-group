package be.vinci.pfe.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "allocations")
data class LeaveAllocationEntity(
    @PrimaryKey val id: Int, // ID Odoo
    val employeeId: Int,
    val employeeName: String?,
    val leaveTypeId: Int?,
    val leaveTypeName: String?,
    val numberOfDays: Double?,
    val state: String?
)