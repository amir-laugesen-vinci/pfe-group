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

    // Est-ce qu'on est en mode "Demi-journée" ?
    var isHalfDayMode by remember { mutableStateOf(false) }
    // "am" (Matin) ou "pm" (Après-midi)
    var halfDayPeriod by remember { mutableStateOf("am") }
    // Raccourci pour accéder aux règles du type sélectionné
    val selectedTypeRules = uiState.selectedLeaveType

    LaunchedEffect(selectedTypeRules) {
        // Si le type ne supporte pas les demi-journées, on force le mode "Jour complet"
        if (selectedTypeRules?.durationType != "half_day" && selectedTypeRules?.durationType != "hour") {
            isHalfDayMode = false
        }
    }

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
                    val labelText = if (remainingDays > 0.0) {
                        "$displayText (Remains: $remainingDays d)"
                    } else {
                        displayText
                    }
                    OutlinedTextField(
                        value = labelText,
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
                                        allocation.leaveTypeName?.let {
                                            Text(text = it, style = MaterialTheme.typography.bodyLarge)
                                        }
                                        val balance = allocation.numberOfDays ?: 0.0

                                        if (balance > 0.0 || allocation.state == "has_allocation") {
                                            Text(
                                                text = "Balance: $balance days",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = if (balance > 0) Color.Green else Color.Red
                                            )
                                        }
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
                if (selectedTypeRules?.durationType == "half_day" || selectedTypeRules?.durationType == "hour") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Half Day ?",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Black
                        )
                        Switch(
                            checked = isHalfDayMode,
                            onCheckedChange = { isChecked ->
                                isHalfDayMode = isChecked
                                if (isChecked) {
                                    // En mode demi-journée, la fin = le début
                                    endDate = startDate
                                }
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFFC9372E))
                        )
                    }
                }

                // --- DATES ---
                if (isHalfDayMode) {
                    // MODE DEMI-JOURNÉE : 1 Date + Choix AM/PM
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // 1. La Date Unique
                        OutlinedTextField(
                            value = startDate.format(dateFormatter),
                            onValueChange = {},
                            label = { Text("Date") },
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

                        // 2. Le Sélecteur AM/PM
                        // Simple implémentation avec deux boutons ou un Dropdown
                        Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.SpaceEvenly) {
                            FilterChip(
                                selected = halfDayPeriod == "am",
                                onClick = { halfDayPeriod = "am" },
                                label = { Text("Morning") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFFE0E0))
                            )
                            FilterChip(
                                selected = halfDayPeriod == "pm",
                                onClick = { halfDayPeriod = "pm" },
                                label = { Text("Afternoon") },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFFE0E0))
                            )
                        }
                    }
                } else {
                    // MODE CLASSIQUE : Début + Fin (Votre code existant)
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
                            val daysRequested = if (isHalfDayMode) 0.5 else ChronoUnit.DAYS.between(startDate, endDate) + 1.0
                            val limit = allocation.numberOfDays ?: 0.0

                            // --- NOUVELLE LOGIQUE DE VALIDATION ---

                            // Cas 1 : Le solde est positif mais insuffisant (ex: Reste 2 jours, demande de 5) -> ON BLOQUE
                            if (limit > 0 && daysRequested > limit) {
                                localError = "Insufficient balance! Asking $daysRequested days, but only $limit left."
                            }

                            else {
                                localError = null

                                val finalStartDate = startDate
                                val finalEndDate = if (isHalfDayMode) startDate else endDate

                                viewModel.submitRequest(
                                    startDate = finalStartDate,
                                    endDate = finalEndDate,
                                    description = description,
                                    isHalfDay = isHalfDayMode,
                                    halfDayPeriod = halfDayPeriod
                                )
                            }
                        } else {
                            localError = "Please select a time off type."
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