package be.vinci.pfe.viewmodel

import android.os.Bundle
import androidx.lifecycle.AbstractSavedStateViewModelFactory
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.savedstate.SavedStateRegistryOwner
import be.vinci.pfe.repository.LeaveRepository

class ModifyLeaveViewModelFactory(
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
                leaveRepository = leaveRepository,
                savedStateHandle = handle
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}