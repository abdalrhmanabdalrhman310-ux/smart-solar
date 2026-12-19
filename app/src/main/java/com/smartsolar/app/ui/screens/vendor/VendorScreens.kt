package com.smartsolar.app.ui.screens.vendor

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.domain.model.CancellationRequestStatus
import com.smartsolar.app.domain.model.Order
import com.smartsolar.app.domain.model.OrderStatus
import com.smartsolar.app.domain.model.Product
import com.smartsolar.app.domain.model.ProductCategory
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.smartsolar.app.ui.components.CancellationStatusBanner
import com.smartsolar.app.ui.components.EmptyStateView
import com.smartsolar.app.ui.components.ErrorStateView
import com.smartsolar.app.ui.components.InlineResultBanner
import com.smartsolar.app.ui.components.LoadingStateView
import com.smartsolar.app.ui.components.OrderStatusBadge
import com.smartsolar.app.ui.components.SingleImagePickerField
import com.smartsolar.app.ui.components.SmartSolarTopBar
import com.smartsolar.app.ui.components.SolarCard
import com.smartsolar.app.ui.components.SolarNetworkImage
import com.smartsolar.app.ui.components.StatusPill
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.WarningAmber
import com.smartsolar.app.ui.components.SolarDeleteConfirmDialog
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
import com.smartsolar.app.ui.viewmodel.VendorViewModel

