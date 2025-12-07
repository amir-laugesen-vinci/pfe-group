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
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.TimeOffToApproveItem
import be.vinci.pfe.viewmodel.TimeOffViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApprovalScreen(
    navController: NavController,
    vm: TimeOffViewModel
) {

    val requests by vm.timeOffs.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var searchQuery by remember { mutableStateOf("") }
    val filteredRequests = remember(requests, searchQuery) {
        if (searchQuery.isBlank()) requests
        else requests.filter {
            it.employeeName?.contains(searchQuery, ignoreCase = true) == true
        }
    }

    LaunchedEffect(error) {
        error?.let { msg ->
            snackbarHostState.showSnackbar(msg, withDismissAction = true)
            vm.clearError()
        }
    }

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
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Rechercher un employé") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            if (filteredRequests.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    Text(
                        if (searchQuery.isBlank())
                            "Aucune demande de congé."
                        else
                            "Aucun employé trouvé pour \"$searchQuery\".",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            LazyColumn {
                items(filteredRequests) { req ->
                    TimeOffToApproveItem(
                        timeOff = req,
                        buttonsEnabled = !loading,
                        onApprove = { id ->
                            coroutineScope.launch {
                                val ok = try {
                                    vm.approve(id)
                                } catch (t: Throwable) {
                                    vm.clearError()
                                    false
                                }
                                if (!ok) {
                                    snackbarHostState.showSnackbar(
                                        "Impossible d'approuver la demande.",
                                        withDismissAction = true
                                    )
                                }
                            }
                        },
                        onReject = { id ->
                            coroutineScope.launch {
                                val ok = try {
                                    vm.reject(id)
                                } catch (t: Throwable) {
                                    vm.clearError()
                                    false
                                }
                                if (!ok) {
                                    snackbarHostState.showSnackbar(
                                        "Impossible de refuser la demande.",
                                        withDismissAction = true
                                    )
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}
