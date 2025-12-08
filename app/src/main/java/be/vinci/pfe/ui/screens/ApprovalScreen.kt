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
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.ui.components.TimeOffToApproveItem
import be.vinci.pfe.viewmodel.TimeOffViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import java.text.SimpleDateFormat
import java.util.*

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

    var editingLeave by remember { mutableStateOf<LeaveDto?>(null) }
    var newStartDate by remember { mutableStateOf("") }
    var newEndDate by remember { mutableStateOf("") }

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

            LazyColumn {
                items(filteredRequests) { req ->
                    TimeOffToApproveItem(
                        timeOff = req,
                        buttonsEnabled = !loading,
                        onApprove = { id ->
                            coroutineScope.launch {
                                val ok = vm.approve(id)
                                if (!ok) snackbarHostState.showSnackbar("Échec de l’approbation")
                            }
                        },
                        onReject = { id ->
                            coroutineScope.launch {
                                val ok = vm.reject(id)
                                if (!ok) snackbarHostState.showSnackbar("Échec du refus")
                            }
                        },
                        onEdit = { leave ->
                            editingLeave = leave
                            newStartDate = leave.dateFrom ?: ""
                            newEndDate = leave.dateTo ?: ""
                        }
                    )
                }
            }
        }
    }

    if (editingLeave != null) {
        AlertDialog(
            onDismissRequest = { editingLeave = null },
            title = { Text("Modifier les dates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

                    OutlinedTextField(
                        value = newStartDate,
                        onValueChange = { newStartDate = it },
                        label = { Text("Date début (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newEndDate,
                        onValueChange = { newEndDate = it },
                        label = { Text("Date fin (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        coroutineScope.launch {
                            val ok = vm.updateDates(
                                leaveId = editingLeave!!.id,
                                newStart = newStartDate,
                                newEnd = newEndDate
                            )

                            if (!ok) {
                                snackbarHostState.showSnackbar("Échec de la modification")
                            }
                            editingLeave = null
                        }
                    }
                ) {
                    Text("Enregistrer")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingLeave = null }) {
                    Text("Annuler")
                }
            }
        )
    }
}
