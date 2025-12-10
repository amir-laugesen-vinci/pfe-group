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
    val isSynced = timeOff.id != 0

    // 1. Couleur du TYPE de congé (Ajout des clés anglaises courantes)
    val typeColor = Color(0xFFC9372E)
    // 2. Couleur du STATUT (Basé sur les clés techniques Odoo)
    val statusColor = if (!isSynced) {
        Color(0xFF607D8B) // Gris Bleuté pour "Non synchro"
    } else {
        when (timeOff.state) {
            "validate" -> Color(0xFF4CAF50)   // Vert (Validé)
            "validate1" -> Color(0xFF2196F3)  // Bleu (Validé niveau 1)
            "confirm" -> Color(0xFFFF9800)    // Orange (En attente)
            "refuse" -> Color(0xFFF44336)     // Rouge (Refusé)
            else -> Color.Gray
        }
    }

    // 3. Texte du statut (Conversion technique -> Lisible)
    val statusText = when (timeOff.state) {
        "validate" -> "Approved"
        "validate1" -> "Approved (L1)"
        "confirm" -> "Pending"
        "refuse" -> "Refused"
        else -> timeOff.state.toString()
    }

    Card(
        elevation = CardDefaults.cardElevation(2.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {

            // Barre latérale colorée (Indicateur visuel du type)
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(40.dp)
                    .background(typeColor, MaterialTheme.shapes.small)
            )

            Spacer(modifier = Modifier.width(16.dp))

            // Informations principales
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = timeOff.typeName ?: "Unknown Type",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                // Affichage des dates formatées
                Text(
                    text = "${formatDateString(timeOff.dateFrom)} - ${formatDateString(timeOff.dateTo)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray
                )
            }

            // Statut à droite
            Text(
                text = statusText,
                color = statusColor,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

// Fonction utilitaire pour formater la date proprement
private fun formatDateString(dateString: String?): String {
    if (dateString.isNullOrEmpty()) return "Unknown"
    return try {
        // Odoo envoie souvent yyyy-MM-dd HH:mm:ss, on prend juste les 10 premiers chars pour la date
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val date = inputFormat.parse(dateString.take(10))

        // Format de sortie : "12 Dec"
        val outputFormat = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
        outputFormat.format(date!!)
    } catch (e: Exception) {
        dateString // Si erreur, on affiche la chaine brute
    }
}