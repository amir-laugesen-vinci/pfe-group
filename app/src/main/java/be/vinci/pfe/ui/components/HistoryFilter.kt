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

@Composable
fun StatusFilterRow(
    selectedStatus: TimeOffHistoryStatus?,
    onFilterSelected: (TimeOffHistoryStatus?) -> Unit,
    navController: NavController,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            // Bouton pour revenir à l'écran précédent
            Button(
                onClick = { navController.popBackStack() },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ),
                shape = RoundedCornerShape(8.dp)
            ) {
                Text("Retour")
            }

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

            // Tous les statuts
            items(TimeOffHistoryStatus.entries.size) { index ->
                val status = TimeOffHistoryStatus.entries[index]
                val statusColor = getStatusColor(status.name)

                FilterChip(
                    selected = selectedStatus == status,
                    onClick = {
                        // toggle : si status déjà sélectionné, on le désélectionne (null)
                        if (selectedStatus == status) {
                            onFilterSelected(null)
                        } else {
                            onFilterSelected(status)
                        }
                    },
                    label = { Text(status.name) },
                    leadingIcon = if (selectedStatus == status) {
                        {
                            Icon(
                                Icons.Filled.Check,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = statusColor.copy(alpha = 0.2f),
                        selectedLabelColor = statusColor
                    )
                )
            }
        }
    }
}
fun getStatusColor(status: String): Color {
    return when (status.lowercase()) {
        "approved" -> Color(0xFF4CAF50)
        "refused" -> Color(0x00FF0000)
        else        -> Color.Gray          // par défaut
    }
}