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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.CustomCalendar
import be.vinci.pfe.ui.components.TimeOffItem
import be.vinci.pfe.viewmodel.HomeViewModel
import org.threeten.bp.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    paddingValues: PaddingValues,
    navController: NavController,
    viewModel: HomeViewModel
) {
    // 1. Récupération des états depuis le ViewModel
    val allocations by viewModel.allocations.collectAsState()
    val rawTimeOffs by viewModel.timeOffs.collectAsState()

    // 2. Tri sécurisé directement dans la vue (si le ViewModel ne le fait pas déjà)
    // "remember" permet de ne refaire le tri que si la liste change, pas à chaque recomposition.
    val timeOffList = remember(rawTimeOffs) {
        rawTimeOffs.sortedByDescending { it.dateFrom }
    }
    Log.d("mylog", "Liste des congés : ${rawTimeOffs}")
    Log.d("mylog", "Liste des congés : ${allocations}")


    // Dégradé pour la carte
    val cardGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFC9372E),
            Color(0xFFFDFAF3)
        )
    )

    // État local pour le Menu
    var expanded by remember { mutableStateOf(false) }

    // État local pour l'allocation sélectionnée
    var selectedAllocation by remember { mutableStateOf(allocations.firstOrNull()) }

    // Mise à jour de l'allocation sélectionnée quand les données arrivent du réseau
    LaunchedEffect(allocations) {
        if (selectedAllocation == null && allocations.isNotEmpty()) {
            selectedAllocation = allocations.first()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF5F5F5))
            .verticalScroll(rememberScrollState()) // Rend l'écran défilant
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {

        Spacer(modifier = Modifier.height(16.dp))

        // --- SECTION 1 : LA CARTE PRINCIPALE (SOLDE) ---
        Card(
            elevation = CardDefaults.cardElevation(4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(cardGradient)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Titre
                Text(
                    text = "Mon solde de congés",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )

                if (selectedAllocation != null) {
                    val currentAlloc = selectedAllocation!!

                    // Dropdown Menu
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = currentAlloc.type,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(
                                unfocusedBorderColor = MaterialTheme.colorScheme.primary,
                                focusedBorderColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )

                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            allocations.forEach { allocation ->
                                DropdownMenuItem(
                                    text = { Text(allocation.type) },
                                    onClick = {
                                        selectedAllocation = allocation
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    // Statistiques (Grille)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DataStatItem(
                                label = "Restants",
                                value = "${currentAlloc.remaining}",
                                valueColor = Color.Black
                            )
                            DataStatItem(
                                label = "Total",
                                value = "${currentAlloc.total}",
                                valueColor = Color.Black
                            )
                        }

                        Divider(color = Color.LightGray, thickness = 0.5.dp)

                        val used = currentAlloc.total - currentAlloc.remaining
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            DataStatItem(
                                label = "Utilisés",
                                value = "$used",
                                valueColor = Color.Black
                            )
                            DataStatItem(
                                label = "En attente",
                                value = "0", // Placeholder ou à calculer
                                valueColor = Color.Black
                            )
                        }
                    }
                } else {
                    // Loader
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
        }

        // --- SECTION 2 : CALENDRIER ---
        CustomCalendar(
            modifier = Modifier.fillMaxWidth(),
            onRangeSelected = { startDate, endDate ->
                val startMillis = startDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val endMillis = endDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                navController.navigate("time-off-req-form/$startMillis/$endMillis")
            }
        )

        // Espace fixe au lieu de weight(1f) qui bug dans un ScrollView
        Spacer(modifier = Modifier.height(24.dp))

        // --- SECTION 3 : BOUTONS D'ACTION ---
        Button(
            onClick = {
                val todayMillis = System.currentTimeMillis()
                navController.navigate("time-off-req-form/${todayMillis}/${todayMillis}")
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
        ) {
            Text("Faire une demande", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
        }

        Button(
            onClick = { navController.navigate("assign-time-off") },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
        ) {
            Text("Assigner un congé", fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
        }

        Button(
            onClick = { navController.navigate("approval") },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
        ) {
            Text("Voir les approbations", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        // --- SECTION 4 : LISTE DES DEMANDES ---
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
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                timeOffList.forEach { timeOff ->
                    TimeOffItem(timeOff)
                }
            }
            // Marge de fin pour pouvoir scroller jusqu'au bout
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun DataStatItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall.copy(
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.Gray
        )
    }
}