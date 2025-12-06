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
    onReject: (Int) -> Unit
) {

    // 1. Gestion des couleurs selon le type
    val typeColor = when (timeOff.typeName) {
        "Congés Payés" -> Color(0xFF2196F3) // Bleu
        "Maladie" -> Color(0xFFFF9800)       // Orange
        "Télétravail" -> Color(0xFF4CAF50)   // Vert
        "Récupération" -> Color(0xFF9C27B0)  // Violet
        else -> Color.Gray
    }

    // 2. Gestion des couleurs selon le statut
    val statusColor = when (timeOff.state) {
        "APPROVED" -> Color(0xFF4CAF50)
        "PENDING" -> Color(0xFFFF9800)
        "REFUSED" -> Color(0xFFF44336)
        else -> Color.Gray
    }

    Card(
        elevation = CardDefaults.cardElevation(3.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            // --- LIGNE DU HAUT (Infos) ---
            Row(verticalAlignment = Alignment.CenterVertically) {

                // Barre de couleur latérale
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(40.dp)
                        .background(typeColor, MaterialTheme.shapes.small)
                )

                Spacer(modifier = Modifier.width(16.dp))

                // Textes (Type, Dates, Nom)
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = timeOff.typeName ?: "Type inconnu",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    // CORRECTION : Appel de la fonction helper pour formater les dates
                    Text(
                        text = "${formatDateForDisplay(timeOff.dateFrom)} - ${formatDateForDisplay(timeOff.dateTo)}",
                        color = Color.Gray,
                        style = MaterialTheme.typography.bodySmall
                    )

                    Text(
                        text = "Par ${timeOff.employeeName ?: "Employé inconnu"}",
                        color = Color.DarkGray,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                // Statut (à droite)
                Text(
                    text = timeOff.state ?: "",
                    color = statusColor,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // --- LIGNE DU BAS (Boutons) ---
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    modifier = Modifier.weight(1f),
                    onClick = { onApprove(timeOff.id) },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
                ) {
                    Text("Approuver")
                }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    onClick = { onReject(timeOff.id) },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFF44336))
                ) {
                    Text("Refuser")
                }
            }
        }
    }
}

/**
 * Fonction utilitaire pour éviter le crash java.lang.IllegalArgumentException.
 * Elle prend la String "yyyy-MM-dd" (API) et renvoie "dd MMM" (Affichage).
 */
private fun formatDateForDisplay(dateString: String?): String {
    if (dateString.isNullOrEmpty()) return "Date inconnue"
    return try {
        // Format reçu de l'API (ex: 2023-12-25)
        val inputFormat = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        // Format voulu à l'écran (ex: 25 Dec)
        val outputFormat = SimpleDateFormat("dd MMM", Locale.getDefault())

        val date = inputFormat.parse(dateString)
        outputFormat.format(date!!)
    } catch (e: Exception) {
        // En cas d'erreur (ex: format différent), on renvoie la chaine brute pour ne pas crasher
        dateString
    }
}