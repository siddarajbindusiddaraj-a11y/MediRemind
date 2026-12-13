package com.mediremind.app.ui.screens.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.PendingActions
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mediremind.app.data.local.HistoryStatus
import com.mediremind.app.data.local.MedicineEntity
import com.mediremind.app.domain.ScheduleCalculator
import com.mediremind.app.ui.components.DoseActionButtons
import com.mediremind.app.ui.components.EmptyStateCard
import com.mediremind.app.ui.components.PermissionBannerCard
import com.mediremind.app.ui.components.StatusBadge
import com.mediremind.app.ui.components.TimeBadge
import com.mediremind.app.ui.theme.CardBorder
import com.mediremind.app.ui.theme.CardSurface
import com.mediremind.app.ui.theme.GreenContainer
import com.mediremind.app.ui.theme.GreenLight
import com.mediremind.app.ui.theme.GreenPrimary
import com.mediremind.app.ui.theme.TealContainer
import com.mediremind.app.ui.theme.TealDark
import com.mediremind.app.ui.theme.TealPrimary
import com.mediremind.app.ui.theme.TextPrimary
import com.mediremind.app.ui.theme.TextSecondary
import com.mediremind.app.ui.theme.WhiteBackground

@Composable
fun HomeScreen(
    uiState: HomeUiState,
    hasNotificationPermission: Boolean,
    canScheduleExactAlarms: Boolean,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onAddMedicineClick: () -> Unit,
    onEditMedicineClick: (Long) -> Unit,
    onMarkStatus: (MedicineEntity, HistoryStatus) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = WhiteBackground,
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddMedicineClick,
                containerColor = TealPrimary,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp),
                icon = {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = null)
                },
                text = {
                    Text(text = "Add Medicine", fontWeight = FontWeight.SemiBold)
                }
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
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    DashboardHeader(todayDateFormatted = uiState.todayDateFormatted)
                }

                if (!hasNotificationPermission) {
                    item {
                        PermissionBannerCard(
                            title = "Enable Notifications",
                            description = "Allow notifications so MediRemind can alert you on time.",
                            actionLabel = "Allow",
                            onActionClick = onRequestNotificationPermission
                        )
                    }
                } else if (!canScheduleExactAlarms) {
                    item {
                        PermissionBannerCard(
                            title = "Exact Alarm Permission",
                            description = "Enable exact alarms for precise medicine reminder timing.",
                            actionLabel = "Grant",
                            onActionClick = onRequestExactAlarmPermission
                        )
                    }
                }

                item {
                    DailyProgressHeroCard(uiState = uiState)
                }

                item {
                    SummaryMetricsRow(
                        totalMedicines = uiState.totalMedicinesCount,
                        takenCount = uiState.takenCount,
                        pendingCount = uiState.pendingCount
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Upcoming Reminders",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary
                        )
                        if (uiState.upcomingReminders.isNotEmpty()) {
                            Surface(
                                color = TealContainer,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${uiState.upcomingReminders.size} pending",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TealDark,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                if (uiState.totalMedicinesCount == 0) {
                    item {
                        EmptyStateCard(
                            title = "No medicines scheduled yet",
                            subtitle = "Add your prescriptions or daily supplements to receive timely reminders.",
                            actionLabel = "Add Medicine",
                            onActionClick = onAddMedicineClick
                        )
                    }
                } else if (uiState.upcomingReminders.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Rounded.CheckCircle,
                            title = "All caught up for today",
                            subtitle = if (uiState.scheduledTodayCount == 0) {
                                "No medicines are scheduled for today."
                            } else {
                                "You have handled all ${uiState.scheduledTodayCount} scheduled medicines today."
                            }
                        )
                    }
                } else {
                    items(
                        items = uiState.upcomingReminders,
                        key = { "upcoming_${it.medicine.id}" }
                    ) { item ->
                        ReminderDashboardCard(
                            item = item,
                            onCardClick = { onEditMedicineClick(item.medicine.id) },
                            onMarkTaken = { onMarkStatus(item.medicine, HistoryStatus.TAKEN) },
                            onMarkSkipped = { onMarkStatus(item.medicine, HistoryStatus.SKIPPED) }
                        )
                    }
                }

                if (uiState.completedTodayReminders.isNotEmpty()) {
                    item {
                        Text(
                            text = "Completed Today",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(
                        items = uiState.completedTodayReminders,
                        key = { "completed_${it.medicine.id}" }
                    ) { item ->
                        ReminderDashboardCard(
                            item = item,
                            onCardClick = { onEditMedicineClick(item.medicine.id) },
                            onMarkTaken = { onMarkStatus(item.medicine, HistoryStatus.TAKEN) },
                            onMarkSkipped = { onMarkStatus(item.medicine, HistoryStatus.SKIPPED) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardHeader(todayDateFormatted: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "MediRemind",
                style = MaterialTheme.typography.headlineMedium,
                color = TealDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.CalendarToday,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = todayDateFormatted,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
        }
        Surface(
            shape = CircleShape,
            color = TealContainer,
            modifier = Modifier.size(46.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Favorite,
                    contentDescription = null,
                    tint = TealPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun DailyProgressHeroCard(uiState: HomeUiState) {
    val progress = if (uiState.scheduledTodayCount > 0) {
        uiState.takenCount.toFloat() / uiState.scheduledTodayCount.toFloat()
    } else {
        0f
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(TealPrimary, GreenPrimary)
                    )
                )
                .padding(20.dp)
        ) {
            Column {
                Text(
                    text = "Today's Medication Plan",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.92f)
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (uiState.scheduledTodayCount == 0) {
                        "No doses scheduled today"
                    } else {
                        "${uiState.takenCount} of ${uiState.scheduledTodayCount} doses taken"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(14.dp))
                LinearProgressIndicator(
                    progress = { progress.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(50)),
                    color = Color.White,
                    trackColor = Color.White.copy(alpha = 0.28f),
                    strokeCap = StrokeCap.Round
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${uiState.pendingCount} pending",
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.95f)
                    )
                    if (uiState.skippedCount > 0) {
                        Text(
                            text = "${uiState.skippedCount} skipped",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetricsRow(
    totalMedicines: Int,
    takenCount: Int,
    pendingCount: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MetricStatCard(
            label = "Total Meds",
            value = totalMedicines.toString(),
            icon = Icons.Rounded.Medication,
            tint = TealPrimary,
            containerColor = TealContainer,
            modifier = Modifier.weight(1f)
        )
        MetricStatCard(
            label = "Taken",
            value = takenCount.toString(),
            icon = Icons.Rounded.CheckCircle,
            tint = GreenPrimary,
            containerColor = GreenContainer,
            modifier = Modifier.weight(1f)
        )
        MetricStatCard(
            label = "Pending",
            value = pendingCount.toString(),
            icon = Icons.Rounded.PendingActions,
            tint = GreenLight,
            containerColor = Color(0xFFECFDF5),
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MetricStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = CardSurface),
        border = BorderStroke(1.dp, CardBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = containerColor,
                modifier = Modifier.size(34.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )
        }
    }
}

@Composable
private fun ReminderDashboardCard(
    item: TodayReminderItem,
    onCardClick: () -> Unit,
    onMarkTaken: () -> Unit,
    onMarkSkipped: () -> Unit
) {
    val medicine = item.medicine
    Card(
        onClick = onCardClick,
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                TimeBadge(
                    formattedTime = ScheduleCalculator.formatTime(
                        medicine.reminderHour,
                        medicine.reminderMinute
                    )
                )
                StatusBadge(
                    status = item.todayStatus,
                    isDueOrPassed = item.isDueOrPassed
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = medicine.name,
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${medicine.dosage} • ${ScheduleCalculator.formatScheduleSummary(medicine)}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
            Spacer(modifier = Modifier.height(14.dp))
            DoseActionButtons(
                onMarkTaken = onMarkTaken,
                onMarkSkipped = onMarkSkipped,
                currentStatus = item.todayStatus
            )
        }
    }
}
