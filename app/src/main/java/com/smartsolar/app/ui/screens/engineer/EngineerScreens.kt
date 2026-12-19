package com.smartsolar.app.ui.screens.engineer

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.domain.model.CancellationRequestStatus
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.ServiceTask
import com.smartsolar.app.domain.model.ServiceType
import com.smartsolar.app.domain.model.TaskStatus
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.smartsolar.app.ui.components.BeforeAfterPhotoPickerField
import com.smartsolar.app.ui.components.CancellationStatusBanner
import com.smartsolar.app.ui.components.EmptyStateView
import com.smartsolar.app.ui.components.EngineerAvailabilityBadge
import com.smartsolar.app.ui.components.ErrorStateView
import com.smartsolar.app.ui.components.InlineResultBanner
import com.smartsolar.app.ui.components.LoadingStateView
import com.smartsolar.app.ui.components.RatingStarsDisplay
import com.smartsolar.app.ui.components.SmartSolarTopBar
import com.smartsolar.app.ui.components.SolarCard
import com.smartsolar.app.ui.components.SolarDatePickerField
import com.smartsolar.app.ui.components.SolarNetworkImage
import com.smartsolar.app.ui.components.StatusPill
import com.smartsolar.app.ui.components.TaskStatusBadge
import com.smartsolar.app.ui.components.TrackingTimelineView
import androidx.compose.material.icons.filled.Assignment
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.PendingActions
import com.smartsolar.app.ui.components.SolarHeroStatBanner
import com.smartsolar.app.ui.components.SolarStatTile
import com.smartsolar.app.ui.theme.SolarAmberAccent
import com.smartsolar.app.ui.theme.SolarAmberSoft
import com.smartsolar.app.ui.theme.SolarBackground
import com.smartsolar.app.ui.theme.SolarBlueInfo
import com.smartsolar.app.ui.theme.SolarBlueSoft
import com.smartsolar.app.ui.theme.SolarBorderLight
import com.smartsolar.app.ui.theme.SolarGreenDark
import com.smartsolar.app.ui.theme.SolarGreenLight
import com.smartsolar.app.ui.theme.SolarGreenPrimary
import com.smartsolar.app.ui.theme.SolarPurpleSoft
import com.smartsolar.app.ui.theme.SolarPurpleStats
import com.smartsolar.app.ui.theme.SolarRedError
import com.smartsolar.app.ui.theme.SolarRedSoft
import com.smartsolar.app.ui.theme.SolarTextPrimary
import com.smartsolar.app.ui.theme.SolarTextSecondary
import com.smartsolar.app.ui.theme.SolarWhite
import com.smartsolar.app.ui.theme.SolarYellowInfo
import com.smartsolar.app.ui.theme.SolarYellowSoft
import com.smartsolar.app.ui.viewmodel.EngineerViewModel

