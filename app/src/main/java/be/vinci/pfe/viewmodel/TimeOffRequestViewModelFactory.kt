package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import be.vinci.pfe.repository.LeaveAllocationRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.ProfileRepository

class TimeOffRequestViewModelFactory(
    private val leaveAllocationRepository: LeaveAllocationRepository,
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TimeOffRequestViewModel::class.java)) {
            return TimeOffRequestViewModel(
                leaveAllocationRepository,
                leaveRepository,
                profileRepository
            ) as T
        }
        throw IllegalArgumentException("Classe ViewModel inconnue : ${modelClass.name}")
    }
}