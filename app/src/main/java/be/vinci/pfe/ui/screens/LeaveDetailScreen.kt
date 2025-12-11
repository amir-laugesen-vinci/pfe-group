package be.vinci.pfe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import be.vinci.pfe.model.dto.LeaveDto
import be.vinci.pfe.viewmodel.TimeOffViewModel
import kotlinx.coroutines.launch
import org.threeten.bp.LocalDate
import org.threeten.bp.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaveDetailScreen(
    navController: NavController,
    vm: TimeOffViewModel,
    leaveId: Int
) {
    val timeOffs by vm.timeOffs.collectAsStateWithLifecycle()
    val loading by vm.loading.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    // 🔹 IMPORTANT : charger types / employees / leaves pour que approve() fonctionne
    LaunchedEffect(Unit) {
        vm.initData()
    }

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            vm.clearError()
        }
    }

    val leave: LeaveDto? = remember(timeOffs, leaveId) {
        timeOffs.firstOrNull { it.id == leaveId }
    }

    val headerGradient = Brush.verticalGradient(
        listOf(
            Color(0xFFC9372E),
            Color(0xFFFFA59A)
        )
    )
    val bgColor = Color(0xFFFDFAF3)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Leave details") },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White
                ),
                modifier = Modifier.background(headerGradient)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = bgColor
    ) { paddingValues ->

        // Cas où on charge encore et qu’on n’a pas le congé
        if (loading && leave == null) {
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        // Cas où l’ID reçu ne correspond à rien en local
        if (leave == null) {
            Box(
                modifier = Modifier
                    .padding(paddingValues)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Leave not found",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.Gray
                )
            }
            return@Scaffold
        }

        // -----------------------------------
        // MAPPING STATUT & DATES
        // -----------------------------------
        val statusColor = when (leave.state) {
            "validate" -> Color(0xFF4CAF50)
            "validate1" -> Color(0xFF2196F3)
            "confirm" -> Color(0xFFFF9800)
            "refuse" -> Color(0xFFF44336)
            else -> Color.Gray
        }

        val statusLabel = when (leave.state) {
            "validate" -> "Approved"
            "validate1" -> "Approved (L1)"
            "confirm" -> "Pending"
            "refuse" -> "Refused"
            else -> leave.state ?: "Unknown"
        }

        val apiFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.ENGLISH)
        val displayFormatter = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH)

        fun parseDate(value: String?): String {
            if (value.isNullOrBlank()) return "Unknown"
            return try {
                val clean = value.take(10) // pour "yyyy-MM-dd HH:mm:ss"
                val date = LocalDate.parse(clean, apiFormatter)
                date.format(displayFormatter)
            } catch (_: Exception) {
                value
            }
        }

        // -----------------------------------
        // CONTENU
        // -----------------------------------
        Column(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // CARTE PRINCIPALE
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                elevation = CardDefaults.cardElevation(8.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {

                    Text(
                        text = leave.typeName ?: "Time Off",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )

                    // Titre / raison du congé (name)
                    leave.name?.takeIf { it.isNotBlank() }?.let { reason ->
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.DarkGray
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // Statut + employé
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .background(
                                    color = statusColor.copy(alpha = 0.1f),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = statusLabel,
                                color = statusColor,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                        }

                        leave.employeeName?.takeIf { it.isNotBlank() }?.let { name ->
                            Text(
                                text = "• $name",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.Gray
                            )
                        }
                    }

                    Divider(modifier = Modifier.padding(vertical = 8.dp))

                    // Dates
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "From",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.Gray
                        )
                        Text(
                            text = parseDate(leave.dateFrom),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )

                        Spacer(Modifier.height(4.dp))

                        Text(
                            text = "To",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.Gray
                        )
                        Text(
                            text = parseDate(leave.dateTo),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    // Raison rappelée en bloc si tu veux la mettre à part
                    leave.name?.takeIf { it.isNotBlank() }?.let { reason ->
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "Reason",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.Gray
                        )
                        Text(
                            text = reason,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // ACTIONS
            Text(
                text = "Actions",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // APPROVE
                Button(
                    onClick = {
                        coroutineScope.launch {
                            val ok = vm.approve(leave.id)
                            if (!ok) {
                                snackbarHostState.showSnackbar("Approval failure")
                            } else {
                                navController.popBackStack()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = !loading && leave.state == "confirm",
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF4CAF50),
                        contentColor = Color.White
                    )
                ) {
                    Text("Approve")
                }

                // REJECT
                OutlinedButton(
                    onClick = {
                        coroutineScope.launch {
                            val ok = vm.reject(leave.id)
                            if (!ok) {
                                snackbarHostState.showSnackbar("Refusal failure")
                            } else {
                                navController.popBackStack()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    enabled = !loading && leave.state == "confirm",
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFFF44336)
                    )
                ) {
                    Text("Reject")
                }
            }
        }
    }
}
