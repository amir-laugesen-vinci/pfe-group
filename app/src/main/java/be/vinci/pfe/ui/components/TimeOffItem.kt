package be.vinci.pfe.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import be.vinci.pfe.model.dto.TimeOff
import be.vinci.pfe.model.dto.TimeOffStatus
import be.vinci.pfe.ui.screens.formatDate

@Composable
fun TimeOffItem(timeOff: TimeOff) {
    val typeColor = when (timeOff.type) {
        "Congés Payés" -> Color(0xFF2196F3) // Bleu
        "Maladie" -> Color(0xFFFF9800)       // Orange
        "Télétravail" -> Color(0xFF4CAF50)   // Vert
        "Récupération" -> Color(0xFF9C27B0)  // Violet
        else -> Color.Gray
    }

    val statusColor = when (timeOff.status) {
        TimeOffStatus.APPROVED -> Color(0xFF4CAF50)
        TimeOffStatus.PENDING -> Color(0xFFFF9800)
        TimeOffStatus.REFUSED -> Color(0xFFF44336)
    }
    Card(
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(modifier = Modifier.width(4.dp).height(40.dp).background(typeColor, MaterialTheme.shapes.small))
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(timeOff.type, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("${formatDate(timeOff.startDate)} - ${formatDate(timeOff.endDate)}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
            }
            Text(if(timeOff.status == TimeOffStatus.APPROVED) "Approuvé" else if(timeOff.status == TimeOffStatus.PENDING) "En attente" else "Refusé", color = statusColor, fontWeight = FontWeight.Bold)
        }
    }
}