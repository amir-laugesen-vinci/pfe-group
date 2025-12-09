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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Brush

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    navController: NavController,
    viewModel: HistoryViewModel = viewModel(),
){
    val uiState by viewModel.uiState.collectAsState()
    val cardGradient = Brush.verticalGradient(
        colors = listOf(
            Color(0xFFC9372E),
            Color(0xFFFDFAF3) // Crème (Haut)
        )
    )
    LaunchedEffect(Unit) {
        viewModel.loadUserHistory()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Mes congés", fontWeight = FontWeight.Bold, fontSize = 22.sp, color = Color.DarkGray) },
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
            // --- Row des filtres ---
            StatusFilterRow(
                selectedStatus = uiState.selectedFilter,
                onFilterSelected = { status -> viewModel.filteredByStatus(status) },
                onClearFilter = { viewModel.clearFilter()},
                navController = navController,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            if (!uiState.isLoading && uiState.error == null) {
                Text(
                    text = "${uiState.filteredTimeOffs.size} demande",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.DarkGray,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier.fillMaxSize()
            ) { Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    uiState.isLoading -> {
                        CircularProgressIndicator()
                    }
                    uiState.error != null && uiState.filteredTimeOffs.isEmpty()  -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "Oups !",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(text = uiState.error ?: "Erreur inconnue")
                            Button(onClick = { viewModel.loadUserHistory() }) {
                                Text("Réessayer")
                            }
                        }
                    }
                    uiState.filteredTimeOffs.isEmpty() -> {
                        Text(
                            text = "Aucune demande trouvée.",
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.Gray
                        )
                    } else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize().align(Alignment.TopStart) // Important pour que la liste commence en haut
                    ) {
                        if (uiState.error != null) {
                            item {
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                                ) {
                                    Text(
                                        text = uiState.error ?: "",
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                        items(items = uiState.filteredTimeOffs) { timeOff ->
                            TimeOffCard(
                                leave = timeOff,
                                navController = navController
                            )
                        }
                        item {
                            Spacer(modifier = Modifier.height(80.dp))
                        }
                    }
                }
                }
            }}

        }
    }
}
