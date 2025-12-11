package be.vinci.pfe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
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
    val appBackgroundColor = Color(0xFFFDFAF3)

    LaunchedEffect(Unit) {
        timeOffViewModel.initData()
    }

    val employees by timeOffViewModel.employees.collectAsState()
    val leaveTypes by timeOffViewModel.leaveTypes.collectAsState()
    val loading by timeOffViewModel.loading.collectAsState()
    val error by timeOffViewModel.error.collectAsState()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            timeOffViewModel.clearError()
        }
    }

    val today = LocalDate.now()
    val dateFormatter = DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE)

    // -------------------------------
    // Variables d'état
    // -------------------------------
    var startDate by remember { mutableStateOf(today) }
    var endDate by remember { mutableStateOf(today) }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    var description by remember { mutableStateOf("") }

    var expandedType by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf<LeaveTypeDto?>(null) }

    var expandedEmployee by remember { mutableStateOf(false) }
    var selectedEmployee by remember { mutableStateOf<SubordinateDto?>(null) }

    Scaffold(
        containerColor = appBackgroundColor,
        topBar = {
            TopAppBar(
                title = { Text("Assign Time Off") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = appBackgroundColor)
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
            // --- DROPDOWN TYPE ---
            ExposedDropdownMenuBox(
                expanded = expandedType,
                onExpandedChange = { expandedType = it }
            ) {
                OutlinedTextField(
                    value = selectedType?.name ?: "Time Off Type",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Time Off Type") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedType)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expandedType,
                    onDismissRequest = { expandedType = false },
                    modifier = Modifier.background(Color.White)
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

            // --- DROPDOWN EMPLOYEE ---
            ExposedDropdownMenuBox(
                expanded = expandedEmployee,
                onExpandedChange = { expandedEmployee = it }
            ) {
                OutlinedTextField(
                    value = selectedEmployee?.name ?: "Employee",
                    readOnly = true,
                    onValueChange = {},
                    label = { Text("Employee") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expandedEmployee)
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth().menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expandedEmployee,
                    onDismissRequest = { expandedEmployee = false },
                    modifier = Modifier.background(Color.White)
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
                            Icon(Icons.Filled.DateRange, contentDescription = "Select")
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = endDate.format(dateFormatter),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("End") },
                    trailingIcon = {
                        IconButton(onClick = { showEndDatePicker = true }) {
                            Icon(Icons.Filled.DateRange, contentDescription = "Select")
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            // --- DESCRIPTION ---
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Reasons") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = Color.White,
                    unfocusedContainerColor = Color.White
                )
            )

            Spacer(modifier = Modifier.weight(1f))

            // --- BOUTON ASSIGN ---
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
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
            ) {
                Text("Assign Time Off")
            }
        }
    }

    // -------------------------------
    // DATE PICKERS
    // -------------------------------
    if (showStartDatePicker) {
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = startDate
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = appBackgroundColor),
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        val newDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault()).toLocalDate()
                        startDate = newDate
                        if (endDate.isBefore(newDate)) endDate = newDate
                        showStartDatePicker = false
                    }
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(dpState)
        }
    }

    if (showEndDatePicker) {
        val dpState = rememberDatePickerState(
            initialSelectedDateMillis = endDate
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        )

        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = appBackgroundColor),
            confirmButton = {
                TextButton(onClick = {
                    dpState.selectedDateMillis?.let { millis ->
                        val newDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneId.systemDefault()).toLocalDate()
                        if (!newDate.isBefore(startDate)) {
                            endDate = newDate
                        }
                        showEndDatePicker = false
                    }
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(dpState)
        }
    }
}
