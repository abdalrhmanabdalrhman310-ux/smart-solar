package com.smartsolar.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.domain.model.CancellationRequestStatus
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.OrderStatus
import com.smartsolar.app.domain.model.ProductRating
import com.smartsolar.app.domain.model.SellerRatingSubmitResult
import com.smartsolar.app.domain.model.TaskStatus
import com.smartsolar.app.domain.model.TrackingStepState
import com.smartsolar.app.domain.model.TrackingStepUi
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.smartsolar.app.ui.theme.SolarAmberAccent
import com.smartsolar.app.ui.theme.SolarAmberSoft
import com.smartsolar.app.ui.theme.SolarBlueInfo
import com.smartsolar.app.ui.theme.SolarBlueSoft
import com.smartsolar.app.ui.theme.SolarBorderLight
import com.smartsolar.app.ui.theme.SolarGrayMuted
import com.smartsolar.app.ui.theme.SolarGraySoft
import com.smartsolar.app.ui.theme.SolarGreenDark
import com.smartsolar.app.ui.theme.SolarGreenLight
import com.smartsolar.app.ui.theme.SolarGreenPrimary
import com.smartsolar.app.ui.theme.SolarRedError
import com.smartsolar.app.ui.theme.SolarRedSoft
import com.smartsolar.app.ui.theme.SolarTextPrimary
import com.smartsolar.app.ui.theme.SolarTextSecondary
import com.smartsolar.app.ui.theme.SolarWhite
import com.smartsolar.app.ui.theme.SolarYellowSoft
import androidx.compose.material3.HorizontalDivider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmartSolarTopBar(
    title: String,
    onBackClick: (() -> Unit)? = null,
    actions: @Composable () -> Unit = {}
) {
    Column {
        CenterAlignedTopAppBar(
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = SolarTextPrimary,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            navigationIcon = {
                if (onBackClick != null) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("top_bar_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "رجوع",
                            tint = SolarTextPrimary
                        )
                    }
                }
            },
            actions = { actions() },
            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = SolarWhite,
                titleContentColor = SolarTextPrimary
            )
        )
        HorizontalDivider(thickness = 1.dp, color = SolarBorderLight)
    }
}

@Composable
fun SolarCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val cardModifier = if (onClick != null) {
        modifier.clickable(onClick = onClick)
    } else {
        modifier
    }
    Card(
        modifier = cardModifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SolarWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, SolarBorderLight)
    ) {
        Box(modifier = Modifier.padding(contentPadding)) {
            content()
        }
    }
}

@Composable
fun SolarNetworkImage(
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    fallbackDrawableRes: Int = R.drawable.img_solar_empty_state,
    contentScale: ContentScale = ContentScale.Crop
) {
    if (imageUrl.isNotBlank()) {
        AsyncImage(
            model = imageUrl,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            placeholder = painterResource(id = fallbackDrawableRes),
            error = painterResource(id = fallbackDrawableRes)
        )
    } else {
        Image(
            painter = painterResource(id = fallbackDrawableRes),
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale
        )
    }
}

@Composable
fun LoadingStateView(
    message: String = "جاري تحميل البيانات...",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        CircularProgressIndicator(color = SolarGreenPrimary)
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = SolarTextSecondary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun EmptyStateView(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_solar_empty_state),
            contentDescription = title,
            modifier = Modifier
                .size(140.dp)
                .clip(RoundedCornerShape(20.dp)),
            contentScale = ContentScale.Crop
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = SolarTextPrimary,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = SolarTextSecondary,
            textAlign = TextAlign.Center
        )
        if (actionLabel != null && onActionClick != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onActionClick,
                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
            ) {
                Text(actionLabel)
            }
        }
    }
}

