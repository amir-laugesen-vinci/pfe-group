package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.LeaveTypeRepository
import be.vinci.pfe.repository.ProfileRepository

class TimeOffViewModelFactory(
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository,
    private val leaveTypeRepository: LeaveTypeRepository
) : ViewModelProvider.Factory {

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TimeOffViewModel::class.java)) {
            return TimeOffViewModel(
                leaveRepository,
                profileRepository,
                leaveTypeRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
