package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import be.vinci.pfe.repository.AuthRepository
import be.vinci.pfe.repository.LeaveRepository

class HomeViewModelFactory(
    private val leaveRepository: LeaveRepository,
    private val authRepository: AuthRepository
) : ViewModelProvider.Factory {

    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
            // On passe les repositories au constructeur du ViewModel
            return HomeViewModel(leaveRepository, authRepository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}