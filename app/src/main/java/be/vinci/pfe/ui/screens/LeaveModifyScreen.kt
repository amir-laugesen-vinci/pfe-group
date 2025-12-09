package be.vinci.pfe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import be.vinci.pfe.viewmodel.ModifyLeaveViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.material3.SelectableDates
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.unit.sp
import be.vinci.pfe.ui.components.getStatusLabel

// Couleurs personnalisées basées sur tes images
val LightBackground = Color(0xFFF5F5F5)
val LightSurface = Color.White
val LightCard = Color(0xFFFAFAFA)
val AccentBlue = Color(0xFF2196F3)
val AccentGreen = Color(0xFF4CAF50)
val ErrorRed = Color(0xFFEF5350)
val TextPrimary = Color(0xFF212121)
val TextSecondary = Color(0xFF757575)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveModifyScreen(
    navController: NavController,
    viewModel: ModifyLeaveViewModel
){
    val uiState by viewModel.uiState.collectAsState()

    // --- ETATS LOCAUX ---
    var selectedStartDate by remember { mutableStateOf<Long?>(null) }
    var selectedEndDate by remember { mutableStateOf<Long?>(null) }
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }

    // Référence "Aujourd'hui Minuit UTC" pour bloquer le passé
    val todayMillis = remember {
        LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }

    LaunchedEffect(uiState.initialStartDate, uiState.initialEndDate) {
        if (uiState.initialStartDate != null && uiState.initialEndDate != null) {
            selectedStartDate = uiState.initialStartDate
            selectedEndDate = uiState.initialEndDate
        }
    }

    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) navController.popBackStack()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(
                    "Modifier la demande",
                    color = TextPrimary,
                    fontWeight = FontWeight.Bold
                )  },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Annuler",tint = TextPrimary)
                    }
                },
                actions = {
                    val isFormValid = selectedStartDate != null && selectedEndDate != null && (selectedStartDate!! <= selectedEndDate!!)
                    val hasChanged = selectedStartDate != uiState.initialStartDate || selectedEndDate != uiState.initialEndDate

                    Button(
                        onClick = { viewModel.saveNewDates(selectedStartDate, selectedEndDate) },
                        enabled = !uiState.isLoading && isFormValid && hasChanged,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AccentGreen,
                            disabledContainerColor = Color(0xFFE0E0E0)
                        ),
                        modifier = Modifier.padding(end = 8.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Enregistrer", fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = LightSurface
                )
            )
        }
    ) { paddingValues ->
        Box(modifier = Modifier.padding(paddingValues).fillMaxSize().background(LightBackground)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(24.dp) // Espacement entre les 3 blocs
            ) {
                if (uiState.error != null) {
                    ErrorMessage(uiState.error!!)
                }

                uiState.currentLeave?.let { leave ->
                    LeaveRecapCard(
                        type = leave.typeName ?: "Type inconnu",
                        status = getStatusLabel(leave.state),
                        duration = leave.numberOfDays ?: 0.0,
                        name = leave.name
                    )
                }

                if (uiState.initialStartDate != null && uiState.initialEndDate != null) {
                    OldDatesSection(
                        startMillis = uiState.initialStartDate!!,
                        endMillis = uiState.initialEndDate!!
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Nouvelle période", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = TextPrimary)

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        // Date début
                        NewDateSelector(
                            label = "Date de début",
                            dateMillis = selectedStartDate,
                            icon = Icons.Default.CalendarMonth,
                            onClick = { showStartPicker = true }
                        )
                        // Date fin
                        NewDateSelector(
                            label = "Date de fin",
                            dateMillis = selectedEndDate,
                            icon = Icons.Default.EditCalendar,
                            onClick = { showEndPicker = true }
                        )
                    }
                    if (selectedStartDate != null && selectedEndDate != null) {
                        DurationChip(selectedStartDate!!, selectedEndDate!!)
                    }
                }
            }

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.3f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = AccentBlue)
                }
            }
        }
    }

    if (showStartPicker) {
        MyDatePickerDialog(
            initialDate = selectedStartDate,
            onDateSelected = { newDate ->
                selectedStartDate = newDate
                if (
                    selectedEndDate != null &&
                    newDate != null &&
                    newDate > selectedEndDate!!
                    ){
                    selectedEndDate = null
                }
            },
            onDismiss = { showStartPicker = false },
            validator = { it >= todayMillis },
            title = "Nouvelle date de début"
        )
    }
    if (showEndPicker) {
        MyDatePickerDialog(
            initialDate = selectedEndDate,
            onDateSelected = { newDate -> selectedEndDate = newDate },
            onDismiss = { showEndPicker = false },
            validator = { it >= (selectedStartDate ?: todayMillis) },
            title = "Nouvelle date de fin"
        )
    }
}

