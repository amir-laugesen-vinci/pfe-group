package be.vinci.pfe.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items // Import important pour les listes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.* // Nécessaire pour by, collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.TimeOffToApproveItem
import be.vinci.pfe.viewmodel.TimeOffViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApprovalScreen(
    navController: NavController,
    vm: TimeOffViewModel
) {
    // CORRECTION 1 : On collecte le StateFlow pour le transformer en Liste utilisable
    // "by" permet d'accéder directement à la valeur sans faire .value partout
    val requests by vm.timeOffs.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Approbation des congés") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            LazyColumn {
                // CORRECTION 2 : requests est maintenant une List<LeaveDto>, donc items() fonctionne
                items(requests) { req ->
                    TimeOffToApproveItem(
                        timeOff = req,
                        // CORRECTION 3 : On utilise 'req' (l'objet de la boucle).
                        // Vérifie si ton ViewModel attend un ID (Int) ou l'objet entier (LeaveDto).
                        // Vu ton repository précédent, c'est probablement l'ID :
                        onApprove = { vm.approveRequest(req.id) },
                        onReject = { vm.rejectRequest(req.id) }
                    )
                }
            }
        }
    }
}