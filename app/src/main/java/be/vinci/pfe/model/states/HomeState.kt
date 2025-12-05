package be.vinci.pfe.model.states

import be.vinci.pfe.model.dto.EmployeeDto

data class HomeState(
    val isLoading: Boolean = true,
    val currentEmployee: EmployeeDto? = null,
    val errorMessage: String? = null
)