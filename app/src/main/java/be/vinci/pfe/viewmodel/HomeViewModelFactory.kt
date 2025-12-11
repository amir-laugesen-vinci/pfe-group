package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import be.vinci.pfe.repository.LeaveAllocationRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.LeaveTypeRepository // <--- IMPORT
import be.vinci.pfe.repository.ProfileRepository

class HomeViewModelFactory(
    private val leaveRepository: LeaveRepository,
    private val profileRepository: ProfileRepository,
    private val leaveAllocationRepository: LeaveAllocationRepository,
    private val leaveTypeRepository: LeaveTypeRepository // <--- AJOUTÉ
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            return HomeViewModel(
                leaveRepository,
                profileRepository,
                leaveAllocationRepository,
                leaveTypeRepository // <--- PASSÉ AU CONSTRUCTEUR
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}