import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.CustomCalendar
import org.threeten.bp.Instant
import org.threeten.bp.LocalDate
import org.threeten.bp.ZoneId
import org.threeten.bp.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeOffRequestScreen(
    navController: NavController,
    startDate: Long?,
    endDate: Long?
) {
    val appBackgroundColor = Color(0xFFFDFAF3)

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

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE) }

    // 2. États du formulaire
    // On initialise avec les valeurs reçues de la navigation
    var currentStartDate by remember { mutableStateOf(initialDate) }
    var currentEndDate by remember { mutableStateOf(finalDate) }

    var expanded by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Congés Payés") }
    val leaveTypes = listOf("Congés Payés", "Maladie", "Télétravail", "Récupération")

    var description by remember { mutableStateOf("") }

    // États pour les DatePickers
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    // 3. Structure de Page
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Nouvelle demande") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Retour")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = appBackgroundColor
                )
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .padding(16.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {

            // Menu Déroulant (Type)
            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = selectedType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Type de congé") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    leaveTypes.forEach { type ->
                        DropdownMenuItem(
                            text = { Text(type) },
                            onClick = {
                                selectedType = type
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Dates avec icônes calendrier
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Date de début
                OutlinedTextField(
                    value = currentStartDate.format(dateFormatter),
                    onValueChange = {},
                    label = { Text("Début") },
                    readOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { showStartDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Sélectionner date de début"
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )

                // Date de fin
                OutlinedTextField(
                    value = currentEndDate.format(dateFormatter),
                    onValueChange = {},
                    label = { Text("Fin") },
                    readOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { showEndDatePicker = true }) {
                            Icon(
                                imageVector = Icons.Default.DateRange,
                                contentDescription = "Sélectionner date de fin"
                            )
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Description
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Motif") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Bouton d'action
            Button(
                onClick = {
                    // Logique d'envoi ici
                    println("Envoi : $selectedType du $currentStartDate au $currentEndDate")
                    navController.popBackStack()
                },
                modifier = Modifier.fillMaxWidth().height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
            ) {
                Text("Envoyer la demande")
            }
        }
    }

    // DatePicker pour la date de début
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
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) { Text("Annuler") }
            }
        ) {
            CustomCalendar(
                selectedDate = tempSelectedDate,
                onDateClick = { newDate -> tempSelectedDate = newDate }
            )
        }
    }

    // DatePicker pour la date de fin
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