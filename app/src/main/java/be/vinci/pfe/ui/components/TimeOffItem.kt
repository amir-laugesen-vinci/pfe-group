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
fun TimeOffItem(timeOff: LeaveDto) {
    // ... (Ton code de couleurs reste identique) ...
    val typeColor = when (timeOff.typeName) {
        "Congés Payés" -> Color(0xFF2196F3)
        "Maladie" -> Color(0xFFFF9800)
        "Télétravail" -> Color(0xFF4CAF50)
        "Récupération" -> Color(0xFF9C27B0)
        else -> Color.Gray
    }

    val statusColor = when (timeOff.state) {
        "APPROVED" -> Color(0xFF4CAF50)
        "PENDING" -> Color(0xFFFF9800)
        "REFUSED" -> Color(0xFFF44336)
        else -> Color.Gray
    }

    Card(
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(40.dp)
                    .background(typeColor, MaterialTheme.shapes.small)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timeOff.typeName.toString(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                // --- UTILISATION DE LA NOUVELLE FONCTION ---
                Text(
                    text = "${formatDateString(timeOff.dateFrom)} - ${formatDateString(timeOff.dateTo)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }
            Text(
                text = timeOff.state.toString(),
                color = statusColor,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

private fun formatDateString(dateString: String?): String {
    if (dateString.isNullOrEmpty()) return "Date inconnue"
    return try {
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = inputFormat.parse(dateString)

        val outputFormat = SimpleDateFormat("dd MMM", Locale.getDefault())
        outputFormat.format(date!!)
    } catch (e: Exception) {
        dateString
    }
}