@Composable
fun EngineerHomeScreen(
    session: UserSession,
    engineerViewModel: EngineerViewModel,
    onOpenTasks: () -> Unit,
    onOpenTaskDetail: (ServiceTask) -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val tasksState by engineerViewModel.tasksState.collectAsState()
    val engineerProfile by engineerViewModel.engineerProfileState.collectAsState()
    val availability by engineerViewModel.availabilityState.collectAsState()
    val availabilityResult by engineerViewModel.availabilityUpdateResult.collectAsState()

    LaunchedEffect(session.userId, session.engineerId) {
        engineerViewModel.syncInitialAvailability(session.availability, session.userId)
        engineerViewModel.loadAssignedTasks(session.userId, session.engineerId, session.email, session.fullName)
    }

    val allTasks = (tasksState as? NetworkResult.Success)?.data.orEmpty()
    val pendingCount = allTasks.count { it.status.isAwaitingEngineerAction }
    val acceptedCount = allTasks.count { it.status == TaskStatus.ACCEPTED }
    val inProgressCount = allTasks.count {
        it.status in setOf(
            TaskStatus.IN_PROGRESS,
            TaskStatus.REPORT_SUBMITTED,
            TaskStatus.AWAITING_ADMIN_APPROVAL,
            TaskStatus.ADMIN_APPROVED,
            TaskStatus.AWAITING_CLIENT_CONFIRMATION
        )
    }
    val completedCount = allTasks.count { it.status == TaskStatus.COMPLETED }
    val rejectedCount = maxOf(
        allTasks.count { it.status == TaskStatus.REJECTED },
        engineerProfile?.rejectedTasksCount ?: 0
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SolarBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Engineer Profile Header Card
        item {
            SolarCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SolarNetworkImage(
                            imageUrl = session.avatarUrl,
                            contentDescription = session.fullName,
                            fallbackDrawableRes = R.drawable.img_solar_engineer_service,
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = session.fullName.ifBlank { "مهندس الطاقة الشمسية" },
                                style = MaterialTheme.typography.titleLarge,
                                color = SolarTextPrimary
                            )
                            Text(
                                text = session.specialization.ifBlank { "مهندس تركيب وصيانة" },
                                style = MaterialTheme.typography.bodyMedium,
                                color = SolarGreenDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            EngineerAvailabilityBadge(availability)
                        }
                    }

                    HorizontalDivider(color = SolarBorderLight)
                    Text("تعديل حالة التوفر:", style = MaterialTheme.typography.titleSmall)
                    val isUpdatingAvailability = availabilityResult is NetworkResult.Loading
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(EngineerAvailability.AVAILABLE, EngineerAvailability.UNAVAILABLE).forEach { option ->
                            FilterChip(
                                selected = availability == option,
                                onClick = { engineerViewModel.updateAvailability(option) },
                                enabled = !isUpdatingAvailability,
                                label = { Text(option.arabicLabel) },
                                modifier = Modifier.testTag("eng_avail_${option.apiValue}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SolarGreenPrimary,
                                    selectedLabelColor = SolarWhite
                                )
                            )
                        }
                        FilterChip(
                            selected = availability == EngineerAvailability.BUSY,
                            onClick = { },
                            enabled = false,
                            label = { Text("مشغول (تلقائي)") },
                            modifier = Modifier.testTag("eng_avail_${EngineerAvailability.BUSY.apiValue}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarAmberSoft,
                                selectedLabelColor = SolarAmberAccent
                            )
                        )
                    }
                    Text(
                        text = "يمكنك التبديل يدوياً بين «متاح» و«غير نشط»، بينما تُحدّث حالة «مشغول» تلقائياً عند وجود مهمة نشطة.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarTextSecondary
                    )
                    when (val res = availabilityResult) {
                        NetworkResult.Loading -> Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(color = SolarGreenPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("جاري تحديث حالة التوفر...", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                        }
                        is NetworkResult.Success -> InlineResultBanner(res.message, isSuccess = true)
                        is NetworkResult.Error -> InlineResultBanner(res.arabicMessage, isSuccess = false)
                        else -> Unit
                    }
                }
            }
        }

        // Hero KPI Banner + Colored Dashboard Counters
        item {
            SolarHeroStatBanner(
                title = "إجمالي المهام المسندة",
                value = "${allTasks.size}",
                subtitle = "مكتملة: $completedCount • قيد التنفيذ: $inProgressCount",
                icon = Icons.Default.Engineering
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SolarStatTile(
                    title = "جديدة",
                    value = "$pendingCount",
                    accentColor = SolarYellowInfo,
                    softBackground = SolarYellowSoft,
                    icon = Icons.Default.HourglassEmpty,
                    modifier = Modifier.weight(1f)
                )
                SolarStatTile(
                    title = "مقبولة",
                    value = "$acceptedCount",
                    accentColor = SolarBlueInfo,
                    softBackground = SolarBlueSoft,
                    icon = Icons.Default.Assignment,
                    modifier = Modifier.weight(1f)
                )
                SolarStatTile(
                    title = "قيد التنفيذ",
                    value = "$inProgressCount",
                    accentColor = SolarAmberAccent,
                    softBackground = SolarAmberSoft,
                    icon = Icons.Default.PendingActions,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SolarStatTile(
                    title = "مكتملة",
                    value = "$completedCount",
                    accentColor = SolarGreenPrimary,
                    softBackground = SolarGreenLight,
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
                SolarStatTile(
                    title = "مرفوضة",
                    value = "$rejectedCount",
                    accentColor = SolarRedError,
                    softBackground = SolarRedSoft,
                    icon = Icons.Default.Cancel,
                    modifier = Modifier.weight(1f)
                )
                SolarStatTile(
                    title = "التقييم",
                    value = engineerProfile?.averageRating?.takeIf { it > 0.0 }?.let { "%.1f".format(it) } ?: "-",
                    accentColor = SolarPurpleStats,
                    softBackground = SolarPurpleSoft,
                    icon = Icons.Default.ThumbUp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Server-driven Engineer Dues Card
        item {
            SolarCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("eng_dues_summary_card")
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Payments, contentDescription = null, tint = SolarGreenDark)
                        Text("المستحقات والعمولات (من الخادم)", style = MaterialTheme.typography.titleMedium)
                    }
                    HorizontalDivider(color = SolarBorderLight)
                    EngineerMoneyRow(
                        label = "إجمالي المستحقات",
                        value = engineerProfile?.totalEarnings?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسلة من الخادم",
                        valueColor = SolarTextPrimary
                    )
                    EngineerMoneyRow(
                        label = "العمولة المخصومة",
                        value = engineerProfile?.commissionDeducted?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسلة من الخادم",
                        valueColor = SolarRedError
                    )
                    EngineerMoneyRow(
                        label = "صافي المستحق",
                        value = engineerProfile?.netDue?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسلة من الخادم",
                        valueColor = SolarGreenPrimary
                    )
                    val duesEntries = engineerProfile?.duesHistory.orEmpty()
                    if (duesEntries.isNotEmpty()) {
                        HorizontalDivider(color = SolarBorderLight)
                        Text("آخر الحركات المالية:", style = MaterialTheme.typography.labelLarge, color = SolarTextPrimary)
                        duesEntries.take(3).forEach { entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = entry.description.ifBlank { entry.serviceType.ifBlank { "مستحق خدمة" } },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SolarTextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                                entry.netDue?.let {
                                    Text(
                                        text = YemenLocaleUtils.formatYer(it),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = SolarGreenDark,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                    Text(
                        text = "تُعرض القيم والعمولات كما يرسلها خادم PHP دون أي نسب ثابتة داخل التطبيق.",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarTextSecondary
                    )
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("المهام المسندة إليك", style = MaterialTheme.typography.titleMedium)
                    IconButton(
                        onClick = { engineerViewModel.loadAssignedTasks(session.userId, session.engineerId, session.email, session.fullName) },
                        modifier = Modifier.testTag("eng_refresh_tasks_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث المهام", tint = SolarGreenDark)
                    }
                }
                OutlinedButton(onClick = onOpenTasks) {
                    Text("عرض كل المهام")
                }
            }
        }

        when (val state = tasksState) {
            NetworkResult.Loading -> item { LoadingStateView("جاري تحميل المهام المسندة...") }
            is NetworkResult.Error -> item {
                ErrorStateView(
                    error = state,
                    onRetry = { engineerViewModel.loadAssignedTasks(session.userId, session.engineerId, session.email, session.fullName) },
                    onOpenServerSettings = onOpenServerSettings
                )
            }
            is NetworkResult.Success -> {
                if (state.data.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "لا توجد مهام مسندة حالياً",
                            subtitle = "ستظهر هنا طلبات التركيب والصيانة المسندة لك من النظام."
                        )
                    }
                } else {
                    items(state.data.take(5), key = { "${it.serviceType.apiValue}_${it.id}" }) { task ->
                        EngineerTaskCard(task = task, onClick = { onOpenTaskDetail(task) })
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineerStatCard(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    SolarCard(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                color = SolarGreenPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = SolarTextSecondary
            )
        }
    }
}

@Composable
private fun EngineerMoneyRow(
    label: String,
    value: String,
    valueColor: androidx.compose.ui.graphics.Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SolarTextSecondary)
        Text(value, style = MaterialTheme.typography.titleSmall, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun EngineerTasksScreen(
    session: UserSession,
    engineerViewModel: EngineerViewModel,
    onOpenTaskDetail: (ServiceTask) -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val tasksState by engineerViewModel.tasksState.collectAsState()
    var statusFilter by rememberSaveable { mutableStateOf<TaskStatus?>(null) }
    var typeFilter by rememberSaveable { mutableStateOf<ServiceType?>(null) }

    LaunchedEffect(session.userId, session.engineerId) {
        engineerViewModel.loadAssignedTasks(session.userId, session.engineerId, session.email, session.fullName)
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(
                title = "المهام المسندة",
                actions = {
                    IconButton(
                        onClick = { engineerViewModel.loadAssignedTasks(session.userId, session.engineerId, session.email, session.fullName) },
                        modifier = Modifier.testTag("eng_tasks_refresh_button")
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = "تحديث المهام")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = typeFilter == null,
                    onClick = { typeFilter = null },
                    label = { Text("كل الأنواع") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolarGreenPrimary,
                        selectedLabelColor = SolarWhite
                    )
                )
                ServiceType.entries.forEach { sType ->
                    FilterChip(
                        selected = typeFilter == sType,
                        onClick = { typeFilter = sType },
                        label = { Text(sType.arabicLabel) },
                        modifier = Modifier.testTag("eng_type_filter_${sType.apiValue}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
                if (statusFilter != null || typeFilter != null) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            statusFilter = null
                            typeFilter = null
                        },
                        label = { Text("إعادة ضبط") },
                        modifier = Modifier.testTag("eng_tasks_reset_filter")
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = statusFilter == null,
                    onClick = { statusFilter = null },
                    label = { Text("كل الحالات") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolarGreenPrimary,
                        selectedLabelColor = SolarWhite
                    )
                )
                listOf(
                    TaskStatus.PENDING,
                    TaskStatus.ACCEPTED,
                    TaskStatus.IN_PROGRESS,
                    TaskStatus.REPORT_SUBMITTED,
                    TaskStatus.COMPLETED,
                    TaskStatus.REJECTED,
                    TaskStatus.CANCELLED
                ).forEach { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.arabicLabel) },
                        modifier = Modifier.testTag("eng_status_filter_${st.apiValue}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (val state = tasksState) {
                NetworkResult.Loading -> LoadingStateView("جاري تحميل المهام...")
                is NetworkResult.Error -> ErrorStateView(
                    error = state,
                    onRetry = { engineerViewModel.loadAssignedTasks(session.userId, session.engineerId, session.email, session.fullName) },
                    onOpenServerSettings = onOpenServerSettings
                )
                is NetworkResult.Success -> {
                    val filtered = state.data.filter { task ->
                        val typeMatch = typeFilter == null || task.serviceType == typeFilter
                        val statusMatch = when (statusFilter) {
                            null -> true
                            TaskStatus.PENDING -> task.status.isAwaitingEngineerAction
                            else -> task.status == statusFilter
                        }
                        typeMatch && statusMatch
                    }
                    if (filtered.isEmpty()) {
                        val hasFilter = statusFilter != null || typeFilter != null
                        EmptyStateView(
                            title = if (hasFilter) "لا توجد مهام مطابقة" else "لا توجد مهام مسندة حالياً",
                            subtitle = if (hasFilter) "جرّب تغيير التصفية أو إعادة ضبط الفلتر." else "ستظهر هنا طلبات التركيب والصيانة المسندة لك.",
                            actionLabel = if (hasFilter) "إعادة ضبط الفلتر" else null,
                            onActionClick = if (hasFilter) {
                                {
                                    statusFilter = null
                                    typeFilter = null
                                }
                            } else {
                                null
                            }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(filtered, key = { "${it.serviceType.apiValue}_${it.id}" }) { task ->
                                EngineerTaskCard(task = task, onClick = { onOpenTaskDetail(task) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EngineerTaskCard(
    task: ServiceTask,
    onClick: () -> Unit
) {
    SolarCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${task.serviceType.arabicLabel} (${task.requestNumber})",
                    style = MaterialTheme.typography.titleSmall,
                    color = SolarTextPrimary
                )
                TaskStatusBadge(task.status)
            }
            if (task.clientName.isNotBlank()) {
                Text("العميل: ${task.clientName}", style = MaterialTheme.typography.bodyMedium)
            }
            if (task.location.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp), tint = SolarTextSecondary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(task.location, style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                }
            }
            if (!task.clientPhone.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(16.dp), tint = SolarGreenDark)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("الهاتف: ${task.clientPhone}", style = MaterialTheme.typography.bodySmall, color = SolarGreenDark)
                }
            }
            val createdDisplay = YemenLocaleUtils.formatServerDateTime(task.createdAt)
            if (createdDisplay.isNotBlank()) {
                Text("تاريخ الإنشاء: $createdDisplay", style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
            }
            val prefDisplay = YemenLocaleUtils.formatPreferredDate(task.requestedDate)
            if (prefDisplay.isNotBlank()) {
                Text("التاريخ المطلوب: $prefDisplay", style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
            }
            if (task.autoAssigned) {
                StatusPill("تعيين تلقائي", SolarAmberSoft, SolarAmberAccent)
            }
            if (task.cancellationStatus != CancellationRequestStatus.NONE) {
                CancellationStatusBanner(
                    status = task.cancellationStatus,
                    reason = task.cancellationReason,
                    adminNote = task.cancellationAdminNote,
                    requestedAt = task.cancellationRequestedAt,
                    decidedAt = task.cancellationDecidedAt
                )
            }
        }
    }
}

@Composable
fun EngineerTaskDetailScreen(
    session: UserSession,
    engineerViewModel: EngineerViewModel,
    onBackClick: () -> Unit
) {
    val task by engineerViewModel.selectedTask.collectAsState()
    val actionResult by engineerViewModel.taskActionResult.collectAsState()

    var technicalReport by rememberSaveable(task?.id) {
        mutableStateOf(task?.technicalReport.orEmpty())
    }
    var executionDate by rememberSaveable(task?.id) {
        mutableStateOf(task?.executionDate.orEmpty())
    }
    var beforeImageUris by remember(task?.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var afterImageUris by remember(task?.id) { mutableStateOf<List<Uri>>(emptyList()) }
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectReason by remember { mutableStateOf("") }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(title = "تفاصيل المهمة", onBackClick = {
                engineerViewModel.clearTaskActionResult()
                onBackClick()
            })
        }
    ) { innerPadding ->
        val currentTask = task
        if (currentTask == null) {
            EmptyStateView(
                title = "لم يتم اختيار مهمة",
                subtitle = "عد إلى قائمة المهام واختر مهمة لعرض تفاصيلها.",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 600.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("رقم الطلب: ${currentTask.requestNumber}", style = MaterialTheme.typography.titleMedium)
                            TaskStatusBadge(currentTask.status)
                        }
                        Text("نوع الخدمة: ${currentTask.serviceType.arabicLabel}", style = MaterialTheme.typography.bodyMedium, color = SolarGreenDark)
                        Text("اسم العميل: ${currentTask.clientName.ifBlank { "-" }}", style = MaterialTheme.typography.bodyMedium)
                        Text("موقع العميل: ${currentTask.location.ifBlank { "-" }}", style = MaterialTheme.typography.bodyMedium)
                        if (!currentTask.clientPhone.isNullOrBlank()) {
                            Text("رقم الهاتف: ${currentTask.clientPhone}", style = MaterialTheme.typography.bodyMedium, color = SolarGreenDark)
                        } else {
                            Text("رقم الهاتف: محجوب حسب صلاحيات النظام", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                        }
                        val createdFmt = YemenLocaleUtils.formatServerDateTime(currentTask.createdAt)
                        if (createdFmt.isNotBlank()) {
                            Text("تاريخ الإنشاء: $createdFmt", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                        }
                        val prefFmt = YemenLocaleUtils.formatPreferredDate(currentTask.requestedDate)
                        if (prefFmt.isNotBlank()) {
                            Text("التاريخ المطلوب للزيارة: $prefFmt", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                        }
                        if (currentTask.autoAssigned) {
                            Text("طريقة الإسناد: تعيين تلقائي عادل من الخادم", style = MaterialTheme.typography.labelMedium, color = SolarAmberAccent)
                        }
                        if (currentTask.cancellationStatus != CancellationRequestStatus.NONE) {
                            CancellationStatusBanner(
                                status = currentTask.cancellationStatus,
                                reason = currentTask.cancellationReason,
                                adminNote = currentTask.cancellationAdminNote,
                                requestedAt = currentTask.cancellationRequestedAt,
                                decidedAt = currentTask.cancellationDecidedAt
                            )
                        }
                        HorizontalDivider(color = SolarBorderLight)
                        if (currentTask.systemDetails.isNotBlank()) {
                            Text("تفاصيل المنظومة: ${currentTask.systemDetails}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (currentTask.roofType.isNotBlank()) {
                            Text("نوع السطح: ${currentTask.roofType}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (currentTask.issueType.isNotBlank()) {
                            Text("نوع المشكلة: ${currentTask.issueType}", style = MaterialTheme.typography.bodyMedium)
                        }
                        if (currentTask.serviceType == com.smartsolar.app.domain.model.ServiceType.MAINTENANCE) {
                            val priorityLabel = when (currentTask.priority.lowercase()) {
                                "high" -> "عاجلة"
                                "low" -> "منخفضة"
                                else -> "متوسطة"
                            }
                            Text("الأولوية: $priorityLabel", style = MaterialTheme.typography.bodyMedium, color = SolarAmberAccent)
                        }
                        Text("الوصف / العمل المطلوب:", style = MaterialTheme.typography.titleSmall)
                        Text(currentTask.description.ifBlank { "لا يوجد وصف إضافي." }, style = MaterialTheme.typography.bodyMedium, color = SolarTextSecondary)
                        if (currentTask.imageUrl.isNotBlank()) {
                            HorizontalDivider(color = SolarBorderLight)
                            val imgLabel = if (currentTask.serviceType == com.smartsolar.app.domain.model.ServiceType.MAINTENANCE) {
                                "صورة العطل المرفقة:"
                            } else {
                                "صورة موقع التركيب المرفقة:"
                            }
                            Text(imgLabel, style = MaterialTheme.typography.titleSmall)
                            SolarNetworkImage(
                                imageUrl = currentTask.imageUrl,
                                contentDescription = imgLabel,
                                fallbackDrawableRes = R.drawable.img_solar_engineer_service,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(190.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .testTag("eng_task_attached_image")
                            )
                        }
                        if (currentTask.rejectionReason.isNotBlank()) {
                            InlineResultBanner(
                                message = "سبب الرفض: ${currentTask.rejectionReason}",
                                isSuccess = false
                            )
                        }
                        if (currentTask.engineerFee != null || currentTask.commissionDeducted != null || currentTask.netDue != null) {
                            HorizontalDivider(color = SolarBorderLight)
                            Text("مستحقات المهمة (من الخادم):", style = MaterialTheme.typography.titleSmall)
                            currentTask.engineerFee?.let {
                                EngineerMoneyRow("أتعاب المهندس", YemenLocaleUtils.formatYer(it), SolarTextPrimary)
                            }
                            currentTask.commissionDeducted?.let {
                                EngineerMoneyRow("العمولة المخصومة", YemenLocaleUtils.formatYer(it), SolarRedError)
                            }
                            currentTask.netDue?.let {
                                EngineerMoneyRow("صافي المستحق", YemenLocaleUtils.formatYer(it), SolarGreenPrimary)
                            }
                        }
                    }
                }

                // 11-Stage Progress Tracking Timeline
                SolarCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("eng_task_tracking_timeline_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("مسار متابعة تنفيذ الطلب (11 مرحلة)", style = MaterialTheme.typography.titleMedium)
                        TrackingTimelineView(
                            steps = currentTask.buildTrackingSteps(),
                            cancellationStatus = currentTask.cancellationStatus,
                            cancellationReason = currentTask.cancellationReason,
                            cancellationAdminNote = currentTask.cancellationAdminNote,
                            cancellationRequestedAt = currentTask.cancellationRequestedAt,
                            cancellationDecidedAt = currentTask.cancellationDecidedAt
                        )
                    }
                }

                // Uploaded server photos preview (before/after)
                if (currentTask.beforeImages.isNotEmpty() || currentTask.afterImages.isNotEmpty()) {
                    SolarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("الصور المرفوعة سابقاً على الخادم", style = MaterialTheme.typography.titleMedium)
                            if (currentTask.beforeImages.isNotEmpty()) {
                                Text("صور قبل العمل:", style = MaterialTheme.typography.titleSmall)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(currentTask.beforeImages) { imgUrl ->
                                        SolarNetworkImage(
                                            imageUrl = imgUrl,
                                            contentDescription = "صورة قبل العمل",
                                            fallbackDrawableRes = R.drawable.img_solar_engineer_service,
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }
                            }
                            if (currentTask.afterImages.isNotEmpty()) {
                                Text("صور بعد العمل:", style = MaterialTheme.typography.titleSmall)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(currentTask.afterImages) { imgUrl ->
                                        SolarNetworkImage(
                                            imageUrl = imgUrl,
                                            contentDescription = "صورة بعد العمل",
                                            fallbackDrawableRes = R.drawable.img_solar_engineer_service,
                                            modifier = Modifier
                                                .size(92.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("التقرير الفني وتحديث الحالة", style = MaterialTheme.typography.titleMedium)

                        when (val res = actionResult) {
                            is NetworkResult.Success -> InlineResultBanner(res.message, isSuccess = true)
                            is NetworkResult.Error -> InlineResultBanner(res.arabicMessage, isSuccess = false)
                            else -> Unit
                        }

                        val isUpdating = actionResult is NetworkResult.Loading
                        if (isUpdating) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(color = SolarGreenPrimary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("جاري التحديث...")
                            }
                        }

                        if (currentTask.status.isAwaitingEngineerAction) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (currentTask.canAccept) {
                                    Button(
                                        onClick = {
                                            engineerViewModel.acceptTask(
                                                currentTask,
                                                session.userId,
                                                session.engineerId,
                                                session.email,
                                                session.fullName
                                            )
                                        },
                                        enabled = !isUpdating,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("eng_accept_task_button"),
                                        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                                    ) {
                                        Icon(Icons.Default.ThumbUp, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("قبول المهمة")
                                    }
                                }
                                OutlinedButton(
                                    onClick = { showRejectDialog = true },
                                    enabled = !isUpdating,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("eng_reject_task_button"),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = SolarRedError)
                                ) {
                                    Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("رفض المهمة")
                                }
                            }
                        }

                        if (currentTask.status == TaskStatus.ACCEPTED || currentTask.status.isAwaitingEngineerAction) {
                            OutlinedButton(
                                onClick = {
                                    engineerViewModel.updateTaskProgress(
                                        currentTask,
                                        TaskStatus.IN_PROGRESS,
                                        technicalReport,
                                        session.userId,
                                        session.engineerId,
                                        session.email,
                                        session.fullName
                                    )
                                },
                                enabled = !isUpdating,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("eng_start_task_button")
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تحديث إلى: قيد التنفيذ")
                            }
                        }

                        val canSubmitReport = currentTask.status !in setOf(
                            TaskStatus.COMPLETED,
                            TaskStatus.CANCELLED,
                            TaskStatus.REJECTED
                        )
                        if (canSubmitReport) {
                            HorizontalDivider(color = SolarBorderLight)
                            SolarDatePickerField(
                                selectedDateIso = executionDate,
                                onDateSelected = { executionDate = it },
                                label = "تاريخ التنفيذ",
                                placeholder = "اختر تاريخ تنفيذ الخدمة",
                                testTag = "eng_execution_date_picker"
                            )
                            OutlinedTextField(
                                value = technicalReport,
                                onValueChange = { technicalReport = it },
                                label = { Text("تقرير الإنجاز / الملاحظات الهندسية") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("eng_task_report_input")
                            )
                            if (currentTask.requiresPhotos) {
                                StatusPill(
                                    label = "إرفاق صور قبل وبعد العمل مطلوب لهذا الطلب",
                                    background = SolarRedSoft,
                                    foreground = SolarRedError
                                )
                            }
                            BeforeAfterPhotoPickerField(
                                label = "صور قبل العمل",
                                photoTypeTag = "before",
                                selectedUris = beforeImageUris,
                                onImagesChanged = { beforeImageUris = it }
                            )
                            BeforeAfterPhotoPickerField(
                                label = "صور بعد العمل",
                                photoTypeTag = "after",
                                selectedUris = afterImageUris,
                                onImagesChanged = { afterImageUris = it }
                            )
                            Button(
                                onClick = {
                                    engineerViewModel.submitCompletionReport(
                                        task = currentTask,
                                        reportText = technicalReport,
                                        executionDate = executionDate,
                                        beforeImageUris = beforeImageUris,
                                        afterImageUris = afterImageUris,
                                        currentUserId = session.userId,
                                        currentEngineerId = session.engineerId,
                                        currentEmail = session.email,
                                        currentFullName = session.fullName
                                    )
                                },
                                enabled = !isUpdating,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("eng_complete_task_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenDark)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إرسال تقرير الإنجاز لمراجعة الإدارة")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRejectDialog && task != null) {
        val currentTask = task!!
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("رفض المهمة") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "هل تريد رفض المهمة رقم ${currentTask.requestNumber}؟ يمكنك توضيح السبب لإرساله للإدارة:",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = rejectReason,
                        onValueChange = { rejectReason = it },
                        label = { Text("سبب الرفض (اختياري)") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth().testTag("eng_reject_reason_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showRejectDialog = false
                        engineerViewModel.rejectTask(
                            task = currentTask,
                            reason = rejectReason.trim(),
                            currentUserId = session.userId,
                            currentEngineerId = session.engineerId,
                            currentEmail = session.email,
                            currentFullName = session.fullName
                        )
                        rejectReason = ""
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarRedError),
                    modifier = Modifier.testTag("eng_confirm_reject_button")
                ) {
                    Text("تأكيد الرفض")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("تراجع")
                }
            }
        )
    }
}

@Composable
fun EngineerRatingsScreen(
    session: UserSession,
    engineerViewModel: EngineerViewModel,
    onOpenServerSettings: () -> Unit
) {
    val ratingsState by engineerViewModel.ratingsState.collectAsState()

    val targetEngineerId = session.engineerId.takeIf { it > 0L } ?: session.userId

    LaunchedEffect(session.userId, session.engineerId) {
        engineerViewModel.loadEngineerRatings(targetEngineerId)
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = { SmartSolarTopBar(title = "تقييمات العملاء") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            when (val state = ratingsState) {
                NetworkResult.Loading -> LoadingStateView("جاري تحميل التقييمات...")
                is NetworkResult.Error -> {
                    ErrorStateView(
                        error = state,
                        onRetry = { engineerViewModel.loadEngineerRatings(targetEngineerId) },
                        onOpenServerSettings = onOpenServerSettings
                    )
                }
                is NetworkResult.Success -> {
                    val ratings = state.data
                    val avg = if (ratings.isEmpty()) 0.0 else ratings.map { it.stars }.average()
                    SolarCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("متوسط التقييم العام", style = MaterialTheme.typography.titleMedium)
                                Text("عدد التقييمات: ${ratings.size}", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                            }
                            RatingStarsDisplay(rating = avg, count = ratings.size)
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    if (ratings.isEmpty()) {
                        EmptyStateView(
                            title = "لا توجد تقييمات بعد",
                            subtitle = "ستظهر هنا تقييمات وتعليقات العملاء بعد إكمال خدماتهم."
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(ratings, key = { it.id }) { rating ->
                                SolarCard(modifier = Modifier.fillMaxWidth()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(rating.clientName, style = MaterialTheme.typography.titleSmall)
                                            RatingStarsDisplay(rating = rating.stars.toDouble())
                                        }
                                        if (rating.comment.isNotBlank()) {
                                            Text(rating.comment, style = MaterialTheme.typography.bodyMedium, color = SolarTextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
