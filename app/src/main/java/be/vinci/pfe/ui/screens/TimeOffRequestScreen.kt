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
import be.vinci.pfe.ui.components.CustomCalendar
import be.vinci.pfe.viewmodel.TimeOffRequestViewModel
import org.threeten.bp.Instant
import org.threeten.bp.LocalDate
import org.threeten.bp.ZoneId
import org.threeten.bp.format.DateTimeFormatter
import org.threeten.bp.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeOffRequestScreen(
    navController: NavController,
    viewModel: TimeOffRequestViewModel,
    startDate: Long?,
    endDate: Long?
) {
    val uiState by viewModel.uiState.collectAsState()
    val appBackgroundColor = Color(0xFFFDFAF3)
    val initialDate = remember(startDate) {
        try {
            if (startDate != null && startDate > 0) {
                Instant.ofEpochMilli(startDate).atZone(ZoneId.systemDefault()).toLocalDate()
            } else {
                LocalDate.now()
            }
        } catch (e: Exception) {
            LocalDate.now()
        }
    }
    val finalDate = remember(endDate) {
        try {
            if (endDate != null && endDate > 0) {
                Instant.ofEpochMilli(endDate).atZone(ZoneId.systemDefault()).toLocalDate()
            } else {
                initialDate
            }
        } catch (e: Exception) {
            LocalDate.now()
        }
    }

    var startDate by remember { mutableStateOf(initialDate) }
    var endDate by remember { mutableStateOf(finalDate) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE) }

    var description by remember { mutableStateOf("") }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    var localError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = appBackgroundColor,
        topBar = {
            TopAppBar(
                title = { Text("New Request") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = appBackgroundColor)
            )
        }
    ) { paddingValues ->

        if (uiState.isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(paddingValues)
                    .padding(16.dp)
                    .fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {

                // --- SÉLECTEUR DE TYPE (Basé sur les Allocations) ---
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = it }
                ) {
                    val displayText = uiState.selectedAllocation?.leaveTypeName ?: "Time Off Type"
                    val remainingDays = uiState.selectedAllocation?.numberOfDays ?: 0.0

                    OutlinedTextField(
                        value = "$displayText (Remains: $remainingDays d)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Time Off Type") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = Color.White,
                            unfocusedContainerColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth().menuAnchor()
                    )

                    ExposedDropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false },
                        modifier = Modifier.background(Color.White)
                    ) {
                        uiState.leaveAllocations.forEach { allocation ->
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        allocation.leaveTypeName?.let { Text(text = it, style = MaterialTheme.typography.bodyLarge) }
                                        Text(text = "Balance: ${allocation.numberOfDays} days", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                    }
                                },
                                onClick = {
                                    viewModel.onAllocationSelected(allocation)
                                    expanded = false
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
                        label = { Text("Start") },
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { showStartDatePicker = true }) {
                                Icon(Icons.Default.DateRange, contentDescription = null)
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
                        label = { Text("End") },
                        readOnly = true,
                        trailingIcon = {
                            IconButton(onClick = { showEndDatePicker = true }) {
                                Icon(Icons.Default.DateRange, contentDescription = null)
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
                    label = { Text("Reason (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.White,
                        unfocusedContainerColor = Color.White
                    )
                )

                // --- MESSAGES D'ERREUR ---
                if (localError != null) {
                    Text(
                        text = localError!!,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (uiState.error != null) {
                    Text(
                        text = "Erreur serveur : ${uiState.error}",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                Spacer(modifier = Modifier.weight(1f))

                // --- BOUTON D'ACTION ---
                Button(
                    onClick = {
                        val allocation = uiState.selectedAllocation
                        if (allocation != null) {
                            val daysRequested = ChronoUnit.DAYS.between(startDate, endDate) + 1
                            val limit = allocation.numberOfDays ?: 0.0
                            if (daysRequested > limit) {
                                localError = "Insufficient balance ! You are asking $daysRequested days but you only have ${allocation.numberOfDays}."
                            } else {
                                localError = null
                                viewModel.submitRequest(startDate, endDate, description)
                                // navController.popBackStack()
                            }
                        } else {
                            localError = "PLease select a time off type."
                        }
                    },
                    enabled = uiState.selectedAllocation != null,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
                ) {
                    Text("Send request")
                }
                LaunchedEffect(uiState.isSuccess) {
                    if (uiState.isSuccess) {
                        navController.popBackStack()
                    }
                }
            }
        }
    }

    // --- POPUPS CALENDRIER ---
    if (showStartDatePicker) {
        var tempDate by remember { mutableStateOf(startDate) }

        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = appBackgroundColor),
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedDate = tempDate
                        // Validation
                        if (!selectedDate.isBefore(LocalDate.now())) {
                            startDate = selectedDate // MISE À JOUR DE LA VRAIE VARIABLE

                            // Ajustement automatique de la date de fin si incohérente
                            if (endDate.isBefore(selectedDate)) {
                                endDate = selectedDate
                            }
                            showStartDatePicker = false
                        }
                    }
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showStartDatePicker = false }) { Text("Annuler") } }
        ) {
            CustomCalendar(
                selectedDate = tempDate,
                onRangeSelected = { newDate, _ ->
                    tempDate = newDate // On met à jour la variable temporaire
                }
            )
        }
    }

    // --- POPUP FIN ---
    if (showEndDatePicker) {
        var tempDate by remember { mutableStateOf(endDate) }

        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = appBackgroundColor),
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!tempDate.isBefore(startDate)) {
                            endDate = tempDate // MISE À JOUR DE LA VRAIE VARIABLE
                            showEndDatePicker = false
                        }
                    }
                ) { Text("OK") }
            },
            dismissButton = { TextButton(onClick = { showEndDatePicker = false }) { Text("Annuler") } }
        ) {
            CustomCalendar(
                selectedDate = tempDate,
                onRangeSelected = { newDate, _ ->
                    tempDate = newDate // On met à jour la variable temporaire
                }
            )
        }
    }
}