package be.vinci.pfe.ui.screens

import be.vinci.pfe.ui.components.CustomCalendar
import be.vinci.pfe.ui.components.TimeOffItem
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
import be.vinci.pfe.viewmodel.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var selectedAllocation by remember { mutableStateOf(allocations.first()) }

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

                // 2. MENU DÉROULANT (SÉLECTEUR)
                ExposedDropdownMenuBox(
                    expanded = expanded,
                    onExpandedChange = { expanded = !expanded },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = selectedAllocation.type,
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
                    // Ligne Haut : Restant & Total
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        DataStatItem(
                            label = "Restants",
                            value = "${selectedAllocation.remaining}",
                            valueColor = Color.Black // Vert
                        )
                        DataStatItem(
                            label = "Total",
                            value = "${selectedAllocation.total}",
                            valueColor = Color.Black
                        )
                    }

                    Divider(color = Color.LightGray, thickness = 0.5.dp)

                    val used = selectedAllocation.total - selectedAllocation.remaining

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
                            value = "0", // À connecter aux vraies données plus tard
                            valueColor = Color.Black // Orange
                        )
                    }
                }
            }
        }
        CustomCalendar(
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.weight(1f))

        // --- BOUTON D'ACTION ---
        Button(
            onClick = {
                val todayMillis = System.currentTimeMillis()
                navController.navigate("time-off-req-form/${todayMillis}")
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

        // Navigation vers l’écran ApprovalScreen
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
        // Navigation vers l’écran ApprovalScreen
        Button(
            onClick = { navController.navigate("My-History") },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
        ) {
            Text("Voir History", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        Text(
            text = "Mes demandes récentes",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(vertical = 8.dp)
        )

        // LISTE DÉFILANTE
        Column() {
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
fun formatDate(date: Date): String {
    return SimpleDateFormat("dd MMM", Locale.getDefault()).format(date)
}