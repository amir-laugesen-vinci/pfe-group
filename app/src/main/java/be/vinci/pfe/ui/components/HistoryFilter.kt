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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.room.util.copy

val FILTER_OPTIONS = listOf(
    "confirm",  // En attente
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

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {

            items(FILTER_OPTIONS) { status ->
                val isSelected = (selectedStatus == status)

                val label = when (status) {
                    "confirm" -> "To Approve"
                    "validate1" -> "Second Approval"
                    "validate" -> "Approved"
                    "refuse" -> "Refused"
                    "cancel" -> "Cancelled"
                    else -> status // Fallback
                }

                FilterChip(
                    selected = isSelected,
                    onClick = {
                        if (isSelected) onClearFilter() else onFilterSelected(status)

                    },
                    label = { Text(label, color = Color.DarkGray) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RedMain,
                        selectedLabelColor = Color.Black,
                        disabledContainerColor = Color.Transparent
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = if (isSelected) RedMain else Color.LightGray,
                        borderWidth = if (isSelected) 1.dp else 0.5.dp
                    )
                )
            }
        }

}