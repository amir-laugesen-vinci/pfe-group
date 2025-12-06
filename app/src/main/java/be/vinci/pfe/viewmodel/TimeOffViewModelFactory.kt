package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import be.vinci.pfe.repository.LeaveRepository

class TimeOffViewModelFactory(
    private val repository: LeaveRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(TimeOffViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return TimeOffViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}