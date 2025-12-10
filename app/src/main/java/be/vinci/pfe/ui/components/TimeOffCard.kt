package be.vinci.pfe.ui.components

import android.R
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import kotlin.math.log

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun TimeOffCard (
    leave: LeaveDto,
    onEditClick:() -> Unit
){

    var showMotif by remember { mutableStateOf(false) }

    val leaveDate = if (leave.dateTo != null) LocalDate.parse(leave.dateTo) else LocalDate.MAX
    val isEditable = leaveDate.isAfter(LocalDate.now()) && leave.state == "confirm"

    Card (
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .animateContentSize(),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFDFAF3))
    ){
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(androidx.compose.foundation.layout.IntrinsicSize.Min)
                .clickable { showMotif = !showMotif }
        ) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(6.dp)
                    .background(RedMain)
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
                        Text(
                            text = leave.typeName ?: "error",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                            modifier = Modifier
                                .background(
                                    color = RedMain.copy(alpha = 0.1f), // Fond Rouge très clair
                                    shape = RoundedCornerShape(8.dp)    // Coins arrondis
                                )
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val formatter = DateTimeFormatter.ofPattern("dd-MM-yyyy")
                        val start = leave.dateFrom?.let { LocalDate.parse(it).format(formatter) }?: ""
                        val end = leave.dateTo?.let { LocalDate.parse(it).format(formatter) }?: ""

                        val dateText = if (start == end) start else "$start - $end"
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.Gray
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isEditable) {
                            IconButton(onClick = onEditClick, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                            }
                        }

                        val days = leave.numberOfDays ?: 0.0
                        val daysString = if (days % 1.0 == 0.0) days.toInt().toString() else days.toString()

                        Text(
                            text = "$daysString j.",
                            style = MaterialTheme.typography.titleMedium, // Un peu plus gros
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                        val label = when (leave.state) {
                            "confirm" -> "To Approve"
                            "validate1" -> "Second Approval"
                            "validate" -> "Approved"
                            "refuse" -> "Refused"
                            "cancel" -> "Cancelled"
                            else -> "error" // Fallback
                        }

                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black
                        )
                    }
                }

                if (showMotif && !leave.name.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = "Motif : ${leave.name}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.DarkGray
                    )
                }
            }
        }
    }
}