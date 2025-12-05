package be.vinci.pfe.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.TimeOffModifyForm
import be.vinci.pfe.viewmodel.TimeOffModifyViewModel


@Composable
fun TimeOffModifyScreen(
    navController: NavController,
    viewModel: TimeOffModifyViewModel = viewModel()
){
    val type by viewModel.type
    val onCancelAction: () -> Unit = {
        navController.popBackStack() // Revenir à l'écran précédent (HistoryScreen)
    }
    val onSaveAction: () -> Unit = {
        viewModel.saveChanges()
        navController.popBackStack()
    }
    Scaffold(
        modifier = Modifier.fillMaxSize()
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {

            TimeOffModifyForm(
                viewModel = viewModel,
                onCancel = onCancelAction,
                onSave = onSaveAction
            )
        }
    }
}