package com.smartsolar.app.ui.screens.client

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AssignmentTurnedIn
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timeline
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.outlined.StarBorder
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.data.remote.PlatformSettingsDto
import com.smartsolar.app.domain.model.AppNotification
import com.smartsolar.app.domain.model.CancellationRequestStatus
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.EngineerProfile
import com.smartsolar.app.domain.model.Order
import com.smartsolar.app.domain.model.OrderSellerTarget
import com.smartsolar.app.domain.model.OrderStatus
import com.smartsolar.app.domain.model.ServiceTask
import com.smartsolar.app.domain.model.ServiceType
import com.smartsolar.app.domain.model.TaskStatus
import com.smartsolar.app.domain.model.UserRole
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.smartsolar.app.ui.components.CancellationStatusBanner
import com.smartsolar.app.ui.components.EmptyStateView
import com.smartsolar.app.ui.components.EngineerAvailabilityBadge
import com.smartsolar.app.ui.components.ErrorStateView
import com.smartsolar.app.ui.components.GuestAuthPromptCard
import com.smartsolar.app.ui.components.InlineResultBanner
import com.smartsolar.app.ui.components.LoadingStateView
import com.smartsolar.app.ui.components.OrderStatusBadge
import com.smartsolar.app.ui.components.RateProductDialog
import com.smartsolar.app.ui.components.RateSellerDialog
import com.smartsolar.app.ui.components.SingleImagePickerField
import com.smartsolar.app.ui.components.SmartSolarTopBar
import com.smartsolar.app.ui.components.SolarCard
import com.smartsolar.app.ui.components.SolarDatePickerField
import com.smartsolar.app.ui.components.SolarNetworkImage
import com.smartsolar.app.ui.components.StatusPill
import com.smartsolar.app.ui.components.TaskStatusBadge
import com.smartsolar.app.ui.components.TrackingTimelineView
import com.smartsolar.app.ui.components.YemeniCitySelectorField
import com.smartsolar.app.ui.theme.SolarAmberAccent
import com.smartsolar.app.ui.theme.SolarAmberSoft
import com.smartsolar.app.ui.theme.SolarBackground
import com.smartsolar.app.ui.theme.SolarBlueInfo
import com.smartsolar.app.ui.theme.SolarBlueSoft
import com.smartsolar.app.ui.theme.SolarBorderLight
import com.smartsolar.app.ui.theme.SolarGreenDark
import com.smartsolar.app.ui.theme.SolarGreenLight
import com.smartsolar.app.ui.theme.SolarGreenPrimary
import com.smartsolar.app.ui.theme.SolarRedError
import com.smartsolar.app.ui.theme.SolarRedSoft
import com.smartsolar.app.ui.theme.SolarTextPrimary
import com.smartsolar.app.ui.theme.SolarTextSecondary
import com.smartsolar.app.ui.theme.SolarWhite
import com.smartsolar.app.ui.viewmodel.AppSessionViewModel
import com.smartsolar.app.ui.viewmodel.ClientViewModel

