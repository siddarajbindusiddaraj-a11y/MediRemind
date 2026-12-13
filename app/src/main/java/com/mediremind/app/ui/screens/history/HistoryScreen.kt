package com.mediremind.app.ui.screens.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineHistoryEntity
import com.mediremind.app.domain.ScheduleCalculator
import com.mediremind.app.ui.components.EmptyStateCard
import com.mediremind.app.ui.components.StatusBadge
import com.mediremind.app.ui.theme.AmberContainer
import com.mediremind.app.ui.theme.AmberSkipped
import com.mediremind.app.ui.theme.CardBorder
import com.mediremind.app.ui.theme.CardSurface
import com.mediremind.app.ui.theme.GreenContainer
import com.mediremind.app.ui.theme.GreenDark
import com.mediremind.app.ui.theme.GreenPrimary
import com.mediremind.app.ui.theme.TealContainer
import com.mediremind.app.ui.theme.TealDark
import com.mediremind.app.ui.theme.TextPrimary
import com.mediremind.app.ui.theme.TextSecondary
import com.mediremind.app.ui.theme.WhiteBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(
    uiState: HistoryUiState,
    onFilterChange: (HistoryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = WhiteBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Medicine History",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${uiState.takenCount} taken • ${uiState.skippedCount} skipped",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WhiteBackground)
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(HistoryFilter.entries) { filter ->
                            val selected = uiState.selectedFilter == filter
                            val count = when (filter) {
                                HistoryFilter.ALL -> uiState.totalCount
                                HistoryFilter.TAKEN -> uiState.takenCount
                                HistoryFilter.SKIPPED -> uiState.skippedCount
                            }
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterChange(filter) },
                                label = { Text("${filter.label} ($count)") },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = when (filter) {
                                        HistoryFilter.TAKEN -> GreenContainer
                                        HistoryFilter.SKIPPED -> AmberContainer
                                        HistoryFilter.ALL -> TealContainer
                                    },
                                    selectedLabelColor = when (filter) {
                                        HistoryFilter.TAKEN -> GreenDark
                                        HistoryFilter.SKIPPED -> AmberSkipped
                                        HistoryFilter.ALL -> TealDark
                                    }
                                )
                            )
                        }
                    }
                }

                if (uiState.records.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.History,
                            title = "No history records yet",
                            subtitle = "Doses you mark as taken or skipped will appear here."
                        )
                    }
                } else {
                    items(
                        items = uiState.records,
                        key = { it.id }
                    ) { record ->
                        HistoryRecordCard(record = record)
                    }
                }
            }
        }
    }
}

@Composable
private fun HistoryRecordCard(record: MedicineHistoryEntity) {
    val isTaken = record.status == HistoryStatus.TAKEN
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = CircleShape,
                color = if (isTaken) GreenContainer else AmberContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isTaken) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                        contentDescription = null,
                        tint = if (isTaken) GreenPrimary else AmberSkipped,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.medicineName,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "${record.dosage} • Scheduled ${ScheduleCalculator.formatTime(record.scheduledHour, record.scheduledMinute)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Logged ${ScheduleCalculator.formatDateTimeMillis(record.recordedAtMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            StatusBadge(status = record.status)
        }
    }
}
