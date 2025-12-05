package be.vinci.pfe.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import be.vinci.pfe.repository.ProfileRepository
import be.vinci.pfe.viewModel.HomeViewModel

class HomeViewModelFactory(
    private val profileRepository: ProfileRepository,
    private val employeeId: Int
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(HomeViewModel::class.java)) {
//          return HomeViewModel(profileRepository, employeeId) as T
            return HomeViewModel() as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}