package be.vinci.pfe.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity("subordinates")
data class SubordinateEntity(
    @PrimaryKey val employeeId: Int,
    val name: String,
    val jobTitle: String
)
