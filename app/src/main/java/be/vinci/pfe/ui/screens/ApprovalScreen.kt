package be.vinci.pfe.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.model.dto.LeaveTypeDto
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
    val leaveTypes by vm.leaveTypes.collectAsStateWithLifecycle()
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

    // Génération dynamique des couleurs pour chaque type
    val typeColorMap = remember(leaveTypes) {
        val colors = listOf(
            Color(0xFF2196F3), Color(0xFFFF9800), Color(0xFF4CAF50), Color(0xFF9C27B0),
            Color(0xFFFF5722), Color(0xFF795548), Color(0xFFE91E63), Color(0xFF607D8B),
            Color(0xFF3F51B5), Color(0xFF00BCD4), Color(0xFF8BC34A), Color(0xFFFFEB3B),
            Color(0xFFFFC107), Color(0xFF673AB7), Color(0xFF009688), Color(0xFFE64A19),
            Color(0xFFCDDC39), Color(0xFF03A9F4)
        )
        leaveTypes.mapIndexed { index, type ->
            type.name to colors[index % colors.size]
        }.toMap()
    }

    LaunchedEffect(Unit) {
        vm.initData()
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
                title = { Text("Approval of Time Off") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFFDFAF3))
            )
        },
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        containerColor = Color(0xFFFDFAF3)
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
        ) {

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("Search an employee") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Spacer(modifier = Modifier.height(16.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(filteredRequests) { leave ->
                    TimeOffToApproveItem(
                        timeOff = leave,
                        typeColorMap = typeColorMap,
                        buttonsEnabled = !loading,
                        onApprove = { id ->
                            coroutineScope.launch {
                                val ok = vm.approve(id)
                                if (!ok) snackbarHostState.showSnackbar("Approval Failure")
                            }
                        },
                        onReject = { id ->
                            coroutineScope.launch {
                                val ok = vm.reject(id)
                                if (!ok) snackbarHostState.showSnackbar("Refusal Failure")
                            }
                        },
                        onEdit = {
                            editingLeave = it
                            newStartDate = it.dateFrom ?: ""
                            newEndDate = it.dateTo ?: ""
                        }
                    )
                }
            }
        }
    }

    // Dialog pour modification des dates
    if (editingLeave != null) {
        AlertDialog(
            onDismissRequest = { editingLeave = null },
            title = { Text("Modify the dates") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newStartDate,
                        onValueChange = { newStartDate = it },
                        label = { Text("Start date (YYYY-MM-DD)") },
                        modifier = Modifier.fillMaxWidth()
                    )

                    OutlinedTextField(
                        value = newEndDate,
                        onValueChange = { newEndDate = it },
                        label = { Text("End date (YYYY-MM-DD)") },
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
                            if (!ok) snackbarHostState.showSnackbar("Modification failure")
                            editingLeave = null
                        }
                    }
                ) {
                    Text("Register")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingLeave = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
