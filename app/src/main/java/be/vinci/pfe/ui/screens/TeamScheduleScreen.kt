package be.vinci.pfe.ui.screens

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.viewmodel.HomeViewModel
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamScheduleScreen(
    navController: NavController,
    viewModel: HomeViewModel
) {
    val schedules by viewModel.teamSchedules.collectAsState()

    // Charger les données au lancement
    LaunchedEffect(Unit) {
        viewModel.loadTeamSchedule()
    }

    // Configuration de la grille
    val startDate = remember { LocalDate.now().minusDays(2) } // Commence un peu avant aujourd'hui
    val daysToShow = 31 // Affiche 1 mois
    val dates = remember { List(daysToShow) { startDate.plusDays(it.toLong()) } }

    // État de scroll partagé pour synchroniser les colonnes
    val horizontalScrollState = rememberScrollState()

    val primaryRed = Color(0xFFC9372E)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Team Schedule", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        containerColor = Color(0xFFF4F6F8)
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {

            // Légende
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                LegendItem(Color(0xFF4CAF50), "Approved")
                LegendItem(Color(0xFFFF9800), "Pending")
                LegendItem(Color(0xFFF44336), "Refused")
            }

            // --- TABLEAU ---

            // 1. En-tête des Dates (Scrollable)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .background(Color.White)
            ) {
                // Espace vide au-dessus de la colonne Noms
                Box(modifier = Modifier.width(120.dp).fillMaxHeight().border(0.5.dp, Color.LightGray))

                // Liste des jours (Scroll synchronisé)
                Row(modifier = Modifier.horizontalScroll(horizontalScrollState)) {
                    dates.forEach { date ->
                        DateHeaderCell(date)
                    }
                }
            }

            Divider(color = Color.LightGray)

            // 2. Liste des Employés et leurs cases
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(schedules) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .background(Color.White),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Colonne Nom (Fixe)
                        Box(
                            modifier = Modifier
                                .width(120.dp)
                                .fillMaxHeight()
                                .border(0.5.dp, Color.LightGray)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Column {
                                Text(
                                    text = item.employee.name,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.employee.jobTitle ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.Gray,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Grille des Jours (Scroll synchronisé)
                        Row(modifier = Modifier.horizontalScroll(horizontalScrollState)) {
                            dates.forEach { date ->
                                // Chercher si congé ce jour-là
                                val leaveOnThisDay = item.leaves.find { leave ->
                                    val df = DateTimeFormatter.ofPattern("yyyy-MM-dd")
                                    try {
                                        val start = LocalDate.parse(leave.dateFrom?.take(10), df)
                                        val end = LocalDate.parse(leave.dateTo?.take(10), df)
                                        !date.isBefore(start) && !date.isAfter(end)
                                    } catch (e: Exception) { false }
                                }

                                DayCell(leave = leaveOnThisDay, date = date)
                            }
                        }
                    }
                    Divider(color = Color.LightGray, thickness = 0.5.dp)
                }
            }
        }
    }
}

// --- COMPOSANTS INTERNES ---

@Composable
fun DateHeaderCell(date: LocalDate) {
    val isToday = date == LocalDate.now()
    val isWeekend = date.dayOfWeek.value == 6 || date.dayOfWeek.value == 7

    Column(
        modifier = Modifier
            .width(45.dp)
            .fillMaxHeight()
            .background(if (isToday) Color(0xFFC9372E).copy(alpha = 0.1f) else if (isWeekend) Color(0xFFF5F5F5) else Color.Transparent)
            .border(0.5.dp, Color.LightGray.copy(alpha = 0.5f)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = date.format(DateTimeFormatter.ofPattern("EEE", Locale.ENGLISH)).uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = Color.Gray
        )
        Text(
            text = date.dayOfMonth.toString(),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
            color = if (isToday) Color(0xFFC9372E) else Color.Black
        )
    }
}

@Composable
fun DayCell(leave: LeaveDto?, date: LocalDate) {
    val isWeekend = date.dayOfWeek.value == 6 || date.dayOfWeek.value == 7

    val backgroundColor = when {
        leave == null -> if (isWeekend) Color(0xFFF5F5F5) else Color.Transparent
        leave.state == "APPROVED" -> Color(0xFF4CAF50)
        leave.state == "PENDING" -> Color(0xFFFF9800)
        leave.state == "REFUSED" -> Color(0xFFF44336)
        else -> Color.Gray
    }

    Box(
        modifier = Modifier
            .width(45.dp)
            .fillMaxHeight()
            .background(backgroundColor)
            .border(0.5.dp, Color.LightGray.copy(alpha = 0.2f))
    )
}

@Composable
fun LegendItem(color: Color, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(4.dp)).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
    }
}