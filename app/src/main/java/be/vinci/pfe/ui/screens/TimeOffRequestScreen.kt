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
import org.threeten.bp.ZoneId
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeOffRequestScreen(
    navController: NavController,
    dateMillis: Long?
) {
    val appBackgroundColor = Color(0xFFFDFAF3)
    // 1. Conversion de la date reçue (ou Aujourd'hui par défaut)
    val initialDate = remember(dateMillis) {
        try {
            if (dateMillis != null && dateMillis > 0) {
                Instant.ofEpochMilli(dateMillis).atZone(ZoneId.systemDefault()).toLocalDate()
            } else {
                LocalDate.now()
            }
        } catch (e: Exception) {
            LocalDate.now()
        }
    }

    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd/MM/yyyy", Locale.FRANCE) }

    // 2. États du formulaire
    var startDate by remember { mutableStateOf(initialDate) }
    var endDate by remember { mutableStateOf(initialDate) }

    var expanded by remember { mutableStateOf(false) }
    var selectedType by remember { mutableStateOf("Congés Payés") }
    val leaveTypes = listOf("Congés Payés", "Maladie", "Télétravail", "Récupération")

    var description by remember { mutableStateOf("") }

    // États pour les DatePickers
    var showStartDatePicker by remember { mutableStateOf(false) }
    var showEndDatePicker by remember { mutableStateOf(false) }

    val startDatePickerState = rememberDatePickerState(
        initialSelectedDateMillis = startDate.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
    )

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
                    value = startDate.format(dateFormatter),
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
                    value = endDate.format(dateFormatter),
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
                    println("Envoi de la demande : $selectedType du $startDate au $endDate")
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
        var tempSelectedDate by remember { mutableStateOf(startDate) }

        DatePickerDialog(
            onDismissRequest = { showStartDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = appBackgroundColor),
            confirmButton = {
                TextButton(
                    onClick = {
                        val selectedDate = tempSelectedDate

                        if (!selectedDate.isBefore(LocalDate.now())) {
                            startDate = selectedDate

                            // Ajuster endDate si nécessaire
                            if (endDate.isBefore(selectedDate)) {
                                endDate = selectedDate
                            }
                            showStartDatePicker = false
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showStartDatePicker = false }) {
                    Text("Annuler")
                }
            }
        ) {
            // 2. On remplace le DatePicker natif par VOTRE composant
            CustomCalendar(
                selectedDate = tempSelectedDate,
                onDateClick = { newDate ->
                    tempSelectedDate = newDate // On met à jour la variable temporaire
                }
            )
        }
    }

    if (showEndDatePicker) {
        // 1. Variable temporaire initialisée avec la date de fin actuelle
        var tempSelectedDate by remember { mutableStateOf(endDate) }

        DatePickerDialog(
            onDismissRequest = { showEndDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        // 2. Validation : On vérifie que la date choisie n'est pas avant la date de début
                        if (!tempSelectedDate.isBefore(startDate)) {
                            endDate = tempSelectedDate
                            showEndDatePicker = false
                        } else {
                            // Optionnel : Vous pourriez afficher un Toast ou mettre le texte en rouge ici
                        }
                    }
                ) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEndDatePicker = false }) {
                    Text("Annuler")
                }
            }
        ) {
            // 3. On remplace le DatePicker natif par VOTRE CustomCalendar
            CustomCalendar(
                selectedDate = tempSelectedDate,
                onDateClick = { newDate ->
                    tempSelectedDate = newDate
                }
            )
        }
    }
}