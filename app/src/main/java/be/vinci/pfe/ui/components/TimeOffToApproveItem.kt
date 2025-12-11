package be.vinci.pfe.ui.components

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import be.vinci.pfe.db.entity.SyncStatus
import be.vinci.pfe.model.dto.LeaveDto

@Composable
fun TimeOffToApproveItem(
    timeOff: LeaveDto,
    typeColorMap: Map<String, Color>,
    onApprove: (Int) -> Unit,
    onReject: (Int) -> Unit,
    onEdit: (LeaveDto) -> Unit,
    buttonsEnabled: Boolean = true
) {
    val typeColor = typeColorMap[timeOff.typeName] ?: Color.Gray

    var statusText: String
    Log.d("mylog", "TIME OFF APPROVE ITEM RENDERED for ${timeOff.employeeName} ${timeOff.syncStatus}")
    if (timeOff.syncStatus != SyncStatus.SYNCED) {
        statusText = "Not Synced"
    } else {
        statusText = when (timeOff.state) {
            "confirm" -> "Pending"
            "validate1" -> "Partially approved"
            "validate" -> "Approved"
            "refuse" -> "Rejected"
            else -> { "Pending" }
        }
    }
    var statusColor = when (timeOff.state) {
        "confirm" -> Color(0xFFFF9800)
        "validate1" -> Color(0xFFFFC107)
        "validate" -> Color(0xFF4CAF50)
        "refuse" -> Color(0xFFF44336)
        else -> Color(0xFFFF9800)
    }
    if (timeOff.syncStatus != SyncStatus.SYNCED)
        statusColor = Color(0xFFFF9800)

    val canEditDates = timeOff.state == "confirm" && (timeOff.canApprove || timeOff.canRefuse)

    Card(
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {

            // Colored bar on the left
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(typeColor)
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(12.dp)
            ) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        // Type with light background and rounded corners
                        Text(
                            text = timeOff.typeName ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier
                                .background(
                                    color = typeColor.copy(alpha = 0.1f),
                                    shape = MaterialTheme.shapes.small
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "${timeOff.dateFrom ?: "-"} - ${timeOff.dateTo ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )

                        Text(
                            text = "By ${timeOff.employeeName ?: "—"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.DarkGray
                        )
                    }

                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val days = timeOff.numberOfDays ?: 0.0
                        val daysString = if (days % 1.0 == 0.0) days.toInt().toString() else days.toString()
                        Text(
                            text = "$daysString days",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = statusColor
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Approve / Reject buttons
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (timeOff.syncStatus != null && timeOff.syncStatus != SyncStatus.SYNCED) {
                        OutlinedButton(
                            onClick = { /* éventuellement rien, juste indicatif */ },
                            modifier = Modifier.weight(1f),
                            enabled = false, // désactivé si c'est juste informatif
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = Color.LightGray,
                                contentColor = Color.DarkGray
                            )
                        ) {
                            Text("Not synced")
                        }
                    } else {
                        if (timeOff.canApprove || timeOff.canValidate) {
                            Button(
                                onClick = { onApprove(timeOff.id) },
                                modifier = Modifier.weight(1f),
                                enabled = buttonsEnabled,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                            ) {
                                Text("Approve")
                            }
                        }
                        if (timeOff.canRefuse) {
                            OutlinedButton(
                                onClick = { onReject(timeOff.id) },
                                modifier = Modifier.weight(1f),
                                enabled = buttonsEnabled,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC9372E))
                            ) {
                                Text("Reject")
                            }
                        }
                    }

                }

                // Edit dates button
                if (canEditDates) {
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onEdit(timeOff) },
                        enabled = buttonsEnabled
                    ) {
                        Text("Modify the dates")
                    }
                }
            }
        }
    }
}