@Composable
fun VendorHomeScreen(
    session: UserSession,
    vendorViewModel: VendorViewModel,
    onAddProduct: () -> Unit,
    onManageProducts: () -> Unit,
    onViewOrders: () -> Unit,
    onOpenServerSettings: () -> Unit,
    onOpenRatings: () -> Unit = {},
    onOpenEarnings: () -> Unit = {}
) {
    val stats by vendorViewModel.stats.collectAsState()
    val productsState by vendorViewModel.productsState.collectAsState()
    val ordersState by vendorViewModel.ordersState.collectAsState()

    LaunchedEffect(session.userId) {
        vendorViewModel.loadVendorDashboard(session.userId)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SolarBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SolarCard(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (session.storeLogoUrl.isNotBlank()) {
                        SolarNetworkImage(
                            imageUrl = session.storeLogoUrl,
                            contentDescription = session.storeName,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                    } else {
                        Icon(
                            Icons.Default.Store,
                            contentDescription = "شعار المتجر",
                            tint = SolarGreenPrimary,
                            modifier = Modifier.size(48.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = session.storeName.ifBlank { "متجر الطاقة الشمسية" },
                            style = MaterialTheme.typography.titleLarge,
                            color = SolarTextPrimary
                        )
                        Text(
                            text = "البائع: ${session.fullName.ifBlank { session.email }}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SolarTextSecondary
                        )
                    }
                }
            }
        }

        item {
            SolarHeroStatBanner(
                title = "إجمالي المبيعات (من الخادم)",
                value = stats.totalSalesAmount?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسل",
                subtitle = "صافي المستحقات: ${stats.netDues?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسل"}",
                icon = Icons.Default.Payments
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SolarStatTile(
                    title = "المنتجات المتاحة",
                    value = "${stats.availableProducts}",
                    accentColor = SolarGreenPrimary,
                    softBackground = SolarGreenLight,
                    icon = Icons.Default.Inventory2,
                    modifier = Modifier.weight(1f)
                )
                SolarStatTile(
                    title = "نفد المخزون",
                    value = "${stats.outOfStockProducts}",
                    accentColor = SolarRedError,
                    softBackground = SolarRedSoft,
                    icon = Icons.Default.WarningAmber,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SolarStatTile(
                    title = "طلبات جديدة",
                    value = "${stats.newOrdersCount}",
                    accentColor = SolarYellowInfo,
                    softBackground = SolarYellowSoft,
                    icon = Icons.Default.HourglassEmpty,
                    modifier = Modifier.weight(1f)
                )
                SolarStatTile(
                    title = "قيد المعالجة",
                    value = "${stats.processingOrdersCount}",
                    accentColor = SolarAmberAccent,
                    softBackground = SolarAmberSoft,
                    icon = Icons.Default.ReceiptLong,
                    modifier = Modifier.weight(1f)
                )
                SolarStatTile(
                    title = "مكتملة",
                    value = "${stats.completedOrdersCount}",
                    accentColor = SolarBlueInfo,
                    softBackground = SolarBlueSoft,
                    icon = Icons.Default.CheckCircle,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SolarStatTile(
                    title = "الأرباح",
                    value = stats.grossProfit?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسل",
                    accentColor = SolarPurpleStats,
                    softBackground = SolarPurpleSoft,
                    icon = Icons.Default.Payments,
                    modifier = Modifier.weight(1f)
                )
                SolarStatTile(
                    title = "العمولات",
                    value = stats.totalCommission?.let { YemenLocaleUtils.formatYer(it) } ?: "غير مرسل",
                    accentColor = SolarRedError,
                    softBackground = SolarRedSoft,
                    icon = Icons.Default.Payments,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onAddProduct,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("vendor_home_add_product"),
                    colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة منتج")
                }
                OutlinedButton(
                    onClick = onManageProducts,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("إدارة منتجاتي")
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenRatings,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("vendor_home_open_ratings")
                ) {
                    Icon(Icons.Default.Star, contentDescription = null, tint = SolarGreenDark, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تقييماتي")
                }
                OutlinedButton(
                    onClick = onOpenEarnings,
                    modifier = Modifier.weight(1f).height(48.dp).testTag("vendor_home_open_earnings")
                ) {
                    Icon(Icons.Default.Payments, contentDescription = null, tint = SolarGreenDark, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("الأرباح والعمولات")
                }
            }
        }

        if (productsState is NetworkResult.Error) {
            item {
                ErrorStateView(
                    error = productsState as NetworkResult.Error,
                    onRetry = { vendorViewModel.loadVendorDashboard(session.userId) },
                    onOpenServerSettings = onOpenServerSettings
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("أحدث طلبات المتجر", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onViewOrders) { Text("كل الطلبات", color = SolarGreenDark) }
            }
        }

        when (val oState = ordersState) {
            NetworkResult.Loading -> item { LoadingStateView("جاري تحميل الطلبات...") }
            is NetworkResult.Error -> item {
                InlineResultBanner(oState.arabicMessage, isSuccess = false)
            }
            is NetworkResult.Success -> {
                if (oState.data.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "لا توجد طلبات حالياً",
                            subtitle = "ستظهر هنا الطلبات المتعلقة بمنتجات متجرك فور وصولها."
                        )
                    }
                } else {
                    items(oState.data.take(4), key = { it.id }) { order ->
                        VendorOrderCard(order = order, onClick = onViewOrders)
                    }
                }
            }
        }
    }
}

@Composable
private fun VendorStatCard(title: String, value: String, modifier: Modifier = Modifier) {
    SolarCard(modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = SolarGreenPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(text = title, style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
        }
    }
}

@Composable
fun VendorProductsScreen(
    session: UserSession,
    vendorViewModel: VendorViewModel,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val productsState by vendorViewModel.productsState.collectAsState()
    val deleteState by vendorViewModel.deleteProductState.collectAsState()
    var productToDelete by remember { mutableStateOf<Product?>(null) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf(ProductCategory.ALL) }
    var outOfStockOnly by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(session.userId) {
        vendorViewModel.loadVendorProducts(session.userId)
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = { SmartSolarTopBar(title = "إدارة منتجات المتجر") },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddProduct,
                containerColor = SolarGreenPrimary,
                contentColor = SolarWhite,
                modifier = Modifier.testTag("vendor_fab_add_product")
            ) {
                Icon(Icons.Default.Add, contentDescription = "إضافة منتج")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            when (val dState = deleteState) {
                is NetworkResult.Success -> InlineResultBanner(dState.message, isSuccess = true)
                is NetworkResult.Error -> InlineResultBanner(dState.arabicMessage, isSuccess = false)
                else -> Unit
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("ابحث في منتجات متجرك...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("vendor_products_search_input")
            )
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    val outCount = (productsState as? NetworkResult.Success)?.data?.count { it.isOutOfStock } ?: 0
                    FilterChip(
                        selected = outOfStockOnly,
                        onClick = { outOfStockOnly = !outOfStockOnly },
                        label = { Text("نفد المخزون ($outCount)") },
                        modifier = Modifier.testTag("vendor_filter_out_of_stock"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarRedError,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
                items(ProductCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat.arabicLabel) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
                if (selectedCategory != ProductCategory.ALL || searchQuery.isNotBlank() || outOfStockOnly) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = {
                                selectedCategory = ProductCategory.ALL
                                searchQuery = ""
                                outOfStockOnly = false
                            },
                            label = { Text("إعادة ضبط") },
                            modifier = Modifier.testTag("vendor_products_reset_filter")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (val state = productsState) {
                NetworkResult.Loading -> LoadingStateView("جاري تحميل منتجات المتجر...")
                is NetworkResult.Error -> ErrorStateView(
                    error = state,
                    onRetry = { vendorViewModel.loadVendorProducts(session.userId) },
                    onOpenServerSettings = onOpenServerSettings
                )
                is NetworkResult.Success -> {
                    val filteredProducts = state.data.filter { prod ->
                        val catMatch = selectedCategory == ProductCategory.ALL || prod.category == selectedCategory
                        val stockMatch = !outOfStockOnly || prod.isOutOfStock
                        val qMatch = searchQuery.isBlank() ||
                            prod.name.contains(searchQuery, ignoreCase = true) ||
                            prod.description.contains(searchQuery, ignoreCase = true)
                        catMatch && stockMatch && qMatch
                    }
                    if (state.data.isEmpty()) {
                        EmptyStateView(
                            title = "لا توجد منتجات في متجرك",
                            subtitle = "أضف أول منتج طاقة شمسية ليظهر للعملاء.",
                            actionLabel = "إضافة منتج الآن",
                            onActionClick = onAddProduct
                        )
                    } else if (filteredProducts.isEmpty()) {
                        EmptyStateView(
                            title = "لا توجد منتجات مطابقة",
                            subtitle = "جرّب تغيير التصنيف أو كلمة البحث.",
                            actionLabel = "إعادة ضبط الفلتر",
                            onActionClick = {
                                selectedCategory = ProductCategory.ALL
                                searchQuery = ""
                                outOfStockOnly = false
                            }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            contentPadding = PaddingValues(bottom = 80.dp)
                        ) {
                            items(filteredProducts, key = { it.id }) { product ->
                                SolarCard(modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SolarNetworkImage(
                                            imageUrl = product.imageUrl,
                                            contentDescription = product.name,
                                            modifier = Modifier
                                                .size(72.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(product.name, style = MaterialTheme.typography.titleSmall)
                                            Text(product.category.arabicLabel, style = MaterialTheme.typography.labelSmall, color = SolarGreenDark)
                                            if (product.wattage.isNotBlank() || product.warranty.isNotBlank()) {
                                                val specsSummary = listOfNotNull(
                                                    product.wattage.takeIf { it.isNotBlank() }?.let { "القدرة: $it" },
                                                    product.warranty.takeIf { it.isNotBlank() }?.let { "الضمان: $it" }
                                                ).joinToString(" • ")
                                                Text(specsSummary, style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                                            }
                                            Text(YemenLocaleUtils.formatYer(product.price), style = MaterialTheme.typography.titleSmall, color = SolarGreenPrimary)
                                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                StatusPill(
                                                    label = "المخزون: ${product.stock}",
                                                    background = if (product.stock > 0) SolarGreenLight else SolarRedSoft,
                                                    foreground = if (product.stock > 0) SolarGreenDark else SolarRedError
                                                )
                                                StatusPill(
                                                    label = if (product.isProductStatusAvailable) "متوفر" else "غير متوفر",
                                                    background = if (product.isProductStatusAvailable) SolarGreenLight else SolarRedSoft,
                                                    foreground = if (product.isProductStatusAvailable) SolarGreenDark else SolarRedError
                                                )
                                            }
                                        }
                                        IconButton(
                                            onClick = { onEditProduct(product) },
                                            modifier = Modifier.testTag("vendor_edit_product_${product.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = "تعديل المنتج", tint = SolarGreenDark)
                                        }
                                        IconButton(
                                            onClick = {
                                                vendorViewModel.clearDeleteState()
                                                productToDelete = product
                                            },
                                            modifier = Modifier.testTag("vendor_delete_product_${product.id}")
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = "حذف المنتج", tint = SolarRedError)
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

    productToDelete?.let { product ->
        SolarDeleteConfirmDialog(
            title = "هل أنت متأكد من الحذف؟",
            message = "سيتم حذف \"${product.name}\" نهائياً من منتجات متجرك.",
            confirmText = "حذف",
            dismissText = "إلغاء",
            onConfirm = {
                vendorViewModel.deleteProduct(session.userId, product)
                productToDelete = null
            },
            onDismiss = { productToDelete = null }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendorProductFormScreen(
    session: UserSession,
    editingProduct: Product?,
    vendorViewModel: VendorViewModel,
    onBackClick: () -> Unit
) {
    val mutationState by vendorViewModel.productMutationState.collectAsState()

    var name by rememberSaveable(editingProduct?.id) { mutableStateOf(editingProduct?.name.orEmpty()) }
    var description by rememberSaveable(editingProduct?.id) { mutableStateOf(editingProduct?.description.orEmpty()) }
    var category by rememberSaveable(editingProduct?.id) {
        mutableStateOf(editingProduct?.category?.takeIf { it != ProductCategory.ALL } ?: ProductCategory.SOLAR_PANELS)
    }
    var priceText by rememberSaveable(editingProduct?.id) {
        mutableStateOf(editingProduct?.price?.toString().orEmpty())
    }
    var stockText by rememberSaveable(editingProduct?.id) {
        mutableStateOf(editingProduct?.stock?.toString().orEmpty())
    }
    var wattage by rememberSaveable(editingProduct?.id) {
        mutableStateOf(editingProduct?.wattage.orEmpty())
    }
    var warranty by rememberSaveable(editingProduct?.id) {
        mutableStateOf(editingProduct?.warranty.orEmpty())
    }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    val parsedStock = stockText.trim().toIntOrNull() ?: 0
    val autoDerivedStatus = if (parsedStock > 0) "available" else "out_of_stock"

    LaunchedEffect(mutationState) {
        if (mutationState is NetworkResult.Success) {
            vendorViewModel.clearProductMutationState()
            onBackClick()
        }
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(
                title = if (editingProduct == null) "إضافة منتج جديد" else "تعديل المنتج",
                onBackClick = {
                    vendorViewModel.clearProductMutationState()
                    onBackClick()
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            SolarCard(modifier = Modifier.widthIn(max = 600.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    if (mutationState is NetworkResult.Error) {
                        InlineResultBanner(
                            message = (mutationState as NetworkResult.Error).arabicMessage,
                            isSuccess = false
                        )
                    }

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم المنتج") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_product_name_input")
                    )

                    Text("التصنيف", style = MaterialTheme.typography.titleSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ProductCategory.entries.filter { it != ProductCategory.ALL }.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat.arabicLabel) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SolarGreenPrimary,
                                    selectedLabelColor = SolarWhite
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("وصف المنتج والمواصفات") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth().testTag("vendor_product_desc_input")
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = priceText,
                            onValueChange = { priceText = it },
                            label = { Text("السعر (ر.ي)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("vendor_product_price_input")
                        )
                        OutlinedTextField(
                            value = stockText,
                            onValueChange = { stockText = it },
                            label = { Text("المخزون") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("vendor_product_stock_input")
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = wattage,
                            onValueChange = { wattage = it },
                            label = { Text("القدرة (مثلاً: 550W)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("vendor_product_wattage_input")
                        )
                        OutlinedTextField(
                            value = warranty,
                            onValueChange = { warranty = it },
                            label = { Text("الضمان (مثلاً: 10 سنوات)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f).testTag("vendor_product_warranty_input")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("حالة التوفر (تلقائية حسب المخزون)", style = MaterialTheme.typography.titleSmall)
                        StatusPill(
                            label = if (parsedStock > 0) "متوفر تلقائياً" else "نفد المخزون",
                            background = if (parsedStock > 0) SolarGreenLight else SolarRedSoft,
                            foreground = if (parsedStock > 0) SolarGreenDark else SolarRedError
                        )
                    }

                    if (editingProduct != null && editingProduct.imageUrl.isNotBlank() && imageUri == null) {
                        Text("الصورة الحالية للمنتج:", style = MaterialTheme.typography.labelLarge)
                        SolarNetworkImage(
                            imageUrl = editingProduct.imageUrl,
                            contentDescription = editingProduct.name,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }

                    SingleImagePickerField(
                        label = if (editingProduct == null) "صورة المنتج" else "تغيير صورة المنتج (اختياري)",
                        selectedUri = imageUri,
                        onImageSelected = { imageUri = it },
                        testTag = "vendor_product_image_picker"
                    )

                    val isSaving = mutationState is NetworkResult.Loading
                    Button(
                        onClick = {
                            vendorViewModel.saveProduct(
                                currentVendorId = session.userId,
                                editingProduct = editingProduct,
                                name = name,
                                description = description,
                                category = category,
                                priceText = priceText,
                                stockText = stockText,
                                imageUri = imageUri,
                                wattage = wattage,
                                warranty = warranty,
                                status = autoDerivedStatus
                            )
                        },
                        enabled = !isSaving,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("vendor_product_save_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(22.dp))
                        } else {
                            Text(if (editingProduct == null) "نشر المنتج" else "حفظ التعديلات")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VendorOrdersScreen(
    vendorViewModel: VendorViewModel,
    onOpenServerSettings: () -> Unit
) {
    val ordersState by vendorViewModel.ordersState.collectAsState()
    val statusUpdateState by vendorViewModel.orderStatusUpdateState.collectAsState()
    var inspectedOrder by remember { mutableStateOf<Order?>(null) }
    var statusFilter by rememberSaveable { mutableStateOf<OrderStatus?>(null) }

    val vendorControllableStatuses = remember {
        listOf(
            OrderStatus.PENDING,
            OrderStatus.CONFIRMED,
            OrderStatus.PROCESSING,
            OrderStatus.SHIPPED,
            OrderStatus.DELIVERED,
            OrderStatus.COMPLETED,
            OrderStatus.CANCELLED
        )
    }

    LaunchedEffect(Unit) {
        vendorViewModel.loadVendorOrders()
    }

    LaunchedEffect(statusUpdateState) {
        if (statusUpdateState is NetworkResult.Success) {
            val updated = (statusUpdateState as NetworkResult.Success<Order>).data
            if (inspectedOrder?.id == updated.id) {
                inspectedOrder = updated
            }
        }
    }

    Scaffold(
        containerColor = SolarBackground,
        topBar = { SmartSolarTopBar(title = "طلبات منتجات المتجر") }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("الكل") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
                items(vendorControllableStatuses) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.arabicLabel) },
                        modifier = Modifier.testTag("vendor_orders_filter_${st.apiValue}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
                if (statusFilter != null) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { statusFilter = null },
                            label = { Text("إعادة ضبط") },
                            modifier = Modifier.testTag("vendor_orders_reset_filter")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (val state = ordersState) {
                NetworkResult.Loading -> LoadingStateView("جاري تحميل الطلبات...")
                is NetworkResult.Error -> ErrorStateView(
                    error = state,
                    onRetry = { vendorViewModel.loadVendorOrders() },
                    onOpenServerSettings = onOpenServerSettings
                )
                is NetworkResult.Success -> {
                    val filteredOrders = state.data.filter {
                        statusFilter == null || it.status == statusFilter
                    }
                    if (state.data.isEmpty()) {
                        EmptyStateView(
                            title = "لا توجد طلبات حتى الآن",
                            subtitle = "ستظهر هنا جميع طلبات العملاء التي تتضمن منتجاتك."
                        )
                    } else if (filteredOrders.isEmpty()) {
                        EmptyStateView(
                            title = "لا توجد طلبات في هذه الحالة",
                            subtitle = "جرّب اختيار حالة أخرى أو إعادة ضبط التصفية.",
                            actionLabel = "إعادة ضبط الفلتر",
                            onActionClick = { statusFilter = null }
                        )
                    } else {
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(filteredOrders, key = { it.id }) { order ->
                                VendorOrderCard(
                                    order = order,
                                    onClick = {
                                        vendorViewModel.clearOrderStatusUpdateState()
                                        inspectedOrder = order
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    inspectedOrder?.let { order ->
        val freshOrder = (ordersState as? NetworkResult.Success)?.data?.firstOrNull { it.id == order.id } ?: order
        val isUpdatingStatus = statusUpdateState is NetworkResult.Loading
        AlertDialog(
            onDismissRequest = {
                vendorViewModel.clearOrderStatusUpdateState()
                inspectedOrder = null
            },
            title = { Text("تفاصيل الطلب ${freshOrder.orderNumber}") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OrderStatusBadge(freshOrder.status)
                    val orderDate = YemenLocaleUtils.formatServerDateTime(freshOrder.createdAt)
                    if (orderDate.isNotBlank()) {
                        Text("تاريخ الطلب: $orderDate", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                    }
                    if (freshOrder.clientName.isNotBlank()) {
                        Text("العميل: ${freshOrder.clientName}")
                    }
                    if (freshOrder.clientPhone.isNotBlank()) {
                        Text("الهاتف: ${freshOrder.clientPhone}")
                    }
                    if (freshOrder.shippingAddress.isNotBlank()) {
                        Text("العنوان: ${freshOrder.shippingAddress}")
                    }
                    if (freshOrder.notes.isNotBlank()) {
                        Text("ملاحظات: ${freshOrder.notes}", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                    }
                    if (freshOrder.cancellationStatus != CancellationRequestStatus.NONE) {
                        CancellationStatusBanner(
                            status = freshOrder.cancellationStatus,
                            reason = freshOrder.cancellationReason,
                            adminNote = freshOrder.cancellationAdminNote,
                            requestedAt = freshOrder.cancellationRequestedAt,
                            decidedAt = freshOrder.cancellationDecidedAt
                        )
                    }
                    HorizontalDivider(color = SolarBorderLight)
                    freshOrder.items.forEach { item ->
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
                        "الإجمالي: ${YemenLocaleUtils.formatYer(freshOrder.effectiveSellerTotal)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = SolarGreenPrimary
                    )
                    HorizontalDivider(color = SolarBorderLight)
                    Text("تغيير حالة الطلب:", style = MaterialTheme.typography.titleSmall)
                    if (freshOrder.status.isTerminalForVendor) {
                        Text(
                            text = "تم إغلاق هذا الطلب بحالة «${freshOrder.status.arabicLabel}» ولا يمكن تعديل حالته بعد ذلك.",
                            style = MaterialTheme.typography.bodySmall,
                            color = SolarTextSecondary
                        )
                    }
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        vendorControllableStatuses.forEach { statusOption ->
                            val isSelected = freshOrder.status == statusOption
                            val canSelect = isSelected || freshOrder.canVendorTransitionTo(statusOption)
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (!isSelected) {
                                        vendorViewModel.updateOrderStatus(freshOrder, statusOption)
                                    }
                                },
                                enabled = !isUpdatingStatus && canSelect,
                                label = { Text(statusOption.arabicLabel) },
                                modifier = Modifier.testTag("vendor_order_status_${statusOption.apiValue}"),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = if (statusOption == OrderStatus.CANCELLED) SolarRedError else SolarGreenPrimary,
                                    selectedLabelColor = SolarWhite
                                )
                            )
                        }
                    }
                    when (val upd = statusUpdateState) {
                        NetworkResult.Loading -> Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = SolarGreenPrimary, modifier = Modifier.size(18.dp))
                            Text("جاري تحديث حالة الطلب...", style = MaterialTheme.typography.bodySmall, color = SolarTextSecondary)
                        }
                        is NetworkResult.Success -> InlineResultBanner(upd.message, isSuccess = true)
                        is NetworkResult.Error -> InlineResultBanner(upd.arabicMessage, isSuccess = false)
                        null -> Unit
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        vendorViewModel.clearOrderStatusUpdateState()
                        inspectedOrder = null
                    }
                ) {
                    Text("إغلاق")
                }
            }
        )
    }
}

@Composable
private fun VendorOrderCard(order: Order, onClick: () -> Unit) {
    SolarCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("vendor_order_card_${order.id}"),
        onClick = onClick
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("طلب ${order.orderNumber}", style = MaterialTheme.typography.titleSmall)
                OrderStatusBadge(order.status)
            }
            if (order.clientName.isNotBlank() || order.clientPhone.isNotBlank()) {
                val customerInfo = listOfNotNull(
                    order.clientName.takeIf { it.isNotBlank() }?.let { "العميل: $it" },
                    order.clientPhone.takeIf { it.isNotBlank() }?.let { "الهاتف: $it" }
                ).joinToString(" • ")
                Text(
                    text = customerInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarGreenDark
                )
            }
            order.items.take(2).forEach { item ->
                Text(
                    text = "${item.productName} • الكمية: ${item.quantity} • ${YemenLocaleUtils.formatYer(item.unitPrice)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextSecondary
                )
            }
            val orderDateFmt = YemenLocaleUtils.formatServerDateTime(order.createdAt)
            if (orderDateFmt.isNotBlank()) {
                Text(
                    text = "بتاريخ: $orderDateFmt",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarTextSecondary
                )
            }
            if (order.cancellationStatus != CancellationRequestStatus.NONE) {
                CancellationStatusBanner(
                    status = order.cancellationStatus,
                    reason = order.cancellationReason,
                    adminNote = order.cancellationAdminNote
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "الإجمالي: ${YemenLocaleUtils.formatYer(order.effectiveSellerTotal)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = SolarGreenPrimary
                )
                Text(
                    text = "تحديث الحالة والتفاصيل",
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarGreenDark
                )
            }
        }
    }
}
