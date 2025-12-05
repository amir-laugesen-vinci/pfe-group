package be.vinci.pfe.model.dto

data class TimeOffHistory(
    val id: Int,
    val type: String,
    val startDate: String,
    val endDate: String?,
    val status: TimeOffHistoryStatus,
    val askAt: String,
    val motif: String?
)

enum class TimeOffHistoryStatus {
    APPROVED,
    PENDING,
    REFUSED
}