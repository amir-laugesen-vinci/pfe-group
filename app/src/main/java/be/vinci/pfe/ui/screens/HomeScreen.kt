package be.vinci.pfe.ui.screens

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
    var selectedLeaveDetail by remember { mutableStateOf<BlockedPeriod?>(null) }

    val primaryRed = Color(0xFFC9372E)
    val softCream = Color(0xFFFDFAF3)
    val backgroundGray = Color(0xFFF4F6F8)

    val cardGradient = Brush.linearGradient(
        colors = listOf(primaryRed, Color(0xFFE57373))
    )

    val calendarPeriods = remember(rawTimeOffs) {
        val formatterWithTime = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        val apiFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        fun parseDate(dateString: String?): LocalDate? {
            if (dateString.isNullOrEmpty()) return null
            return try { LocalDate.parse(dateString, apiFormatter) }
            catch (e: Exception) { try { LocalDateTime.parse(dateString, formatterWithTime).toLocalDate() } catch (e2: Exception) { null } }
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
            BlockedPeriod(start, end, colorInt, leave.id, leave.typeName ?: "Leave", leave.state ?: "Unknown", leave.name)
        }
    }

    var expanded by remember { mutableStateOf(false) }
    var selectedAllocation by remember { mutableStateOf(allocations.firstOrNull()) }

    LaunchedEffect(allocations) {
        if (selectedAllocation == null && allocations.isNotEmpty()) selectedAllocation = allocations.first()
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
        Spacer(modifier = Modifier.height(16.dp))
        Card(
            elevation = CardDefaults.cardElevation(8.dp),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardGradient)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        "Time Off Balance",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.9f)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    if (selectedAllocation != null) {
                        val currentAlloc = selectedAllocation!!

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
                                    Icon(Icons.Default.DateRange, null, tint = Color.White)
                                },
                                modifier = Modifier.menuAnchor().fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                textStyle = LocalTextStyle.current.copy(fontWeight = FontWeight.Bold, color = Color.White),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = Color.White,
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.5f),
                                    focusedContainerColor = Color.White.copy(alpha = 0.1f),
                                    unfocusedContainerColor = Color.Transparent
                                )
                            )
                            ExposedDropdownMenu(expanded, { expanded = false }) {
                                allocations.forEach { allocation ->
                                    DropdownMenuItem(
                                        text = { Text(allocation.type) },
                                        onClick = { selectedAllocation = allocation; expanded = false }
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(vertical = 16.dp, horizontal = 8.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                DataStatItem("Remaining", "${currentAlloc.remaining}", primaryRed)
                                DataStatItem("Used", "${currentAlloc.total - currentAlloc.remaining}", Color.Gray)
                                DataStatItem("Total", "${currentAlloc.total}", Color.Black)
                            }
                        }
                    } else {
                        CircularProgressIndicator(color = Color.White)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = { navController.navigate("time-off-req-form/${System.currentTimeMillis()}/${System.currentTimeMillis()}") },
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = primaryRed),
                elevation = ButtonDefaults.buttonElevation(4.dp)
            ) {
                Icon(Icons.Default.DateRange, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("New Request", fontSize = 18.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { navController.navigate("assign-time-off") },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryRed),
                    border = androidx.compose.foundation.BorderStroke(1.dp, primaryRed.copy(alpha = 0.5f))
                ) {
                    Text("Assign", fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = { navController.navigate("approval") },
                    modifier = Modifier.weight(1f).height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = primaryRed),
                    border = androidx.compose.foundation.BorderStroke(1.dp, primaryRed.copy(alpha = 0.5f))
                ) {
                    Text("Approve", fontWeight = FontWeight.SemiBold)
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
                    navController.navigate("time-off-req-form/$startMillis/$endMillis")
                },
                onLeaveClick = { period -> selectedLeaveDetail = period }
            )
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

    if (selectedLeaveDetail != null) {
        val leave = selectedLeaveDetail!!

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
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.ExtraBold,
                color = valueColor
            )
        )
        Text(
            text = label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = Color.Gray
        )
    }
}