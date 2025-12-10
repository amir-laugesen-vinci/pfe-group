package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.LeaveRepository
import be.vinci.pfe.repository.ProfileRepository

class HistoryViewModelFactory(
    private val authRepository: AuthRepository,
    private val timeOffRepository: LeaveRepository,
    private val profileRepository: ProfileRepository
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HistoryViewModel::class.java)) {
            // On injecte les deux repos dans le ViewModel
            return HistoryViewModel(authRepository, timeOffRepository, profileRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}