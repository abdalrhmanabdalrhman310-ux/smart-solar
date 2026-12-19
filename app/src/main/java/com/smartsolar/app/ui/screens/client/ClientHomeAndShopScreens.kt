package com.smartsolar.app.ui.screens.client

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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Store
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.domain.model.Order
import com.smartsolar.app.domain.model.Product
import com.smartsolar.app.domain.model.ProductCategory
import com.smartsolar.app.domain.model.ProductSortOption
import com.smartsolar.app.domain.model.UserSession
import com.smartsolar.app.domain.model.YemenLocaleUtils
import com.smartsolar.app.ui.components.EmptyStateView
import com.smartsolar.app.ui.components.ErrorStateView
import com.smartsolar.app.ui.components.GuestAuthPromptCard
import com.smartsolar.app.ui.components.InlineResultBanner
import com.smartsolar.app.ui.components.LoadingStateView
import com.smartsolar.app.ui.components.OrderStatusBadge
import com.smartsolar.app.ui.components.RateProductDialog
import com.smartsolar.app.ui.components.RatingStarsDisplay
import com.smartsolar.app.ui.components.SmartSolarTopBar
import com.smartsolar.app.ui.components.SolarCard
import com.smartsolar.app.ui.components.SolarNetworkImage
import com.smartsolar.app.ui.components.StatusPill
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
import com.smartsolar.app.ui.viewmodel.ClientViewModel

