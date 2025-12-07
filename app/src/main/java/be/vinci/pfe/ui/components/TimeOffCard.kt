package be.vinci.pfe.ui.components

import android.R
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import be.vinci.pfe.model.dto.LeaveDto
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun TimeOffCard (
    leave: LeaveDto,
    navController: NavController,
){


    val statusColor = getStatusColor(leave.state)
    val statusLable = getStatusLabel(leave.state)


    val formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    var showMotif by remember { mutableStateOf(false) }
    Card (
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .animateContentSize(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ){
        Column(
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(color = statusColor)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Column {
                    Text(
                        text = statusLable,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = leave.typeName ?: "Congé",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if( leave.state == "refuse" || leave.state == "validate1")
                {
                    IconButton(
                        onClick = {
                            navController.navigate("time-off-modify/${leave.id}")
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Modifier",
                            tint = Color.White.copy(alpha = 0.9f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMotif = !showMotif }
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        val formattedStart = formatDateOdoo(leave.dateFrom)
                        val formattedEnd = formatDateOdoo(leave.dateTo)

                        Text(
                            text = "Du $formattedStart",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )

                        if (formattedStart != formattedEnd) {
                            Text(
                                text = "Au $formattedEnd",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    val days = leave.numberOfDays ?: 0.0
                    val daysString = if (days % 1.0 == 0.0) days.toInt().toString() else days.toString()

                    Text(
                        text = "$daysString j.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
// Helper pour la date (à garder en bas du fichier)
@RequiresApi(Build.VERSION_CODES.O)
fun formatDateOdoo(dateStr: String?): String {
    if (dateStr.isNullOrEmpty()) return "N/A"
    return try {
        val inputFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val date = LocalDate.parse(dateStr, inputFormatter)
        val outputFormatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
        date.format(outputFormatter)
    } catch (e: Exception) {
        dateStr
    }
}
fun getDaysInFrench (frjours: String): String {
    return when (frjours.lowercase()) {
        "monday" -> "Lundi"
        "tuesday" -> "Mardi"
        "wednesday" -> "Mercredi"
        "thursday" -> "Jeudi"
        "friday" -> "Vendredi"
        "saturday" -> "Samedi"
        else -> "Dimanche"
    }
}
