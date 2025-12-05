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
import be.vinci.pfe.model.dto.TimeOff
import be.vinci.pfe.model.dto.TimeOffStatus
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun TimeOffToApproveItem(
    timeOff: TimeOff,
    onApprove: (Int) -> Unit,
    onReject: (Int) -> Unit
) {

    val typeColor = when (timeOff.type) {
        "Congés Payés" -> Color(0xFF2196F3)
        "Maladie" -> Color(0xFFFF9800)
        "Télétravail" -> Color(0xFF4CAF50)
        "Récupération" -> Color(0xFF9C27B0)
        else -> Color.Gray
    }

    val statusColor = when (timeOff.status) {
        TimeOffStatus.APPROVED -> Color(0xFF4CAF50)
        TimeOffStatus.PENDING -> Color(0xFFFF9800)
        TimeOffStatus.REFUSED -> Color(0xFFF44336)
    }

    val formatter = SimpleDateFormat("dd MMM", Locale.getDefault())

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
                    Text(
                        text = timeOff.type,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = "${formatter.format(timeOff.startDate)} - ${formatter.format(timeOff.endDate)}",
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "Par ${timeOff.employee}",
                        color = Color.DarkGray,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Text(
                    text = when (timeOff.status) {
                        TimeOffStatus.APPROVED -> "Approuvé"
                        TimeOffStatus.PENDING -> "En attente"
                        TimeOffStatus.REFUSED -> "Refusé"
                    },
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onApprove(timeOff.id) }
                ) {
                    Text("Approuver")
                }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onReject(timeOff.id) }
                ) {
                    Text("Refuser")
                }
            }
        }
    }
}