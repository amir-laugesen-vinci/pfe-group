package be.vinci.pfe.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity("leave_type")
data class LeaveTypeEntity (
    @PrimaryKey val id: Int,
    val name: String,
    val timeType: String?,
    val color: Int?,
    val durationType: String?,
    val validationType: String?
)