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
import java.text.SimpleDateFormat
import java.util.Locale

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

    Card(
        elevation = CardDefaults.cardElevation(3.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            Row(verticalAlignment = Alignment.CenterVertically) {

                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(40.dp)
                        .background(typeColor)
                )

                Spacer(modifier = Modifier.width(16.dp))

                Column(modifier = Modifier.weight(1f)) {
                    timeOff.typeName?.let {
                        Text(
                            text = it,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = "${timeOff.dateFrom ?: "-"} - ${timeOff.dateTo ?: "-"}",
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "Par ${timeOff.employeeName ?: "—"}",
                        color = Color.DarkGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text(
                    text = statusText,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {

                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onApprove(timeOff.id) },
                    enabled = buttonsEnabled
                ) {
                    Text("Approve")
                }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onReject(timeOff.id) },
                    enabled = buttonsEnabled
                ) {
                    Text("Refuse")
                }
            }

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