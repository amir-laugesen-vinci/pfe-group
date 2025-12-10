package be.vinci.pfe.model

data class LeaveChange(
    val leaveId: Int,
    val oldState: String?,
    val newState: String?,
    val employeeName: String?,
    val typeName: String?
) {
    val isStatusChange: Boolean
        get() = oldState != null && newState != null && oldState != newState
}