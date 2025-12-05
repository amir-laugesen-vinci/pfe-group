package be.vinci.pfe.model.dto

import java.util.*

data class TimeOff(
    val id: Int,
    val type: String,
    val startDate: Date,
    val endDate: Date,
    val status: TimeOffStatus,
    val duration: String,
    val employee: String?
)

enum class TimeOffStatus {
    APPROVED,
    PENDING,
    REFUSED
}