package com.mediremind.app.ui.screens.medicines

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.domain.ScheduleCalculator
import com.mediremind.app.ui.components.ConfirmationDialog
import com.mediremind.app.ui.components.DoseActionButtons
import com.mediremind.app.ui.components.EmptyStateCard
import com.mediremind.app.ui.components.StatusBadge
import com.mediremind.app.ui.components.TimeBadge
import com.mediremind.app.ui.theme.CardBorder
import com.mediremind.app.ui.theme.CardSurface
import com.mediremind.app.ui.theme.GreenContainer
import com.mediremind.app.ui.theme.GreenDark
import com.mediremind.app.ui.theme.RedError
import com.mediremind.app.ui.theme.SoftSurface
import com.mediremind.app.ui.theme.TealContainer
import com.mediremind.app.ui.theme.TealDark
import com.mediremind.app.ui.theme.TealPrimary
import com.mediremind.app.ui.theme.TextPrimary
import com.mediremind.app.ui.theme.TextSecondary
import com.mediremind.app.ui.theme.WhiteBackground

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MedicinesScreen(
    uiState: MedicinesUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (MedicineFilter) -> Unit,
    onAddMedicineClick: () -> Unit,
    onEditMedicineClick: (Long) -> Unit,
    onDeleteMedicine: (MedicineEntity) -> Unit,
    onMarkStatus: (MedicineEntity, HistoryStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    var medicinePendingDelete by remember { mutableStateOf<MedicineEntity?>(null) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = WhiteBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Medicines",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        Text(
                            text = "${uiState.totalCount} saved",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextSecondary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = WhiteBackground)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddMedicineClick,
                containerColor = TealPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Add, contentDescription = "Add Medicine")
            }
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search medicines or dosage...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                tint = TealPrimary
                            )
                        },
                        trailingIcon = {
                            if (uiState.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchQueryChange("") }) {
                                    Icon(imageVector = Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = TealPrimary,
                            unfocusedBorderColor = CardBorder,
                            focusedContainerColor = SoftSurface,
                            unfocusedContainerColor = SoftSurface
                        )
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(MedicineFilter.entries) { filter ->
                            val selected = uiState.selectedFilter == filter
                            FilterChip(
                                selected = selected,
                                onClick = { onFilterChange(filter) },
                                label = { Text(filter.label) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = TealContainer,
                                    selectedLabelColor = TealDark
                                )
                            )
                        }
                    }
                }

                if (uiState.medicines.isEmpty()) {
                    item {
                        EmptyStateCard(
                            title = if (uiState.totalCount == 0) {
                                "No medicines added yet"
                            } else {
                                "No matching medicines"
                            },
                            subtitle = if (uiState.totalCount == 0) {
                                "Tap the + button to add your first medicine reminder."
                            } else {
                                "Try clearing your search or choosing another filter."
                            },
                            actionLabel = if (uiState.totalCount == 0) "Add Medicine" else null,
                            onActionClick = if (uiState.totalCount == 0) onAddMedicineClick else null
                        )
                    }
                } else {
                    items(
                        items = uiState.medicines,
                        key = { it.medicine.id }
                    ) { item ->
                        MedicineManagementCard(
                            item = item,
                            onEditClick = { onEditMedicineClick(item.medicine.id) },
                            onDeleteClick = { medicinePendingDelete = item.medicine },
                            onMarkTaken = { onMarkStatus(item.medicine, HistoryStatus.TAKEN) },
                            onMarkSkipped = { onMarkStatus(item.medicine, HistoryStatus.SKIPPED) }
                        )
                    }
                }
            }
        }
    }

    medicinePendingDelete?.let { target ->
        ConfirmationDialog(
            title = "Delete Medicine?",
            message = "Remove \"${target.name}\" and cancel its scheduled reminders?",
            confirmLabel = "Delete",
            onConfirm = {
                onDeleteMedicine(target)
                medicinePendingDelete = null
            },
            onDismiss = { medicinePendingDelete = null }
        )
    }
}

@Composable
private fun MedicineManagementCard(
    item: MedicineWithTodayStatus,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onMarkTaken: () -> Unit,
    onMarkSkipped: () -> Unit
) {
    val medicine = item.medicine
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = medicine.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = if (medicine.isActive) GreenContainer else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = if (medicine.isActive) "Active" else "Paused",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (medicine.isActive) GreenDark else TextSecondary,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Dosage: ${medicine.dosage}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TealDark,
                        fontWeight = FontWeight.Medium
                    )
                }

                Row {
                    IconButton(onClick = onEditClick) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit medicine",
                            tint = TealPrimary
                        )
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete medicine",
                            tint = RedError
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeBadge(
                    formattedTime = ScheduleCalculator.formatTime(
                        medicine.reminderHour,
                        medicine.reminderMinute
                    )
                )
                if (item.isScheduledToday || item.todayStatus != null) {
                    StatusBadge(status = item.todayStatus)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Repeat,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = ScheduleCalculator.formatScheduleSummary(medicine),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.DateRange,
                    contentDescription = null,
                    tint = TextSecondary,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "${ScheduleCalculator.formatShortDate(medicine.startDateEpochDay)} – ${ScheduleCalculator.formatDate(medicine.endDateEpochDay)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            DoseActionButtons(
                onMarkTaken = onMarkTaken,
                onMarkSkipped = onMarkSkipped,
                currentStatus = item.todayStatus
            )
        }
    }
}
