package be.vinci.pfe.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import be.vinci.pfe.model.dto.EmployeeDto
import be.vinci.pfe.model.dto.LeaveTypeDto
import be.vinci.pfe.model.dto.SubordinateDto
import be.vinci.pfe.viewmodel.TimeOffViewModel
import kotlinx.coroutines.launch
import org.threeten.bp.Instant
import org.threeten.bp.LocalDate
import org.threeten.bp.ZoneId
import org.threeten.bp.format.DateTimeFormatter
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssignTimeOffScreen(
    navController: NavController,
    timeOffViewModel: TimeOffViewModel
) {
    LaunchedEffect(Unit) {
        timeOffViewModel.initData()
    }
    val employees by timeOffViewModel.employees.collectAsState()
    val leaveTypes by timeOffViewModel.leaveTypes.collectAsState()
    val loading by timeOffViewModel.loading.collectAsState()
    val error by timeOffViewModel.error.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // --- Affichage erreurs ---
    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            timeOffViewModel.clearError()
        }
    }


    val today = remember { LocalDate.now() }
    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE)
    }

    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today) }

    var expandedType by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf<LeaveTypeDto?>(null) }

    var expandedEmployee by remember { mutableStateOf(false) }
    var selectedEmployee by remember { mutableStateOf<SubordinateDto?>(null) }

    var description by remember { mutableStateOf("") }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val startDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = startDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Assign Time Off") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->

        if (loading) {
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // --- TYPES DE CONGÉS ---
            ExposedDropdownMenuBox(
                expanded = expandedType,
                onExpandedChange = { expandedType = it }
            ) {
                OutlinedTextField(
                    value = selectedType?.name ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Time Off type") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedType)
                    },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expandedType,
                    onDismissRequest = { expandedType = false }
                ) {
                    leaveTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type.name) },
                            onClick = {
                                selectedType = type
                                expandedType = false
                            }
                        )
                    }
                }
            }

            // --- EMPLOYÉS ---
            ExposedDropdownMenuBox(
                expanded = expandedEmployee,
                onExpandedChange = { expandedEmployee = it }
            ) {
                OutlinedTextField(
                    value = selectedEmployee?.name ?: "",
                    readOnly = true,
                    onValueChange = {},
                    label = { Text("Employee") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedEmployee)
                    },
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expandedEmployee,
                    onDismissRequest = { expandedEmployee = false }
                ) {
                    employees.forEach { emp ->
                        DropdownMenuItem(
                            text = { Text(emp.name) },
                            onClick = {
                                selectedEmployee = emp
                                expandedEmployee = false
                            }
                        )
                    }
                }
            }

            // --- DATES ---
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = startDate.format(dateFormatter),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Start") },
                    trailingIcon = {
                        IconButton(onClick = { showStartDatePicker = true }) {
                            Icon(Icons.Filled.DateRange, contentDescription = "Select a date")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = endDate.format(dateFormatter),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("End") },
                    trailingIcon = {
                        IconButton(onClick = { showEndDatePicker = true }) {
                            Icon(Icons.Filled.DateRange, contentDescription = "Select the date")
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // --- DESCRIPTION ---
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Reasons") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Spacer(modifier = Modifier.height(16.dp))

            // --- BOUTON ---
            Button(
                onClick = {
                    if (selectedEmployee == null || selectedType == null) return@Button

                    coroutineScope.launch {
                        val success = timeOffViewModel.assign(
                            employeeId = selectedEmployee!!.employeeId,
                            typeId = selectedType!!.id,
                            startDate = startDate.toString(),
                            endDate = endDate.toString(),
                            title = if (description.isBlank()) "Time Off" else description
                        )

                        if (success) {
                            navController.popBackStack()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Assign Time Off")
            }
        }
    }

    // --- DATE PICKERS ---
    if (showStartDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    startDatePickerState.selectedDateMillis?.let { millis ->
                        startDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault()).toLocalDate()
                        if (endDate.isBefore(startDate)) endDate = startDate
                        showStartDatePicker = false
                    }
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(startDatePickerState) }
    }

    if (showEndDatePicker) {
        val endPickerState = rememberDatePickerState(
            initialSelectedDateMillis = endDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        )
        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    endPickerState.selectedDateMillis?.let { millis ->
                        val d = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault()).toLocalDate()
                        if (!d.isBefore(startDate)) endDate = d
                        showEndDatePicker = false
                    }
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") }
            }
        ) { DatePicker(endPickerState) }
    }
}
