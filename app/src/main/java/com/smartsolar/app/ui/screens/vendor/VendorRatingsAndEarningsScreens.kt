package com.smartsolar.app.ui.screens.vendor

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.smartsolar.app.ui.components.EmptyStateView
import com.smartsolar.app.ui.components.ErrorStateView
import com.smartsolar.app.ui.components.LoadingStateView
import com.smartsolar.app.ui.components.RatingStarsDisplay
import com.smartsolar.app.ui.components.SmartSolarTopBar
import com.smartsolar.app.ui.components.SolarCard
import com.smartsolar.app.ui.components.StatusPill
import com.smartsolar.app.ui.theme.SolarAmberAccent
import com.smartsolar.app.ui.theme.SolarBackground
import com.smartsolar.app.ui.theme.SolarBorderLight
import com.smartsolar.app.ui.theme.SolarGreenDark
import com.smartsolar.app.ui.theme.SolarGreenLight
import com.smartsolar.app.ui.theme.SolarGreenPrimary
import com.smartsolar.app.ui.theme.SolarRedError
import com.smartsolar.app.ui.theme.SolarTextPrimary
import com.smartsolar.app.ui.theme.SolarTextSecondary
import com.smartsolar.app.ui.viewmodel.VendorViewModel
import java.util.Locale

