package be.vinci.pfe.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.TimeOffItem
import be.vinci.pfe.viewmodel.TimeOffViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApprovalScreen(
    navController: NavController,
    vm: TimeOffViewModel = viewModel()
) {
    val requests = vm.timeOffs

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
                items(requests) { req ->
                    TimeOffItem(
                        timeOff = req,
                        onApprove = { vm.approveRequest(it) },
                        onReject = { vm.rejectRequest(it) }
                    )
                }
            }
        }
    }
}
