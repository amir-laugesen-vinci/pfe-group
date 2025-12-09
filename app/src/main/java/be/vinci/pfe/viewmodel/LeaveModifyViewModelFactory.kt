package be.vinci.pfe.viewmodel

import android.os.Bundle
import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.savedstate.SavedStateRegistryOwner
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.ProfileRepository

class ModifyLeaveViewModelFactory(
    private val profileRepository: ProfileRepository,
    private val authRepository: AuthRepository,
    owner: SavedStateRegistryOwner,
    private val leaveRepository: LeaveRepository,
    defaultArgs: Bundle? = null
) : AbstractSavedStateViewModelFactory(owner, defaultArgs) {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(
        key: String,
        modelClass: Class<T>,
        handle: SavedStateHandle
    ): T {
        if (modelClass.isAssignableFrom(ModifyLeaveViewModel::class.java)) {
            return ModifyLeaveViewModel(
                authRepository = authRepository,
                profileRepository = profileRepository,
                leaveRepository = leaveRepository,
                savedStateHandle = handle
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}