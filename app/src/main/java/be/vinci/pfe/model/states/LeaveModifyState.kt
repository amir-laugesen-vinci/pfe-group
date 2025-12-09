package be.vinci.pfe.model.states

import be.vinci.pfe.model.dto.LeaveDto

data class ModifyState(
    val currentLeave: LeaveDto? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isSuccess: Boolean = false,
    val initialStartDate: Long? = null,
    val initialEndDate: Long? = null
)