package be.vinci.pfe.db.entity

import androidx.room.Entity

@Entity("subordinates")
data class SubordinateEntity(
    val employeeId: Int,
    val name: String,
    val jobTitle: String
)
