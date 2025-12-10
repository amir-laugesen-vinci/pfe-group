package be.vinci.pfe.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import be.vinci.pfe.model.enums.Role

/**
 * Représente un employé Odoo stocké en local.
 * Miroir simplifié de hr.employee.
 */
@Entity(tableName = "employee")
data class EmployeeEntity(
    @PrimaryKey val id: Int,      // hr.employee.id
    val name: String,             // hr.employee.name
    val workEmail: String?,       // hr.employee.work_email
    val workPhone: String?,       // hr.employee.work_phone
    val mobilePhone: String?,     // hr.employee.mobile_phone
    val imageBase64: String?,     // hr.employee.image_1920 (base64)
    val userId: Int?,              // hr.employee.user_id[0]
    val manager: String?,
    val department: String?,
    val jobId: Int?,
    val jobTitle: String?,
    val isManager: Boolean,
    val leaveManagerId: Int,
    val role: Role?
)