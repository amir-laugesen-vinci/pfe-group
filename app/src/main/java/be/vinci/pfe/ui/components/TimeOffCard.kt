package be.vinci.pfe.ui.components

import android.R
import android.os.Build
import androidx.annotation.RequiresApi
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
import be.vinci.pfe.model.dto.TimeOff
import be.vinci.pfe.model.dto.TimeOffHistory
import be.vinci.pfe.model.dto.TimeOffStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun TimeOffCard (
    timeOff: TimeOffHistory,
    navController: NavController,
){
    val formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
    val nbjours = if (timeOff.endDate != null){
        ChronoUnit.DAYS.between(
            LocalDate.parse(timeOff.startDate, formatter),
            LocalDate.parse(timeOff.endDate, formatter)) + 1
    }else{
        1
    }
    val en = LocalDate.parse(timeOff.askAt, formatter).dayOfWeek
    val fr = getDaysInFrench(en.name)
    var showMotif by remember { mutableStateOf(false) }
    Card (
        modifier = Modifier
            .fillMaxWidth()
            .padding(25.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)

    ){
        Column(
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = getStatusColor(timeOff.status.name),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .padding(start = 10.dp, top = 10.dp, end = 18.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {

                Text(
                    text = getStatusLabel(timeOff.status.name),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${timeOff.type}",
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Paramètres",
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                    .clickable {
                        val timeOffId = timeOff.id
                        navController.navigate("time-off-modify/${timeOffId}")
                    }
                )

            }
            Row (
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMotif = !showMotif }
                    .padding(start = 18.dp, top = 10.dp, end = 18.dp, bottom = 2.dp),
            ) {
                Text(
                    text = "${timeOff.startDate}",
                    style = MaterialTheme.typography.bodyLarge
                )

                Spacer(modifier = Modifier.width(16.dp))

                if(timeOff.endDate != null)
                    Text(
                        text = "${timeOff.endDate}",
                        style = MaterialTheme.typography.bodyLarge
                    )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row (
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showMotif = !showMotif }
                    .padding(start = 18.dp, top = 2.dp, end = 18.dp, bottom = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "$nbjours jours",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "demandé le $fr ${timeOff.askAt}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            if (showMotif){
                Spacer(modifier = Modifier.height(12.dp))
                if( timeOff.motif != null) {
                    Text(
                        text = "${timeOff.motif}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .padding(start = 18.dp, top = 2.dp, end = 18.dp, bottom = 2.dp)
                            .clickable { showMotif = !showMotif }
                    )
                }else{
                    Text(
                        text = "Pas de motif",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier
                            .padding(start = 18.dp, top = 2.dp, end = 18.dp, bottom = 2.dp)
                            .clickable { showMotif = !showMotif }
                    )
                }
            }
        }
    }
}

fun getStatusLabel(status: String): String {
    return when (status.lowercase()) {
        "approved" -> "Approved"
        "refused" -> "Refused"
        else -> "Not send"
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

fun gettypeOfTimeOff (typeOff: String): Color{
    return when (typeOff.lowercase()) {
        "Extra Hours" -> Color(0x00FF00FF)
        "Paid Time Off" -> Color(0x00996633)
        else -> Color(0x00FFCC00)
    }
}