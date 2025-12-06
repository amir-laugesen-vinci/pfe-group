package be.vinci.pfe.ui.screens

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
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.CustomCalendar
import be.vinci.pfe.ui.components.TimeOffItem
import be.vinci.pfe.viewmodel.HomeViewModel
import org.threeten.bp.ZoneId // Nécessaire pour convertir les dates du calendrier

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    paddingValues: PaddingValues,
    navController: NavController,
    viewModel: HomeViewModel = viewModel()
) {
    val allocations by viewModel.allocations.collectAsState()
    val timeOffList by viewModel.timeOffs.collectAsState()

    val cardGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFC9372E),
            Color(0xFFFDFAF3) // Crème (Haut)
        )
    )

    var expanded by remember { mutableStateOf(false) }

    // MODIFICATION 1 : Sécurité anti-crash au démarrage
    // On utilise firstOrNull pour ne pas planter si la liste est vide au chargement
    var selectedAllocation by remember { mutableStateOf(allocations.firstOrNull()) }

    // Dès que les allocations arrivent (réseau), on met à jour la sélection par défaut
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

        // --- LA CARTE PRINCIPALE (TABLEAU DE BORD) ---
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
                // 1. TITRE
                Text(
                    text = "Mon solde de congés",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.DarkGray
                )

                // On n'affiche le contenu que si on a des données
                if (selectedAllocation != null) {
                    val currentAlloc = selectedAllocation!!

                    // 2. MENU DÉROULANT (SÉLECTEUR)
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

                    // 3. STATISTIQUES (GRILLE 2x2)
                    Column(
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Ligne Haut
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
                                value = "0", // Placeholder
                                valueColor = Color.Black
                            )
                        }
                    }
                } else {
                    // Loader si les données chargent
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
        }

        // MODIFICATION 2 : Connexion du Calendrier à la Navigation
        // [Image of Calendar UI Component]

        CustomCalendar(
            modifier = Modifier.fillMaxWidth(),
            onRangeSelected = { startDate, endDate ->
                // Conversion des dates (LocalDate -> Millisecondes)
                val startMillis = startDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                val endMillis = endDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()

                // Navigation vers le formulaire avec les deux dates
                navController.navigate("time-off-req-form/$startMillis/$endMillis")
            }
        )

        Spacer(modifier = Modifier.weight(1f))

        // --- BOUTON D'ACTION ---
        Button(
            onClick = {
                val todayMillis = System.currentTimeMillis()
                // MODIFICATION 3 : Envoi de 2 arguments (Start/End) même pour une demande simple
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

        Text(
            text = "Mes demandes récentes",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // LISTE DÉFILANTE
        Column {
            timeOffList.forEach { timeOff ->
                TimeOffItem(timeOff)
            }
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