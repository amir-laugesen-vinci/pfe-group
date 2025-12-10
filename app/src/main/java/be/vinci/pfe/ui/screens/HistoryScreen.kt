package be.vinci.pfe.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.StatusFilterRow
import be.vinci.pfe.ui.components.TimeOffCard
import be.vinci.pfe.viewmodel.HistoryViewModel
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import be.vinci.pfe.ui.components.LeaveModifyPopupContent


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    navController: NavController,
    viewModel: HistoryViewModel = viewModel(),
){
    val uiState by viewModel.uiState.collectAsState()
    val cardGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF9D1B11),
            Color(0xFFF3EDDF) // Crème (Haut)
        )
    )
    LaunchedEffect(Unit) {
        viewModel.loadUserHistory()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("My Time Off", fontWeight = FontWeight.Bold, fontSize = 32.sp, color = Color.DarkGray) },
                actions = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Fermer",
                            tint = Color.DarkGray // Assure-toi que la couleur est visible
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = Color.White
                ),
                modifier = Modifier.background(cardGradient)
            )
        }
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(Color(0xFFF5F5F5))
        ) {
            Spacer(modifier = Modifier.height(20.dp))
            // --- Row des filtres ---
            StatusFilterRow(
                selectedStatus = uiState.selectedFilter,
                onFilterSelected = { status -> viewModel.filteredByStatus(status) },
                onClearFilter = { viewModel.clearFilter()},
                navController = navController,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (!uiState.isLoading && uiState.error == null) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(items = uiState.filteredTimeOffs) { timeOff ->
                        TimeOffCard(
                            leave = timeOff,
                            onEditClick = { viewModel.onEditClick(timeOff) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            } else if (uiState.isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
            } else {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text(uiState.error ?: "Erreur") }
            }
            if (uiState.editingLeave != null) {
                Dialog(
                    onDismissRequest = { viewModel.dismissPopup() },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Card(
                        modifier = Modifier.fillMaxWidth(0.9f).padding(16.dp),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(8.dp)
                    ) {
                        LeaveModifyPopupContent(
                            leave = uiState.editingLeave!!,
                            startDate = uiState.modStartDate,
                            endDate = uiState.modEndDate,
                            isLoading = uiState.isModLoading,
                            error = uiState.modError,
                            onDatesChanged = { start, end -> viewModel.onDatesChanged(start, end) },
                            onSave = { viewModel.saveModification() },
                            onDismiss = { viewModel.dismissPopup() }
                        )
                    }
                }
            }
        }
    }
}
