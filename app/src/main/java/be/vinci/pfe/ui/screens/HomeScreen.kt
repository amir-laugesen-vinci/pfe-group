package be.vinci.pfe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.outlined.Logout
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
import be.vinci.pfe.ui.components.EmptyAllocationContent
import be.vinci.pfe.ui.components.EmployeeSelector
import be.vinci.pfe.ui.components.TimeOffItem
import be.vinci.pfe.viewmodel.HomeViewModel
import org.threeten.bp.LocalDate
import org.threeten.bp.LocalDateTime
import org.threeten.bp.ZoneId
import org.threeten.bp.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.ui.platform.LocalContext
import be.vinci.pfe.PfeApplication
import be.vinci.pfe.model.enums.Role
import be.vinci.pfe.navigation.NavRoutes
import be.vinci.pfe.ui.theme.LeaveTypeColors
import be.vinci.pfe.worker.EmployeeLeavesPollingScheduler
import be.vinci.pfe.worker.ManagerRequestsPollingScheduler
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    paddingValues: PaddingValues,
    navController: NavController,
    viewModel: HomeViewModel
) {
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        viewModel.initData()
        EmployeeLeavesPollingScheduler.scheduleNext(context, delaySeconds = 10L)
        ManagerRequestsPollingScheduler.scheduleNext(context, delaySeconds = 10L)
    }
    val appContainer = (context.applicationContext as PfeApplication).appContainer
    val scope = rememberCoroutineScope()
    val allocations by viewModel.allocations.collectAsState()
    val rawTimeOffs by viewModel.timeOffs.collectAsState()
    val teamMembers by viewModel.teamMembers.collectAsState()
    val viewedEmployee by viewModel.viewedEmployee.collectAsState()

    // ⚡ On observe l'utilisateur pour connaître son rôle
    val currentUser by viewModel.currentUser.collectAsState()

    var selectedLeaveDetail by remember { mutableStateOf<BlockedPeriod?>(null) }

    val primaryRed = Color(0xFFC9372E)
    val backgroundGray = Color(0xFFF4F6F8)

    val cardGradient = Brush.verticalGradient(
        colors = listOf(primaryRed, Color(0xFFE57373))
    )
    val buttonGradient = Brush.horizontalGradient(
        colors = listOf(primaryRed, Color(0xFFE57373))
    )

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

            val typeColor = LeaveTypeColors.typeColorMap[leave.typeName] ?: Color.Gray
            BlockedPeriod(
                start, end, typeColor.toArgb(), leave.id,
                leave.typeName ?: "Leave",
                leave.state ?: "Unknown",
                leave.name
            )
        }
    }

    var expanded by remember { mutableStateOf(false) }
    var selectedAllocation by remember { mutableStateOf(allocations.firstOrNull()) }

    LaunchedEffect(allocations) {
        if (selectedAllocation != null) {
            // 1. On cherche l'équivalent dans la NOUVELLE liste (celle du nouvel employé)
            val newMatchingAllocation = allocations.find { it.type == selectedAllocation?.type }

            if (newMatchingAllocation != null) {
                // 2. Si on le trouve, on remplace l'ancien objet par le nouveau (avec les bons jours)
                selectedAllocation = newMatchingAllocation
            } else {
                // 3. Si ce type n'existe pas pour le nouvel employé, on prend le premier par défaut
                selectedAllocation = allocations.firstOrNull()
            }
        } else {
            // Cas initial ou liste vide
            selectedAllocation = allocations.firstOrNull()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundGray)
            .verticalScroll(rememberScrollState())
            .padding(top = paddingValues.calculateTopPadding())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 25.dp, end = 10.dp), // 👈 petit décalage depuis le haut et le bord droit
            horizontalArrangement = Arrangement.End
        ) {
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                IconButton(
                    onClick = {
                        scope.launch {
                            // viewModel.resetForLogout() si tu l'as
                            appContainer.authRepository.logout()
                            navController.navigate(NavRoutes.LOGIN) {
                                popUpTo(NavRoutes.HOME) { inclusive = true }
                            }
                        }
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Logout,
                        contentDescription = "Se déconnecter",
                        tint = Color(0xFFD32F2F) // rouge
                    )
                }
            }
        }
        if (teamMembers.isNotEmpty()) {
            EmployeeSelector(
                teamMembers = teamMembers,
                currentSelection = viewedEmployee,
                onEmployeeSelected = { employee ->
                    viewModel.switchCalendarTo(employee)
                }
            )
        }

        Card(
            elevation = CardDefaults.cardElevation(8.dp),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(modifier = Modifier.fillMaxWidth().background(cardGradient)) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val headerTitle = if (viewedEmployee == null) "Time Off Balance" else "${viewedEmployee!!.name}'s Balance"
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (allocations.isNotEmpty() && selectedAllocation != null) {
                        val currentAlloc = selectedAllocation!!
                        val commonColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.White,
                            unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                            focusedContainerColor = Color.White.copy(alpha = 0.1f),
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            disabledBorderColor = Color.White.copy(alpha = 0.5f),
                            disabledTextColor = Color.White
                        )
                        val commonTextStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold, color = Color.White)
                        val commonShape = RoundedCornerShape(16.dp)
                        if (allocations.size > 1) {
                            ExposedDropdownMenuBox(
                                expanded = expanded,
                                onExpandedChange = { expanded = !expanded },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                OutlinedTextField(
                                    value = currentAlloc.type,
                                    onValueChange = {},
                                    readOnly = true,
                                    trailingIcon = {
                                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded)
                                    },
                                    modifier = Modifier.menuAnchor().fillMaxWidth(),
                                    shape = commonShape,
                                    textStyle = commonTextStyle,
                                    colors = commonColors
                                )
                                ExposedDropdownMenu(
                                    expanded = expanded,
                                    onDismissRequest = { expanded = false }
                                ) {
                                    allocations.forEach { allocation ->
                                        DropdownMenuItem(
                                            text = { Text(allocation.type) },
                                            onClick = { selectedAllocation = allocation; expanded = false }
                                        )
                                    }
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = currentAlloc.type,
                                onValueChange = {},
                                readOnly = true,
                                enabled = false,
                                trailingIcon = null,
                                modifier = Modifier.fillMaxWidth(),
                                shape = commonShape,
                                textStyle = commonTextStyle,
                                colors = commonColors
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 16.dp, horizontal = 8.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                val usedDays = currentAlloc.total - currentAlloc.remaining
                                DataStatItem("Remaining", formatDays(currentAlloc.remaining), primaryRed)
                                DataStatItem("Used", formatDays(usedDays), Color.Gray)
                                DataStatItem("Total", formatDays(currentAlloc.total), Color.Black)
                            }
                        }
                    } else if (allocations.isEmpty()) {
                        EmptyAllocationContent(primaryRed = primaryRed)
                    } else {
                        EmptyAllocationContent(primaryRed = primaryRed)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // 2. Bouton Principal
            if (viewedEmployee == null) {
                // Mode "Moi" -> Faire une demande
                Button(
                    onClick = {
                        val today = System.currentTimeMillis()
                        navController.navigate("time-off-req-form/$today/$today")
                    },
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = primaryRed),
                    elevation = ButtonDefaults.buttonElevation(4.dp)
                ) {
                    Icon(Icons.Default.DateRange, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("New Request", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                }
            } else if(currentUser?.role != Role.LEAD){
                // Mode "Employé" -> Assigner (Gradient)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .background(buttonGradient, RoundedCornerShape(16.dp))
                ) {
                    Button(
                        onClick = { navController.navigate("assign-time-off") },
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        elevation = ButtonDefaults.buttonElevation(0.dp)
                    ) {
                        Icon(Icons.Default.DateRange, null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Assign to ${viewedEmployee!!.name}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                }

            }

            // 3. Boutons Secondaires
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Bouton Assign (Visible seulement si on est sur Moi ET Manager/RH)
                if (viewedEmployee == null) {
                    val role = currentUser?.role

                    // ⚡ CONDITION DE VISIBILITÉ
                    if (role == Role.MANAGER || role == Role.HR) {
                        OutlinedButton(
                            onClick = { navController.navigate("assign-time-off") },
                            modifier = Modifier.weight(1f).height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryRed),
                            border = androidx.compose.foundation.BorderStroke(1.dp, primaryRed.copy(alpha = 0.5f))
                        ) {
                            Text("Assign", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                // Bouton Approve
                 if(currentUser?.role != Role.EMPLOYEE){
                    OutlinedButton(
                        onClick = { navController.navigate("approval") },
                        modifier = Modifier.weight(1f).height(50.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryRed),
                        border = androidx.compose.foundation.BorderStroke(1.dp, primaryRed.copy(alpha = 0.5f))
                    ){if(currentUser?.role == Role.LEAD)
                        Text("My team requests", fontWeight = FontWeight.SemiBold)
                    else
                        Text("Approve", fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (teamMembers.isNotEmpty()) {
                OutlinedButton(
                    onClick = { navController.navigate("team_schedule") },
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.DarkGray),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color.LightGray)
                ) {
                    Icon(Icons.Default.Groups, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("View Team Schedule", fontWeight = FontWeight.Medium)
                }
            }
        }

        Card(
            elevation = CardDefaults.cardElevation(2.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            CustomCalendar(
                modifier = Modifier.fillMaxWidth().padding(8.dp),
                blockedPeriods = calendarPeriods,
                onRangeSelected = { startDate, endDate ->
                    val startMillis = startDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    val endMillis = endDate.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    if (viewedEmployee == null) {
                        navController.navigate("time-off-req-form/$startMillis/$endMillis")
                    } else {
                        navController.navigate("assign-time-off")
                    }
                },
                onLeaveClick = { period -> selectedLeaveDetail = period }
            )
        }

        Button(
            onClick = { navController.navigate("My-History") },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
        ) {
            Text("See History", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }

        Text("Recent Requests", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(vertical = 8.dp))
        if (rawTimeOffs.isEmpty()) {
            Text("No recent requests.", color = Color.Gray, modifier = Modifier.padding(bottom = 32.dp))
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rawTimeOffs.sortedByDescending { it.id }.forEach { leave ->
                    val typeColor = LeaveTypeColors.typeColorMap[leave.typeName] ?: Color(0xFFC9372E)
                    TimeOffItem(timeOff = leave, typeColorOverride = typeColor)
                }
            }
            Spacer(Modifier.height(80.dp))
        }
    }

    if (selectedLeaveDetail != null) {
        val leave = selectedLeaveDetail!!
        val displayFormatter = remember { DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy", Locale.ENGLISH) }

        AlertDialog(
            onDismissRequest = { selectedLeaveDetail = null },
            icon = { Icon(Icons.Default.DateRange, null, tint = LeaveTypeColors.typeColorMap[leave.typeName] ?: Color(0xFFC9372E)) },
            title = {
                Text(text = leave.typeName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Status: ", style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = when (leave.status) {
                                "validate" -> "Approved"
                                "validate1" -> "Partially approved"
                                "confirm" -> "Pending"
                                "refuse" -> "Refused"
                                else -> leave.status
                            },
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color(leave.colorInt)
                        )
                    }
                    HorizontalDivider()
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
                TextButton(onClick = { selectedLeaveDetail = null }) { Text("Close") }
            }
        )
    }
}

@Composable
fun DataStatItem(label: String, value: String, valueColor: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold, color = valueColor)
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.Gray
        )
    }
}

fun formatDays(value: Double): String {
    return if (value % 1.0 == 0.0) {
        value.toInt().toString()
    } else {
        value.toString()
    }
}