@Composable
fun ClientHomeScreen(
    session: UserSession,
    clientViewModel: ClientViewModel,
    cartCount: Int,
    onOpenProducts: () -> Unit,
    onOpenProductDetail: (Product) -> Unit,
    onOpenCart: () -> Unit,
    onOpenCalculator: () -> Unit,
    onOpenInstallation: () -> Unit,
    onOpenMaintenance: () -> Unit,
    onOpenEngineers: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenOrders: () -> Unit,
    onOpenServerSettings: () -> Unit,
    onRequireAuth: () -> Unit = {}
) {
    val productsState by clientViewModel.productsState.collectAsState()
    val ordersState by clientViewModel.ordersState.collectAsState()
    val notificationsState by clientViewModel.notificationsState.collectAsState()
    val unreadCount = (notificationsState as? NetworkResult.Success)?.data?.count { !it.isRead } ?: 0

    LaunchedEffect(session.isAuthenticated) {
        clientViewModel.loadHomeData(isAuthenticated = session.isAuthenticated)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SolarBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (session.isAuthenticated) {
                            "مرحباً بك، ${session.fullName.ifBlank { "عميلنا العزيز" }}"
                        } else {
                            "أهلاً بك في Smart Solar"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = SolarTextPrimary
                    )
                    Text(
                        text = "خطط منظومتك الشمسية بذكاء واحترافية",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SolarTextSecondary
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    IconButton(
                        onClick = onOpenNotifications,
                        modifier = Modifier.testTag("home_notifications_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (unreadCount > 0) {
                                    Badge { Text("$unreadCount") }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.Notifications,
                                contentDescription = "الإشعارات",
                                tint = SolarTextPrimary
                            )
                        }
                    }
                    IconButton(
                        onClick = onOpenCart,
                        modifier = Modifier.testTag("home_cart_button")
                    ) {
                        BadgedBox(
                            badge = {
                                if (cartCount > 0) {
                                    Badge { Text("$cartCount") }
                                }
                            }
                        ) {
                            Icon(
                                Icons.Default.ShoppingCart,
                                contentDescription = "سلة المشتريات",
                                tint = SolarTextPrimary
                            )
                        }
                    }
                }
            }
        }

        // Quick Search Bar Shortcut
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProducts)
                    .testTag("home_search_bar_shortcut"),
                shape = RoundedCornerShape(16.dp),
                color = SolarWhite,
                border = androidx.compose.foundation.BorderStroke(1.dp, SolarBorderLight),
                shadowElevation = 1.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "بحث عن المنتجات",
                        tint = SolarGreenPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "ابحث عن الألواح، البطاريات، الانفرترات...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SolarTextSecondary
                    )
                }
            }
        }

        if (!session.isAuthenticated) {
            item {
                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تتصفح المنصة كزائر",
                                style = MaterialTheme.typography.titleSmall,
                                color = SolarGreenDark
                            )
                            Text(
                                text = "سجّل الدخول لحفظ تصاميمك وإرسال الطلبات ومتابعتها.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SolarTextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = onRequireAuth,
                            modifier = Modifier.testTag("home_guest_login_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                        ) {
                            Text("تسجيل الدخول")
                        }
                    }
                }
            }
        }

        // Hero Promotional Banner
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = SolarGreenPrimary,
                shadowElevation = 2.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(186.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_solar_hero_banner),
                        contentDescription = "الطاقة الشمسية الذكية",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        SolarGreenDark.copy(alpha = 0.92f),
                                        SolarGreenPrimary.copy(alpha = 0.65f),
                                        SolarGreenPrimary.copy(alpha = 0.18f)
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(18.dp)
                    ) {
                        Surface(
                            color = SolarWhite.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "حاسبة ذكية ومعتمدة",
                                style = MaterialTheme.typography.labelSmall,
                                color = SolarWhite,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "احسب منظومتك الشمسية بدقة",
                            style = MaterialTheme.typography.titleLarge,
                            color = SolarWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "تقدير عدد الألواح والبطاريات والانفرتر المناسب لمنزلك",
                            style = MaterialTheme.typography.bodySmall,
                            color = SolarWhite.copy(alpha = 0.92f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = onOpenCalculator,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("home_hero_calculator_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SolarWhite,
                                contentColor = SolarGreenDark
                            )
                        ) {
                            Icon(Icons.Default.Calculate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("حاسبة الطاقة الشمسية", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Service Shortcuts
        item {
            Text(
                text = "اختصارات الخدمات",
                style = MaterialTheme.typography.titleMedium,
                color = SolarTextPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ServiceShortcutTile(
                    title = "حاسبة الطاقة",
                    icon = Icons.Default.Calculate,
                    accentColor = SolarGreenPrimary,
                    softBackground = SolarGreenLight,
                    modifier = Modifier.weight(1f).testTag("shortcut_calculator"),
                    onClick = onOpenCalculator
                )
                ServiceShortcutTile(
                    title = "طلب تركيب",
                    icon = Icons.Default.Construction,
                    accentColor = SolarBlueInfo,
                    softBackground = SolarBlueSoft,
                    modifier = Modifier.weight(1f).testTag("shortcut_installation"),
                    onClick = onOpenInstallation
                )
                ServiceShortcutTile(
                    title = "طلب صيانة",
                    icon = Icons.Default.Build,
                    accentColor = SolarAmberAccent,
                    softBackground = SolarAmberSoft,
                    modifier = Modifier.weight(1f).testTag("shortcut_maintenance"),
                    onClick = onOpenMaintenance
                )
                ServiceShortcutTile(
                    title = "المهندسون",
                    icon = Icons.Default.Engineering,
                    accentColor = SolarPurpleStats,
                    softBackground = SolarPurpleSoft,
                    modifier = Modifier.weight(1f).testTag("shortcut_engineers"),
                    onClick = onOpenEngineers
                )
            }
        }

        // Featured & Latest Products from PHP API
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المنتجات المميزة والأحدث",
                    style = MaterialTheme.typography.titleMedium,
                    color = SolarTextPrimary
                )
                TextButton(
                    onClick = onOpenProducts,
                    modifier = Modifier.testTag("home_see_all_products")
                ) {
                    Text("عرض الكل", color = SolarGreenDark)
                }
            }
        }

        when (val state = productsState) {
            NetworkResult.Loading -> item { LoadingStateView("جاري جلب المنتجات من الخادم...") }
            is NetworkResult.Error -> item {
                ErrorStateView(
                    error = state,
                    onRetry = { clientViewModel.loadProducts() },
                    onOpenServerSettings = onOpenServerSettings
                )
            }
            is NetworkResult.Success -> {
                val list = state.data
                if (list.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = "لا توجد منتجات متاحة حالياً",
                            subtitle = "سيتم عرض الألواح الشمسية والبطاريات والانفرترات فور إضافتها من البائعين في الخادم."
                        )
                    }
                } else {
                    val newest = list.sortedByDescending { it.id }.take(6)
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(newest, key = { "newest_${it.id}" }) { product ->
                                ProductCompactCard(
                                    product = product,
                                    onClick = { onOpenProductDetail(product) },
                                    onAddToCart = { clientViewModel.addToCart(product) }
                                )
                            }
                        }
                    }

                    val topRated = list.filter { it.ratingsCount > 0 || it.averageRating > 0.0 }
                        .sortedWith(compareByDescending<Product> { it.averageRating }.thenByDescending { it.ratingsCount })
                        .take(6)
                    if (topRated.isNotEmpty()) {
                        item {
                            Text(
                                text = "الأعلى تقييماً",
                                style = MaterialTheme.typography.titleMedium,
                                color = SolarTextPrimary
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(topRated, key = { "top_${it.id}" }) { product ->
                                    ProductCompactCard(
                                        product = product,
                                        onClick = { onOpenProductDetail(product) },
                                        onAddToCart = { clientViewModel.addToCart(product) }
                                    )
                                }
                            }
                        }
                    }

                    val bestSelling = list.filter { it.salesCount > 0 }
                        .sortedByDescending { it.salesCount }
                        .take(6)
                    if (bestSelling.isNotEmpty()) {
                        item {
                            Text(
                                text = "الأكثر مبيعاً",
                                style = MaterialTheme.typography.titleMedium,
                                color = SolarTextPrimary
                            )
                        }
                        item {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                items(bestSelling, key = { "best_${it.id}" }) { product ->
                                    ProductCompactCard(
                                        product = product,
                                        onClick = { onOpenProductDetail(product) },
                                        onAddToCart = { clientViewModel.addToCart(product) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Orders (authenticated users only)
        if (session.isAuthenticated) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "آخر الطلبات",
                        style = MaterialTheme.typography.titleMedium,
                        color = SolarTextPrimary
                    )
                    TextButton(onClick = onOpenOrders) {
                        Text("جميع الطلبات", color = SolarGreenDark)
                    }
                }
            }

            when (val oState = ordersState) {
                NetworkResult.Loading -> item { LoadingStateView("جاري جلب آخر الطلبات...") }
                is NetworkResult.Error -> item {
                    InlineResultBanner(message = oState.arabicMessage, isSuccess = false)
                }
                is NetworkResult.Success -> {
                    val recent = oState.data.take(3)
                    if (recent.isEmpty()) {
                        item {
                            SolarCard(modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "لا توجد طلبات شراء مسجلة حتى الآن.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = SolarTextSecondary
                                )
                            }
                        }
                    } else {
                        items(recent, key = { it.id }) { order ->
                            OrderSummaryCard(order = order, onClick = onOpenOrders)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceShortcutTile(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: androidx.compose.ui.graphics.Color = SolarGreenDark,
    softBackground: androidx.compose.ui.graphics.Color = SolarGreenLight,
    onClick: () -> Unit
) {
    SolarCard(
        modifier = modifier,
        onClick = onClick,
        contentPadding = PaddingValues(10.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(softBackground),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accentColor, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = SolarTextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProductCompactCard(
    product: Product,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    SolarCard(
        modifier = Modifier.width(196.dp),
        onClick = onClick,
        contentPadding = PaddingValues(12.dp)
    ) {
        Column {
            SolarNetworkImage(
                imageUrl = product.imageUrl,
                contentDescription = product.name,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(10.dp))
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = product.category.arabicLabel,
                style = MaterialTheme.typography.labelSmall,
                color = SolarGreenDark
            )
            Text(
                text = product.name,
                style = MaterialTheme.typography.titleSmall,
                color = SolarTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (product.effectiveSellerDisplayName.isNotBlank()) {
                Text(
                    text = product.effectiveSellerDisplayName,
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (product.ratingsCount > 0 || product.averageRating > 0.0) {
                Spacer(modifier = Modifier.height(2.dp))
                RatingStarsDisplay(rating = product.averageRating, count = product.ratingsCount)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = YemenLocaleUtils.formatYer(product.price),
                    style = MaterialTheme.typography.titleSmall,
                    color = SolarGreenPrimary,
                    fontWeight = FontWeight.Bold
                )
                IconButton(
                    onClick = onAddToCart,
                    enabled = product.isAvailable
                ) {
                    Icon(
                        Icons.Default.AddShoppingCart,
                        contentDescription = "إضافة للسلة",
                        tint = if (product.isAvailable) SolarGreenDark else SolarTextSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun ProductsScreen(
    clientViewModel: ClientViewModel,
    cartCount: Int,
    onOpenProductDetail: (Product) -> Unit,
    onOpenCart: () -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val productsState by clientViewModel.productsState.collectAsState()
    val selectedCategory by clientViewModel.selectedCategory.collectAsState()
    val searchQuery by clientViewModel.searchQuery.collectAsState()
    val sortOption by clientViewModel.sortOption.collectAsState()
    val cartMessage by clientViewModel.cartMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        if (productsState !is NetworkResult.Success) {
            clientViewModel.loadProducts()
        }
    }

    LaunchedEffect(cartMessage) {
        cartMessage?.let {
            snackbarHostState.showSnackbar(it)
            clientViewModel.consumeCartMessage()
        }
    }

    Scaffold(
        containerColor = SolarBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SmartSolarTopBar(
                title = "منتجات الطاقة الشمسية",
                actions = {
                    IconButton(
                        onClick = onOpenCart,
                        modifier = Modifier.testTag("products_cart_button")
                    ) {
                        BadgedBox(badge = { if (cartCount > 0) Badge { Text("$cartCount") } }) {
                            Icon(Icons.Default.ShoppingCart, contentDescription = "السلة")
                        }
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
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { clientViewModel.loadProducts(selectedCategory, it) },
                placeholder = { Text("ابحث عن ألواح، بطاريات، انفرترات...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("products_search_input")
            )
            Spacer(modifier = Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductCategory.entries) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { clientViewModel.loadProducts(cat, searchQuery) },
                        label = { Text(cat.arabicLabel) },
                        modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenPrimary,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
                if (selectedCategory != ProductCategory.ALL || searchQuery.isNotBlank()) {
                    item {
                        FilterChip(
                            selected = false,
                            onClick = { clientViewModel.resetProductFilters() },
                            label = { Text("إعادة ضبط") },
                            modifier = Modifier.testTag("products_reset_filters")
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductSortOption.entries) { option ->
                    FilterChip(
                        selected = sortOption == option,
                        onClick = { clientViewModel.setSortOption(option) },
                        label = { Text(option.arabicLabel) },
                        modifier = Modifier.testTag("sort_chip_${option.name.lowercase()}"),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SolarGreenDark,
                            selectedLabelColor = SolarWhite
                        )
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (val state = productsState) {
                NetworkResult.Loading -> LoadingStateView("جاري تحميل المنتجات...")
                is NetworkResult.Error -> ErrorStateView(
                    error = state,
                    onRetry = { clientViewModel.loadProducts() },
                    onOpenServerSettings = onOpenServerSettings
                )
                is NetworkResult.Success -> {
                    val matched = state.data.filter { product ->
                        val catMatch = selectedCategory == ProductCategory.ALL || product.category == selectedCategory
                        val textMatch = searchQuery.isBlank() ||
                            product.name.contains(searchQuery, ignoreCase = true) ||
                            product.description.contains(searchQuery, ignoreCase = true) ||
                            product.effectiveSellerDisplayName.contains(searchQuery, ignoreCase = true)
                        catMatch && textMatch
                    }
                    val filtered = when (sortOption) {
                        ProductSortOption.NEWEST -> matched.sortedByDescending { it.id }
                        ProductSortOption.PRICE_ASC -> matched.sortedBy { it.price }
                        ProductSortOption.PRICE_DESC -> matched.sortedByDescending { it.price }
                        ProductSortOption.HIGHEST_RATED -> matched.sortedWith(
                            compareByDescending<Product> { it.averageRating }.thenByDescending { it.ratingsCount }
                        )
                    }
                    if (filtered.isEmpty()) {
                        val hasFilter = selectedCategory != ProductCategory.ALL || searchQuery.isNotBlank()
                        EmptyStateView(
                            title = "لا توجد منتجات مطابقة",
                            subtitle = "جرّب تغيير التصنيف أو كلمة البحث.",
                            actionLabel = if (hasFilter) "إعادة ضبط الفلتر" else null,
                            onActionClick = if (hasFilter) {
                                { clientViewModel.resetProductFilters() }
                            } else {
                                null
                            }
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            contentPadding = PaddingValues(bottom = 16.dp)
                        ) {
                            items(filtered, key = { it.id }) { product ->
                                ProductListCard(
                                    product = product,
                                    onClick = { onOpenProductDetail(product) },
                                    onAddToCart = { clientViewModel.addToCart(product) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductListCard(
    product: Product,
    onClick: () -> Unit,
    onAddToCart: () -> Unit
) {
    SolarCard(
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SolarNetworkImage(
                imageUrl = product.imageUrl,
                contentDescription = product.name,
                modifier = Modifier
                    .size(92.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.category.arabicLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SolarGreenDark
                )
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = SolarTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (product.effectiveSellerDisplayName.isNotBlank()) {
                    Text(
                        text = "البائع: ${product.effectiveSellerDisplayName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarGreenDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (product.ratingsCount > 0 || product.averageRating > 0.0) {
                    Spacer(modifier = Modifier.height(4.dp))
                    RatingStarsDisplay(rating = product.averageRating, count = product.ratingsCount)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = YemenLocaleUtils.formatYer(product.price),
                            style = MaterialTheme.typography.titleMedium,
                            color = SolarGreenPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        StatusPill(
                            label = if (product.isAvailable) "متوفر" else "نفد المخزون",
                            background = if (product.isAvailable) SolarGreenLight else SolarRedSoft,
                            foreground = if (product.isAvailable) SolarGreenDark else SolarRedError
                        )
                    }
                    Button(
                        onClick = onAddToCart,
                        enabled = product.isAvailable,
                        colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("للسلة", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
fun ProductDetailsScreen(
    product: Product?,
    clientViewModel: ClientViewModel,
    onBackClick: () -> Unit,
    onOpenCart: () -> Unit,
    session: UserSession = UserSession(),
    onOpenSellerRatings: (Long, String) -> Unit = { _, _ -> },
    onBuyNow: () -> Unit = onOpenCart
) {
    val selectedProduct by clientViewModel.selectedProduct.collectAsState()
    val ratingsState by clientViewModel.selectedProductRatingsState.collectAsState()
    val ratingSubmitState by clientViewModel.productRatingSubmitState.collectAsState()
    val ordersState by clientViewModel.ordersState.collectAsState()
    val cartMessage by clientViewModel.cartMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var quantity by rememberSaveable(product?.id) { mutableIntStateOf(1) }
    var showRateDialog by rememberSaveable(product?.id) { mutableStateOf(false) }

    val activeProduct = selectedProduct?.takeIf { it.id == product?.id } ?: product

    LaunchedEffect(product?.id, session.isAuthenticated) {
        product?.id?.let { clientViewModel.loadProductRatings(it) }
        if (session.isAuthenticated && ordersState !is NetworkResult.Success) {
            clientViewModel.loadOrders()
        }
    }

    LaunchedEffect(cartMessage) {
        cartMessage?.let {
            snackbarHostState.showSnackbar(it)
            clientViewModel.consumeCartMessage()
        }
    }

    Scaffold(
        containerColor = SolarBackground,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SmartSolarTopBar(
                title = "تفاصيل المنتج",
                onBackClick = onBackClick,
                actions = {
                    IconButton(onClick = onOpenCart) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "السلة")
                    }
                }
            )
        }
    ) { innerPadding ->
        if (activeProduct == null) {
            EmptyStateView(
                title = "لم يتم اختيار منتج",
                subtitle = "عد إلى قائمة المنتجات واختر منتجاً لعرض تفاصيله.",
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        val summary = (ratingsState as? NetworkResult.Success)?.data
        val displayedAvg = summary?.averageRating ?: activeProduct.averageRating
        val displayedCount = summary?.ratingsCount ?: activeProduct.ratingsCount
        val reviewsList = summary?.ratings ?: activeProduct.ratings
        val eligibleOrderId = if (session.isAuthenticated) {
            clientViewModel.findEligibleOrderIdForProductRating(activeProduct.id, session.userId)
        } else {
            null
        }
        val hasDeliveredOrder = session.isAuthenticated && clientViewModel.hasDeliveredPurchase(activeProduct.id)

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
                SolarCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(0.dp)
                ) {
                    SolarNetworkImage(
                        imageUrl = activeProduct.imageUrl,
                        contentDescription = activeProduct.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                    )
                }

                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(
                                label = activeProduct.category.arabicLabel,
                                background = SolarGreenLight,
                                foreground = SolarGreenDark
                            )
                            StatusPill(
                                label = if (activeProduct.isAvailable) "متوفر" else "نفد المخزون",
                                background = if (activeProduct.isAvailable) SolarGreenLight else SolarRedSoft,
                                foreground = if (activeProduct.isAvailable) SolarGreenDark else SolarRedError
                            )
                        }

                        Text(
                            text = activeProduct.name,
                            style = MaterialTheme.typography.headlineMedium,
                            color = SolarTextPrimary
                        )
                        if (displayedCount > 0 || displayedAvg > 0.0) {
                            RatingStarsDisplay(rating = displayedAvg, count = displayedCount)
                        }
                        if (activeProduct.wattage.isNotBlank() || activeProduct.warranty.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (activeProduct.wattage.isNotBlank()) {
                                    StatusPill(
                                        label = "القدرة: ${activeProduct.wattage}",
                                        background = SolarBackground,
                                        foreground = SolarTextPrimary
                                    )
                                }
                                if (activeProduct.warranty.isNotBlank()) {
                                    StatusPill(
                                        label = "الضمان: ${activeProduct.warranty}",
                                        background = SolarBackground,
                                        foreground = SolarTextPrimary
                                    )
                                }
                            }
                        }
                        Text(
                            text = YemenLocaleUtils.formatYer(activeProduct.price),
                            style = MaterialTheme.typography.headlineMedium,
                            color = SolarGreenPrimary,
                            fontWeight = FontWeight.Bold
                        )

                        if (activeProduct.vendorId > 0L || activeProduct.effectiveSellerDisplayName.isNotBlank() ||
                            activeProduct.sellerRatingCount > 0 || activeProduct.sellerRatingAvg > 0.0
                        ) {
                            Surface(
                                color = SolarBackground,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("product_seller_card")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Store,
                                            contentDescription = "البائع",
                                            tint = SolarGreenDark,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "البائع: ${activeProduct.effectiveSellerDisplayName.ifBlank { "متجر معتمد" }}",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = SolarTextPrimary
                                            )
                                            if (activeProduct.storeName.isNotBlank() && activeProduct.vendorName.isNotBlank() &&
                                                activeProduct.storeName != activeProduct.vendorName
                                            ) {
                                                Text(
                                                    text = "المسؤول: ${activeProduct.vendorName}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = SolarTextSecondary
                                                )
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RatingStarsDisplay(
                                            rating = activeProduct.sellerRatingAvg,
                                            count = activeProduct.sellerRatingCount
                                        )
                                        Text(
                                            text = if (activeProduct.sellerRatingCount > 0) {
                                                "${activeProduct.sellerRatingCount} تقييم"
                                            } else {
                                                "لا توجد تقييمات بعد"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = SolarTextSecondary
                                        )
                                    }
                                    if (activeProduct.vendorId > 0L) {
                                        OutlinedButton(
                                            onClick = {
                                                onOpenSellerRatings(
                                                    activeProduct.vendorId,
                                                    activeProduct.effectiveSellerDisplayName
                                                )
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .heightIn(min = 48.dp)
                                                .testTag("product_view_seller_ratings_button")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = SolarAmberAccent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("عرض جميع التقييمات")
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = SolarBorderLight)
                        Text(
                            text = "الوصف الفني والمواصفات",
                            style = MaterialTheme.typography.titleSmall,
                            color = SolarTextPrimary
                        )
                        Text(
                            text = activeProduct.description.ifBlank { "لا يوجد وصف إضافي لهذا المنتج." },
                            style = MaterialTheme.typography.bodyLarge,
                            color = SolarTextSecondary
                        )

                        if (activeProduct.isAvailable) {
                            HorizontalDivider(color = SolarBorderLight)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("الكمية المطلوبة:", style = MaterialTheme.typography.titleSmall)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(
                                        onClick = { if (quantity > 1) quantity-- },
                                        modifier = Modifier.testTag("detail_qty_minus")
                                    ) {
                                        Icon(Icons.Default.Remove, contentDescription = "إنقاص الكمية")
                                    }
                                    Text(
                                        text = "$quantity",
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp)
                                    )
                                    IconButton(
                                        onClick = { if (quantity < 99) quantity++ },
                                        modifier = Modifier.testTag("detail_qty_plus")
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = "زيادة الكمية")
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = { clientViewModel.addToCart(activeProduct, quantity) },
                            enabled = activeProduct.isAvailable,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("detail_add_to_cart_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                        ) {
                            Icon(Icons.Default.AddShoppingCart, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (activeProduct.isAvailable) "إضافة إلى سلة المشتريات" else "غير متوفر حالياً")
                        }
                        if (activeProduct.isAvailable) {
                            OutlinedButton(
                                onClick = {
                                    clientViewModel.buyNow(activeProduct, quantity) {
                                        onBuyNow()
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("detail_buy_now_button")
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SolarGreenDark)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("اشتري الآن", color = SolarGreenDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                SolarCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("product_reviews_card")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("تقييمات وآراء المشترين", style = MaterialTheme.typography.titleMedium)
                            if (displayedCount > 0 || displayedAvg > 0.0) {
                                RatingStarsDisplay(rating = displayedAvg, count = displayedCount)
                            }
                        }

                        when {
                            !session.isAuthenticated -> {
                                Text(
                                    text = "سجّل الدخول لتقييم المنتج بعد استلام طلبك.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SolarTextSecondary
                                )
                            }
                            eligibleOrderId != null -> {
                                OutlinedButton(
                                    onClick = {
                                        clientViewModel.clearProductRatingSubmitState()
                                        showRateDialog = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("product_rate_button")
                                ) {
                                    Text("قيّم المنتج")
                                }
                            }
                            hasDeliveredOrder -> {
                                StatusPill(
                                    label = "تم تقييم مشترياتك من هذا المنتج",
                                    background = SolarGreenLight,
                                    foreground = SolarGreenDark
                                )
                            }
                            else -> {
                                Text(
                                    text = "يتاح تقييم المنتج للعملاء بعد تسليم أو اكتمال طلب الشراء.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SolarTextSecondary
                                )
                            }
                        }

                        HorizontalDivider(color = SolarBorderLight)

                        when (val rState = ratingsState) {
                            NetworkResult.Loading -> LoadingStateView("جاري تحميل التقييمات...")
                            is NetworkResult.Error -> {
                                if (rState.type == NetworkErrorType.ENDPOINT_UNSUPPORTED || rState.type == NetworkErrorType.HTTP_NOT_FOUND) {
                                    Surface(
                                        color = SolarAmberSoft,
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = rState.arabicMessage,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = SolarTextPrimary,
                                            modifier = Modifier.padding(10.dp)
                                        )
                                    }
                                } else {
                                    InlineResultBanner(rState.arabicMessage, isSuccess = false)
                                }
                            }
                            else -> {
                                if (reviewsList.isEmpty()) {
                                    Text(
                                        text = "لا توجد تقييمات لهذا المنتج بعد.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SolarTextSecondary
                                    )
                                } else {
                                    reviewsList.forEach { review ->
                                        Surface(
                                            color = SolarBackground,
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = review.clientName.ifBlank { "عميل" },
                                                        style = MaterialTheme.typography.titleSmall
                                                    )
                                                    RatingStarsDisplay(rating = review.stars.toDouble())
                                                }
                                                if (review.comment.isNotBlank()) {
                                                    Text(
                                                        text = review.comment,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = SolarTextSecondary
                                                    )
                                                }
                                                val ratedDate = YemenLocaleUtils.formatServerDateTime(review.createdAt)
                                                if (ratedDate.isNotBlank()) {
                                                    Text(
                                                        text = ratedDate,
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
                    }
                }
            }
        }

        if (showRateDialog && eligibleOrderId != null) {
            RateProductDialog(
                productName = activeProduct.name,
                submitState = ratingSubmitState,
                onSubmit = { stars, comment ->
                    clientViewModel.submitProductRating(
                        productId = activeProduct.id,
                        orderId = eligibleOrderId,
                        stars = stars,
                        comment = comment
                    )
                },
                onDismiss = {
                    clientViewModel.clearProductRatingSubmitState()
                    showRateDialog = false
                }
            )
        }
    }
}

@Composable
fun SellerRatingsScreen(
    sellerId: Long,
    initialSellerName: String,
    clientViewModel: ClientViewModel,
    onBackClick: () -> Unit,
    onOpenServerSettings: () -> Unit
) {
    val ratingsState by clientViewModel.sellerRatingsState.collectAsState()
    val selectedSellerInfo by clientViewModel.selectedSellerInfo.collectAsState()

    LaunchedEffect(sellerId) {
        clientViewModel.loadSellerRatings(sellerId)
    }

    val summary = (ratingsState as? NetworkResult.Success)?.data
    val displaySellerName = summary?.sellerName?.takeIf { it.isNotBlank() }
        ?: selectedSellerInfo?.takeIf { it.first == sellerId }?.second?.takeIf { it.isNotBlank() }
        ?: initialSellerName.ifBlank { "البائع" }

    Scaffold(
        containerColor = SolarBackground,
        modifier = Modifier.testTag("seller_ratings_screen"),
        topBar = {
            SmartSolarTopBar(
                title = "تقييمات البائع",
                onBackClick = onBackClick
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                SolarCard(
                    modifier = Modifier
                        .widthIn(max = 600.dp)
                        .fillMaxWidth()
                        .testTag("seller_ratings_header")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Store,
                                contentDescription = displaySellerName,
                                tint = SolarGreenDark,
                                modifier = Modifier.size(24.dp)
                            )
                            Text(
                                text = displaySellerName,
                                style = MaterialTheme.typography.titleLarge,
                                color = SolarTextPrimary
                            )
                        }
                        if (summary != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RatingStarsDisplay(
                                    rating = summary.averageRating,
                                    count = summary.ratingsCount
                                )
                                Text(
                                    text = "عدد التقييمات: ${summary.ratingsCount}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SolarTextSecondary
                                )
                            }
                        }
                    }
                }
            }

            when (val current = ratingsState) {
                null, NetworkResult.Loading -> {
                    item {
                        LoadingStateView(
                            message = "جاري تحميل تقييمات البائع...",
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }
                }
                is NetworkResult.Error -> {
                    item {
                        ErrorStateView(
                            error = current,
                            onRetry = { clientViewModel.loadSellerRatings(sellerId) },
                            onOpenServerSettings = onOpenServerSettings,
                            modifier = Modifier.widthIn(max = 600.dp)
                        )
                    }
                }
                is NetworkResult.Success -> {
                    val reviews = current.data.ratings
                    if (reviews.isEmpty()) {
                        item {
                            EmptyStateView(
                                title = "لا توجد تقييمات لهذا البائع بعد",
                                subtitle = "ستظهر هنا تقييمات العملاء بعد إكمال طلباتهم من هذا المتجر.",
                                modifier = Modifier.widthIn(max = 600.dp)
                            )
                        }
                    } else {
                        items(
                            items = reviews,
                            key = { "${it.id}_${it.orderId}_${it.createdAt}" }
                        ) { review ->
                            SolarCard(
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth()
                                    .testTag("seller_rating_card_${review.id}")
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = review.customerName.ifBlank { "عميل" },
                                            style = MaterialTheme.typography.titleSmall,
                                            color = SolarTextPrimary
                                        )
                                        RatingStarsDisplay(rating = review.stars.toDouble())
                                    }
                                    if (review.comment.isNotBlank()) {
                                        Text(
                                            text = review.comment,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SolarTextSecondary
                                        )
                                    }
                                    val dateFmt = YemenLocaleUtils.formatServerDateTime(review.createdAt)
                                    if (dateFmt.isNotBlank()) {
                                        Text(
                                            text = dateFmt,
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
        }
    }
}

@Composable
fun CartScreen(
    clientViewModel: ClientViewModel,
    onBackClick: () -> Unit,
    onProceedToCheckout: () -> Unit,
    onExploreProducts: () -> Unit
) {
    val cartItems by clientViewModel.cartItems.collectAsState()
    val cartMessage by clientViewModel.cartMessage.collectAsState()

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(title = "سلة المشتريات", onBackClick = onBackClick)
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(16.dp)
        ) {
            cartMessage?.let { msg ->
                InlineResultBanner(message = msg, isSuccess = false)
                Spacer(modifier = Modifier.height(10.dp))
            }

            if (cartItems.isEmpty()) {
                EmptyStateView(
                    title = "سلة المشتريات فارغة",
                    subtitle = "أضف الألواح والبطاريات والانفرترات التي تحتاجها إلى السلة.",
                    actionLabel = "تصفح المنتجات",
                    onActionClick = onExploreProducts
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(cartItems, key = { it.productId }) { item ->
                        SolarCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SolarNetworkImage(
                                    imageUrl = item.imageUrl,
                                    contentDescription = item.productName,
                                    modifier = Modifier
                                        .size(72.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.productName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SolarTextPrimary
                                    )
                                    Text(
                                        text = "سعر الوحدة: ${YemenLocaleUtils.formatYer(item.unitPrice)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = SolarTextSecondary
                                    )
                                    Text(
                                        text = "الإجمالي: ${YemenLocaleUtils.formatYer(item.lineTotal)}",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = SolarGreenPrimary
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            clientViewModel.updateCartItemQuantity(item.productId, item.quantity - 1)
                                        }) {
                                            Icon(Icons.Default.Remove, contentDescription = "إنقاص")
                                        }
                                        Text("${item.quantity}", style = MaterialTheme.typography.titleSmall)
                                        IconButton(onClick = {
                                            clientViewModel.updateCartItemQuantity(item.productId, item.quantity + 1)
                                        }) {
                                            Icon(Icons.Default.Add, contentDescription = "زيادة")
                                        }
                                        Spacer(modifier = Modifier.weight(1f))
                                        IconButton(onClick = { clientViewModel.removeFromCart(item.productId) }) {
                                            Icon(
                                                Icons.Default.Delete,
                                                contentDescription = "حذف المنتج",
                                                tint = SolarRedError
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                val total = cartItems.sumOf { it.lineTotal }
                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الإجمالي الكلي:", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = YemenLocaleUtils.formatYer(total),
                                style = MaterialTheme.typography.headlineSmall,
                                color = SolarGreenPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Button(
                            onClick = onProceedToCheckout,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("cart_checkout_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                        ) {
                            Text("متابعة وإتمام الطلب")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CheckoutScreen(
    session: UserSession,
    clientViewModel: ClientViewModel,
    onBackClick: () -> Unit,
    onOrderPlaced: () -> Unit,
    onRequireAuth: () -> Unit = {}
) {
    val cartItems by clientViewModel.cartItems.collectAsState()
    val checkoutState by clientViewModel.checkoutState.collectAsState()

    var address by rememberSaveable(session.address) { mutableStateOf(session.address) }
    var phone by rememberSaveable(session.phone) { mutableStateOf(session.phone) }
    var notes by rememberSaveable { mutableStateOf("") }

    val total = cartItems.sumOf { it.lineTotal }

    Scaffold(
        containerColor = SolarBackground,
        topBar = {
            SmartSolarTopBar(title = "إتمام الطلب", onBackClick = onBackClick)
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
                    title = "سجّل الدخول لإتمام الشراء",
                    subtitle = "تحتاج إلى تسجيل الدخول بحساب عميل لإرسال الطلب ومتابعة الشحن والتوصيل.",
                    onLoginClick = onRequireAuth
                )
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
                if (checkoutState is NetworkResult.Success) {
                    val order = (checkoutState as NetworkResult.Success<Order>).data
                    SolarCard(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = SolarGreenPrimary,
                                modifier = Modifier.size(54.dp)
                            )
                            Text(
                                text = "تم تأكيد إرسال طلبك بنجاح!",
                                style = MaterialTheme.typography.headlineSmall,
                                color = SolarTextPrimary
                            )
                            Text(
                                text = "رقم الطلب: ${order.orderNumber} | الإجمالي: ${YemenLocaleUtils.formatYer(order.totalAmount)}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SolarTextSecondary
                            )
                            Button(
                                onClick = {
                                    clientViewModel.resetCheckoutState()
                                    onOrderPlaced()
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                            ) {
                                Text("عرض طلباتي")
                            }
                        }
                    }
                    return@Column
                }

                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("ملخص المنتجات (${cartItems.sumOf { it.quantity }})", style = MaterialTheme.typography.titleMedium)
                        cartItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${item.productName} × ${item.quantity}", style = MaterialTheme.typography.bodyMedium)
                                Text(YemenLocaleUtils.formatYer(item.lineTotal), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        HorizontalDivider(color = SolarBorderLight)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("الإجمالي النهائي", style = MaterialTheme.typography.titleMedium)
                            Text(
                                YemenLocaleUtils.formatYer(total),
                                style = MaterialTheme.typography.titleLarge,
                                color = SolarGreenPrimary
                            )
                        }
                    }
                }

                SolarCard(modifier = Modifier.fillMaxWidth()) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("بيانات التوصيل", style = MaterialTheme.typography.titleMedium)
                        if (checkoutState is NetworkResult.Error) {
                            InlineResultBanner(
                                message = (checkoutState as NetworkResult.Error).arabicMessage,
                                isSuccess = false
                            )
                        }
                        OutlinedTextField(
                            value = address,
                            onValueChange = { address = it },
                            label = { Text("عنوان التوصيل بالتفصيل") },
                            modifier = Modifier.fillMaxWidth().testTag("checkout_address_input")
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("رقم الهاتف للتواصل") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("checkout_phone_input")
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("ملاحظات إضافية (اختياري)") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth().testTag("checkout_notes_input")
                        )
                        val isSubmitting = checkoutState is NetworkResult.Loading
                        Button(
                            onClick = { clientViewModel.submitOrder(address, phone, notes) },
                            enabled = !isSubmitting && cartItems.isNotEmpty(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("checkout_submit_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = SolarGreenPrimary)
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(color = SolarWhite, modifier = Modifier.size(22.dp))
                            } else {
                                Text("تأكيد وإرسال الطلب للخادم")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OrderSummaryCard(order: Order, onClick: () -> Unit) {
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
            val createdDisplay = YemenLocaleUtils.formatServerDateTime(order.createdAt)
            if (createdDisplay.isNotBlank()) {
                Text(
                    text = "التاريخ: $createdDisplay",
                    style = MaterialTheme.typography.bodySmall,
                    color = SolarTextSecondary
                )
            }
        }
    }
}
