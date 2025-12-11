package be.vinci.pfe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import be.vinci.pfe.model.dto.LeaveDto

@Composable
fun TimeOffToApproveItem(
    timeOff: LeaveDto,
    onApprove: (Int) -> Unit,
    onReject: (Int) -> Unit,
    onEdit: (LeaveDto) -> Unit,
    buttonsEnabled: Boolean = true
) {
    val typeColor = when (timeOff.typeName) {
        "Congés Payés" -> Color(0xFF2196F3)
        "Maladie" -> Color(0xFFFF9800)
        "Télétravail" -> Color(0xFF4CAF50)
        "Récupération" -> Color(0xFF9C27B0)
        else -> Color.Gray
    }

    val statusText = when (timeOff.state) {
        "confirm" -> "En attente"
        "validate1" -> "Approuvé partiellement"
        "validate" -> "Approuvé"
        "refuse" -> "Refusé"
        else -> "En attente"
    }

    val statusColor = when (timeOff.state) {
        "confirm" -> Color(0xFFFF9800)
        "validate1" -> Color(0xFFFFC107)
        "validate" -> Color(0xFF4CAF50)
        "refuse" -> Color(0xFFF44336)
        else -> Color(0xFFFF9800)
    }

    val canEditDates = timeOff.state == "confirm" && (timeOff.canApprove || timeOff.canRefuse)

    Card(
        elevation = CardDefaults.cardElevation(4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {

            // Barre colorée à gauche
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(typeColor)
            )

            Column(modifier = Modifier
                .weight(1f)
                .padding(12.dp)) {

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        // Type avec fond clair et coins arrondis
                        Text(
                            text = timeOff.typeName ?: "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier
                                .background(color = typeColor.copy(alpha = 0.1f), shape = MaterialTheme.shapes.small)
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "${timeOff.dateFrom ?: "-"} - ${timeOff.dateTo ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Gray
                        )

                        Text(
                            text = "Par ${timeOff.employeeName ?: "—"}",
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
                            text = "$daysString j.",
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

                // Boutons Approve / Refuse
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            Text("Refuse")
                        }
                    }
                }

                // Bouton modifier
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
