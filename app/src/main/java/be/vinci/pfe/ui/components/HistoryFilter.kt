package be.vinci.pfe.ui.components

import android.graphics.Color.red
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import be.vinci.pfe.model.dto.TimeOffStatus
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.room.util.copy
import be.vinci.pfe.model.dto.TimeOffHistory
import be.vinci.pfe.model.dto.TimeOffHistoryStatus

val FILTER_OPTIONS = listOf(
    "confirmed",  // En attente
    "validate1",  // Validation Niv 1
    "validate",   // Approuvé
    "refuse",     // Refusé
    "cancel"      // Annulé
)
@Composable
fun StatusFilterRow(
    selectedStatus: String?,
    onFilterSelected: (String?) -> Unit,
    onClearFilter: () -> Unit,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Text(
                text = "Filtrer par statut",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            items(FILTER_OPTIONS) { status ->
                val isSelected = (selectedStatus == status)
                val statusColor = getStatusColor(status)

                FilterChip(
                    selected = isSelected,
                    onClick = {
                        // toggle : si status déjà sélectionné, on le désélectionne (null)
                        if (isSelected) onClearFilter() else onFilterSelected(status)

                    },
                    label = { Text(getStatusLabel(status)) },
                    leadingIcon = if (selectedStatus == status) {
                        {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = statusColor
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = statusColor.copy(alpha = 0.2f),
                        selectedLabelColor = statusColor,
                        disabledContainerColor = Color.Transparent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = if (isSelected) statusColor.copy(alpha = 0.5f) else Color.LightGray,
                        borderWidth = if (isSelected) 1.dp else 0.5.dp
                    )
                )
            }
        }
    }
}
fun getStatusLabel(status: String?): String {
    return when (status) {
        "confirmed" -> "En attente"
        "validate1" -> "Validation Niv.1"
        "validate" -> "Approuvé"
        "refuse" -> "Refusé"
        else -> "Annulé"
    }
}
fun getStatusColor(status: String?): Color {
    return when (status?.lowercase()) {
        "confirmed" -> Color(0xFF4CAF50)
        "validate1" -> Color(0xFFFF9800)
        "validate" -> Color(0xFF2196F3)
        "refuse" -> Color(0xFFE53935)
        else -> Color.Gray
    }
}