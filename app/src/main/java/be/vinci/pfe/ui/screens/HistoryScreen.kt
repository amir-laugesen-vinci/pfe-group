package be.vinci.pfe.ui.screens

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import be.vinci.pfe.ui.components.LeaveModifyPopupContent
import be.vinci.pfe.ui.components.StatusFilterRow
import be.vinci.pfe.ui.components.TimeOffCard
import be.vinci.pfe.viewmodel.HistoryViewModel
import be.vinci.pfe.ui.theme.LeaveTypeColors
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.ui.text.font.FontWeight

@RequiresApi(Build.VERSION_CODES.O)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    navController: NavController,
    viewModel: HistoryViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    // ⚡ Palette des couleurs des types de congés
    val typeColorMap = remember(uiState.filteredTimeOffs) {
        val types = uiState.filteredTimeOffs.map { it.typeName ?: "Unknown" }.distinct()
        LeaveTypeColors.assignColorsToTypes(types)
        LeaveTypeColors.typeColorMap
    }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Time Off", fontSize = 32.sp, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = { navController.popBackStack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Color(0xFFFDFAF3))
            )
        },
        containerColor = Color(0xFFFDFAF3)
    ) { paddingValues ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Spacer(modifier = Modifier.height(20.dp))

            StatusFilterRow(
                selectedStatus = uiState.selectedFilter,
                onFilterSelected = { status -> viewModel.filteredByStatus(status) },
                onClearFilter = { viewModel.clearFilter() },
                navController = navController,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            PullToRefreshBox(
                isRefreshing = uiState.isRefreshing,
                onRefresh = { viewModel.refresh() },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        uiState.isLoading && !uiState.isRefreshing -> {
                            CircularProgressIndicator()
                        }

                        uiState.error != null && uiState.filteredTimeOffs.isEmpty() -> {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                            ) {
                                Text(text = "Oups !", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.error)
                                Text(text = uiState.error ?: "Unknown Error")
                                Button(onClick = { viewModel.refresh() }, modifier = Modifier.padding(top = 8.dp)) {
                                    Text("Retry")
                                }
                            }
                        }

                        uiState.filteredTimeOffs.isEmpty() -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "No request found", style = MaterialTheme.typography.bodyLarge, color = Color.Gray)
                            }
                        }

                        else -> {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(uiState.filteredTimeOffs) { timeOff ->
                                    val typeColor = typeColorMap[timeOff.typeName] ?: Color.Gray
                                    TimeOffCard(
                                        leave = timeOff,
                                        typeColorOverride = typeColor,
                                        onEditClick = { viewModel.onEditClick(timeOff) },
                                        onDeleteClick = { viewModel.onDeleteClick(timeOff) }
                                    )

                                }
                                item { Spacer(modifier = Modifier.height(80.dp)) }
                            }
                        }
                    }
                }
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
