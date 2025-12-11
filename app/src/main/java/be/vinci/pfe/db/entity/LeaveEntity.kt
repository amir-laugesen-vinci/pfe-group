package be.vinci.pfe.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity("leaves")
data class LeaveEntity(
    @PrimaryKey(autoGenerate = true) val localId: Long = 0,
    val remoteId: Int? = null,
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
    val canApprove: Boolean,
    val canRefuse: Boolean,
    val canValidate: Boolean,
    val remainingAlloc: Int,
    val lastModified: Long = System.currentTimeMillis(),
    val syncStatus: SyncStatus = SyncStatus.SYNCED,
    val isHalfDay: Boolean = false,
    val halfDayPeriod: String? = null
)

enum class SyncStatus { SYNCED, TO_ADD, TO_UPDATE, TO_DELETE, TO_APPROVE, TO_REFUSE, TO_VALIDATE }
