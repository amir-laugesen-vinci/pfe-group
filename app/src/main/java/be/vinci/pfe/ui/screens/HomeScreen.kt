package be.vinci.pfe.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.BlockedPeriod
import be.vinci.pfe.ui.components.CustomCalendar
import be.vinci.pfe.ui.components.TimeOffItem
import be.vinci.pfe.viewmodel.HomeViewModel
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import org.threeten.bp.ZoneId
import org.threeten.bp.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    paddingValues: PaddingValues,
    navController: NavController,
    viewModel: HomeViewModel
) {
    val allocations by viewModel.allocations.collectAsState()
    val rawTimeOffs by viewModel.timeOffs.collectAsState()

    // Etat pour stocker le congé cliqué et afficher la dialog
    var selectedLeaveDetail by remember { mutableStateOf<BlockedPeriod?>(null) }

    // 1. Transformation pour le CALENDRIER avec TOUS les détails
    val calendarPeriods = remember(rawTimeOffs) {
        val formatterWithTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val apiFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        fun parseDate(dateString: String?): LocalDate? {
            if (dateString.isNullOrEmpty()) return null
            return try {
                LocalDate.parse(dateString, apiFormatter)
            } catch (e: Exception) {
                try {
                    LocalDateTime.parse(dateString, formatterWithTime).toLocalDate()
                } catch (e2: Exception) { null }
            }
        }

        rawTimeOffs.mapNotNull { leave ->
            val start = parseDate(leave.dateFrom)
            val end = parseDate(leave.dateTo)

            if (start == null || end == null) return@mapNotNull null

            val colorInt = when (leave.state) {
                "APPROVED" -> Color(0xFF4CAF50).toArgb()
                "PENDING" -> Color(0xFFFF9800).toArgb()
                "REFUSED" -> Color(0xFFF44336).toArgb()
                else -> Color.Gray.toArgb()
            }

            // On remplit tout l'objet avec les infos du DTO
            BlockedPeriod(
                start = start,
                end = end,
                colorInt = colorInt,
                leaveId = leave.id,
                typeName = leave.typeName ?: "Leave",
                status = leave.state ?: "Unknown",
                description = leave.name
            )
        }
    }

    val cardGradient = Brush.verticalGradient(listOf(Color(0xFFC9372E), Color(0xFFFDFAF3)))
    var expanded by remember { mutableStateOf(false) }
    var selectedAllocation by remember { mutableStateOf(allocations.firstOrNull()) }

    LaunchedEffect(allocations) {
        if (selectedAllocation == null && allocations.isNotEmpty()) selectedAllocation = allocations.first()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // --- CARTE SOLDE ---
        Card(elevation = CardDefaults.cardElevation(4.dp), colors = CardDefaults.cardColors(Color.Transparent), shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
            Column(Modifier.fillMaxSize().background(cardGradient).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.SpaceBetween) {
                Text("My Time Off Balance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.DarkGray)
                if (selectedAllocation != null) {
                    val currentAlloc = selectedAllocation!!
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, Modifier.fillMaxWidth()) {
                        OutlinedTextField(currentAlloc.type, {}, readOnly = true, trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) }, modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp), colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(unfocusedBorderColor = MaterialTheme.colorScheme.primary, focusedBorderColor = MaterialTheme.colorScheme.primary))
                        ExposedDropdownMenu(expanded, { expanded = false }) {
                            allocations.forEach { allocation -> DropdownMenuItem({ Text(allocation.type) }, { selectedAllocation = allocation; expanded = false }) }
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            DataStatItem("Remaining", "${currentAlloc.remaining}", Color.Black)
                            DataStatItem("Total", "${currentAlloc.total}", Color.Black)
                        }
                        Divider(color = Color.LightGray, thickness = 0.5.dp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            DataStatItem("Used", "${currentAlloc.total - currentAlloc.remaining}", Color.Black)
                            DataStatItem("Pending", "0", Color.Black)
                        }
                    }
                } else { Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator(color = Color.White) } }
            }
        }

        // --- CALENDRIER ---
        CustomCalendar(
            modifier = Modifier.fillMaxWidth(),
            blockedPeriods = calendarPeriods,
            onRangeSelected = { startDate, endDate ->
                val startMillis = startDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val endMillis = endDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                navController.navigate("time-off-req-form/$startMillis/$endMillis")
            },
            onLeaveClick = { period -> selectedLeaveDetail = period }
        )

        // --- BOUTONS ---
        Button(onClick = { navController.navigate("time-off-req-form/${System.currentTimeMillis()}/${System.currentTimeMillis()}") }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(Color(0xFFC9372E))) { Text("New Request", fontSize = 18.sp, fontWeight = FontWeight.SemiBold) }
        Button(onClick = { navController.navigate("assign-time-off") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(Color(0xFFC9372E))) { Text("Assign Time Off") }
        Button(onClick = { navController.navigate("approval") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(Color(0xFFC9372E))) { Text("Approve Requests") }

        // --- LISTE ---
        Text("Recent Requests", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 8.dp))
        if (rawTimeOffs.isEmpty()) {
            Text("No recent requests.", color = Color.Gray, modifier = Modifier.padding(bottom = 32.dp))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rawTimeOffs.sortedByDescending { it.dateFrom }.forEach { TimeOffItem(it) }
            }
            Spacer(Modifier.height(80.dp))
        }
    }

    // ========================================================================
    // DIALOG DE DÉTAILS DU CONGÉ (Formatage ANGLAIS)
    // ========================================================================
    if (selectedLeaveDetail != null) {
        val leave = selectedLeaveDetail!!

        // CORRECTION : Locale.ENGLISH
        // Ex: "Monday, January 12, 2025"
        val displayFormatter = remember {
            DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH)
        }

        AlertDialog(
            onDismissRequest = { selectedLeaveDetail = null },
            icon = { Icon(Icons.Default.DateRange, contentDescription = null, tint = Color(leave.colorInt)) },
            title = {
                Text(text = leave.typeName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Statut (Traduction en Anglais)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Status: ", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = when(leave.status) {
                                "APPROVED" -> "Approved"
                                "PENDING" -> "Pending"
                                "REFUSED" -> "Refused"
                                else -> leave.status
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(leave.colorInt)
                        )
                    }

                    HorizontalDivider()

                    // Dates
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("From:", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                        Text(leave.start.format(displayFormatter), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)

                        Spacer(modifier = Modifier.height(4.dp))

                        Text("To:", style = MaterialTheme.typography.labelMedium, color = Color.Gray)
                        Text(leave.end.format(displayFormatter), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                    }

                    if (!leave.description.isNullOrEmpty() && leave.description != "null") {
                        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)), modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Reason: ${leave.description}",
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodyMedium,
                                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { selectedLeaveDetail = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun DataStatItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold, color = valueColor))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
    }
}