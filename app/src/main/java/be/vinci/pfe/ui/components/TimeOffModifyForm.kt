package be.vinci.pfe.ui.components


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Done
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import be.vinci.pfe.viewmodel.TimeOffModifyViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeOffModifyForm(
    viewModel: TimeOffModifyViewModel = viewModel(),
    onCancel: () -> Unit,
    onSave: () -> Unit
) {
    val type by viewModel.type
    val startDate by viewModel.dateDebut
    val endDate by viewModel.dateFin
    val motif by viewModel.motif

    val originalTimeOff by viewModel.originalTimeOff.collectAsState()

    val isDataLoaded = originalTimeOff != null

    val timeOffData = originalTimeOff
    val titleText = if (isDataLoaded) "Modification de la demande" else "Chargement..."


    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(titleText) }, // ⬅️ Titre dynamique
                actions = {
                    IconButton(onClick = onSave, enabled = isDataLoaded) {
                        Icon(Icons.Default.Done, contentDescription = "Sauvegarder les modifications")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onCancel) {
                        Icon(Icons.Default.Close, contentDescription = "Annuler la modification")
                    }
                }
            )
        },
        content = { padding ->
            Box(
                modifier = Modifier
                    .padding(padding)
                    .fillMaxSize()
            ) {
                // Formulaire : Estompé et désactivé si non chargé
                Column(
                    modifier = Modifier
                        .padding(horizontal = 16.dp)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .alpha(if (isDataLoaded) 1f else 0.5f),
                    verticalArrangement = Arrangement.spacedBy(18.dp) // ⬅️ Augmentation de l'espacement vertical
                ) {
                    Spacer(modifier = Modifier.height(8.dp))

                    // --- 2. SECTION NON MODIFIABLE (Visuellement améliorée) ---
                    Text(
                        text = "Détails de la Demande",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Divider(Modifier.padding(bottom = 8.dp))

                    ReadOnlyFieldWithIcon(
                        label = "Statut Actuel",
                        value = timeOffData?.status?.name ?: "Chargement...",
                        icon = Icons.Default.CheckCircle
                    )
                    ReadOnlyFieldWithIcon(
                        label = "Demandé le",
                        value = timeOffData?.askAt ?: "Chargement...",
                        icon = Icons.Default.CalendarToday
                    )

                    Divider(Modifier.padding(top = 8.dp))

                    Text(
                        text = "Champs Modifiables",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Divider(Modifier.padding(bottom = 8.dp))

                    // --- 3. CHAMPS MODIFIABLES (Liaison avec le ViewModel) ---
                    val isEnabled = isDataLoaded

                    // Type de congé
                    OutlinedTextField(
                        value = type,
                        onValueChange = viewModel::updateType,
                        label = { Text("Type de congé") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEnabled
                    )

                    // Date de début
                    OutlinedTextField(
                        value = startDate,
                        onValueChange = viewModel::updateStartDate,
                        label = { Text("Date de début (JJ-MM-AAAA)") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEnabled
                    )

                    // Date de fin
                    OutlinedTextField(
                        value = endDate,
                        onValueChange = viewModel::updateEndDate,
                        label = { Text("Date de fin (Optionnel)") },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = isEnabled
                    )

                    // Motif
                    OutlinedTextField(
                        value = motif,
                        onValueChange = viewModel::updateMotif,
                        label = { Text("Motif (Optionnel)") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 3,
                        enabled = isEnabled
                    )

                    Spacer(modifier = Modifier.height(16.dp))
                }

                if (!isDataLoaded) {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
            }
        }
    )
}
@Composable
fun ReadOnlyFieldWithIcon(label: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 12.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall) // ⬅️ Typographie plus petite pour l'étiquette
            Text(text = value, style = MaterialTheme.typography.bodyLarge)
        }
    }
}
