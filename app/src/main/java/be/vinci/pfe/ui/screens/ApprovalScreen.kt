package be.vinci.pfe.ui.screens

import androidx.compose.foundation.BorderStroke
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
import be.vinci.pfe.ui.components.TimeOffToApproveItem
import be.vinci.pfe.viewmodel.TimeOffViewModel
import kotlinx.coroutines.launch
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vinci.pfe.ui.theme.LeaveTypeColors

// Couleurs des filtres
private val PendingColor = Color(255, 193, 7)
private val ApprovedColor = Color(46, 204, 113)
private val RefusedColor = Color(231, 76, 60)

private fun bestTextColor(bg: Color): Color =
    if ((0.299 * bg.red + 0.587 * bg.green + 0.114 * bg.blue) < 0.5) Color.White else Color.Black

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ApprovalScreen(
    navController: NavController,
    vm: TimeOffViewModel
) {
    val requests by vm.filteredTimeOffs.collectAsStateWithLifecycle()
    val leaveTypes by vm.leaveTypes.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    val coroutineScope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var editingLeave by remember { mutableStateOf<LeaveDto?>(null) }
    var newStartDate by remember { mutableStateOf("") }
    var newEndDate by remember { mutableStateOf("") }

    var searchQuery by remember { mutableStateOf("") }

    LaunchedEffect(Unit) { vm.initData() }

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

            // Row pour les filtres
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {

                FilterChip(
                    label = "Pending",
                    active = vm.selectedFilters.collectAsState().value.contains(TimeOffViewModel.LeaveFilter.PENDING),
                    color = PendingColor,
                    onClick = { vm.toggleFilter(TimeOffViewModel.LeaveFilter.PENDING) }
                )

                FilterChip(
                    label = "Approved",
                    active = vm.selectedFilters.collectAsState().value.contains(TimeOffViewModel.LeaveFilter.APPROVED),
                    color = ApprovedColor,
                    onClick = { vm.toggleFilter(TimeOffViewModel.LeaveFilter.APPROVED) }
                )

                FilterChip(
                    label = "Refused",
                    active = vm.selectedFilters.collectAsState().value.contains(TimeOffViewModel.LeaveFilter.REFUSED),
                    color = RefusedColor,
                    onClick = { vm.toggleFilter(TimeOffViewModel.LeaveFilter.REFUSED) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Liste des congés
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(
                    requests.filter {
                        if (searchQuery.isBlank()) true
                        else it.employeeName?.contains(searchQuery, ignoreCase = true) == true
                    }.sortedByDescending { it.dateFrom }
                ) { leave ->
                    TimeOffToApproveItem(
                        timeOff = leave,
                        typeColorMap = LeaveTypeColors.typeColorMap,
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

    // Dialog de modification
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
                ) { Text("Register") }
            },
            dismissButton = {
                TextButton(onClick = { editingLeave = null }) { Text("Cancel") }
            }
        )
    }
}

// Composable bouton de filtre
@Composable
private fun FilterChip(
    label: String,
    active: Boolean,
    color: Color,
    onClick: () -> Unit
) {
    val bg = if (active) color else color.copy(alpha = 0.12f)
    val textColor = if (active) bestTextColor(color) else bestTextColor(bg)

    Surface(
        shape = MaterialTheme.shapes.small,
        color = bg,
        border = BorderStroke(1.dp, color.copy(alpha = 0.4f)),
        modifier = Modifier.height(36.dp),
        onClick = onClick
    ) {
        Box(modifier = Modifier.padding(horizontal = 12.dp), contentAlignment = androidx.compose.ui.Alignment.Center) {
            Text(text = label, color = textColor)
        }
    }
}
