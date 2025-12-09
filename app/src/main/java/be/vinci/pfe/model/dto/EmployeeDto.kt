package be.vinci.pfe.model.dto

import be.vinci.pfe.model.enums.Role

/**
 * Représente un employé Odoo (hr.employee).
 *
 * Champs Odoo typiques :
 *  - id
 *  - name
 *  - work_email
 *  - work_phone
 *  - mobile_phone
 *  - image_1920
 *  - user_id (m2o vers res.users)
 */
data class EmployeeDto(
    val id: Int,               // hr.employee.id
    val name: String,          // hr.employee.name
    val workEmail: String?,    // hr.employee.work_email
    val workPhone: String?,    // hr.employee.work_phone
    val mobilePhone: String?,  // hr.employee.mobile_phone
    val manager: String?,       // hr.employee.parent_id.name
    val department: String?,    // hr.employee.department_id.name
    val imageBase64: String?,  // hr.employee.image_1920 (base64)
    val userId: Int?,           // hr.employee.user_id[0]
    val jobId: Int?,        // 🔹 id de hr.job (job_id[0])
    val jobTitle: String?,
    val isManager: Boolean,
    val leaveManagerId: Int,
    val role: Role?
)