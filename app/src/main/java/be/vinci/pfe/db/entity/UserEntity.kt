package be.vinci.pfe.db.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Représente un user Odoo stocké en local.
 * Miroir simplifié de res.users.
 */
@Entity(tableName = "user")
data class UserEntity(
    @PrimaryKey val id: Int,   // res.users.id
    val name: String,          // res.users.name
    val login: String,         // res.users.login
    val partnerId: Int?,       // res.users.partner_id[0]
    val employeeId: Int?       // res.users.employee_id[0]
)