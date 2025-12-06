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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import be.vinci.pfe.MainActivity
import be.vinci.pfe.model.dto.LeaveAllocationDto
import be.vinci.pfe.ui.components.CustomCalendar
import be.vinci.pfe.ui.findActivity
import be.vinci.pfe.viewmodel.TimeOffRequestViewModel
import be.vinci.pfe.viewmodel.ViewModelFactory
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
    dateMillis: Long?,
    viewModel: TimeOffRequestViewModel = viewModel(
        factory = ViewModelFactory(
            (LocalContext.current.findActivity() as MainActivity).appContainer
        )
    ),
    startDate: Long?,
    endDate: Long?
) {
    // 1. Observation de l'état (Données réelles)
    val uiState by viewModel.uiState.collectAsState()
    val appBackgroundColor = Color(0xFFFDFAF3)
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE) }
    // 1. Conversion de la date reçue (ou Aujourd'hui par défaut)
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
                LocalDate.now() // Si pas de date de fin reçue, on met aujourd'hui
            }
        } catch (e: Exception) {
            LocalDate.now()
        }
    }

    var startDate by remember { mutableStateOf(initialDate) }
    var endDate by remember { mutableStateOf(initialDate) }
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE) }

    // 2. États du formulaire
    // On initialise avec les valeurs reçues de la navigation
    var currentStartDate by remember { mutableStateOf(initialDate) }
    var currentEndDate by remember { mutableStateOf(finalDate) }

    var expanded by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Congés Payés") }
    val leaveTypes = listOf("Congés Payés", "Maladie", "Télétravail", "Récupération")

    var description by remember { mutableStateOf("") }
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }
    var expanded by remember { mutableStateOf(false) }

    // Gestion des erreurs locales (ex: solde insuffisant)
    var localError by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = appBackgroundColor,
        topBar = {
            TopAppBar(
                title = { Text("Nouvelle demande") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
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
                    val displayText = uiState.selectedAllocation?.leaveTypeName ?: "Sélectionner un type"
                    val remainingDays = uiState.selectedAllocation?.numberOfDays ?: 0.0

                    OutlinedTextField(
                        value = "$displayText (Reste: $remainingDays j)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Type de congé") },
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
                                        Text(text = "Solde: ${allocation.numberOfDays} jours", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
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
                        label = { Text("Début") },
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
                        label = { Text("Fin") },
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
                    label = { Text("Motif (facultatif)") },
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
                            // Calcul simple de la durée (Jours ouvrés non pris en compte ici, approximation)
                            val daysRequested = ChronoUnit.DAYS.between(startDate, endDate) + 1
                            val limit = allocation.numberOfDays ?: 0.0
                            if (daysRequested > limit) {
                                localError = "Solde insuffisant ! Vous demandez $daysRequested jours mais il ne vous en reste que ${allocation.numberOfDays}."
                            } else {
                                localError = null
                                viewModel.submitRequest(startDate, endDate, description)
                                navController.popBackStack() // Retour après envoi
                            }
                        } else {
                            localError = "Veuillez sélectionner un type de congé."
                        }
                    },
                    enabled = uiState.selectedAllocation != null,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
                ) {
                    Text("Envoyer la demande")
                }
            }
        }
    }

    // --- POPUPS CALENDRIER ---
    // (Le code des DatePicker reste identique à votre version précédente, il est juste masqué ici pour la clarté)
    if (showStartDatePicker) {
        var tempSelectedDate by remember { mutableStateOf(currentStartDate) }

        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = appBackgroundColor),
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!tempSelectedDate.isBefore(LocalDate.now())) {
                            currentStartDate = tempSelectedDate
                            if (currentEndDate.isBefore(tempSelectedDate)) {
                                currentEndDate = tempSelectedDate
                            }
                            showStartDatePicker = false
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = { TextButton(onClick = { showStartDatePicker = false }) { Text("Annuler") } }
        ) {
            CustomCalendar(selectedDate = tempSelectedDate, onDateClick = { tempSelectedDate = it })
        }
    }

    if (showEndDatePicker) {
        var tempSelectedDate by remember { mutableStateOf(currentEndDate) }

        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = appBackgroundColor),
            confirmButton = {
                TextButton(
                    onClick = {
                        if (!tempSelectedDate.isBefore(currentStartDate)) {
                            currentEndDate = tempSelectedDate
                            showEndDatePicker = false
                        }
                    }
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) { Text("Annuler") }
            }
        ) {
            CustomCalendar(
                selectedDate = tempSelectedDate,
                onDateClick = { newDate -> tempSelectedDate = newDate }
            )
        }
    }
}