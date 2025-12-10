package be.vinci.pfe.model.states

import be.vinci.pfe.model.dto.LeaveDto

data class HistoryState(
    val timeOffs: List<LeaveDto> = emptyList(),
    val filteredTimeOffs: List<LeaveDto> = emptyList(),
    val selectedFilter: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
    val isRefreshing: Boolean = false,

    // for popup
    val editingLeave: LeaveDto? = null,
    val modStartDate: Long? = null,
    val modEndDate: Long? = null,
    val isModLoading: Boolean = false,
    val modError: String? = null,
    val isModSuccess: Boolean = false
)