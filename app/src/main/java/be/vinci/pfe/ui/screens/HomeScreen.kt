package be.vinci.pfe.ui.screens

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    paddingValues: PaddingValues,
    navController: NavController,
    viewModel: HomeViewModel
) {
    // 1. Récupération des états
    val allocations by viewModel.allocations.collectAsState()
    val rawTimeOffs by viewModel.timeOffs.collectAsState()

    // LOG DE DEBUG : Vérifie si les données arrivent
    LaunchedEffect(rawTimeOffs) {
        Log.d("mylog", "HomeScreen: Liste reçue du ViewModel: ${rawTimeOffs.size} éléments")
        rawTimeOffs.forEach { Log.d("mylog", " - Congé: ${it.typeName} ${it.dateFrom}") }
    }

    // 2. Tri pour la LISTE (en bas)
    val timeOffList = remember(rawTimeOffs) {
        rawTimeOffs.sortedByDescending { it.dateFrom }
    }

    // --- BLOC CRITIQUE CORRIGÉ : Utilisation de fonctions qui retournent directement la valeur (val) ---
    val calendarPeriods = remember(rawTimeOffs) {
        val formatterWithTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val apiFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")

        fun parseDate(dateString: String?): LocalDate? {
            if (dateString.isNullOrEmpty()) return null
            return try {
                // Tente le format standard yyyy-MM-dd
                LocalDate.parse(dateString, apiFormatter)
            } catch (e: Exception) {
                // Si échec, tente le format yyyy-MM-dd HH:mm:ss
                try {
                    LocalDateTime.parse(dateString, formatterWithTime).toLocalDate()
                } catch (e2: Exception) {
                    null
                }
            }
        }

        rawTimeOffs.mapNotNull { leave ->
            val start = parseDate(leave.dateFrom)
            val end = parseDate(leave.dateTo)

            if (start == null || end == null) {
                // Si le parsing échoue pour une raison quelconque, on ignore ce congé
                Log.e("HomeScreen", "Échec du parsing de date pour : ${leave.dateFrom}")
                return@mapNotNull null
            }

            // Récupération et conversion de la couleur
            val colorInt = when (leave.state) {
                "APPROVED" -> Color(0xFF4CAF50).toArgb()
                "PENDING" -> Color(0xFFFF9800).toArgb()
                "REFUSED" -> Color(0xFFF44336).toArgb()
                else -> Color.Gray.toArgb()
            }

            // Création du BlockedPeriod avec la couleur
            BlockedPeriod(start, end, colorInt)
        }
    }
    // --- FIN DU BLOC CRITIQUE CORRIGÉ ---


    // Dégradé pour la carte
    val cardGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFC9372E), Color(0xFFFDFAF3))
    )

    var expanded by remember { mutableStateOf(false) }
    var selectedAllocation by remember { mutableStateOf(allocations.firstOrNull()) }

    LaunchedEffect(allocations) {
        if (selectedAllocation == null && allocations.isNotEmpty()) {
            selectedAllocation = allocations.first()
        }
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

        // --- SECTION 1 : CARTE SOLDE ---
        Card(
            elevation = CardDefaults.cardElevation(4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f)
        ) {
            Column(
                modifier = Modifier.fillMaxSize().background(cardGradient).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Mon solde de congés", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.DarkGray)

                if (selectedAllocation != null) {
                    val currentAlloc = selectedAllocation!!
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = currentAlloc.type, onValueChange = {}, readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.menuAnchor().fillMaxWidth(), shape = RoundedCornerShape(12.dp),
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(unfocusedBorderColor = MaterialTheme.colorScheme.primary, focusedBorderColor = MaterialTheme.colorScheme.primary)
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            allocations.forEach { allocation ->
                                DropdownMenuItem(text = { Text(allocation.type) }, onClick = { selectedAllocation = allocation; expanded = false })
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            DataStatItem("Restants", "${currentAlloc.remaining}", Color.Black)
                            DataStatItem("Total", "${currentAlloc.total}", Color.Black)
                        }
                        Divider(color = Color.LightGray, thickness = 0.5.dp)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                            DataStatItem("Utilisés", "${currentAlloc.total - currentAlloc.remaining}", Color.Black)
                            DataStatItem("En attente", "0", Color.Black)
                        }
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
        }

        // --- SECTION 2 : CALENDRIER ---
        CustomCalendar(
            modifier = Modifier.fillMaxWidth(),
            blockedPeriods = calendarPeriods, // Les congés colorés sur le calendrier
            onRangeSelected = { startDate, endDate ->
                val startMillis = startDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val endMillis = endDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                navController.navigate("time-off-req-form/$startMillis/$endMillis")
            }
        )

        // --- SECTION 3 : BOUTONS ---
        Button(onClick = {
            val todayMillis = System.currentTimeMillis()
            navController.navigate("time-off-req-form/${todayMillis}/${todayMillis}")
        }, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(16.dp), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))) {
            Text("Faire une demande", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }

        // Boutons supplémentaires (Assigner / Approbation)
        Button(onClick = { navController.navigate("assign-time-off") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))) {
            Text("Assigner un congé")
        }
        Button(onClick = { navController.navigate("approval") }, modifier = Modifier.fillMaxWidth(), colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))) {
            Text("Voir les approbations")
        }


        // --- SECTION 4 : LA LISTE DES DEMANDES (C'est ici que ça manquait peut-être) ---
        Text(
            text = "Mes demandes récentes",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        if (timeOffList.isEmpty()) {
            Text(
                text = "Aucune demande récente.",
                color = Color.Gray,
                modifier = Modifier.padding(bottom = 32.dp)
            )
        } else {
            // Affichage de la liste
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                timeOffList.forEach { timeOff ->
                    TimeOffItem(timeOff)
                }
            }
            // Marge pour scroller
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun DataStatItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold, color = valueColor))
        Text(text = label, style = MaterialTheme.typography.bodyMedium, color = Color.Gray)
    }
}