package com.smartsolar.app.ui.screens.client

import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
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
import com.smartsolar.app.domain.model.Order
import com.smartsolar.app.domain.model.OrderStatus
import com.smartsolar.app.domain.model.ServiceTask
import com.smartsolar.app.domain.model.ServiceType
import com.smartsolar.app.domain.model.TaskStatus
import com.smartsolar.app.domain.model.UserRole
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.smartsolar.app.ui.components.EmptyStateView
import com.smartsolar.app.ui.components.EngineerAvailabilityBadge
import com.smartsolar.app.ui.components.ErrorStateView
import com.smartsolar.app.ui.components.GuestAuthPromptCard
import com.smartsolar.app.ui.components.InlineResultBanner
import com.smartsolar.app.ui.components.LoadingStateView
import com.smartsolar.app.ui.components.OrderStatusBadge
import com.smartsolar.app.ui.components.SingleImagePickerField
import com.smartsolar.app.ui.components.SmartSolarTopBar
import com.smartsolar.app.ui.components.SolarCard
import com.smartsolar.app.ui.components.SolarNetworkImage
import com.smartsolar.app.ui.components.StatusPill
import com.smartsolar.app.ui.components.TaskStatusBadge
import com.smartsolar.app.ui.components.YemeniCitySelectorField
import com.smartsolar.app.ui.theme.SolarAmberAccent
import com.smartsolar.app.ui.theme.SolarBackground
import com.smartsolar.app.ui.theme.SolarBorderLight
import com.smartsolar.app.ui.theme.SolarGreenDark
import com.smartsolar.app.ui.theme.SolarGreenLight
import com.smartsolar.app.ui.theme.SolarGreenPrimary
import com.smartsolar.app.ui.theme.SolarRedError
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
    val orderActionState by clientViewModel.orderActionState.collectAsState()
    val serviceTasksState by clientViewModel.serviceTasksState.collectAsState()
    val serviceTaskActionState by clientViewModel.serviceTaskActionState.collectAsState()
    val ratingSubmitState by clientViewModel.ratingSubmitState.collectAsState()
    val locallyRatedKeys by clientViewModel.locallyRatedServiceKeys.collectAsState()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Orders, 1 = Services
    var inspectedOrder by remember { mutableStateOf<Order?>(null) }
    var editingOrder by remember { mutableStateOf<Order?>(null) }
    var deletingOrder by remember { mutableStateOf<Order?>(null) }
    var editingTask by remember { mutableStateOf<ServiceTask?>(null) }
    var deletingTask by remember { mutableStateOf<ServiceTask?>(null) }
    var ratingTargetTask by remember { mutableStateOf<ServiceTask?>(null) }

    LaunchedEffect(session.isAuthenticated) {
        if (session.isAuthenticated) {
            clientViewModel.loadOrders()
            clientViewModel.loadClientServiceRequests()
        }
    }

    LaunchedEffect(orderActionState) {
        if (orderActionState is NetworkResult.Success) {
            editingOrder = null
            deletingOrder = null
        }
    }

    LaunchedEffect(serviceTaskActionState) {
        if (serviceTaskActionState is NetworkResult.Success) {
            editingTask = null
            deletingTask = null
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
            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab == 0) {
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
                        if (state.data.isEmpty()) {
                            EmptyStateView(
                                title = "لا توجد طلبات شراء",
                                subtitle = "ستظهر هنا جميع طلباتك للمنتجات وتفاصيل حالتها."
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(state.data, key = { it.id }) { order ->
                                    ClientOrderCard(
                                        order = order,
                                        onInspect = { inspectedOrder = order },
                                        onEdit = {
                                            clientViewModel.clearOrderActionState()
                                            editingOrder = order
                                        },
                                        onDelete = {
                                            clientViewModel.clearOrderActionState()
                                            deletingOrder = order
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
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
                        if (state.data.isEmpty()) {
                            EmptyStateView(
                                title = "لا توجد طلبات تركيب أو صيانة",
                                subtitle = "يمكنك تقديم طلب تركيب أو صيانة من الصفحة الرئيسية."
                            )
                        } else {
                            LazyColumn(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                contentPadding = PaddingValues(bottom = 16.dp)
                            ) {
                                items(state.data, key = { "${it.serviceType.apiValue}_${it.id}" }) { task ->
                                    val key = "${task.serviceType.apiValue}_${task.id}"
                                    val alreadyRated = task.isRated || key in locallyRatedKeys
                                    ClientServiceTaskCard(
                                        task = task,
                                        alreadyRated = alreadyRated,
                                        onEdit = {
                                            clientViewModel.clearServiceTaskActionState()
                                            editingTask = task
                                        },
                                        onDelete = {
                                            clientViewModel.clearServiceTaskActionState()
                                            deletingTask = task
                                        },
                                        onRateEngineer = {
                                            clientViewModel.clearRatingSubmitState()
                                            ratingTargetTask = task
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
        AlertDialog(
            onDismissRequest = { inspectedOrder = null },
            title = { Text("تفاصيل الطلب ${order.orderNumber}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OrderStatusBadge(order.status)
                    Text("التاريخ: ${order.createdAt.ifBlank { "-" }}")
                    Text("العنوان: ${order.shippingAddress.ifBlank { "-" }}")
                    if (order.clientPhone.isNotBlank()) {
                        Text("الهاتف: ${order.clientPhone}")
                    }
                    if (order.notes.isNotBlank()) {
                        Text("ملاحظات: ${order.notes}")
                    }
                    HorizontalDivider(color = SolarBorderLight)
                    order.items.forEach { item ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${item.productName} × ${item.quantity}", style = MaterialTheme.typography.bodySmall)
                            Text(YemenLocaleUtils.formatYer(item.subtotal), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    HorizontalDivider(color = SolarBorderLight)
                    Text(
                        "الإجمالي: ${YemenLocaleUtils.formatYer(order.totalAmount)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SolarGreenPrimary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { inspectedOrder = null }) { Text("إغلاق") }
            }
        )
    }

    editingOrder?.let { order ->
        EditOrderDialog(
            order = order,
            actionState = orderActionState,
            onSave = { address, phone, notes ->
                clientViewModel.updateClientOrder(order, address, phone, notes)
            },
            onDismiss = {
                clientViewModel.clearOrderActionState()
                editingOrder = null
            }
        )
    }

    deletingOrder?.let { order ->
        ConfirmDeleteDialog(
            title = "حذف طلب الشراء",
            message = "هل أنت متأكد من حذف الطلب رقم ${order.orderNumber}؟",
            isLoading = orderActionState is NetworkResult.Loading,
            errorText = (orderActionState as? NetworkResult.Error)?.arabicMessage,
            onConfirm = { clientViewModel.deleteClientOrder(order.id) },
            onDismiss = {
                clientViewModel.clearOrderActionState()
                deletingOrder = null
            }
        )
    }

    editingTask?.let { task ->
        EditServiceTaskDialog(
            task = task,
            defaultPhone = session.phone,
            actionState = serviceTaskActionState,
            onSave = { loc, sys, issue, desc, date, imgUri, phone, roofType, priority ->
                clientViewModel.updateServiceTask(
                    task = task,
                    location = loc,
                    systemDetails = sys,
                    issueType = issue,
                    description = desc,
                    requestedDate = date,
                    newImageUri = imgUri,
                    phone = phone,
                    roofType = roofType,
                    priority = priority
                )
            },
            onDismiss = {
                clientViewModel.clearServiceTaskActionState()
                editingTask = null
            }
        )
    }

    deletingTask?.let { task ->
        ConfirmDeleteDialog(
            title = "حذف طلب ${task.serviceType.arabicLabel}",
            message = "هل أنت متأكد من حذف الطلب (${task.requestNumber})؟",
            isLoading = serviceTaskActionState is NetworkResult.Loading,
            errorText = (serviceTaskActionState as? NetworkResult.Error)?.arabicMessage,
            onConfirm = { clientViewModel.deleteServiceTask(task) },
            onDismiss = {
                clientViewModel.clearServiceTaskActionState()
                deletingTask = null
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
}

@Composable
private fun ClientOrderCard(
    order: Order,
    onInspect: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val canEdit = order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED
    val canDelete = order.status != OrderStatus.DELIVERED && order.status != OrderStatus.CANCELLED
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
            if (order.createdAt.isNotBlank()) {
                Text(
                    text = "التاريخ: ${order.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarTextSecondary
                )
            }
            if (canEdit || canDelete) {
                HorizontalDivider(color = SolarBorderLight)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                    if (canDelete) {
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delete_order_button_${order.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = SolarRedError, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف", color = SolarRedError)
                        }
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
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRateEngineer: () -> Unit
) {
    val canEdit = task.status != TaskStatus.COMPLETED && task.status != TaskStatus.CANCELLED
    val canDelete = task.status != TaskStatus.COMPLETED && task.status != TaskStatus.CANCELLED

    SolarCard(modifier = Modifier.fillMaxWidth()) {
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
                Text("المهندس: ${task.engineerName}", style = MaterialTheme.typography.bodySmall, color = SolarGreenDark)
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
                Text(task.description, style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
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
                    "التقرير الفني: ${task.technicalReport}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextPrimary
                )
            }

            if (canEdit || canDelete) {
                HorizontalDivider(color = SolarBorderLight)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                    if (canDelete) {
                        OutlinedButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("delete_service_task_button_${task.id}")
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, tint = SolarRedError, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف", color = SolarRedError)
                        }
                    }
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
private fun EditOrderDialog(
    order: Order,
    actionState: NetworkResult<Unit>?,
    onSave: (String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var address by rememberSaveable(order.id) { mutableStateOf(order.shippingAddress) }
    var phone by rememberSaveable(order.id) { mutableStateOf(order.clientPhone) }
    var notes by rememberSaveable(order.id) { mutableStateOf(order.notes) }
    val isLoading = actionState is NetworkResult.Loading

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل الطلب ${order.orderNumber}") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (actionState is NetworkResult.Error) {
                    InlineResultBanner(actionState.arabicMessage, isSuccess = false)
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("عنوان التوصيل") },
                    modifier = Modifier.fillMaxWidth().testTag("edit_order_address_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_order_phone_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات التوصيل") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("edit_order_notes_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(address, phone, notes) },
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                modifier = Modifier.testTag("edit_order_save_button")
            ) {
                Text(if (isLoading) "جاري الحفظ..." else "حفظ التعديل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EditServiceTaskDialog(
    task: ServiceTask,
    defaultPhone: String,
    actionState: NetworkResult<Unit>?,
    onSave: (String, String, String, String, String, Uri?, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    val roofTypes = listOf("مسطح خرساني", "سقف مائل", "هنجر / صاج", "أرضي")
    val priorities = listOf("low" to "منخفضة", "medium" to "متوسطة", "high" to "عاجلة")

    var location by rememberSaveable(task.id) { mutableStateOf(task.location) }
    var phone by rememberSaveable(task.id) { mutableStateOf(task.clientPhone?.takeIf { it.isNotBlank() } ?: defaultPhone) }
    var systemDetails by rememberSaveable(task.id) { mutableStateOf(task.systemDetails) }
    var roofType by rememberSaveable(task.id) { mutableStateOf(task.roofType.ifBlank { roofTypes.first() }) }
    var issueType by rememberSaveable(task.id) { mutableStateOf(task.issueType) }
    var priority by rememberSaveable(task.id) { mutableStateOf(task.priority.ifBlank { "medium" }) }
    var description by rememberSaveable(task.id) { mutableStateOf(task.description) }
    var requestedDate by rememberSaveable(task.id) { mutableStateOf(task.requestedDate) }
    var newImageUri by remember { mutableStateOf<Uri?>(null) }
    val isLoading = actionState is NetworkResult.Loading
    val isMaintenance = task.serviceType == ServiceType.MAINTENANCE

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل طلب ${task.serviceType.arabicLabel}") },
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
                    onValueChange = { systemDetails = it },
                    label = { Text("تفاصيل المنظومة") },
                    modifier = Modifier.fillMaxWidth().testTag("edit_task_system_input")
                )
                if (isMaintenance) {
                    OutlinedTextField(
                        value = issueType,
                        onValueChange = { issueType = it },
                        label = { Text("نوع المشكلة") },
                        modifier = Modifier.fillMaxWidth().testTag("edit_task_issue_input")
                    )
                    Text("الأولوية", style = MaterialTheme.typography.labelLarge)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        priorities.forEach { (apiVal, label) ->
                            FilterChip(
                                selected = priority == apiVal,
                                onClick = { priority = apiVal },
                                label = { Text(label) }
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
                                onClick = { roofType = option },
                                label = { Text(option) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isMaintenance) "تفاصيل العطل" else "وصف الطلب") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("edit_task_desc_input")
                )
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("الموقع") },
                    modifier = Modifier.fillMaxWidth().testTag("edit_task_location_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("edit_task_phone_input")
                )
                if (!isMaintenance) {
                    OutlinedTextField(
                        value = requestedDate,
                        onValueChange = { requestedDate = it },
                        label = { Text("التاريخ المفضل") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("edit_task_date_input")
                    )
                }
                SingleImagePickerField(
                    label = if (isMaintenance) "تغيير / إضافة صورة للعطل" else "تغيير / إضافة صورة لموقع التركيب",
                    selectedUri = newImageUri,
                    onImageSelected = { newImageUri = it },
                    testTag = "edit_task_image_picker"
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(location, systemDetails, issueType, description, requestedDate, newImageUri, phone, roofType, priority) },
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
private fun ConfirmDeleteDialog(
    title: String,
    message: String,
    isLoading: Boolean,
    errorText: String?,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(message)
                if (!errorText.isNullOrBlank()) {
                    InlineResultBanner(errorText, isSuccess = false)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                enabled = !isLoading,
                colors = ButtonDefaults.buttonColors(containerColor = SolarRedError),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text(if (isLoading) "جاري الحذف..." else "تأكيد الحذف")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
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

    LaunchedEffect(session.isAuthenticated) {
        if (session.isAuthenticated) {
            clientViewModel.loadNotifications()
        }
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            val hasUnread = (state as? NetworkResult.Success)?.data?.any { !it.isRead } == true
            SmartSolarTopBar(
                title = "الإشعارات",
                onBackClick = onBackClick,
                actions = {
                    if (session.isAuthenticated && hasUnread) {
                        TextButton(
                            onClick = { clientViewModel.markAllNotificationsRead() },
                            modifier = Modifier.testTag("notifications_mark_all_read")
                        ) {
                            Text("تحديد الكل كمقروء", color = SolarGreenPrimary)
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
                                        Box(
                                            modifier = Modifier
                                                .size(40.dp)
                                                .clip(CircleShape)
                                                .background(if (notif.isRead) SolarBackground else SolarGreenLight),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = if (notif.isRead) Icons.Default.MarkEmailRead else Icons.Default.NotificationsActive,
                                                contentDescription = null,
                                                tint = if (notif.isRead) SolarTextSecondary else SolarGreenDark
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = notif.title,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = if (notif.isRead) FontWeight.Normal else FontWeight.Bold
                                                )
                                                if (!notif.isRead) {
                                                    StatusPill("جديد", SolarGreenLight, SolarGreenDark)
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(notif.message, style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                                            if (notif.createdAt.isNotBlank()) {
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(notif.createdAt, style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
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
}

@Composable
fun ProfileScreen(
    session: UserSession,
    appSessionViewModel: AppSessionViewModel,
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
