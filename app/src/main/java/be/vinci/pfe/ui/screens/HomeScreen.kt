package be.vinci.pfe.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import be.vinci.pfe.model.states.HomeState

@Composable
fun HomeScreen(
    state: HomeState
) {
    Column(
        modifier = Modifier.padding(24.dp)
    ) {
        Text(text = "Accueil")

        when {
            state.isLoading -> {
                Text("Chargement du profil...")
            }
            state.errorMessage != null -> {
                Text("Erreur : ${state.errorMessage}")
            }
            state.currentEmployee != null -> {
                val emp = state.currentEmployee
                Text("Bonjour ${emp.name}")
                Text("Email : ${emp.workEmail ?: "-"}")
                Text("Téléphone : ${emp.mobilePhone ?: "-"}")
            }
            else -> {
                Text("Aucun employé chargé")
            }
        }
    }
}
