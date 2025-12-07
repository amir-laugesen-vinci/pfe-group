package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import be.vinci.pfe.AppContainer

class ViewModelFactory(private val appContainer: AppContainer) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TimeOffRequestViewModel::class.java)) {
            return TimeOffRequestViewModel(
                leaveAllocationRepository = appContainer.leaveAllocationRepository,
                leaveRepository = appContainer.leaveRepository,
                profileRepository = appContainer.profileRepository
            ) as T
        }

        throw IllegalArgumentException("Classe ViewModel inconnue : ${modelClass.name}")
    }
}