@Composable
fun VendorRatingsScreen(
    session: UserSession,
    vendorViewModel: VendorViewModel,
    onBackClick: () -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val sellerRatingsState by vendorViewModel.sellerRatingsState.collectAsState()
    val productsState by vendorViewModel.productsState.collectAsState()
    val productRatingsMap by vendorViewModel.productRatingsMap.collectAsState()

    LaunchedEffect(session.userId) {
        vendorViewModel.loadVendorRatings(session.userId)
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(title = "تقييماتي", onBackClick = onBackClick)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("vendor_ratings_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (val state = sellerRatingsState) {
                NetworkResult.Loading -> item { LoadingStateView("جاري جلب تقييمات المتجر والمنتجات...") }
                is NetworkResult.Error -> item {
                    ErrorStateView(
                        error = state,
                        onRetry = { vendorViewModel.loadVendorRatings(session.userId) },
                        onOpenServerSettings = onOpenServerSettings
                    )
                }
                is NetworkResult.Success -> {
                    val summary = state.data
                    val countsByStar = (5 downTo 1).map { star ->
                        star to summary.ratings.count { it.stars == star }
                    }
                    val maxCount = (summary.ratings.size).coerceAtLeast(1)

                    item {
                        SolarCard(modifier = Modifier.fillMaxWidth()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("تقييم المتجر", style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = "${summary.ratingsCount} تقييم من العملاء",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SolarTextSecondary
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Star, contentDescription = null, tint = SolarAmberAccent, modifier = Modifier.size(24.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = String.format(Locale.US, "%.1f", summary.averageRating),
                                            style = MaterialTheme.typography.headlineSmall,
                                            color = SolarTextPrimary,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                HorizontalDivider(color = SolarBorderLight)
                                countsByStar.forEach { (star, count) ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text("$star ★", style = MaterialTheme.typography.labelMedium, color = SolarTextPrimary, modifier = Modifier.width(34.dp))
                                        LinearProgressIndicator(
                                            progress = { count.toFloat() / maxCount.toFloat() },
                                            color = SolarAmberAccent,
                                            trackColor = SolarBackground,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(8.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                        )
                                        Text("$count", style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary, modifier = Modifier.width(24.dp))
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Text("آراء العملاء في المتجر", style = MaterialTheme.typography.titleMedium)
                    }

                    if (summary.ratings.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "لا توجد تقييمات للمتجر بعد",
                                subtitle = "ستظهر هنا تقييمات وتعليقات العملاء بعد اكتمال طلباتهم."
                            )
                        }
                    } else {
                        items(summary.ratings, key = { "seller_rev_${it.id}_${it.orderId}" }) { rev ->
                            SolarCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(rev.customerName, style = MaterialTheme.typography.titleSmall)
                                        RatingStarsDisplay(rating = rev.stars.toDouble(), count = 0)
                                    }
                                    if (rev.comment.isNotBlank()) {
                                        Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = SolarTextSecondary)
                                    }
                                    val dateFmt = YemenLocaleUtils.formatServerDateTime(rev.createdAt)
                                    if (dateFmt.isNotBlank()) {
                                        Text(dateFmt, style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val vendorProducts = (productsState as? NetworkResult.Success)?.data.orEmpty()
            if (vendorProducts.isNotEmpty()) {
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("تقييمات المنتجات", style = MaterialTheme.typography.titleMedium)
                }
                items(vendorProducts, key = { "prod_rat_${it.id}" }) { product ->
                    val pr = productRatingsMap[product.id]
                    val avg = pr?.averageRating ?: product.averageRating
                    val count = pr?.ratingsCount ?: product.ratingsCount
                    val reviews = pr?.ratings ?: product.ratings
                    SolarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(product.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                RatingStarsDisplay(rating = avg, count = count)
                            }
                            if (reviews.isEmpty()) {
                                Text("لا توجد تقييمات لهذا المنتج بعد.", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                            } else {
                                reviews.take(3).forEach { r ->
                                    Text(
                                        text = "${r.clientName} (${r.stars}★): ${r.comment.ifBlank { "بدون تعليق" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SolarTextSecondary
                                    )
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
fun VendorEarningsScreen(
    session: UserSession,
    vendorViewModel: VendorViewModel,
    onBackClick: () -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val stats by vendorViewModel.stats.collectAsState()
    val ordersState by vendorViewModel.ordersState.collectAsState()

    LaunchedEffect(session.userId) {
        vendorViewModel.loadVendorOrders()
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(title = "الأرباح والعمولات", onBackClick = onBackClick)
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("vendor_earnings_screen"),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.Payments, contentDescription = null, tint = SolarGreenDark)
                            Text("الملخص المالي (من الخادم)", style = MaterialTheme.typography.titleMedium)
                        }
                        HorizontalDivider(color = SolarBorderLight)
                        EarningsSummaryRow(
                            label = "إجمالي المبيعات",
                            value = stats.totalSalesAmount?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسل من الخادم",
                            valueColor = SolarTextPrimary
                        )
                        EarningsSummaryRow(
                            label = "إجمالي الأرباح",
                            value = stats.grossProfit?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسل من الخادم",
                            valueColor = SolarGreenDark
                        )
                        EarningsSummaryRow(
                            label = "العمولات المخصومة",
                            value = stats.totalCommission?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسلة من الخادم",
                            valueColor = SolarRedError
                        )
                        EarningsSummaryRow(
                            label = "صافي المستحقات",
                            value = stats.netDues?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسل من الخادم",
                            valueColor = SolarGreenPrimary
                        )
                        Text(
                            text = "ملاحظة: تُعرض نسب العمولات والمستحقات كما ترسلها واجهة PHP دون أي حسابات ثابتة داخل التطبيق.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SolarTextSecondary
                        )
                    }
                }
            }

            if (stats.transactions.isNotEmpty()) {
                item {
                    Text("سجل العمليات المالية", style = MaterialTheme.typography.titleMedium)
                }
                items(stats.transactions, key = { "tx_${it.id}_${it.orderId}" }) { tx ->
                    SolarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(tx.description.ifBlank { tx.type.ifBlank { "عملية مالية" } }, style = MaterialTheme.typography.titleSmall)
                                if (tx.status.isNotBlank()) {
                                    StatusPill(tx.status, SolarGreenLight, SolarGreenDark)
                                }
                            }
                            if (tx.orderNumber.isNotBlank()) {
                                Text("طلب: ${tx.orderNumber}", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                            }
                            tx.grossAmount?.let { EarningsSummaryRow("الإجمالي", YemenLocaleUtils.formatYer(it), SolarTextPrimary) }
                            tx.commissionAmount?.let { EarningsSummaryRow("العمولة", YemenLocaleUtils.formatYer(it), SolarRedError) }
                            tx.netAmount?.let { EarningsSummaryRow("الصافي", YemenLocaleUtils.formatYer(it), SolarGreenPrimary) }
                            val dateFmt = YemenLocaleUtils.formatServerDateTime(tx.createdAt)
                            if (dateFmt.isNotBlank()) {
                                Text(dateFmt, style = MaterialTheme.typography.labelSmall, color = SolarTextSecondary)
                            }
                        }
                    }
                }
            }

            item {
                Text("تفاصيل العمولات لكل طلب", style = MaterialTheme.typography.titleMedium)
            }

            when (val state = ordersState) {
                NetworkResult.Loading -> item { LoadingStateView("جاري جلب الطلبات...") }
                is NetworkResult.Error -> item {
                    ErrorStateView(
                        error = state,
                        onRetry = { vendorViewModel.loadVendorOrders() },
                        onOpenServerSettings = onOpenServerSettings
                    )
                }
                is NetworkResult.Success -> {
                    val ordersWithFinancials = state.data.filter {
                        it.commissionAmount != null || it.netAmount != null || it.grossProfit != null
                    }
                    if (ordersWithFinancials.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "لا توجد تفاصيل عمولات مرسلة لكل طلب",
                                subtitle = "لعرض العمولة وصافي كل طلب، يرجى توفير الحقول المالية (commission_amount / net_amount) في orders.php."
                            )
                        }
                    } else {
                        items(ordersWithFinancials, key = { "fin_ord_${it.id}" }) { order ->
                            SolarCard(modifier = Modifier.fillMaxWidth()) {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("طلب ${order.orderNumber}", style = MaterialTheme.typography.titleSmall)
                                        Text(order.status.arabicLabel, style = MaterialTheme.typography.labelSmall, color = SolarGreenDark)
                                    }
                                    EarningsSummaryRow("إجمالي الطلب", YemenLocaleUtils.formatYer(order.effectiveSellerTotal), SolarTextPrimary)
                                    order.commissionAmount?.let {
                                        val rateSuffix = order.commissionRate?.let { r -> " (${r}%)" }.orEmpty()
                                        EarningsSummaryRow("العمولة$rateSuffix", YemenLocaleUtils.formatYer(it), SolarRedError)
                                    }
                                    order.netAmount?.let {
                                        EarningsSummaryRow("صافي البائع", YemenLocaleUtils.formatYer(it), SolarGreenPrimary)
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
private fun EarningsSummaryRow(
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
