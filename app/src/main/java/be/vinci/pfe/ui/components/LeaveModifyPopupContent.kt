package be.vinci.pfe.ui.components

import android.R
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import be.vinci.pfe.model.dto.LeaveDto
import java.time.Instant
import java.time.ZoneId
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale
import java.time.format.DateTimeFormatter


val RedMain = Color(0xFFC2657F)

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun LeaveModifyPopupContent(
    leave: LeaveDto,
    startDate: Long?,
    endDate: Long?,
    isLoading: Boolean,
    error: String?,
    onDatesChanged: (Long?, Long?) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    var showStartPicker by remember { mutableStateOf(false) }
    var showEndPicker by remember { mutableStateOf(false) }
    val todayMillis = remember { LocalDate.now(ZoneOffset.UTC).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() }

    Column(
        modifier = Modifier.fillMaxWidth().padding(20.dp).verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. HEADER (Titre + Croix)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Modify Request", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Color.DarkGray)
            IconButton(onClick = onDismiss) { Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.DarkGray) }
        }

        if (error != null) SimpleErrorMessage(error)

        SimpleLeaveRecap(leave)

        if (leave.dateFrom != null && leave.dateTo != null) {
            SimpleOldDates(leave.dateFrom, leave.dateTo)
        }

        Divider(color = Color.DarkGray.copy(alpha = 0.3f))

        // 4. SÉLECTEURS (Bas du croquis)
        Text("New Time Off Period", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color.DarkGray)

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Box(modifier = Modifier.weight(1f)) {
                SimpleDateSelector("Début", startDate, Icons.Default.CalendarMonth) { showStartPicker = true }
            }
            Box(modifier = Modifier.weight(1f)) {
                SimpleDateSelector("Fin", endDate, Icons.Default.EditCalendar) { showEndPicker = true }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // 5. BOUTON SAVE
        val isValid = startDate != null && endDate != null && startDate <= endDate
        Button(
            onClick = onSave,
            enabled = !isLoading && isValid,
            colors = ButtonDefaults.buttonColors(containerColor = RedMain, disabledContainerColor = Color.Gray),
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(24.dp)
        ) {
            if (isLoading) CircularProgressIndicator(color = Color.Black, modifier = Modifier.size(20.dp))
            else Text("Save", fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
    }

    // POPUPS CALENDRIER
    if (showStartPicker) {
        MyDatePickerDialog(startDate, { new ->
            val finalEnd = if (endDate != null && new != null && new > endDate) null else endDate
            onDatesChanged(new, finalEnd)
        }, { showStartPicker = false }, { it >= todayMillis }, "Date de début")
    }
    if (showEndPicker) {
        MyDatePickerDialog(endDate, { new -> onDatesChanged(startDate, new) }, { showEndPicker = false },
            { it >= (startDate ?: todayMillis) }, "Date de fin")
    }
}


@Composable
fun SimpleLeaveRecap(leave: LeaveDto) {
    val label = when (leave.state) {
        "confirm" -> "To Approve"
        "validate1" -> "Second Approval"
        "validate" -> "Approved"
        "refuse" -> "Refused"
        "cancel" -> "Cancelled"
        else -> "error" // Fallback
    }
    Card(colors = CardDefaults.cardColors(containerColor = RedMain.copy(alpha = 0.1f)), modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Text(leave.typeName ?: "Time Off", fontWeight = FontWeight.Bold, color = Color.DarkGray)
                Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = RedMain)
            }
            Text("${leave.numberOfDays?.toInt() ?: 0} days", fontWeight = FontWeight.Bold, modifier = Modifier.align(Alignment.End), color = Color.Black)
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun SimpleOldDates(startStr: String?, endStr: String?) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text("Current Period", style = MaterialTheme.typography.labelMedium, color = Color.Black)
        Spacer(Modifier.height(4.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFF5F5F5)), modifier = Modifier.fillMaxWidth()) {
            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CalendarMonth, null, tint = Color.Gray, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                val s = try { LocalDate.parse(startStr).format(DateTimeFormatter.ofPattern("dd MMM")) } catch(e:Exception){"?"}
                val e = try { LocalDate.parse(endStr).format(DateTimeFormatter.ofPattern("dd MMM yyyy")) } catch(e:Exception){"?"}
                Text("$s → $e", fontWeight = FontWeight.Medium, color = Color.DarkGray)
            }
        }
    }
}

@RequiresApi(Build.VERSION_CODES.O)
@Composable
fun SimpleDateSelector(label: String, dateMillis: Long?, icon: ImageVector, onClick: () -> Unit) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        colors = CardDefaults.cardColors(containerColor = if (dateMillis != null) RedMain.copy(0.05f) else Color.Transparent),
        border = if (dateMillis != null) CardDefaults.outlinedCardBorder().copy(brush = androidx.compose.ui.graphics.SolidColor(RedMain)) else CardDefaults.outlinedCardBorder()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color.Gray)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, null, tint = if (dateMillis != null) RedMain else Color.Gray, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (dateMillis != null) {
                        Instant.ofEpochMilli(dateMillis)
                            .atZone(ZoneId.of("UTC"))
                            .format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                    }else{
                        "Select"
                    },
                    fontWeight = FontWeight.Bold,
                    color = if (dateMillis != null) Color.Black else Color.Gray
                )
            }
        }
    }
}

@Composable
fun SimpleErrorMessage(msg: String) {
    Surface(color = Color(0xFFFFEBEE), shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
        Text(msg, color = Color.Red, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyDatePickerDialog(
    initialDate: Long?,
    onDateSelected: (Long?) -> Unit,
    onDismiss: () -> Unit,
    validator: (Long) -> Boolean,
    title: String
) {
    val state = rememberDatePickerState(initialSelectedDateMillis = initialDate, selectableDates = object : SelectableDates {
        override fun isSelectableDate(utcTimeMillis: Long) = validator(utcTimeMillis)
    })
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = { Button(onClick = { onDateSelected(state.selectedDateMillis); onDismiss() }, colors = ButtonDefaults.buttonColors(containerColor = RedMain)) { Text("Confirm") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = Color.Black) } },
        colors = DatePickerDefaults.colors(containerColor = Color.White)
    ) {
        DatePicker(state = state, title = { Text(title, Modifier.padding(16.dp), fontWeight = FontWeight.Bold) }, showModeToggle = false,
            colors = DatePickerDefaults.colors(selectedDayContainerColor = RedMain, todayContentColor = RedMain, todayDateBorderColor = RedMain))
    }
}