@Composable
fun ErrorStateView(
    error: NetworkResult.Error,
    onRetry: (() -> Unit)? = null,
    onOpenServerSettings: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val icon: ImageVector = when (error.type) {
        NetworkErrorType.NO_INTERNET -> Icons.Default.CloudOff
        NetworkErrorType.SERVER_URL_NOT_CONFIGURED -> Icons.Default.Settings
        else -> Icons.Default.ErrorOutline
    }
    SolarCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(SolarRedSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = "حالة الخطأ",
                    tint = SolarRedError,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = error.arabicMessage,
                style = MaterialTheme.typography.titleSmall,
                color = SolarTextPrimary,
                textAlign = TextAlign.Center
            )
            if (error.phpEndpoint.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "نقطة التكامل: solar-admin/api/${error.phpEndpoint}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
            if (error.needsPhpConfirmation) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = SolarAmberSoft,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = SolarAmberAccent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "تحتاج هذه العملية لتأكيد تنسيق الحقول من ملف PHP الأصلي.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarTextPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (onRetry != null) {
                    Button(
                        onClick = onRetry,
                        modifier = Modifier.testTag("error_retry_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                    ) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إعادة المحاولة")
                    }
                }
                if (onOpenServerSettings != null) {
                    OutlinedButton(
                        onClick = onOpenServerSettings,
                        modifier = Modifier.testTag("error_server_settings_button")
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("إعدادات الخادم")
                    }
                }
            }
        }
    }
}