// ==========================================
// COMPOSANTS UI MODULAIRES
// ==========================================

@Composable
fun ErrorMessage(message: String) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = Color(0xFFFFEBEE)
        ),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("⚠️", style = MaterialTheme.typography.titleLarge)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = message,
                color = ErrorRed,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun LeaveRecapCard(type: String, status: String, duration: Double, name: String?) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = LightSurface)
    ) {
        Column {
            // Header avec gradient
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(AccentBlue, Color(0xFF64B5F6))
                        )
                    )
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = type,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = Color.White.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = status,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            // Body avec durée et nom
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFFFAFAFA))
                    .padding(20.dp)
            ) {
                // Nom du congé si présent
                if (!name.isNullOrBlank()) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Durée
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "${duration.toInt()}",
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                        color = AccentBlue
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "jour${if (duration > 1) "s" else ""}",
                        style = MaterialTheme.typography.titleMedium,
                        color = TextSecondary,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun OldDatesSection(startMillis: Long, endMillis: Long) {
    val formatter = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.FRENCH)
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "Période actuelle",
                style = MaterialTheme.typography.labelLarge,
                color = TextSecondary,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.dp.value.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    color = AccentBlue.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier
                            .size(36.dp)
                            .padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                val startStr = Instant.ofEpochMilli(startMillis).atZone(ZoneId.of("UTC")).format(formatter)
                val endStr = Instant.ofEpochMilli(endMillis).atZone(ZoneId.of("UTC")).format(formatter)
                Text(
                    text = "${startStr} → ${endStr}",
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun NewDateSelector(
    label: String,
    dateMillis: Long?,
    icon: ImageVector,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        colors = CardDefaults.cardColors(
            containerColor = if (dateMillis != null) AccentBlue.copy(alpha = 0.08f) else LightSurface
        ),
        shape = RoundedCornerShape(12.dp),
        elevation = CardDefaults.cardElevation(if (dateMillis != null) 2.dp else 1.dp),
        border = CardDefaults.outlinedCardBorder().copy(
            width = if (dateMillis != null) 2.dp else 1.dp,
            brush = androidx.compose.ui.graphics.SolidColor(
                if (dateMillis != null) AccentBlue.copy(alpha = 0.3f) else Color(0xFFE0E0E0)
            )
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = if (dateMillis != null) AccentBlue.copy(alpha = 0.15f) else Color(0xFFF5F5F5),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(
                    icon,
                    contentDescription = null,
                    tint = if (dateMillis != null) AccentBlue else TextSecondary,
                    modifier = Modifier
                        .size(40.dp)
                        .padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(4.dp))
                val dateText = if (dateMillis != null) {
                    Instant.ofEpochMilli(dateMillis)
                        .atZone(ZoneId.of("UTC"))
                        .format(DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.FRENCH))
                } else {
                    "Sélectionner une date"
                }
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (dateMillis != null) TextPrimary else TextSecondary
                )
            }
        }
    }
}

@Composable
fun DurationChip(startMillis: Long, endMillis: Long) {
    val days = ((endMillis - startMillis) / (1000 * 60 * 60 * 24)) + 1

    Surface(
        color = AccentGreen.copy(alpha = 0.15f),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Surface(
                color = AccentGreen.copy(alpha = 0.2f),
                shape = RoundedCornerShape(8.dp)
            ) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = AccentGreen,
                    modifier = Modifier
                        .size(32.dp)
                        .padding(6.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "Durée : $days jour${if(days > 1) "s" else ""}",
                style = MaterialTheme.typography.titleMedium,
                color = AccentGreen,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDatePickerDialog(
    initialDate: Long?,
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit,
    validator: (Long) -> Boolean,
    title: String
) {
    // Création du state avec validation des dates
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate,
        selectableDates = object : SelectableDates {
            // Bloque les dates qui ne passent pas le validator
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return validator(utcTimeMillis)
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    onDateSelected(datePickerState.selectedDateMillis)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue)
            ) {
                Text("Valider", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Annuler", color = TextSecondary, fontWeight = FontWeight.Medium)
            }
        },
        colors = DatePickerDefaults.colors(containerColor = LightSurface)
    ) {
        DatePicker(
            state = datePickerState,
            title = {
                Text(
                    title,
                    modifier = Modifier.padding(16.dp),
                    fontWeight = FontWeight.Bold
                )
            },
            showModeToggle = false,
            colors = DatePickerDefaults.colors(
                selectedDayContainerColor = AccentBlue,
                todayContentColor = AccentBlue,
                todayDateBorderColor = AccentBlue
            )
        )
    }
}