@Composable
fun ClientOrdersScreen(
    session: UserSession,
    clientViewModel: ClientViewModel,
    onOpenServerSettings: () -> Unit,
    onRequireAuth: () -> Unit = {}
) {
    val ordersState by clientViewModel.ordersState.collectAsState()
    val orderDetailForEdit by clientViewModel.orderDetailForEdit.collectAsState()
    val orderActionState by clientViewModel.orderActionState.collectAsState()
    val serviceTasksState by clientViewModel.serviceTasksState.collectAsState()
    val serviceTaskActionState by clientViewModel.serviceTaskActionState.collectAsState()
    val taskDetailForEdit by clientViewModel.taskDetailForEdit.collectAsState()
    val engineersState by clientViewModel.engineersState.collectAsState()
    val ratingSubmitState by clientViewModel.ratingSubmitState.collectAsState()
    val locallyRatedKeys by clientViewModel.locallyRatedServiceKeys.collectAsState()
    val productRatingSubmitState by clientViewModel.productRatingSubmitState.collectAsState()
    val locallyRatedProductOrderKeys by clientViewModel.locallyRatedProductOrderKeys.collectAsState()
    val sellerRatingSubmitState by clientViewModel.sellerRatingSubmitState.collectAsState()
    val locallyRatedSellerOrderIds by clientViewModel.locallyRatedSellerOrderIds.collectAsState()
    val locallyRatedSellerOrderKeys by clientViewModel.locallyRatedSellerOrderKeys.collectAsState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Orders, 1 = Services
    var orderStatusFilter by rememberSaveable { mutableStateOf<OrderStatus?>(null) }
    var serviceTypeFilter by rememberSaveable { mutableStateOf<ServiceType?>(null) }
    var taskStatusFilter by rememberSaveable { mutableStateOf<TaskStatus?>(null) }
    var inspectedOrder by remember { mutableStateOf<Order?>(null) }
    var editingOrder by remember { mutableStateOf<Order?>(null) }
    var cancellingOrder by remember { mutableStateOf<Order?>(null) }
    var pendingHideOrder by remember { mutableStateOf<Order?>(null) }
    var trackedTask by remember { mutableStateOf<ServiceTask?>(null) }
    var editingTask by remember { mutableStateOf<ServiceTask?>(null) }
    var cancellingTask by remember { mutableStateOf<ServiceTask?>(null) }
    var pendingHideTask by remember { mutableStateOf<ServiceTask?>(null) }
    var ratingTargetTask by remember { mutableStateOf<ServiceTask?>(null) }
    var ratingSellerTarget by remember { mutableStateOf<Pair<Order, OrderSellerTarget>?>(null) }
    var ratingProductTarget by remember { mutableStateOf<Pair<Long, String>?>(null) }
    var ratingOrderId by rememberSaveable { mutableStateOf<Long?>(null) }

    LaunchedEffect(session.userId, session.isAuthenticated) {
        clientViewModel.bindClientUser(session.userId)
        if (session.isAuthenticated) {
            clientViewModel.loadOrders()
            clientViewModel.loadClientServiceRequests()
        }
    }

    LaunchedEffect(orderActionState) {
        if (orderActionState is NetworkResult.Success) {
            editingOrder = null
            cancellingOrder = null
            pendingHideOrder = null
            clientViewModel.clearOrderDetailForEdit()
        }
    }

    LaunchedEffect(serviceTaskActionState) {
        if (serviceTaskActionState is NetworkResult.Success) {
            editingTask = null
            cancellingTask = null
            pendingHideTask = null
            clientViewModel.clearTaskDetailForEdit()
        }
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(title = "طلباتي وخدماتي")
        }
    ) { innerPadding ->
        if (!session.isAuthenticated) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                GuestAuthPromptCard(
                    title = "سجّل الدخول لعرض طلباتك",
                    subtitle = "ستتمكن بعد تسجيل الدخول من متابعة طلبات الشراء وطلبات التركيب والصيانة وتقييم المهندسين.",
                    onLoginClick = onRequireAuth
                )
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                        clientViewModel.clearServiceTaskActionState()
                    },
                    label = { Text("طلبات المنتجات") },
                    modifier = Modifier.testTag("orders_tab_products"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolarGreenPrimary,
                        selectedLabelColor = SolarWhite
                    )
                )
                FilterChip(
                    selected = selectedTab == 1,
                    onClick = {
                        selectedTab = 1
                        clientViewModel.clearOrderActionState()
                    },
                    label = { Text("التركيب والصيانة") },
                    modifier = Modifier.testTag("orders_tab_services"),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = SolarGreenPrimary,
                        selectedLabelColor = SolarWhite
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (selectedTab == 0) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = orderStatusFilter == null,
                        onClick = { orderStatusFilter = null },
                        label = { Text("الكل") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                    OrderStatus.entries.forEach { st ->
                        FilterChip(
                            selected = orderStatusFilter == st,
                            onClick = { orderStatusFilter = st },
                            label = { Text(st.arabicLabel) },
                            modifier = Modifier.testTag("client_orders_filter_${st.apiValue}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarGreenPrimary,
                                selectedLabelColor = SolarWhite
                            )
                        )
                    }
                    if (orderStatusFilter != null) {
                        FilterChip(
                            selected = false,
                            onClick = { orderStatusFilter = null },
                            label = { Text("إعادة ضبط") },
                            modifier = Modifier.testTag("client_orders_reset_filter")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                when (val act = orderActionState) {
                    is NetworkResult.Success -> {
                        InlineResultBanner(act.message, isSuccess = true)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    is NetworkResult.Error -> {
                        InlineResultBanner(act.arabicMessage, isSuccess = false)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    else -> Unit
                }

                when (val state = ordersState) {
                    NetworkResult.Loading -> LoadingStateView("جاري تحميل طلبات المنتجات...")
                    is NetworkResult.Error -> ErrorStateView(
                        error = state,
                        onRetry = { clientViewModel.loadOrders() },
                        onOpenServerSettings = onOpenServerSettings
                    )
                    is NetworkResult.Success -> {
                        val filteredOrders = state.data.filter {
                            orderStatusFilter == null || it.status == orderStatusFilter
                        }
                        if (state.data.isEmpty()) {
                            EmptyStateView(
                                title = "لا توجد طلبات شراء",
                                subtitle = "ستظهر هنا جميع طلباتك للمنتجات وتفاصيل مراحل التجهيز والتوصيل."
                            )
                        } else if (filteredOrders.isEmpty()) {
                            EmptyStateView(
                                title = "لا توجد طلبات في هذه الحالة",
                                subtitle = "جرّب تغيير التصفية أو إعادة ضبط الفلتر.",
                                actionLabel = "إعادة ضبط الفلتر",
                                onActionClick = { orderStatusFilter = null }
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(filteredOrders, key = { it.id }) { order ->
                                    ClientOrderCard(
                                        order = order,
                                        locallyRatedSellerOrderKeys = locallyRatedSellerOrderKeys,
                                        locallyRatedSellerOrderIds = locallyRatedSellerOrderIds,
                                        onInspect = { inspectedOrder = order },
                                        onEdit = {
                                            clientViewModel.clearOrderActionState()
                                            clientViewModel.loadOrderForEdit(order.id)
                                            editingOrder = order
                                        },
                                        onRequestCancel = {
                                            clientViewModel.clearOrderActionState()
                                            cancellingOrder = order
                                        },
                                        onHide = {
                                            clientViewModel.clearOrderActionState()
                                            pendingHideOrder = order
                                        },
                                        onRateSeller = { target ->
                                            clientViewModel.clearSellerRatingSubmitState()
                                            ratingSellerTarget = order to target
                                        },
                                        onConfirmReceipt = {
                                            clientViewModel.clearOrderActionState()
                                            clientViewModel.confirmOrderReceipt(order)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = serviceTypeFilter == null,
                        onClick = { serviceTypeFilter = null },
                        label = { Text("كل الأنواع") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                    ServiceType.entries.forEach { sType ->
                        FilterChip(
                            selected = serviceTypeFilter == sType,
                            onClick = { serviceTypeFilter = sType },
                            label = { Text(sType.arabicLabel) },
                            modifier = Modifier.testTag("client_services_type_${sType.apiValue}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarGreenPrimary,
                                selectedLabelColor = SolarWhite
                            )
                        )
                    }
                    if (serviceTypeFilter != null || taskStatusFilter != null) {
                        FilterChip(
                            selected = false,
                            onClick = {
                                serviceTypeFilter = null
                                taskStatusFilter = null
                            },
                            label = { Text("إعادة ضبط") },
                            modifier = Modifier.testTag("client_services_reset_filter")
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = taskStatusFilter == null,
                        onClick = { taskStatusFilter = null },
                        label = { Text("كل الحالات") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                    listOf(
                        TaskStatus.PENDING,
                        TaskStatus.AWAITING_ASSIGNMENT,
                        TaskStatus.ASSIGNED,
                        TaskStatus.ACCEPTED,
                        TaskStatus.IN_PROGRESS,
                        TaskStatus.COMPLETED,
                        TaskStatus.CANCELLED
                    ).forEach { st ->
                        FilterChip(
                            selected = taskStatusFilter == st,
                            onClick = { taskStatusFilter = st },
                            label = { Text(st.arabicLabel) },
                            modifier = Modifier.testTag("client_services_status_${st.apiValue}"),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarGreenPrimary,
                                selectedLabelColor = SolarWhite
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))

                when (val act = serviceTaskActionState) {
                    is NetworkResult.Success -> {
                        InlineResultBanner(act.message, isSuccess = true)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    is NetworkResult.Error -> {
                        InlineResultBanner(act.arabicMessage, isSuccess = false)
                        Spacer(modifier = Modifier.height(8.dp))
                    }
                    else -> Unit
                }

                when (val state = serviceTasksState) {
                    NetworkResult.Loading -> LoadingStateView("جاري تحميل طلبات التركيب والصيانة...")
                    is NetworkResult.Error -> ErrorStateView(
                        error = state,
                        onRetry = { clientViewModel.loadClientServiceRequests() },
                        onOpenServerSettings = onOpenServerSettings
                    )
                    is NetworkResult.Success -> {
                        val filteredTasks = state.data.filter { task ->
                            val typeMatch = serviceTypeFilter == null || task.serviceType == serviceTypeFilter
                            val statusMatch = taskStatusFilter == null || task.status == taskStatusFilter
                            typeMatch && statusMatch
                        }
                        if (state.data.isEmpty()) {
                            EmptyStateView(
                                title = "لا توجد طلبات تركيب أو صيانة",
                                subtitle = "يمكنك تقديم طلب تركيب أو صيانة من الصفحة الرئيسية."
                            )
                        } else if (filteredTasks.isEmpty()) {
                            EmptyStateView(
                                title = "لا توجد طلبات مطابقة",
                                subtitle = "جرّب تغيير نوع الخدمة أو الحالة أو إعادة ضبط الفلتر.",
                                actionLabel = "إعادة ضبط الفلتر",
                                onActionClick = {
                                    serviceTypeFilter = null
                                    taskStatusFilter = null
                                }
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(filteredTasks, key = { "${it.serviceType.apiValue}_${it.id}" }) { task ->
                                    val key = "${task.serviceType.apiValue}_${task.id}"
                                    val alreadyRated = task.isRated || key in locallyRatedKeys
                                    ClientServiceTaskCard(
                                        task = task,
                                        alreadyRated = alreadyRated,
                                        onTrack = {
                                            trackedTask = task
                                        },
                                        onEdit = {
                                            clientViewModel.clearServiceTaskActionState()
                                            clientViewModel.loadServiceTaskForEdit(task)
                                            clientViewModel.loadEngineers(EngineerAvailability.AVAILABLE)
                                            editingTask = task
                                        },
                                        onRequestCancel = {
                                            clientViewModel.clearServiceTaskActionState()
                                            cancellingTask = task
                                        },
                                        onHide = {
                                            clientViewModel.clearServiceTaskActionState()
                                            pendingHideTask = task
                                        },
                                        onRateEngineer = {
                                            clientViewModel.clearRatingSubmitState()
                                            ratingTargetTask = task
                                        },
                                        onConfirmCompletion = {
                                            clientViewModel.clearServiceTaskActionState()
                                            clientViewModel.confirmServiceCompletion(task)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedOrder?.let { order ->
        val freshOrder = (ordersState as? NetworkResult.Success)?.data?.firstOrNull { it.id == order.id } ?: order
        AlertDialog(
            onDismissRequest = { inspectedOrder = null },
            title = { Text("متابعة وتفاصيل الطلب ${freshOrder.orderNumber}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrderStatusBadge(freshOrder.status)
                    val createdFmt = YemenLocaleUtils.formatServerDateTime(freshOrder.createdAt)
                    if (createdFmt.isNotBlank()) {
                        Text("تاريخ إنشاء الطلب: $createdFmt", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                    }
                    val updatedFmt = YemenLocaleUtils.formatServerDateTime(freshOrder.updatedAt)
                    if (updatedFmt.isNotBlank() && updatedFmt != createdFmt) {
                        Text("آخر تحديث: $updatedFmt", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                    }
                    if (freshOrder.canConfirmReceipt) {
                        Button(
                            onClick = {
                                clientViewModel.clearOrderActionState()
                                clientViewModel.confirmOrderReceipt(freshOrder)
                                inspectedOrder = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dialog_confirm_receipt_button_${freshOrder.id}")
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تأكيد استلام الطلب")
                        }
                    }
                    Text("العنوان: ${freshOrder.shippingAddress.ifBlank { "-" }}")
                    if (freshOrder.clientPhone.isNotBlank()) {
                        Text("الهاتف: ${freshOrder.clientPhone}")
                    }
                    if (freshOrder.notes.isNotBlank()) {
                        Text("ملاحظات: ${freshOrder.notes}")
                    }
                    if (freshOrder.effectiveSellerName.isNotBlank()) {
                        Text("البائع: ${freshOrder.effectiveSellerName}", style = MaterialTheme.typography.bodySmall, color = SolarGreenDark)
                    }
                    HorizontalDivider(color = SolarBorderLight)
                    Text("المنتجات المطلوبة:", style = MaterialTheme.typography.titleSmall)
                    freshOrder.items.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${item.productName} × ${item.quantity}",
                                    style = MaterialTheme.typography.bodySmall,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(YemenLocaleUtils.formatYer(item.subtotal), style = MaterialTheme.typography.bodySmall)
                            }
                            if (freshOrder.status.isFinished && item.productId > 0L) {
                                val prodKey = "${freshOrder.id}_${item.productId}"
                                val alreadyRatedItem = prodKey in locallyRatedProductOrderKeys ||
                                    clientViewModel.isProductRatedForOrder(item.productId, freshOrder.id)
                                if (alreadyRatedItem) {
                                    StatusPill(
                                        label = "تم تقييم المنتج",
                                        background = SolarGreenLight,
                                        foreground = SolarGreenDark
                                    )
                                } else {
                                    TextButton(
                                        onClick = {
                                            clientViewModel.clearProductRatingSubmitState()
                                            ratingProductTarget = item.productId to item.productName
                                            ratingOrderId = freshOrder.id
                                        },
                                        modifier = Modifier.testTag("order_item_rate_button_${item.productId}")
                                    ) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = SolarAmberAccent, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("قيّم المنتج", color = SolarGreenDark)
                                    }
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = SolarBorderLight)
                    Text(
                        "الإجمالي: ${YemenLocaleUtils.formatYer(freshOrder.totalAmount)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SolarGreenPrimary
                    )
                    val detailSellerTargets = freshOrder.sellerTargets(
                        locallyRatedOrderSellerKeys = locallyRatedSellerOrderKeys,
                        locallyRatedOrderIds = locallyRatedSellerOrderIds
                    )
                    val detailEligible = freshOrder.status != OrderStatus.CANCELLED &&
                        (freshOrder.canRate == true || freshOrder.status.isFinished)
                    if (detailEligible && detailSellerTargets.isNotEmpty()) {
                        HorizontalDivider(color = SolarBorderLight)
                        Text("تقييم البائع:", style = MaterialTheme.typography.titleSmall)
                        detailSellerTargets.forEach { target ->
                            if (!target.isRated) {
                                OutlinedButton(
                                    onClick = {
                                        clientViewModel.clearSellerRatingSubmitState()
                                        ratingSellerTarget = freshOrder to target
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("order_detail_rate_seller_${freshOrder.id}_${target.sellerId}")
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, tint = SolarAmberAccent, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        if (detailSellerTargets.size > 1) "تقييم البائع: ${target.sellerName}" else "تقييم البائع",
                                        color = SolarGreenDark
                                    )
                                }
                            } else {
                                StatusPill(
                                    label = if (detailSellerTargets.size > 1) "تم تقييم البائع (${target.sellerName})" else "تم تقييم البائع",
                                    background = SolarGreenLight,
                                    foreground = SolarGreenDark
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = SolarBorderLight)
                    Text("مراحل متابعة الطلب", style = MaterialTheme.typography.titleSmall)
                    TrackingTimelineView(
                        steps = freshOrder.buildTrackingSteps(),
                        cancellationStatus = freshOrder.cancellationStatus,
                        cancellationReason = freshOrder.cancellationReason,
                        cancellationAdminNote = freshOrder.cancellationAdminNote,
                        cancellationRequestedAt = freshOrder.cancellationRequestedAt,
                        cancellationDecidedAt = freshOrder.cancellationDecidedAt
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedOrder = null }) { Text("إغلاق") }
            }
        )
    }

    trackedTask?.let { task ->
        val freshTask = (serviceTasksState as? NetworkResult.Success)?.data
            ?.firstOrNull { it.id == task.id && it.serviceType == task.serviceType } ?: task
        ServiceTrackingDialog(
            task = freshTask,
            onDismiss = { trackedTask = null }
        )
    }

    editingOrder?.let { order ->
        EditOrderDialog(
            order = order,
            orderDetailState = orderDetailForEdit,
            actionState = orderActionState,
            onRetryLoad = { clientViewModel.loadOrderForEdit(order.id) },
            onSave = { detailedOrder, address, notes ->
                clientViewModel.updateClientOrder(detailedOrder, address, notes)
            },
            onDismiss = {
                clientViewModel.clearOrderActionState()
                clientViewModel.clearOrderDetailForEdit()
                editingOrder = null
            }
        )
    }

    cancellingOrder?.let { order ->
        RequestCancellationDialog(
            title = "طلب إلغاء طلب الشراء",
            subtitle = "سيُرسل طلب إلغاء الطلب رقم ${order.orderNumber} إلى إدارة النظام للمراجعة والاعتماد دون حذف السجل.",
            isLoading = orderActionState is NetworkResult.Loading,
            errorText = (orderActionState as? NetworkResult.Error)?.arabicMessage,
            onConfirm = { reason -> clientViewModel.requestOrderCancellation(order, reason) },
            onDismiss = {
                clientViewModel.clearOrderActionState()
                cancellingOrder = null
            }
        )
    }

    pendingHideOrder?.let { order ->
        AlertDialog(
            onDismissRequest = { pendingHideOrder = null },
            title = { Text("إخفاء الطلب الملغى") },
            text = { Text("هل تريد إخفاء الطلب الملغى رقم ${order.orderNumber} من قائمتك؟ سيبقى الطلب محفوظاً في سجلات النظام.") },
            confirmButton = {
                Button(
                    onClick = {
                        clientViewModel.hideCancelledOrder(order, session.userId)
                        pendingHideOrder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarRedError),
                    modifier = Modifier.testTag("confirm_hide_order_button")
                ) {
                    Text("إخفاء")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingHideOrder = null }) { Text("تراجع") }
            }
        )
    }

    editingTask?.let { task ->
        val availableEngineers = (engineersState as? NetworkResult.Success)?.data
            ?.filter { it.availability == EngineerAvailability.AVAILABLE }
            .orEmpty()
        EditServiceTaskDialog(
            task = task,
            taskDetailState = taskDetailForEdit,
            defaultPhone = session.phone,
            availableEngineers = availableEngineers,
            actionState = serviceTaskActionState,
            onRetryLoad = { clientViewModel.loadServiceTaskForEdit(task) },
            onSave = { detailedTask, loc, sys, issue, desc, date, imgUri, phone, roofType, priority, preferredEngineerId ->
                clientViewModel.updateServiceTask(
                    task = detailedTask,
                    location = loc,
                    systemDetails = sys,
                    issueType = issue,
                    description = desc,
                    requestedDate = date,
                    newImageUri = imgUri,
                    phone = phone,
                    roofType = roofType,
                    priority = priority,
                    preferredEngineerId = preferredEngineerId
                )
            },
            onDismiss = {
                clientViewModel.clearServiceTaskActionState()
                clientViewModel.clearTaskDetailForEdit()
                editingTask = null
            }
        )
    }

    cancellingTask?.let { task ->
        RequestCancellationDialog(
            title = "طلب إلغاء ${task.serviceType.arabicLabel}",
            subtitle = "سيُرسل طلب الإلغاء للطلب (${task.requestNumber}) إلى إدارة النظام للمراجعة والبت فيه، مع الاحتفاظ بالسجل.",
            isLoading = serviceTaskActionState is NetworkResult.Loading,
            errorText = (serviceTaskActionState as? NetworkResult.Error)?.arabicMessage,
            onConfirm = { reason -> clientViewModel.requestServiceTaskCancellation(task, reason) },
            onDismiss = {
                clientViewModel.clearServiceTaskActionState()
                cancellingTask = null
            }
        )
    }

    pendingHideTask?.let { task ->
        AlertDialog(
            onDismissRequest = { pendingHideTask = null },
            title = { Text("إخفاء الطلب الملغى") },
            text = { Text("هل تريد إخفاء طلب ${task.serviceType.arabicLabel} (${task.requestNumber}) الملغى من قائمتك؟ سيبقى السجل محفوظاً في النظام.") },
            confirmButton = {
                Button(
                    onClick = {
                        clientViewModel.hideCancelledServiceTask(task, session.userId)
                        pendingHideTask = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarRedError),
                    modifier = Modifier.testTag("confirm_hide_service_task_button")
                ) {
                    Text("إخفاء")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingHideTask = null }) { Text("تراجع") }
            }
        )
    }

    ratingTargetTask?.let { task ->
        RateEngineerDialog(
            task = task,
            submitState = ratingSubmitState,
            onSubmit = { stars, comment ->
                clientViewModel.submitEngineerRating(task, stars, comment)
            },
            onDismiss = {
                clientViewModel.clearRatingSubmitState()
                ratingTargetTask = null
            }
        )
    }

    ratingSellerTarget?.let { (order, target) ->
        RateSellerDialog(
            sellerName = target.sellerName,
            submitState = sellerRatingSubmitState,
            onSubmit = { stars, comment ->
                clientViewModel.submitSellerRating(
                    order = order,
                    sellerId = target.sellerId,
                    sellerName = target.sellerName,
                    stars = stars,
                    comment = comment
                )
            },
            onDismiss = {
                clientViewModel.clearSellerRatingSubmitState()
                ratingSellerTarget = null
            }
        )
    }

    val targetProd = ratingProductTarget
    val targetOrderId = ratingOrderId
    if (targetProd != null && targetOrderId != null) {
        RateProductDialog(
            productName = targetProd.second,
            submitState = productRatingSubmitState,
            onSubmit = { stars, comment ->
                clientViewModel.submitProductRating(
                    productId = targetProd.first,
                    orderId = targetOrderId,
                    stars = stars,
                    comment = comment
                )
            },
            onDismiss = {
                clientViewModel.clearProductRatingSubmitState()
                ratingProductTarget = null
                ratingOrderId = null
            }
        )
    }
}

@Composable
private fun ClientOrderCard(
    order: Order,
    locallyRatedSellerOrderKeys: Set<String>,
    locallyRatedSellerOrderIds: Set<Long>,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onRequestCancel: () -> Unit,
    onHide: () -> Unit,
    onRateSeller: (OrderSellerTarget) -> Unit,
    onConfirmReceipt: () -> Unit = {}
) {
    val canEdit = order.isEditableByClient
    val canCancel = order.canRequestCancellation
    val canHide = order.canHideFromClientList
    val sellerTargets = order.sellerTargets(
        locallyRatedOrderSellerKeys = locallyRatedSellerOrderKeys,
        locallyRatedOrderIds = locallyRatedSellerOrderIds
    )
    val sellerRatingEligible = order.status != OrderStatus.CANCELLED &&
        (order.canRate == true || order.status.isFinished)

    SolarCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onInspect
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "طلب رقم ${order.orderNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    color = SolarTextPrimary
                )
                OrderStatusBadge(status = order.status)
            }
            if (sellerTargets.size > 1) {
                Text(
                    text = "البائعون: ${sellerTargets.joinToString(" • ") { it.sellerName }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarGreenDark
                )
            } else if (order.effectiveSellerName.isNotBlank()) {
                Text(
                    text = "البائع: ${order.effectiveSellerName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarGreenDark
                )
            }
            Text(
                text = "عدد الأصناف: ${order.items.sumOf { it.quantity }} | الإجمالي: ${YemenLocaleUtils.formatYer(order.totalAmount)}",
                style = MaterialTheme.typography.bodyMedium,
                color = SolarTextSecondary
            )
            if (order.shippingAddress.isNotBlank()) {
                Text(
                    text = "العنوان: ${order.shippingAddress}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextSecondary
                )
            }
            val createdFmt = YemenLocaleUtils.formatServerDateTime(order.createdAt)
            if (createdFmt.isNotBlank()) {
                Text(
                    text = "تاريخ الإنشاء: $createdFmt",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarTextSecondary
                )
            }
            val updatedFmt = YemenLocaleUtils.formatServerDateTime(order.updatedAt)
            if (updatedFmt.isNotBlank() && updatedFmt != createdFmt) {
                Text(
                    text = "آخر تحديث: $updatedFmt",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarTextSecondary
                )
            }
            if (order.cancellationStatus != CancellationRequestStatus.NONE) {
                CancellationStatusBanner(
                    status = order.cancellationStatus,
                    reason = order.cancellationReason,
                    adminNote = order.cancellationAdminNote,
                    requestedAt = order.cancellationRequestedAt,
                    decidedAt = order.cancellationDecidedAt
                )
            }
            HorizontalDivider(color = SolarBorderLight)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onInspect,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("track_order_button_${order.id}")
                ) {
                    Icon(Icons.Default.Timeline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("متابعة")
                }
                if (canEdit) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_order_button_${order.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل")
                    }
                }
                if (canCancel) {
                    OutlinedButton(
                        onClick = onRequestCancel,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_order_button_${order.id}")
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, tint = SolarRedError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("طلب إلغاء", color = SolarRedError)
                    }
                }
                if (canHide) {
                    OutlinedButton(
                        onClick = onHide,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hide_order_button_${order.id}")
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = SolarRedError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إخفاء", color = SolarRedError)
                    }
                }
            }
            if (order.canConfirmReceipt) {
                Button(
                    onClick = onConfirmReceipt,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_receipt_button_${order.id}")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تأكيد استلام الطلب")
                }
            }
            if (sellerRatingEligible && sellerTargets.isNotEmpty()) {
                sellerTargets.forEach { target ->
                    val buttonTag = if (sellerTargets.size == 1) {
                        "rate_seller_button_${order.id}"
                    } else {
                        "rate_seller_button_${order.id}_${target.sellerId}"
                    }
                    if (!target.isRated) {
                        OutlinedButton(
                            onClick = { onRateSeller(target) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag(buttonTag)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, tint = SolarAmberAccent, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                if (sellerTargets.size > 1) "تقييم البائع: ${target.sellerName}" else "تقييم البائع"
                            )
                        }
                    } else {
                        StatusPill(
                            label = if (sellerTargets.size > 1) "تم تقييم البائع (${target.sellerName})" else "تم تقييم البائع",
                            background = SolarGreenLight,
                            foreground = SolarGreenDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientServiceTaskCard(
    task: ServiceTask,
    alreadyRated: Boolean,
    onTrack: () -> Unit,
    onEdit: () -> Unit,
    onRequestCancel: () -> Unit,
    onHide: () -> Unit,
    onRateEngineer: () -> Unit,
    onConfirmCompletion: () -> Unit = {}
) {
    val canEdit = task.canEditByClient
    val canCancel = task.canRequestCancellation
    val canHide = task.canHideFromClientList

    SolarCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onTrack
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("${task.serviceType.arabicLabel} (${task.requestNumber})", style = MaterialTheme.typography.titleSmall)
                TaskStatusBadge(task.status)
            }
            if (task.engineerName.isNotBlank()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("المهندس المعين: ${task.engineerName}", style = MaterialTheme.typography.bodySmall, color = SolarGreenDark)
                    if (task.autoAssigned) {
                        StatusPill("تعيين تلقائي", SolarBlueSoft, SolarBlueInfo)
                    }
                }
            } else if (task.isAwaitingEngineerAssignment) {
                StatusPill(
                    label = "بانتظار تعيين مهندس متاح",
                    background = SolarAmberSoft,
                    foreground = SolarAmberAccent
                )
            }
            if (task.systemDetails.isNotBlank()) {
                Text("المنظومة: ${task.systemDetails}", style = MaterialTheme.typography.bodySmall, color = SolarTextPrimary)
            }
            if (task.issueType.isNotBlank()) {
                Text("نوع العطل: ${task.issueType}", style = MaterialTheme.typography.bodySmall, color = SolarTextPrimary)
            }
            if (task.location.isNotBlank()) {
                Text("الموقع: ${task.location}", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
            }
            if (task.description.isNotBlank()) {
                Text(task.description, style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary, maxLines = 3)
            }
            val createdFmt = YemenLocaleUtils.formatServerDateTime(task.createdAt)
            if (createdFmt.isNotBlank()) {
                Text("تاريخ الإنشاء: $createdFmt", style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
            }
            val prefFmt = YemenLocaleUtils.formatPreferredDate(task.requestedDate)
            if (prefFmt.isNotBlank()) {
                Text("التاريخ المفضل: $prefFmt", style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
            }
            val taskUpdatedFmt = YemenLocaleUtils.formatServerDateTime(task.updatedAt)
            if (taskUpdatedFmt.isNotBlank()) {
                Text("آخر تحديث: $taskUpdatedFmt", style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
            }
            if (task.imageUrl.isNotBlank()) {
                SolarNetworkImage(
                    imageUrl = task.imageUrl,
                    contentDescription = if (task.serviceType == ServiceType.MAINTENANCE) "صورة العطل" else "صورة موقع التركيب",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            }
            if (task.technicalReport.isNotBlank()) {
                Text(
                    "ملاحظات المهندس / التقرير الفني: ${task.technicalReport}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextPrimary
                )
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

            HorizontalDivider(color = SolarBorderLight)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onTrack,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("track_service_task_button_${task.id}")
                ) {
                    Icon(Icons.Default.Timeline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("متابعة")
                }
                if (canEdit) {
                    OutlinedButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("edit_service_task_button_${task.id}")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل")
                    }
                }
                if (canCancel) {
                    OutlinedButton(
                        onClick = onRequestCancel,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cancel_service_task_button_${task.id}")
                    ) {
                        Icon(Icons.Default.Cancel, contentDescription = null, tint = SolarRedError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("طلب إلغاء", color = SolarRedError)
                    }
                }
                if (canHide) {
                    OutlinedButton(
                        onClick = onHide,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hide_service_task_button_${task.id}")
                    ) {
                        Icon(Icons.Default.VisibilityOff, contentDescription = null, tint = SolarRedError, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إخفاء", color = SolarRedError)
                    }
                }
            }

            if (task.canConfirmCompletion) {
                Button(
                    onClick = onConfirmCompletion,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("confirm_service_completion_button_${task.id}")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تأكيد إتمام الخدمة")
                }
            }

            if (task.status == TaskStatus.COMPLETED && (task.engineerId ?: 0L) > 0L) {
                Spacer(modifier = Modifier.height(4.dp))
                if (alreadyRated) {
                    StatusPill(
                        label = "تم تقييم المهندس",
                        background = SolarGreenLight,
                        foreground = SolarGreenDark
                    )
                } else {
                    OutlinedButton(
                        onClick = onRateEngineer,
                        modifier = Modifier.fillMaxWidth().testTag("rate_engineer_button_${task.id}")
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, tint = SolarAmberAccent, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("تقييم المهندس")
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceTrackingDialog(
    task: ServiceTask,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("متابعة ${task.serviceType.arabicLabel} (${task.requestNumber})") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskStatusBadge(task.status)
                if (task.engineerName.isNotBlank()) {
                    Text(
                        text = buildString {
                            append("المهندس المعين: ")
                            append(task.engineerName)
                            if (task.autoAssigned) append(" (تعيين تلقائي)")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = SolarGreenDark,
                        fontWeight = FontWeight.Medium
                    )
                } else if (task.isAwaitingEngineerAssignment) {
                    Text(
                        text = "الحالة: بانتظار توفر مهندس متاح للتعيين التلقائي.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolarAmberAccent
                    )
                }
                val createdFmt = YemenLocaleUtils.formatServerDateTime(task.createdAt)
                if (createdFmt.isNotBlank()) {
                    Text("تاريخ إنشاء الطلب: $createdFmt", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                }
                val updatedFmt = YemenLocaleUtils.formatServerDateTime(task.updatedAt)
                if (updatedFmt.isNotBlank() && updatedFmt != createdFmt) {
                    Text("آخر تحديث: $updatedFmt", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                }
                val prefFmt = YemenLocaleUtils.formatPreferredDate(task.requestedDate)
                if (prefFmt.isNotBlank()) {
                    Text("التاريخ المفضل للزيارة: $prefFmt", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                }
                if (task.technicalReport.isNotBlank()) {
                    Text("ملاحظات المهندس / التقرير الفني: ${task.technicalReport}", style = MaterialTheme.typography.bodySmall, color = SolarTextPrimary)
                }
                if (task.beforeImages.isNotEmpty()) {
                    Text("صور قبل العمل:", style = MaterialTheme.typography.labelMedium, color = SolarGreenDark)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        task.beforeImages.forEach { url ->
                            SolarNetworkImage(
                                imageUrl = url,
                                contentDescription = "صورة قبل العمل",
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
                if (task.afterImages.isNotEmpty()) {
                    Text("صور بعد العمل:", style = MaterialTheme.typography.labelMedium, color = SolarGreenDark)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        task.afterImages.forEach { url ->
                            SolarNetworkImage(
                                imageUrl = url,
                                contentDescription = "صورة بعد العمل",
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
                HorizontalDivider(color = SolarBorderLight)
                Text("مراحل تنفيذ الخدمة", style = MaterialTheme.typography.titleSmall)
                TrackingTimelineView(
                    steps = task.buildTrackingSteps(),
                    cancellationStatus = task.cancellationStatus,
                    cancellationReason = task.cancellationReason,
                    cancellationAdminNote = task.cancellationAdminNote,
                    cancellationRequestedAt = task.cancellationRequestedAt,
                    cancellationDecidedAt = task.cancellationDecidedAt
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("إغلاق") }
        }
    )
}

@Composable
private fun EditOrderDialog(
    order: Order,
    orderDetailState: NetworkResult<Order>?,
    actionState: NetworkResult<Unit>?,
    onRetryLoad: () -> Unit,
    onSave: (Order, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val isSaving = actionState is NetworkResult.Loading
    val detail = (orderDetailState as? NetworkResult.Success)?.data?.takeIf { it.id == order.id }

    var address by rememberSaveable(detail?.id ?: -order.id, detail?.shippingAddress) {
        mutableStateOf(detail?.shippingAddress.orEmpty())
    }
    var notes by rememberSaveable(detail?.id ?: -order.id, detail?.notes) {
        mutableStateOf(detail?.notes.orEmpty())
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل الطلب ${order.orderNumber}") },
        text = {
            when (orderDetailState) {
                null, NetworkResult.Loading -> {
                    LoadingStateView(
                        message = "جاري جلب تفاصيل الطلب من الخادم...",
                        modifier = Modifier.testTag("edit_order_loading")
                    )
                }
                is NetworkResult.Error -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        InlineResultBanner(orderDetailState.arabicMessage, isSuccess = false)
                        Text(
                            text = "تعذر تحميل بيانات الطلب السابقة؛ أعد المحاولة قبل التعديل.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SolarTextSecondary
                        )
                    }
                }
                is NetworkResult.Success -> {
                    val activeOrder = detail ?: order
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (actionState is NetworkResult.Error) {
                            InlineResultBanner(actionState.arabicMessage, isSuccess = false)
                        }
                        if (activeOrder.items.isNotEmpty()) {
                            Text("المنتجات المشمولة في الطلب:", style = MaterialTheme.typography.titleSmall)
                            activeOrder.items.forEach { item ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${item.productName} × ${item.quantity}", style = MaterialTheme.typography.bodySmall)
                                    Text(YemenLocaleUtils.formatYer(item.subtotal), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            Text(
                                "الإجمالي: ${YemenLocaleUtils.formatYer(activeOrder.totalAmount)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SolarGreenDark,
                                fontWeight = FontWeight.Bold
                            )
                            HorizontalDivider(color = SolarBorderLight)
                        }
                        val displayPhone = activeOrder.clientPhone.ifBlank { order.clientPhone }
                        if (displayPhone.isNotBlank()) {
                            Text(
                                text = "رقم الهاتف المسجل: $displayPhone",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarTextSecondary
                            )
                        }
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("عنوان التوصيل") },
                            modifier = Modifier.fillMaxWidth().testTag("edit_order_address_input")
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("ملاحظات التوصيل") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("edit_order_notes_input")
                        )
                    }
                }
            }
        },
        confirmButton = {
            when (orderDetailState) {
                is NetworkResult.Success -> {
                    val activeOrder = detail ?: order
                    Button(
                        onClick = { onSave(activeOrder, address, notes) },
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                        modifier = Modifier.testTag("edit_order_save_button")
                    ) {
                        Text(if (isSaving) "جاري الحفظ..." else "حفظ التعديل")
                    }
                }
                is NetworkResult.Error -> {
                    Button(
                        onClick = onRetryLoad,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                        modifier = Modifier.testTag("edit_order_retry_button")
                    ) {
                        Text("إعادة المحاولة")
                    }
                }
                else -> Unit
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (orderDetailState is NetworkResult.Success) "إلغاء" else "إغلاق")
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditServiceTaskDialog(
    task: ServiceTask,
    taskDetailState: NetworkResult<ServiceTask>?,
    defaultPhone: String,
    availableEngineers: List<EngineerProfile>,
    actionState: NetworkResult<Unit>?,
    onRetryLoad: () -> Unit,
    onSave: (ServiceTask, String, String, String, String, String, Uri?, String, String, String, Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val loadedTask = (taskDetailState as? NetworkResult.Success)?.data
        ?.takeIf { it.id == task.id && it.serviceType == task.serviceType }

    if (taskDetailState == null || taskDetailState is NetworkResult.Loading) {
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("تعديل طلب ${task.serviceType.arabicLabel}") },
            text = {
                LoadingStateView(
                    message = "جاري جلب تفاصيل الطلب من الخادم...",
                    modifier = Modifier.testTag("edit_task_loading")
                )
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("إغلاق") }
            }
        )
        return
    }

    if (taskDetailState is NetworkResult.Error || loadedTask == null) {
        val errorMsg = (taskDetailState as? NetworkResult.Error)?.arabicMessage
            ?: "تعذر تحميل بيانات الطلب من الخادم."
        AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("تعديل طلب ${task.serviceType.arabicLabel}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    InlineResultBanner(errorMsg, isSuccess = false)
                    Text(
                        text = "لا يمكن فتح نموذج التعديل قبل تحميل البيانات الأصلية من الخادم.",
                        style = MaterialTheme.typography.bodySmall,
                        color = SolarTextSecondary
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = onRetryLoad,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                    modifier = Modifier.testTag("edit_task_retry_button")
                ) {
                    Text("إعادة المحاولة")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text("إغلاق") }
            }
        )
        return
    }

    val activeTask = loadedTask
    val roofTypes = listOf("مسطح خرساني", "سقف مائل", "هنجر / صاج", "أرضي")
    val priorities = listOf("low" to "منخفضة", "medium" to "متوسطة", "high" to "عاجلة")
    val isMaintenance = activeTask.serviceType == ServiceType.MAINTENANCE

    val (initialSys, initialFault) = remember(activeTask.id, activeTask.systemDetails, activeTask.description) {
        if (!isMaintenance) {
            activeTask.systemDetails to activeTask.description
        } else {
            val rawDesc = activeTask.description.trim()
            if (rawDesc.startsWith("النظام:")) {
                val firstLineEnd = rawDesc.indexOf('\n')
                if (firstLineEnd > 0) {
                    val parsedSys = rawDesc.substring("النظام:".length, firstLineEnd).trim()
                    val parsedFault = rawDesc.substring(firstLineEnd + 1).trim()
                    (activeTask.systemDetails.ifBlank { parsedSys }) to parsedFault
                } else {
                    val parsedSys = rawDesc.removePrefix("النظام:").trim()
                    (activeTask.systemDetails.ifBlank { parsedSys }) to ""
                }
            } else {
                activeTask.systemDetails to rawDesc
            }
        }
    }

    val stateKey = "${activeTask.serviceType.apiValue}_${activeTask.id}"
    var location by rememberSaveable(stateKey) { mutableStateOf(activeTask.location) }
    var phone by rememberSaveable(stateKey) { mutableStateOf(activeTask.clientPhone?.takeIf { it.isNotBlank() } ?: defaultPhone) }
    var systemDetails by rememberSaveable(stateKey) { mutableStateOf(initialSys) }
    var roofType by rememberSaveable(stateKey) { mutableStateOf(activeTask.roofType.ifBlank { roofTypes.first() }) }
    var issueType by rememberSaveable(stateKey) { mutableStateOf(activeTask.issueType) }
    var priority by rememberSaveable(stateKey) { mutableStateOf(activeTask.priority.ifBlank { "medium" }) }
    var description by rememberSaveable(stateKey) { mutableStateOf(initialFault) }
    var requestedDate by rememberSaveable(stateKey) { mutableStateOf(activeTask.requestedDate) }
    var selectedEngineerId by rememberSaveable(stateKey) { mutableStateOf(activeTask.preferredEngineerId ?: activeTask.engineerId) }
    var newImageUri by remember { mutableStateOf<Uri?>(null) }
    var hasUserEdited by rememberSaveable(stateKey) { mutableStateOf(false) }

    val isLoading = actionState is NetworkResult.Loading

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل طلب ${activeTask.serviceType.arabicLabel}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (actionState is NetworkResult.Error) {
                    InlineResultBanner(actionState.arabicMessage, isSuccess = false)
                }
                OutlinedTextField(
                    value = systemDetails,
                    onValueChange = {
                        hasUserEdited = true
                        systemDetails = it
                    },
                    label = { Text(if (isMaintenance) "تفاصيل النظام (اختياري)" else "تفاصيل المنظومة") },
                    modifier = Modifier.fillMaxWidth().testTag("edit_task_system_input")
                )
                if (isMaintenance) {
                    OutlinedTextField(
                        value = issueType,
                        onValueChange = {
                            hasUserEdited = true
                            issueType = it
                        },
                        label = { Text("عنوان المشكلة") },
                        modifier = Modifier.fillMaxWidth().testTag("edit_task_issue_input")
                    )
                    Text("درجة الأولوية", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        priorities.forEach { (apiVal, label) ->
                            FilterChip(
                                selected = priority == apiVal,
                                onClick = {
                                    hasUserEdited = true
                                    priority = apiVal
                                },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SolarGreenPrimary,
                                    selectedLabelColor = SolarWhite
                                )
                            )
                        }
                    }
                } else {
                    Text("نوع السطح", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        roofTypes.forEach { option ->
                            FilterChip(
                                selected = roofType == option,
                                onClick = {
                                    hasUserEdited = true
                                    roofType = option
                                },
                                label = { Text(option) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SolarGreenPrimary,
                                    selectedLabelColor = SolarWhite
                                )
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = {
                        hasUserEdited = true
                        description = it
                    },
                    label = { Text(if (isMaintenance) "وصف المشكلة والأعراض" else "الملاحظات ووصف الطلب") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("edit_task_desc_input")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = {
                        hasUserEdited = true
                        location = it
                    },
                    label = { Text("العنوان / الموقع") },
                    modifier = Modifier.fillMaxWidth().testTag("edit_task_location_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = {
                        hasUserEdited = true
                        phone = it
                    },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_task_phone_input")
                )
                SolarDatePickerField(
                    selectedDateIso = requestedDate,
                    onDateSelected = {
                        hasUserEdited = true
                        requestedDate = it
                    },
                    label = "التاريخ المفضل",
                    testTag = "edit_task_date_input"
                )

                Text("المهندس المفضل", style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    FilterChip(
                        selected = selectedEngineerId == null,
                        onClick = {
                            hasUserEdited = true
                            selectedEngineerId = null
                        },
                        label = { Text("تعيين تلقائي عادل") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                    if (activeTask.engineerId != null && activeTask.engineerId > 0L && availableEngineers.none { it.id == activeTask.engineerId }) {
                        FilterChip(
                            selected = selectedEngineerId == activeTask.engineerId,
                            onClick = {
                                hasUserEdited = true
                                selectedEngineerId = activeTask.engineerId
                            },
                            label = { Text(activeTask.engineerName.ifBlank { "المهندس الحالي" }) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarGreenPrimary,
                                selectedLabelColor = SolarWhite
                            )
                        )
                    }
                    availableEngineers.forEach { eng ->
                        FilterChip(
                            selected = selectedEngineerId == eng.id,
                            onClick = {
                                hasUserEdited = true
                                selectedEngineerId = eng.id
                            },
                            label = { Text(eng.fullName) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SolarGreenPrimary,
                                selectedLabelColor = SolarWhite
                            )
                        )
                    }
                }

                if (activeTask.imageUrl.isNotBlank() && newImageUri == null) {
                    Text("الصورة المرفقة حالياً:", style = MaterialTheme.typography.labelLarge)
                    SolarNetworkImage(
                        imageUrl = activeTask.imageUrl,
                        contentDescription = if (isMaintenance) "صورة العطل الحالية" else "صورة الموقع الحالية",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }

                SingleImagePickerField(
                    label = if (isMaintenance) "تغيير / إضافة صورة للعطل" else "تغيير / إضافة صورة لموقع التركيب",
                    selectedUri = newImageUri,
                    onImageSelected = {
                        hasUserEdited = true
                        newImageUri = it
                    },
                    testTag = "edit_task_image_picker"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        activeTask,
                        location,
                        systemDetails,
                        issueType,
                        description,
                        requestedDate,
                        newImageUri,
                        phone,
                        roofType,
                        priority,
                        selectedEngineerId
                    )
                },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                modifier = Modifier.testTag("edit_task_save_button")
            ) {
                Text(if (isLoading) "جاري الحفظ..." else "حفظ التعديل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
private fun RequestCancellationDialog(
    title: String,
    subtitle: String,
    isLoading: Boolean,
    errorText: String?,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var reason by rememberSaveable(title) { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب الإلغاء") },
                    placeholder = { Text("اكتب سبب طلب الإلغاء بوضوح...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("cancel_reason_input")
                )
                if (!errorText.isNullOrBlank()) {
                    InlineResultBanner(errorText, isSuccess = false)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason) },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = SolarRedError),
                modifier = Modifier.testTag("confirm_cancel_request_button")
            ) {
                Text(if (isLoading) "جاري الإرسال..." else "إرسال طلب الإلغاء")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("تراجع") }
        }
    )
}

@Composable
private fun RateEngineerDialog(
    task: ServiceTask,
    submitState: NetworkResult<Unit>?,
    onSubmit: (Int, String) -> Unit,
    onDismiss: () -> Unit
) {
    var stars by rememberSaveable { mutableIntStateOf(5) }
    var comment by rememberSaveable { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تقييم المهندس ${task.engineerName.ifBlank { "" }}") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اختر التقييم من 1 إلى 5 نجوم:")
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (i in 1..5) {
                        IconButton(
                            onClick = { stars = i },
                            modifier = Modifier.testTag("rating_star_$i")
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
                    label = { Text("تعليقك حول الخدمة") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("rating_comment_input")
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
                Button(onClick = onDismiss) { Text("تم") }
            } else {
                Button(
                    onClick = { onSubmit(stars, comment) },
                    enabled = submitState !is NetworkResult.Loading,
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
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
fun NotificationsScreen(
    session: UserSession,
    clientViewModel: ClientViewModel,
    onBackClick: () -> Unit,
    onOpenServerSettings: () -> Unit,
    onRequireAuth: () -> Unit = {}
) {
    val state by clientViewModel.notificationsState.collectAsState()
    val actionState by clientViewModel.notificationActionState.collectAsState()
    var pendingDeleteNotif by remember { mutableStateOf<AppNotification?>(null) }
    var showDeleteAllDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(session.isAuthenticated) {
        if (session.isAuthenticated) {
            clientViewModel.clearNotificationActionState()
            clientViewModel.loadNotifications()
        }
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            val listData = (state as? NetworkResult.Success)?.data.orEmpty()
            val hasUnread = listData.any { !it.isRead }
            SmartSolarTopBar(
                title = "الإشعارات",
                onBackClick = onBackClick,
                actions = {
                    if (session.isAuthenticated && hasUnread) {
                        IconButton(
                            onClick = { clientViewModel.markAllNotificationsRead() },
                            modifier = Modifier.testTag("notifications_mark_all_read")
                        ) {
                            Icon(
                                Icons.Default.DoneAll,
                                contentDescription = "تحديد الكل كمقروء",
                                tint = SolarGreenPrimary
                            )
                        }
                    }
                    if (session.isAuthenticated && listData.isNotEmpty()) {
                        IconButton(
                            onClick = {
                                clientViewModel.clearNotificationActionState()
                                showDeleteAllDialog = true
                            },
                            modifier = Modifier.testTag("notifications_delete_all")
                        ) {
                            Icon(
                                Icons.Default.DeleteSweep,
                                contentDescription = "حذف جميع الإشعارات",
                                tint = SolarRedError
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        if (!session.isAuthenticated) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                GuestAuthPromptCard(
                    title = "الإشعارات متاحة بعد تسجيل الدخول",
                    subtitle = "سجّل الدخول لتلقي إشعارات حالة الطلبات وطلبات التركيب والصيانة.",
                    onLoginClick = onRequireAuth
                )
            }
            return@Scaffold
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            when (val act = actionState) {
                is NetworkResult.Success -> {
                    InlineResultBanner(act.message, isSuccess = true)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                is NetworkResult.Error -> {
                    InlineResultBanner(act.arabicMessage, isSuccess = false)
                    Spacer(modifier = Modifier.height(8.dp))
                }
                else -> Unit
            }

            when (val current = state) {
                NetworkResult.Loading -> LoadingStateView("جاري تحميل الإشعارات...")
                is NetworkResult.Error -> ErrorStateView(
                    error = current,
                    onRetry = { clientViewModel.loadNotifications() },
                    onOpenServerSettings = onOpenServerSettings
                )
                is NetworkResult.Success -> {
                    if (current.data.isEmpty()) {
                        EmptyStateView(
                            title = "لا توجد إشعارات حالياً",
                            subtitle = "ستصلك هنا تنبيهات الطلبات والمهام والتحديثات من المنصة."
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(current.data, key = { it.id }) { notif ->
                                SolarCard(
                                    modifier = Modifier.fillMaxWidth(),
                                    onClick = { if (!notif.isRead) clientViewModel.markNotificationRead(notif.id) }
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        val notifKey = (notif.eventType.ifBlank { notif.type }).lowercase()
                                        val notifIcon = when {
                                            notif.isRead -> Icons.Default.MarkEmailRead
                                            notifKey.contains("stock") || notifKey.contains("out_of_stock") -> Icons.Default.Inventory2
                                            notifKey.contains("rating") || notifKey.contains("review") -> Icons.Default.Star
                                            notifKey.contains("due") || notifKey.contains("commission") || notifKey.contains("payout") -> Icons.Default.Payments
                                            notifKey.contains("confirmed_receipt") || notifKey.contains("report_approved") -> Icons.Default.CheckCircle
                                            notifKey.contains("engineer") || notifKey.contains("assign") || notifKey.contains("accept") -> Icons.Default.Engineering
                                            notifKey.contains("cancel") || notifKey.contains("reject") -> Icons.Default.Cancel
                                            notifKey.contains("ship") || notifKey.contains("deliver") -> Icons.Default.LocalShipping
                                            notifKey.contains("order") || notifKey.contains("process") -> Icons.Default.ShoppingBag
                                            notifKey.contains("complet") -> Icons.Default.AssignmentTurnedIn
                                            notifKey.contains("maint") || notifKey.contains("progress") -> Icons.Default.Build
                                            else -> Icons.Default.NotificationsActive
                                        }
                                        val (iconBg, iconTint) = when {
                                            notif.isRead -> SolarBackground to SolarTextSecondary
                                            notifKey.contains("cancel_rejected") || notifKey.contains("out_of_stock") || notifKey.contains("reject") -> SolarRedSoft to SolarRedError
                                            notifKey.contains("cancel") || notifKey.contains("low_stock") -> SolarAmberSoft to SolarAmberAccent
                                            notifKey.contains("rating") -> SolarAmberSoft to SolarAmberAccent
                                            else -> SolarGreenLight to SolarGreenDark
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(iconBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = notifIcon,
                                                contentDescription = null,
                                                tint = iconTint
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = notif.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (notif.isRead) FontWeight.Normal else FontWeight.Bold,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                if (!notif.isRead) {
                                                    StatusPill("جديد", SolarGreenLight, SolarGreenDark)
                                                }
                                                IconButton(
                                                    onClick = {
                                                        clientViewModel.clearNotificationActionState()
                                                        pendingDeleteNotif = notif
                                                    },
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .testTag("delete_notification_${notif.id}")
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Delete,
                                                        contentDescription = "حذف الإشعار",
                                                        tint = SolarRedError,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                                            val formattedNotifDate = YemenLocaleUtils.formatServerDateTime(notif.createdAt)
                                            if (formattedNotifDate.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(formattedNotifDate, style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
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

    pendingDeleteNotif?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNotif = null },
            title = { Text("حذف الإشعار") },
            text = { Text("هل تريد حذف هذا الإشعار؟") },
            confirmButton = {
                Button(
                    onClick = {
                        clientViewModel.deleteNotification(target.id)
                        pendingDeleteNotif = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarRedError),
                    modifier = Modifier.testTag("confirm_delete_notification_button")
                ) {
                    Text("حذف")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNotif = null }) { Text("إلغاء") }
            }
        )
    }

    if (showDeleteAllDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteAllDialog = false },
            title = { Text("حذف جميع الإشعارات") },
            text = { Text("هل أنت متأكد من رغبتك في حذف جميع الإشعارات؟") },
            confirmButton = {
                Button(
                    onClick = {
                        clientViewModel.deleteAllNotifications()
                        showDeleteAllDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SolarRedError),
                    modifier = Modifier.testTag("confirm_delete_all_notifications_button")
                ) {
                    Text("حذف الكل")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteAllDialog = false }) { Text("إلغاء") }
            }
        )
    }
}

@Composable
fun ProfileScreen(
    session: UserSession,
    appSessionViewModel: AppSessionViewModel,
    platformSettings: PlatformSettingsDto? = null,
    onOpenServerSettings: () -> Unit,
    onLoggedOut: () -> Unit,
    onRequireAuth: () -> Unit = {}
) {
    val actionState by appSessionViewModel.profileActionState.collectAsState()
    var isEditing by rememberSaveable { mutableStateOf(false) }
    var fullName by rememberSaveable(session.fullName) { mutableStateOf(session.fullName) }
    var phone by rememberSaveable(session.phone) { mutableStateOf(session.phone) }
    var city by rememberSaveable(session.city) { mutableStateOf(session.city) }
    var address by rememberSaveable(session.address) { mutableStateOf(session.address) }
    var avatarUri by remember { mutableStateOf<Uri?>(null) }

    LaunchedEffect(session.userId, session.isAuthenticated) {
        if (session.isAuthenticated) {
            appSessionViewModel.refreshProfileSilently()
        }
    }

    LaunchedEffect(actionState) {
        if (actionState is NetworkResult.Success) {
            isEditing = false
            avatarUri = null
        }
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(title = "الملف الشخصي")
        }
    ) { innerPadding ->
        if (!session.isAuthenticated) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GuestAuthPromptCard(
                    title = "تتصفح التطبيق كزائر",
                    subtitle = "سجّل الدخول أو أنشئ حساباً جديداً (عميل، مهندس، أو بائع) لإدارة ملفك الشخصي وطلباتك.",
                    onLoginClick = onRequireAuth
                )
                if (platformSettings != null) {
                    PlatformSettingsInfoCard(
                        settings = platformSettings,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )
                }
                OutlinedButton(
                    onClick = onOpenServerSettings,
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_server_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إعدادات خادم PHP")
                }
            }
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
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (session.avatarUrl.isNotBlank()) {
                            SolarNetworkImage(
                                imageUrl = session.avatarUrl,
                                contentDescription = session.fullName,
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(CircleShape)
                                    .background(SolarGreenLight),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.Person,
                                    contentDescription = "الصورة الشخصية",
                                    tint = SolarGreenDark,
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                        }
                        Text(
                            text = session.fullName.ifBlank { "مستخدم Smart Solar" },
                            style = MaterialTheme.typography.headlineSmall,
                            color = SolarTextPrimary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = session.role.arabicLabel,
                                background = SolarGreenLight,
                                foreground = SolarGreenDark
                            )
                            if (session.role == UserRole.ENGINEER) {
                                EngineerAvailabilityBadge(session.availability)
                            }
                        }
                        Text(session.email, style = MaterialTheme.typography.bodyMedium, color = SolarTextSecondary)
                    }
                }

                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("البيانات الشخصية", style = MaterialTheme.typography.titleMedium)
                            TextButton(
                                onClick = {
                                    if (isEditing) {
                                        fullName = session.fullName
                                        phone = session.phone
                                        city = session.city
                                        address = session.address
                                        avatarUri = null
                                    }
                                    isEditing = !isEditing
                                    appSessionViewModel.clearProfileActionState()
                                },
                                modifier = Modifier.testTag("profile_edit_toggle_button")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isEditing) "إلغاء" else "تعديل البيانات")
                            }
                        }

                        when (val state = actionState) {
                            is NetworkResult.Success -> InlineResultBanner(state.message, isSuccess = true)
                            is NetworkResult.Error -> InlineResultBanner(state.arabicMessage, isSuccess = false)
                            else -> Unit
                        }

                        if (isEditing) {
                            SingleImagePickerField(
                                label = "تغيير الصورة الشخصية (اختياري)",
                                selectedUri = avatarUri,
                                onImageSelected = { avatarUri = it },
                                testTag = "profile_avatar_picker"
                            )
                            OutlinedTextField(
                                value = fullName,
                                onValueChange = { fullName = it },
                                label = { Text("الاسم الكامل") },
                                modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                            )
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("رقم الهاتف") },
                                modifier = Modifier.fillMaxWidth().testTag("profile_phone_input")
                            )
                            YemeniCitySelectorField(
                                city = city,
                                onCityChanged = { city = it },
                                label = "المدينة / المحافظة",
                                inputTestTag = "profile_city_input"
                            )
                            OutlinedTextField(
                                value = address,
                                onValueChange = { address = it },
                                label = { Text("العنوان") },
                                modifier = Modifier.fillMaxWidth().testTag("profile_address_input")
                            )
                            val saving = actionState is NetworkResult.Loading
                            Button(
                                onClick = { appSessionViewModel.updateProfile(fullName, phone, city, address, avatarUri) },
                                enabled = !saving,
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("profile_save_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                            ) {
                                if (saving) {
                                    CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(20.dp))
                                } else {
                                    Text("حفظ التعديلات")
                                }
                            }
                        } else {
                            ProfileInfoRow("البريد الإلكتروني", session.email.ifBlank { "-" })
                            ProfileInfoRow("رقم الهاتف", session.phone.ifBlank { "-" })
                            ProfileInfoRow("المدينة", session.city.ifBlank { "-" })
                            ProfileInfoRow("العنوان", session.address.ifBlank { "-" })
                            if (session.storeName.isNotBlank()) {
                                ProfileInfoRow("اسم المتجر", session.storeName)
                            }
                            if (session.businessType.isNotBlank()) {
                                ProfileInfoRow("نوع النشاط التجاري", session.businessType)
                            }
                            if (session.specialization.isNotBlank()) {
                                ProfileInfoRow("التخصص", session.specialization)
                            }
                        }
                    }
                }

                if (platformSettings != null) {
                    PlatformSettingsInfoCard(settings = platformSettings)
                }

                OutlinedButton(
                    onClick = onOpenServerSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_server_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إعدادات خادم PHP")
                }

                Button(
                    onClick = {
                        appSessionViewModel.logout()
                        onLoggedOut()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("profile_logout_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = SolarRedError)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تسجيل الخروج")
                }
            }
        }
    }
}

@Composable
private fun PlatformSettingsInfoCard(
    settings: PlatformSettingsDto,
    modifier: Modifier = Modifier
) {
    val name = settings.siteName?.trim().orEmpty()
    val phone = settings.sitePhone?.trim().orEmpty()
    val email = settings.siteEmail?.trim().orEmpty()
    val address = settings.siteAddress?.trim().orEmpty()
    val footer = settings.footerText?.trim().orEmpty()
    if (name.isBlank() && phone.isBlank() && email.isBlank() && address.isBlank() && footer.isBlank()) {
        return
    }
    SolarCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("profile_platform_info_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = name.ifBlank { "معلومات المنصة والدعم" },
                style = MaterialTheme.typography.titleSmall,
                color = SolarGreenDark
            )
            if (phone.isNotBlank()) ProfileInfoRow("هاتف الدعم", phone)
            if (email.isNotBlank()) ProfileInfoRow("بريد الدعم", email)
            if (address.isNotBlank()) ProfileInfoRow("العنوان", address)
            if (footer.isNotBlank()) {
                Text(
                    text = footer,
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextSecondary
                )
            }
        }
    }
}

@Composable
private fun ProfileInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = SolarTextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = SolarTextPrimary, fontWeight = FontWeight.Medium)
    }
}