@Composable
fun InlineResultBanner(
    message: String,
    isSuccess: Boolean,
    modifier: Modifier = Modifier
) {
    val bg = if (isSuccess) SolarGreenLight else SolarRedSoft
    val fg = if (isSuccess) SolarGreenDark else SolarRedError
    val icon = if (isSuccess) Icons.Default.CheckCircle else Icons.Default.ErrorOutline
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(20.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = fg,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun EngineerAvailabilityBadge(availability: EngineerAvailability) {
    val (bg, fg) = when (availability) {
        EngineerAvailability.AVAILABLE -> SolarGreenLight to SolarGreenDark
        EngineerAvailability.BUSY -> SolarRedSoft to SolarRedError
        EngineerAvailability.UNAVAILABLE -> SolarGraySoft to SolarTextSecondary
    }
    StatusPill(label = availability.arabicLabel, background = bg, foreground = fg)
}

@Composable
fun TaskStatusBadge(status: TaskStatus) {
    val (bg, fg) = when (status) {
        TaskStatus.PENDING,
        TaskStatus.AWAITING_ASSIGNMENT,
        TaskStatus.AWAITING_ADMIN_APPROVAL,
        TaskStatus.AWAITING_CLIENT_CONFIRMATION -> SolarYellowSoft to Color(0xFF9E7700)
        TaskStatus.UNDER_REVIEW,
        TaskStatus.ASSIGNED,
        TaskStatus.ACCEPTED,
        TaskStatus.REPORT_SUBMITTED,
        TaskStatus.ADMIN_APPROVED -> SolarBlueSoft to SolarBlueInfo
        TaskStatus.IN_PROGRESS -> SolarAmberSoft to SolarAmberAccent
        TaskStatus.COMPLETED -> SolarGreenLight to SolarGreenDark
        TaskStatus.CANCELLED,
        TaskStatus.REJECTED -> SolarRedSoft to SolarRedError
    }
    StatusPill(label = status.arabicLabel, background = bg, foreground = fg)
}

@Composable
fun OrderStatusBadge(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.PENDING -> SolarYellowSoft to Color(0xFF9E7700)
        OrderStatus.CONFIRMED, OrderStatus.PROCESSING -> SolarAmberSoft to SolarAmberAccent
        OrderStatus.SHIPPED -> SolarBlueSoft to SolarBlueInfo
        OrderStatus.DELIVERED, OrderStatus.COMPLETED -> SolarGreenLight to SolarGreenDark
        OrderStatus.CANCELLED -> SolarRedSoft to SolarRedError
    }
    StatusPill(label = status.arabicLabel, background = bg, foreground = fg)
}

@Composable
fun CancellationStatusBanner(
    status: CancellationRequestStatus,
    reason: String = "",
    adminNote: String = "",
    requestedAt: String = "",
    decidedAt: String = "",
    modifier: Modifier = Modifier
) {
    if (status == CancellationRequestStatus.NONE) return
    val (bg, fg, icon) = when (status) {
        CancellationRequestStatus.PENDING -> Triple(SolarAmberSoft, SolarAmberAccent, Icons.Default.HourglassEmpty)
        CancellationRequestStatus.APPROVED -> Triple(SolarRedSoft, SolarRedError, Icons.Default.Cancel)
        CancellationRequestStatus.REJECTED -> Triple(SolarBlueSoft, SolarBlueInfo, Icons.Default.Info)
        CancellationRequestStatus.NONE -> return
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = bg,
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
                Text(
                    text = status.arabicLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = fg,
                    fontWeight = FontWeight.Bold
                )
            }
            if (reason.isNotBlank()) {
                Text(
                    text = "سبب الإلغاء: $reason",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextPrimary
                )
            }
            if (adminNote.isNotBlank()) {
                Text(
                    text = "قرار الإدارة: $adminNote",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextPrimary,
                    fontWeight = FontWeight.Medium
                )
            }
            val formattedReq = YemenLocaleUtils.formatServerDateTime(requestedAt)
            if (formattedReq.isNotBlank()) {
                Text(
                    text = "تاريخ طلب الإلغاء: $formattedReq",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarTextSecondary
                )
            }
            val formattedDec = YemenLocaleUtils.formatServerDateTime(decidedAt)
            if (formattedDec.isNotBlank()) {
                Text(
                    text = "تاريخ قرار الإدارة: $formattedDec",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarTextSecondary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SolarDatePickerField(
    selectedDateIso: String,
    onDateSelected: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "اضغط لاختيار التاريخ",
    testTag: String = "date_picker_field"
) {
    var showDialog by remember { mutableStateOf(false) }
    val displayText = remember(selectedDateIso) {
        YemenLocaleUtils.formatPreferredDate(selectedDateIso)
    }

    Box(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = displayText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            placeholder = { Text(placeholder) },
            leadingIcon = {
                IconButton(onClick = { showDialog = true }) {
                    Icon(Icons.Default.CalendarToday, contentDescription = label, tint = SolarGreenPrimary)
                }
            },
            trailingIcon = {
                if (selectedDateIso.isNotBlank()) {
                    IconButton(onClick = { onDateSelected("") }) {
                        Icon(Icons.Default.Close, contentDescription = "مسح التاريخ")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = if (selectedDateIso.isNotBlank()) 44.dp else 0.dp)
                .clickable { showDialog = true }
        )
    }

    if (showDialog) {
        val initialMillis = remember(selectedDateIso) {
            YemenLocaleUtils.parseIsoDateToUtcMillis(selectedDateIso) ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDialog = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onDateSelected(YemenLocaleUtils.formatUtcMillisToIsoDate(millis))
                        }
                        showDialog = false
                    }
                ) {
                    Text("تأكيد", color = SolarGreenPrimary, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("إلغاء")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
fun TrackingTimelineView(
    steps: List<TrackingStepUi>,
    cancellationStatus: CancellationRequestStatus = CancellationRequestStatus.NONE,
    cancellationReason: String = "",
    cancellationAdminNote: String = "",
    cancellationRequestedAt: String = "",
    cancellationDecidedAt: String = "",
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CancellationStatusBanner(
            status = cancellationStatus,
            reason = cancellationReason,
            adminNote = cancellationAdminNote,
            requestedAt = cancellationRequestedAt,
            decidedAt = cancellationDecidedAt
        )

        Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
            steps.forEachIndexed { index, step ->
                val isLast = index == steps.lastIndex
                val (circleBg, circleFg, titleColor) = when (step.state) {
                    TrackingStepState.COMPLETED -> Triple(SolarGreenLight, SolarGreenDark, SolarTextPrimary)
                    TrackingStepState.CURRENT -> Triple(SolarGreenPrimary, SolarWhite, SolarGreenDark)
                    TrackingStepState.WAITING -> Triple(SolarAmberSoft, SolarAmberAccent, SolarAmberAccent)
                    TrackingStepState.CANCELLED -> Triple(SolarRedSoft, SolarRedError, SolarTextSecondary)
                    TrackingStepState.PENDING -> Triple(SolarGraySoft, SolarGrayMuted, SolarTextSecondary)
                }
                val connectorColor = if (step.state == TrackingStepState.COMPLETED) SolarGreenPrimary else SolarBorderLight
                val formattedTs = YemenLocaleUtils.formatServerDateTime(step.timestamp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.width(32.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(circleBg),
                            contentAlignment = Alignment.Center
                        ) {
                            when (step.state) {
                                TrackingStepState.COMPLETED -> Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = step.title,
                                    tint = circleFg,
                                    modifier = Modifier.size(18.dp)
                                )
                                TrackingStepState.CURRENT -> Icon(
                                    Icons.Default.Schedule,
                                    contentDescription = step.title,
                                    tint = circleFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                TrackingStepState.WAITING -> Icon(
                                    Icons.Default.HourglassEmpty,
                                    contentDescription = step.title,
                                    tint = circleFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                TrackingStepState.CANCELLED -> Icon(
                                    Icons.Default.Cancel,
                                    contentDescription = step.title,
                                    tint = circleFg,
                                    modifier = Modifier.size(16.dp)
                                )
                                TrackingStepState.PENDING -> Text(
                                    text = "${step.stepNumber}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = circleFg,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        if (!isLast) {
                            Box(
                                modifier = Modifier
                                    .width(2.dp)
                                    .height(28.dp)
                                    .background(connectorColor)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(bottom = if (isLast) 4.dp else 14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = step.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = titleColor,
                                fontWeight = if (step.state == TrackingStepState.CURRENT || step.state == TrackingStepState.COMPLETED) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                modifier = Modifier.weight(1f)
                            )
                            when (step.state) {
                                TrackingStepState.CURRENT -> StatusPill("المرحلة الحالية", SolarGreenLight, SolarGreenDark)
                                TrackingStepState.WAITING -> StatusPill("بانتظار التعيين", SolarAmberSoft, SolarAmberAccent)
                                else -> Unit
                            }
                        }

                        if (formattedTs.isNotBlank()) {
                            Text(
                                text = formattedTs,
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarTextSecondary
                            )
                        }
                        if (step.note.isNotBlank()) {
                            Text(
                                text = step.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarTextPrimary
                            )
                        }
                        if (step.updatedBy.isNotBlank()) {
                            Text(
                                text = "بواسطة: ${step.updatedBy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarTextSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = background,
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = foreground,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun RatingStarsDisplay(
    rating: Double,
    count: Int? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        for (i in 1..5) {
            Icon(
                imageVector = if (i <= rating.toInt()) Icons.Default.Star else Icons.Outlined.StarBorder,
                contentDescription = null,
                tint = SolarAmberAccent,
                modifier = Modifier.size(16.dp)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = if (count != null) "${"%.1f".format(rating)} ($count)" else "${"%.1f".format(rating)}",
            style = MaterialTheme.typography.labelMedium,
            color = SolarTextSecondary
        )
    }
}

@Composable
fun YemeniCitySelectorField(
    city: String,
    onCityChanged: (String) -> Unit,
    label: String = "المدينة / المحافظة",
    modifier: Modifier = Modifier,
    inputTestTag: String = "city_input"
) {
    var expanded by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    val governorates = com.smartsolar.app.domain.model.YemenLocaleUtils.YEMEN_GOVERNORATES

    Column(modifier = modifier.fillMaxWidth()) {
        androidx.compose.material3.OutlinedTextField(
            value = city,
            onValueChange = onCityChanged,
            label = { Text(label) },
            placeholder = { Text("اختر أو اكتب اسم المدينة (مثلاً: صنعاء)") },
            singleLine = true,
            trailingIcon = {
                androidx.compose.material3.TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("${inputTestTag}_dropdown_btn")
                ) {
                    Text(if (expanded) "إخفاء" else "المحافظات", style = MaterialTheme.typography.labelSmall)
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .testTag(inputTestTag)
        )
        androidx.compose.material3.DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            governorates.forEach { gov ->
                androidx.compose.material3.DropdownMenuItem(
                    text = { Text(gov) },
                    onClick = {
                        onCityChanged(gov)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
fun GuestAuthPromptCard(
    title: String,
    subtitle: String,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null
) {
    SolarCard(
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(SolarGreenLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = title,
                    tint = SolarGreenDark,
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = SolarTextPrimary,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = SolarTextSecondary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onLoginClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("guest_prompt_login_button"),
                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("تسجيل الدخول أو إنشاء حساب", style = MaterialTheme.typography.labelLarge)
            }
            if (secondaryActionLabel != null && onSecondaryAction != null) {
                OutlinedButton(
                    onClick = onSecondaryAction,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(secondaryActionLabel)
                }
            }
        }
    }
}

@Composable
fun RateProductDialog(
    productName: String,
    submitState: NetworkResult<ProductRating>?,
    onSubmit: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var stars by rememberSaveable(productName) { mutableIntStateOf(5) }
    var comment by rememberSaveable(productName) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تقييم المنتج: $productName") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اختر تقييمك للمنتج من 1 إلى 5 نجوم:")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..5) {
                        IconButton(
                            onClick = { stars = i },
                            modifier = Modifier.testTag("product_rating_star_$i")
                        ) {
                            Icon(
                                imageVector = if (i <= stars) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$i نجوم",
                                tint = SolarAmberAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("رأيك حول جودة المنتج (اختياري)") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_rating_comment_input")
                )
                when (submitState) {
                    is NetworkResult.Success -> InlineResultBanner(submitState.message, isSuccess = true)
                    is NetworkResult.Error -> InlineResultBanner(submitState.arabicMessage, isSuccess = false)
                    else -> Unit
                }
            }
        },
        confirmButton = {
            if (submitState is NetworkResult.Success) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                ) {
                    Text("تم")
                }
            } else {
                Button(
                    onClick = { onSubmit(stars, comment) },
                    enabled = submitState !is NetworkResult.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                    modifier = Modifier.testTag("product_rating_submit_button")
                ) {
                    Text(if (submitState is NetworkResult.Loading) "جاري الإرسال..." else "إرسال التقييم")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun RateSellerDialog(
    sellerName: String,
    submitState: NetworkResult<SellerRatingSubmitResult>?,
    onSubmit: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var stars by rememberSaveable(sellerName) { mutableIntStateOf(5) }
    var comment by rememberSaveable(sellerName) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("rate_seller_dialog"),
        title = {
            Text(
                if (sellerName.isNotBlank()) "تقييم البائع: $sellerName" else "تقييم البائع"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اختر تقييمك للبائع من 1 إلى 5 نجوم:")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..5) {
                        IconButton(
                            onClick = { stars = i },
                            modifier = Modifier.testTag("rate_seller_star_$i")
                        ) {
                            Icon(
                                imageVector = if (i <= stars) Icons.Default.Star else Icons.Outlined.StarBorder,
                                contentDescription = "$i نجوم",
                                tint = SolarAmberAccent,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text("تعليقك حول التعامل وسرعة التجهيز (اختياري)") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("rate_seller_comment_input")
                )
                when (submitState) {
                    is NetworkResult.Success -> InlineResultBanner(submitState.message, isSuccess = true)
                    is NetworkResult.Error -> InlineResultBanner(submitState.arabicMessage, isSuccess = false)
                    else -> Unit
                }
            }
        },
        confirmButton = {
            if (submitState is NetworkResult.Success) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                ) {
                    Text("تم")
                }
            } else {
                Button(
                    onClick = { onSubmit(stars, comment) },
                    enabled = submitState !is NetworkResult.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                    modifier = Modifier.testTag("rate_seller_submit_button")
                ) {
                    Text(if (submitState is NetworkResult.Loading) "جاري الإرسال..." else "إرسال التقييم")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

