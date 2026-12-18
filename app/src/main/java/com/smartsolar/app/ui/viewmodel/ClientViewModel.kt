package com.smartsolar.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsolar.app.AppContainer
import com.smartsolar.app.data.local.SessionPreferencesManager
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.data.repository.CatalogRepository
import com.smartsolar.app.data.repository.ServicesRepository
import com.smartsolar.app.domain.calculator.SolarSystemCalculator
import com.smartsolar.app.domain.model.ApplianceLoad
import com.smartsolar.app.domain.model.AppNotification
import com.smartsolar.app.domain.model.CalculatorInputMode
import com.smartsolar.app.domain.model.CartItem
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.EngineerProfile
import com.smartsolar.app.domain.model.EngineerRating
import com.smartsolar.app.domain.model.Order
import com.smartsolar.app.domain.model.OrderStatus
import com.smartsolar.app.domain.model.Product
import com.smartsolar.app.domain.model.ProductCategory
import com.smartsolar.app.domain.model.ProductRating
import com.smartsolar.app.domain.model.ProductRatingsSummary
import com.smartsolar.app.domain.model.ProductSortOption
import com.smartsolar.app.domain.model.SavedSolarDesign
import com.smartsolar.app.domain.model.SellerRatingSubmitResult
import com.smartsolar.app.domain.model.SellerRatingsSummary
import com.smartsolar.app.domain.model.ServiceTask
import com.smartsolar.app.domain.model.ServiceType
import com.smartsolar.app.domain.model.SolarAssumptions
import com.smartsolar.app.domain.model.SolarDesignResult
import com.smartsolar.app.domain.model.TaskStatus
import com.smartsolar.app.domain.model.YemenLocaleUtils
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class BatchApplianceDraft(
    val id: String,
    val name: String = "",
    val wattsText: String = "",
    val quantityText: String = "1",
    val hoursText: String = ""
)

class ClientViewModel(
    private val sessionPreferences: SessionPreferencesManager,
    private val catalogRepository: CatalogRepository,
    private val servicesRepository: ServicesRepository
) : ViewModel() {

    // Products & Filtering
    private val _productsState = MutableStateFlow<NetworkResult<List<Product>>>(NetworkResult.Loading)
    val productsState: StateFlow<NetworkResult<List<Product>>> = _productsState.asStateFlow()

    private val _selectedCategory = MutableStateFlow(ProductCategory.ALL)
    val selectedCategory: StateFlow<ProductCategory> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _sortOption = MutableStateFlow(ProductSortOption.NEWEST)
    val sortOption: StateFlow<ProductSortOption> = _sortOption.asStateFlow()

    fun setSortOption(option: ProductSortOption) {
        _sortOption.value = option
    }

    private val _selectedProduct = MutableStateFlow<Product?>(null)
    val selectedProduct: StateFlow<Product?> = _selectedProduct.asStateFlow()

    private val _selectedProductRatingsState = MutableStateFlow<NetworkResult<ProductRatingsSummary>?>(null)
    val selectedProductRatingsState: StateFlow<NetworkResult<ProductRatingsSummary>?> = _selectedProductRatingsState.asStateFlow()

    private val _productRatingSubmitState = MutableStateFlow<NetworkResult<ProductRating>?>(null)
    val productRatingSubmitState: StateFlow<NetworkResult<ProductRating>?> = _productRatingSubmitState.asStateFlow()

    private val _locallyRatedProductOrderKeys = MutableStateFlow<Set<String>>(emptySet())
    val locallyRatedProductOrderKeys: StateFlow<Set<String>> = _locallyRatedProductOrderKeys.asStateFlow()

    private val _selectedSellerInfo = MutableStateFlow<Pair<Long, String>?>(null)
    val selectedSellerInfo: StateFlow<Pair<Long, String>?> = _selectedSellerInfo.asStateFlow()

    private val _sellerRatingsState = MutableStateFlow<NetworkResult<SellerRatingsSummary>?>(null)
    val sellerRatingsState: StateFlow<NetworkResult<SellerRatingsSummary>?> = _sellerRatingsState.asStateFlow()

    private val _sellerRatingSubmitState = MutableStateFlow<NetworkResult<SellerRatingSubmitResult>?>(null)
    val sellerRatingSubmitState: StateFlow<NetworkResult<SellerRatingSubmitResult>?> = _sellerRatingSubmitState.asStateFlow()

    private val _locallyRatedSellerOrderIds = MutableStateFlow<Set<Long>>(emptySet())
    val locallyRatedSellerOrderIds: StateFlow<Set<Long>> = _locallyRatedSellerOrderIds.asStateFlow()

    private val _locallyRatedSellerOrderKeys = MutableStateFlow<Set<String>>(emptySet())
    val locallyRatedSellerOrderKeys: StateFlow<Set<String>> = _locallyRatedSellerOrderKeys.asStateFlow()

    private var productsLoadJob: Job? = null
    private var hiddenKeysJob: Job? = null
    private var currentClientUserId: Long = 0L

    private val _activeHiddenKeys = MutableStateFlow<Set<String>>(emptySet())
    val activeHiddenKeys: StateFlow<Set<String>> = _activeHiddenKeys.asStateFlow()

    // Cart
    val cartItems: StateFlow<List<CartItem>> = sessionPreferences.cartItemsFlow
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    private val _cartMessage = MutableStateFlow<String?>(null)
    val cartMessage: StateFlow<String?> = _cartMessage.asStateFlow()

    private val _stockVerificationState = MutableStateFlow<NetworkResult<List<CartItem>>?>(null)
    val stockVerificationState: StateFlow<NetworkResult<List<CartItem>>?> = _stockVerificationState.asStateFlow()

    private val _checkoutState = MutableStateFlow<NetworkResult<Order>?>(null)
    val checkoutState: StateFlow<NetworkResult<Order>?> = _checkoutState.asStateFlow()

    // Orders & Service Requests
    private val _ordersState = MutableStateFlow<NetworkResult<List<Order>>>(NetworkResult.Loading)
    val ordersState: StateFlow<NetworkResult<List<Order>>> = _ordersState.asStateFlow()

    private val _orderDetailForEdit = MutableStateFlow<NetworkResult<Order>?>(null)
    val orderDetailForEdit: StateFlow<NetworkResult<Order>?> = _orderDetailForEdit.asStateFlow()

    private val _orderActionState = MutableStateFlow<NetworkResult<Unit>?>(null)
    val orderActionState: StateFlow<NetworkResult<Unit>?> = _orderActionState.asStateFlow()

    private val _serviceTasksState = MutableStateFlow<NetworkResult<List<ServiceTask>>>(NetworkResult.Loading)
    val serviceTasksState: StateFlow<NetworkResult<List<ServiceTask>>> = _serviceTasksState.asStateFlow()

    private val _serviceTaskActionState = MutableStateFlow<NetworkResult<Unit>?>(null)
    val serviceTaskActionState: StateFlow<NetworkResult<Unit>?> = _serviceTaskActionState.asStateFlow()

    private val _taskDetailForEdit = MutableStateFlow<NetworkResult<ServiceTask>?>(null)
    val taskDetailForEdit: StateFlow<NetworkResult<ServiceTask>?> = _taskDetailForEdit.asStateFlow()

    // Solar Calculator
    private val _calculatorMode = MutableStateFlow(CalculatorInputMode.APPLIANCES_BATCH)
    val calculatorMode: StateFlow<CalculatorInputMode> = _calculatorMode.asStateFlow()

    private val _batchDrafts = MutableStateFlow(listOf(BatchApplianceDraft(id = "row_0")))
    val batchDrafts: StateFlow<List<BatchApplianceDraft>> = _batchDrafts.asStateFlow()

    private val _directConsumptionText = MutableStateFlow("")
    val directConsumptionText: StateFlow<String> = _directConsumptionText.asStateFlow()

    private val _directInputIsMonthly = MutableStateFlow(false)
    val directInputIsMonthly: StateFlow<Boolean> = _directInputIsMonthly.asStateFlow()

    private val _directPeakLoadWattsText = MutableStateFlow("")
    val directPeakLoadWattsText: StateFlow<String> = _directPeakLoadWattsText.asStateFlow()

    private val _appliances = MutableStateFlow<List<ApplianceLoad>>(emptyList())
    val appliances: StateFlow<List<ApplianceLoad>> = _appliances.asStateFlow()

    private val _assumptions = MutableStateFlow(SolarAssumptions())
    val assumptions: StateFlow<SolarAssumptions> = _assumptions.asStateFlow()

    private val _designResult = MutableStateFlow(SolarSystemCalculator.calculate(emptyList(), SolarAssumptions()))
    val designResult: StateFlow<SolarDesignResult> = _designResult.asStateFlow()

    private val _saveDesignState = MutableStateFlow<NetworkResult<SavedSolarDesign>?>(null)
    val saveDesignState: StateFlow<NetworkResult<SavedSolarDesign>?> = _saveDesignState.asStateFlow()

    private val _savedDesignsState = MutableStateFlow<NetworkResult<List<SavedSolarDesign>>?>(null)
    val savedDesignsState: StateFlow<NetworkResult<List<SavedSolarDesign>>?> = _savedDesignsState.asStateFlow()

    private val _editingSolarDesign = MutableStateFlow<SavedSolarDesign?>(null)
    val editingSolarDesign: StateFlow<SavedSolarDesign?> = _editingSolarDesign.asStateFlow()

    private val _updateDesignState = MutableStateFlow<NetworkResult<SavedSolarDesign>?>(null)
    val updateDesignState: StateFlow<NetworkResult<SavedSolarDesign>?> = _updateDesignState.asStateFlow()

    private val _deleteDesignState = MutableStateFlow<NetworkResult<Unit>?>(null)
    val deleteDesignState: StateFlow<NetworkResult<Unit>?> = _deleteDesignState.asStateFlow()

    private var batchRowSequence = 1

    // Pre-filled system details when navigating from calculator to installation request
    private val _draftInstallationSystemDetails = MutableStateFlow("")
    val draftInstallationSystemDetails: StateFlow<String> = _draftInstallationSystemDetails.asStateFlow()

    // Engineers & Selection
    private val _engineersState = MutableStateFlow<NetworkResult<List<EngineerProfile>>>(NetworkResult.Loading)
    val engineersState: StateFlow<NetworkResult<List<EngineerProfile>>> = _engineersState.asStateFlow()

    private val _engineerAvailabilityFilter = MutableStateFlow<EngineerAvailability?>(null)
    val engineerAvailabilityFilter: StateFlow<EngineerAvailability?> = _engineerAvailabilityFilter.asStateFlow()

    private val _selectedEngineerForRequest = MutableStateFlow<EngineerProfile?>(null)
    val selectedEngineerForRequest: StateFlow<EngineerProfile?> = _selectedEngineerForRequest.asStateFlow()

    private val _inspectedEngineer = MutableStateFlow<EngineerProfile?>(null)
    val inspectedEngineer: StateFlow<EngineerProfile?> = _inspectedEngineer.asStateFlow()

    private val _engineerRatingsState = MutableStateFlow<NetworkResult<List<EngineerRating>>>(NetworkResult.Loading)
    val engineerRatingsState: StateFlow<NetworkResult<List<EngineerRating>>> = _engineerRatingsState.asStateFlow()

    // Installation / Maintenance / Rating submission
    private val _installationSubmitState = MutableStateFlow<NetworkResult<ServiceTask>?>(null)
    val installationSubmitState: StateFlow<NetworkResult<ServiceTask>?> = _installationSubmitState.asStateFlow()

    private val _maintenanceSubmitState = MutableStateFlow<NetworkResult<ServiceTask>?>(null)
    val maintenanceSubmitState: StateFlow<NetworkResult<ServiceTask>?> = _maintenanceSubmitState.asStateFlow()

    private val _ratingSubmitState = MutableStateFlow<NetworkResult<Unit>?>(null)
    val ratingSubmitState: StateFlow<NetworkResult<Unit>?> = _ratingSubmitState.asStateFlow()

    private val _locallyRatedServiceKeys = MutableStateFlow<Set<String>>(emptySet())
    val locallyRatedServiceKeys: StateFlow<Set<String>> = _locallyRatedServiceKeys.asStateFlow()

    // Notifications
    private val _notificationsState = MutableStateFlow<NetworkResult<List<AppNotification>>>(NetworkResult.Loading)
    val notificationsState: StateFlow<NetworkResult<List<AppNotification>>> = _notificationsState.asStateFlow()

    private val _notificationActionState = MutableStateFlow<NetworkResult<Unit>?>(null)
    val notificationActionState: StateFlow<NetworkResult<Unit>?> = _notificationActionState.asStateFlow()

    fun bindClientUser(userId: Long) {
        if (currentClientUserId == userId && (hiddenKeysJob?.isActive == true || userId <= 0L)) return
        currentClientUserId = userId
        hiddenKeysJob?.cancel()
        if (userId <= 0L) {
            _activeHiddenKeys.value = emptySet()
            return
        }
        hiddenKeysJob = viewModelScope.launch {
            sessionPreferences.hiddenCancelledKeysFlow(userId).collect { keys ->
                _activeHiddenKeys.value = keys
                val curOrders = (_ordersState.value as? NetworkResult.Success)?.data
                if (curOrders != null) {
                    _ordersState.value = NetworkResult.Success(
                        curOrders.filterNot { SessionPreferencesManager.hiddenOrderKey(it.id) in keys }
                    )
                }
                val curTasks = (_serviceTasksState.value as? NetworkResult.Success)?.data
                if (curTasks != null) {
                    _serviceTasksState.value = NetworkResult.Success(
                        curTasks.filterNot {
                            SessionPreferencesManager.hiddenServiceKey(it.serviceType.apiValue, it.id) in keys
                        }
                    )
                }
            }
        }
    }

    fun loadHomeData(isAuthenticated: Boolean = true) {
        loadProducts()
        if (isAuthenticated) {
            loadOrders()
            loadNotifications()
        } else {
            _ordersState.value = NetworkResult.Success(emptyList())
            _notificationsState.value = NetworkResult.Success(emptyList())
        }
    }

    fun loadProducts(
        category: ProductCategory = _selectedCategory.value,
        query: String = _searchQuery.value
    ) {
        _selectedCategory.value = category
        _searchQuery.value = query
        productsLoadJob?.cancel()
        productsLoadJob = viewModelScope.launch {
            _productsState.value = NetworkResult.Loading
            _productsState.value = catalogRepository.fetchProducts(
                category = category,
                searchQuery = query
            )
        }
    }

    fun resetProductFilters() {
        loadProducts(category = ProductCategory.ALL, query = "")
    }

    fun selectProduct(product: Product) {
        _selectedProduct.value = product
        loadProductRatings(product.id)
    }

    fun loadProductRatings(productId: Long) {
        if (productId <= 0L) return
        viewModelScope.launch {
            _selectedProductRatingsState.value = NetworkResult.Loading
            val res = catalogRepository.fetchProductRatings(productId)
            if (res is NetworkResult.Success) {
                val summary = res.data
                _selectedProductRatingsState.value = res
                _selectedProduct.value = _selectedProduct.value?.let { current ->
                    if (current.id == productId) {
                        current.copy(
                            averageRating = summary.averageRating,
                            ratingsCount = summary.ratingsCount,
                            ratings = summary.ratings
                        )
                    } else current
                }
                val currentProducts = (_productsState.value as? NetworkResult.Success)?.data
                if (currentProducts != null) {
                    _productsState.value = NetworkResult.Success(
                        currentProducts.map { prod ->
                            if (prod.id == productId) {
                                prod.copy(
                                    averageRating = summary.averageRating,
                                    ratingsCount = summary.ratingsCount,
                                    ratings = summary.ratings
                                )
                            } else prod
                        }
                    )
                }
            } else if (res is NetworkResult.Error && res.type == NetworkErrorType.HTTP_NOT_FOUND) {
                val embedded = _selectedProduct.value?.takeIf { it.id == productId }
                if (embedded != null && (embedded.ratings.isNotEmpty() || embedded.ratingsCount > 0)) {
                    _selectedProductRatingsState.value = NetworkResult.Success(
                        ProductRatingsSummary(
                            ratings = embedded.ratings,
                            averageRating = embedded.averageRating,
                            ratingsCount = embedded.ratingsCount
                        )
                    )
                } else {
                    _selectedProductRatingsState.value = res
                }
            } else {
                _selectedProductRatingsState.value = res
            }
        }
    }

    fun isProductRatedForOrder(productId: Long, orderId: Long): Boolean {
        val key = "${orderId}_${productId}"
        if (key in _locallyRatedProductOrderKeys.value) return true
        val ratings = (_selectedProductRatingsState.value as? NetworkResult.Success)?.data?.ratings
            ?: _selectedProduct.value?.takeIf { it.id == productId }?.ratings
            ?: emptyList()
        return ratings.any { it.orderId == orderId && it.productId == productId }
    }

    fun hasDeliveredPurchase(productId: Long): Boolean {
        val orders = (_ordersState.value as? NetworkResult.Success)?.data.orEmpty()
        return orders.any { order ->
            order.status.isFinished &&
                order.items.any { it.productId == productId }
        }
    }

    fun findEligibleOrderIdForProductRating(productId: Long, currentUserId: Long = 0L): Long? {
        val orders = (_ordersState.value as? NetworkResult.Success)?.data.orEmpty()
        val deliveredOrders = orders.filter { order ->
            order.status.isFinished &&
                order.items.any { it.productId == productId } &&
                (currentUserId <= 0L || order.clientId <= 0L || order.clientId == currentUserId)
        }
        return deliveredOrders.firstOrNull { !isProductRatedForOrder(productId, it.id) }?.id
    }

    fun submitProductRating(
        productId: Long,
        orderId: Long,
        stars: Int,
        comment: String
    ) {
        val key = "${orderId}_${productId}"
        if (isProductRatedForOrder(productId, orderId)) {
            _productRatingSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "تم تقييم هذا المنتج ضمن هذا الطلب مسبقاً ولا يمكن تكرار التقييم."
            )
            return
        }
        viewModelScope.launch {
            _productRatingSubmitState.value = NetworkResult.Loading
            val res = catalogRepository.submitProductRating(
                productId = productId,
                orderId = orderId,
                stars = stars,
                comment = comment
            )
            if (res is NetworkResult.Success) {
                _locallyRatedProductOrderKeys.value = _locallyRatedProductOrderKeys.value + key
                loadProductRatings(productId)
                loadProducts()
                loadNotifications()
            }
            _productRatingSubmitState.value = res
        }
    }

    fun clearProductRatingSubmitState() {
        _productRatingSubmitState.value = null
    }

    fun selectSellerForRatings(sellerId: Long, sellerName: String) {
        if (sellerId <= 0L) return
        _selectedSellerInfo.value = sellerId to sellerName
        loadSellerRatings(sellerId)
    }

    fun loadSellerRatings(sellerId: Long) {
        if (sellerId <= 0L) return
        viewModelScope.launch {
            _sellerRatingsState.value = NetworkResult.Loading
            val res = catalogRepository.fetchSellerRatings(sellerId)
            if (res is NetworkResult.Success) {
                val summary = res.data
                if (summary.sellerName.isNotBlank()) {
                    _selectedSellerInfo.value = sellerId to summary.sellerName
                }
                _selectedProduct.value = _selectedProduct.value?.let { current ->
                    if (current.vendorId == sellerId) {
                        current.copy(
                            sellerRatingAvg = summary.averageRating,
                            sellerRatingCount = summary.ratingsCount,
                            vendorName = current.vendorName.ifBlank { summary.sellerName }
                        )
                    } else current
                }
                val currentProducts = (_productsState.value as? NetworkResult.Success)?.data
                if (currentProducts != null) {
                    _productsState.value = NetworkResult.Success(
                        currentProducts.map { prod ->
                            if (prod.vendorId == sellerId) {
                                prod.copy(
                                    sellerRatingAvg = summary.averageRating,
                                    sellerRatingCount = summary.ratingsCount
                                )
                            } else prod
                        }
                    )
                }
            }
            _sellerRatingsState.value = res
        }
    }

    fun submitSellerRating(
        order: Order,
        stars: Int,
        comment: String
    ) {
        submitSellerRating(
            order = order,
            sellerId = order.effectiveSellerId,
            sellerName = order.effectiveSellerName,
            stars = stars,
            comment = comment
        )
    }

    fun submitSellerRating(
        order: Order,
        sellerId: Long,
        @Suppress("UNUSED_PARAMETER") sellerName: String = "",
        stars: Int,
        comment: String
    ) {
        if (_sellerRatingSubmitState.value is NetworkResult.Loading) return
        val targetSellerId = sellerId.takeIf { it > 0L } ?: order.effectiveSellerId
        if (targetSellerId <= 0L) {
            _sellerRatingSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "لا تتوفر بيانات البائع لهذا الطلب."
            )
            return
        }
        val key = "${order.id}_${targetSellerId}"
        val alreadyRatedThisSeller = !order.canRateSellerFor(
            targetSellerId = targetSellerId,
            locallyRatedOrderSellerKeys = _locallyRatedSellerOrderKeys.value,
            locallyRatedOrderIds = _locallyRatedSellerOrderIds.value
        )
        if (order.status == OrderStatus.CANCELLED || !(order.canRate == true || order.status.isFinished)) {
            _sellerRatingSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يتاح تقييم البائع بعد تسليم أو اكتمال الطلب فقط."
            )
            return
        }
        if (alreadyRatedThisSeller) {
            _sellerRatingSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "تم تقييم هذا البائع ضمن هذا الطلب مسبقاً ولا يمكن تكرار التقييم."
            )
            return
        }
        if (stars !in 1..5) {
            _sellerRatingSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى اختيار تقييم من 1 إلى 5 نجوم."
            )
            return
        }
        viewModelScope.launch {
            _sellerRatingSubmitState.value = NetworkResult.Loading
            val res = catalogRepository.submitSellerRating(
                sellerId = targetSellerId,
                orderId = order.id,
                stars = stars,
                comment = comment
            )
            if (res is NetworkResult.Success) {
                val updatedKeys = _locallyRatedSellerOrderKeys.value + key
                _locallyRatedSellerOrderKeys.value = updatedKeys
                val currentOrders = (_ordersState.value as? NetworkResult.Success)?.data
                if (currentOrders != null) {
                    _ordersState.value = NetworkResult.Success(
                        currentOrders.map { existing ->
                            if (existing.id == order.id) {
                                val nextRatedIds = existing.ratedSellerIds + targetSellerId
                                val nextTargets = existing.copy(ratedSellerIds = nextRatedIds)
                                    .sellerTargets(updatedKeys, _locallyRatedSellerOrderIds.value)
                                val allRated = nextTargets.isEmpty() || nextTargets.all { it.isRated }
                                if (allRated) {
                                    _locallyRatedSellerOrderIds.value = _locallyRatedSellerOrderIds.value + order.id
                                }
                                existing.copy(
                                    ratedSellerIds = nextRatedIds,
                                    isRated = allRated,
                                    canRate = !allRated
                                )
                            } else existing
                        }
                    )
                } else {
                    val singleTarget = order.sellerTargets(updatedKeys, _locallyRatedSellerOrderIds.value)
                    if (singleTarget.size <= 1 || singleTarget.all { it.isRated }) {
                        _locallyRatedSellerOrderIds.value = _locallyRatedSellerOrderIds.value + order.id
                    }
                }
                val newAvg = res.data.averageRating
                val newCount = res.data.ratingsCount
                if (newAvg != null || newCount != null) {
                    _selectedProduct.value = _selectedProduct.value?.let { current ->
                        if (current.vendorId == targetSellerId) {
                            current.copy(
                                sellerRatingAvg = newAvg ?: current.sellerRatingAvg,
                                sellerRatingCount = newCount ?: current.sellerRatingCount
                            )
                        } else current
                    }
                }
                loadOrders()
                loadNotifications()
                if (_selectedSellerInfo.value?.first == targetSellerId) {
                    loadSellerRatings(targetSellerId)
                }
            }
            _sellerRatingSubmitState.value = res
        }
    }

    fun clearSellerRatingSubmitState() {
        _sellerRatingSubmitState.value = null
    }

    fun addToCart(product: Product, quantity: Int = 1) {
        viewModelScope.launch {
            if (product.stock <= 0) {
                _cartMessage.value = CatalogRepository.INSUFFICIENT_STOCK_ARABIC_MESSAGE
                return@launch
            }
            val current = cartItems.value.toMutableList()
            val idx = current.indexOfFirst { it.productId == product.id }
            if (idx >= 0) {
                val existing = current[idx]
                val newQty = existing.quantity + quantity
                current[idx] = existing.copy(quantity = newQty.coerceAtLeast(1), availableStock = product.stock, unitPrice = product.price)
            } else {
                val safeQty = quantity.coerceAtLeast(1)
                current.add(
                    CartItem(
                        productId = product.id,
                        productName = product.name,
                        imageUrl = product.imageUrl,
                        unitPrice = product.price,
                        quantity = safeQty,
                        availableStock = product.stock,
                        vendorId = product.vendorId
                    )
                )
            }
            sessionPreferences.saveCartItems(current)
            _cartMessage.value = "تمت إضافة \"${product.name}\" إلى السلة."
        }
    }

    fun buyNow(product: Product, quantity: Int = 1, onReady: () -> Unit) {
        viewModelScope.launch {
            if (product.stock <= 0) {
                _cartMessage.value = CatalogRepository.INSUFFICIENT_STOCK_ARABIC_MESSAGE
                return@launch
            }
            val current = cartItems.value.toMutableList()
            val idx = current.indexOfFirst { it.productId == product.id }
            if (idx >= 0) {
                val existing = current[idx]
                current[idx] = existing.copy(
                    quantity = (existing.quantity + quantity).coerceAtLeast(1),
                    availableStock = product.stock,
                    unitPrice = product.price
                )
            } else {
                current.add(
                    CartItem(
                        productId = product.id,
                        productName = product.name,
                        imageUrl = product.imageUrl,
                        unitPrice = product.price,
                        quantity = quantity.coerceAtLeast(1),
                        availableStock = product.stock,
                        vendorId = product.vendorId
                    )
                )
            }
            sessionPreferences.saveCartItems(current)
            onReady()
        }
    }

    fun updateCartItemQuantity(productId: Long, newQuantity: Int) {
        viewModelScope.launch {
            val current = cartItems.value.toMutableList()
            val idx = current.indexOfFirst { it.productId == productId }
            if (idx >= 0) {
                val item = current[idx]
                if (newQuantity <= 0) {
                    current.removeAt(idx)
                } else {
                    current[idx] = item.copy(quantity = newQuantity.coerceAtMost(99))
                }
                sessionPreferences.saveCartItems(current)
            }
        }
    }

    fun removeFromCart(productId: Long) {
        viewModelScope.launch {
            val updated = cartItems.value.filterNot { it.productId == productId }
            sessionPreferences.saveCartItems(updated)
        }
    }

    fun consumeCartMessage() {
        _cartMessage.value = null
    }

    fun verifyCartBeforeCheckout() {
        if (_stockVerificationState.value is NetworkResult.Loading) return
        viewModelScope.launch {
            _stockVerificationState.value = NetworkResult.Loading
            val res = catalogRepository.verifyCartStock(cartItems.value)
            if (res is NetworkResult.Success) {
                sessionPreferences.saveCartItems(res.data)
            }
            _stockVerificationState.value = res
        }
    }

    fun resetStockVerification() {
        _stockVerificationState.value = null
    }

    fun submitOrder(shippingAddress: String, phone: String, notes: String) {
        if (_checkoutState.value is NetworkResult.Loading) return
        if (shippingAddress.trim().length < 4) {
            _checkoutState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال عنوان التوصيل بالكامل."
            )
            return
        }
        if (!YemenLocaleUtils.isValidYemeniPhone(phone)) {
            _checkoutState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال رقم هاتف يمني صحيح للتواصل (مثال: 777123456)."
            )
            return
        }
        val items = cartItems.value
        if (items.isEmpty()) {
            _checkoutState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "سلة المشتريات فارغة."
            )
            return
        }

        val normalizedPhone = YemenLocaleUtils.cleanPhone(phone)
        viewModelScope.launch {
            _checkoutState.value = NetworkResult.Loading
            // Submit directly to PHP so server atomically checks/deducts stock and sends notifications
            val orderRes = catalogRepository.createOrder(shippingAddress, normalizedPhone, notes, items)
            if (orderRes is NetworkResult.Success) {
                sessionPreferences.saveCartItems(emptyList())
                loadOrders()
                loadNotifications()
            }
            _checkoutState.value = orderRes
        }
    }

    fun confirmOrderReceipt(order: Order) {
        viewModelScope.launch {
            _orderActionState.value = NetworkResult.Loading
            when (val res = catalogRepository.confirmOrderReceipt(order)) {
                is NetworkResult.Success -> {
                    loadOrders()
                    loadNotifications()
                    _orderActionState.value = NetworkResult.Success(Unit, res.message)
                }
                is NetworkResult.Error -> _orderActionState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun resetCheckoutState() {
        _checkoutState.value = null
    }

    fun loadOrders() {
        viewModelScope.launch {
            _ordersState.value = NetworkResult.Loading
            when (val res = catalogRepository.fetchOrders("customer")) {
                is NetworkResult.Success -> {
                    val hidden = _activeHiddenKeys.value
                    val filtered = res.data.first.filterNot {
                        SessionPreferencesManager.hiddenOrderKey(it.id) in hidden
                    }
                    _ordersState.value = NetworkResult.Success(filtered)
                }
                is NetworkResult.Error -> _ordersState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun loadClientServiceRequests() {
        viewModelScope.launch {
            _serviceTasksState.value = NetworkResult.Loading
            when (val res = servicesRepository.fetchServiceTasks("client")) {
                is NetworkResult.Success -> {
                    val hidden = _activeHiddenKeys.value
                    val filtered = res.data.filterNot {
                        SessionPreferencesManager.hiddenServiceKey(it.serviceType.apiValue, it.id) in hidden
                    }
                    _serviceTasksState.value = NetworkResult.Success(filtered, res.message)
                }
                is NetworkResult.Error -> _serviceTasksState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun loadOrderForEdit(orderId: Long) {
        viewModelScope.launch {
            _orderDetailForEdit.value = NetworkResult.Loading
            _orderDetailForEdit.value = catalogRepository.fetchOrderDetail(orderId)
        }
    }

    fun clearOrderDetailForEdit() {
        _orderDetailForEdit.value = null
    }

    fun updateClientOrder(
        order: Order,
        shippingAddress: String,
        notes: String
    ) {
        if (!order.isEditableByClient) {
            _orderActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يمكن تعديل الطلب فقط عندما يكون قيد الانتظار."
            )
            return
        }
        if (shippingAddress.trim().length < 4) {
            _orderActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال عنوان التوصيل بالكامل."
            )
            return
        }
        viewModelScope.launch {
            _orderActionState.value = NetworkResult.Loading
            when (val res = catalogRepository.updateOrder(order.id, shippingAddress, notes)) {
                is NetworkResult.Success -> {
                    loadOrders()
                    loadNotifications()
                    _orderActionState.value = NetworkResult.Success(Unit, res.message)
                }
                is NetworkResult.Error -> _orderActionState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun requestOrderCancellation(order: Order, reason: String) {
        if (!order.canRequestCancellation) {
            _orderActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "لا يمكن طلب إلغاء هذا الطلب في حالته الحالية."
            )
            return
        }
        val cleanReason = reason.trim()
        if (cleanReason.length < 4) {
            _orderActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى كتابة سبب واضح لطلب الإلغاء (4 أحرف على الأقل)."
            )
            return
        }
        viewModelScope.launch {
            _orderActionState.value = NetworkResult.Loading
            when (val res = catalogRepository.requestOrderCancellation(order.id, cleanReason)) {
                is NetworkResult.Success -> {
                    loadOrders()
                    loadNotifications()
                    _orderActionState.value = NetworkResult.Success(Unit, res.message)
                }
                is NetworkResult.Error -> _orderActionState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun hideCancelledOrder(order: Order, userId: Long = currentClientUserId) {
        if (!order.canHideFromClientList) {
            _orderActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يمكن إخفاء الطلبات الملغاة فقط من قائمتك."
            )
            return
        }
        viewModelScope.launch {
            val effectiveUserId = userId.takeIf { it > 0L } ?: sessionPreferences.getCurrentSession().userId
            val key = SessionPreferencesManager.hiddenOrderKey(order.id)
            if (effectiveUserId > 0L) {
                sessionPreferences.hideCancelledRecord(effectiveUserId, key)
            }
            _activeHiddenKeys.value = _activeHiddenKeys.value + key
            val curOrders = (_ordersState.value as? NetworkResult.Success)?.data
            if (curOrders != null) {
                _ordersState.value = NetworkResult.Success(curOrders.filterNot { it.id == order.id })
            }
            _orderActionState.value = NetworkResult.Success(
                Unit,
                "تم إخفاء الطلب الملغى من قائمتك فقط، ويبقى محفوظاً في سجلات النظام."
            )
        }
    }

    fun clearOrderActionState() {
        _orderActionState.value = null
    }

    fun loadServiceTaskForEdit(task: ServiceTask) {
        viewModelScope.launch {
            _taskDetailForEdit.value = NetworkResult.Loading
            _taskDetailForEdit.value = servicesRepository.fetchServiceTaskDetail(task.id, task.serviceType)
        }
    }

    fun clearTaskDetailForEdit() {
        _taskDetailForEdit.value = null
    }

    fun updateServiceTask(
        task: ServiceTask,
        location: String,
        systemDetails: String,
        issueType: String,
        description: String,
        requestedDate: String,
        newImageUri: Uri?,
        phone: String = task.clientPhone.orEmpty(),
        roofType: String = task.roofType.ifBlank { "مسطح خرساني" },
        priority: String = task.priority.ifBlank { "medium" },
        preferredEngineerId: Long? = task.preferredEngineerId ?: task.engineerId
    ) {
        if (!task.canEditByClient) {
            _serviceTaskActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "لا يمكن تعديل هذا الطلب بعد بدء التنفيذ أو الاكتمال."
            )
            return
        }
        if (location.trim().length < 3) {
            _serviceTaskActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال الموقع / العنوان بوضوح."
            )
            return
        }
        if (task.serviceType == ServiceType.INSTALLATION && systemDetails.trim().length < 3) {
            _serviceTaskActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى استكمال تفاصيل المنظومة المطلوبة."
            )
            return
        }
        if (task.serviceType == ServiceType.MAINTENANCE &&
            (issueType.trim().length < 3 || description.trim().length < 4)
        ) {
            _serviceTaskActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال عنوان المشكلة ووصف العطل بوضوح."
            )
            return
        }
        val cleanedPhone = if (phone.isBlank()) {
            ""
        } else {
            if (!YemenLocaleUtils.isValidYemeniPhone(phone)) {
                _serviceTaskActionState.value = NetworkResult.Error(
                    NetworkErrorType.VALIDATION_ERROR,
                    "يرجى إدخال رقم هاتف يمني صحيح للتواصل (مثال: 777123456)."
                )
                return
            }
            YemenLocaleUtils.cleanPhone(phone)
        }
        val effectiveDate = requestedDate.trim()
        val cleanEngId = preferredEngineerId?.takeIf { it > 0L }
        viewModelScope.launch {
            _serviceTaskActionState.value = NetworkResult.Loading
            val res = if (task.serviceType == ServiceType.INSTALLATION) {
                servicesRepository.updateInstallationRequest(
                    id = task.id,
                    location = location,
                    systemDetails = systemDetails,
                    description = description,
                    requestedDate = effectiveDate,
                    siteImageUri = newImageUri,
                    phone = cleanedPhone,
                    roofType = roofType,
                    engineerId = cleanEngId,
                    currentStatus = task.status
                )
            } else {
                servicesRepository.updateMaintenanceRequest(
                    id = task.id,
                    systemDetails = systemDetails,
                    issueType = issueType,
                    faultDetails = description,
                    location = location,
                    requestedDate = effectiveDate,
                    faultImageUri = newImageUri,
                    phone = cleanedPhone,
                    priority = priority,
                    engineerId = cleanEngId,
                    currentStatus = task.status
                )
            }
            when (res) {
                is NetworkResult.Success -> {
                    loadClientServiceRequests()
                    loadNotifications()
                    _serviceTaskActionState.value = NetworkResult.Success(Unit, res.message)
                }
                is NetworkResult.Error -> _serviceTaskActionState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun requestServiceTaskCancellation(task: ServiceTask, reason: String) {
        if (!task.canRequestCancellation) {
            _serviceTaskActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "لا يمكن طلب إلغاء هذا الطلب في حالته الحالية."
            )
            return
        }
        val cleanReason = reason.trim()
        if (cleanReason.length < 4) {
            _serviceTaskActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى كتابة سبب واضح لطلب الإلغاء (4 أحرف على الأقل)."
            )
            return
        }
        viewModelScope.launch {
            _serviceTaskActionState.value = NetworkResult.Loading
            when (val res = servicesRepository.requestServiceTaskCancellation(task.id, task.serviceType, cleanReason)) {
                is NetworkResult.Success -> {
                    loadClientServiceRequests()
                    loadNotifications()
                    _serviceTaskActionState.value = NetworkResult.Success(Unit, res.message)
                }
                is NetworkResult.Error -> _serviceTaskActionState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun hideCancelledServiceTask(task: ServiceTask, userId: Long = currentClientUserId) {
        if (!task.canHideFromClientList) {
            _serviceTaskActionState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يمكن إخفاء الطلبات الملغاة فقط من قائمتك."
            )
            return
        }
        viewModelScope.launch {
            val effectiveUserId = userId.takeIf { it > 0L } ?: sessionPreferences.getCurrentSession().userId
            val key = SessionPreferencesManager.hiddenServiceKey(task.serviceType.apiValue, task.id)
            if (effectiveUserId > 0L) {
                sessionPreferences.hideCancelledRecord(effectiveUserId, key)
            }
            _activeHiddenKeys.value = _activeHiddenKeys.value + key
            val curTasks = (_serviceTasksState.value as? NetworkResult.Success)?.data
            if (curTasks != null) {
                _serviceTasksState.value = NetworkResult.Success(
                    curTasks.filterNot { it.id == task.id && it.serviceType == task.serviceType }
                )
            }
            _serviceTaskActionState.value = NetworkResult.Success(
                Unit,
                "تم إخفاء الطلب الملغى من قائمتك فقط، ويبقى محفوظاً في سجلات النظام."
            )
        }
    }

    fun confirmServiceCompletion(task: ServiceTask) {
        viewModelScope.launch {
            _serviceTaskActionState.value = NetworkResult.Loading
            when (val res = servicesRepository.confirmServiceCompletion(task)) {
                is NetworkResult.Success -> {
                    loadClientServiceRequests()
                    loadNotifications()
                    _serviceTaskActionState.value = NetworkResult.Success(Unit, res.message)
                }
                is NetworkResult.Error -> _serviceTaskActionState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun clearServiceTaskActionState() {
        _serviceTaskActionState.value = null
    }

    // Solar Calculator Actions
    fun setCalculatorMode(mode: CalculatorInputMode) {
        if (_calculatorMode.value == mode) return
        _calculatorMode.value = mode
        _saveDesignState.value = null
        recalculateDesign()
    }

    fun addBatchRow(
        name: String = "",
        wattsText: String = "",
        quantityText: String = "1",
        hoursText: String = ""
    ) {
        val next = _batchDrafts.value + BatchApplianceDraft(
            id = "row_${batchRowSequence++}",
            name = name,
            wattsText = wattsText,
            quantityText = quantityText,
            hoursText = hoursText
        )
        _batchDrafts.value = next
        _saveDesignState.value = null
        recalculateDesign()
    }

    fun addPresetApplianceRow(name: String, watts: String, hours: String) {
        val current = _batchDrafts.value.toMutableList()
        val emptyIdx = current.indexOfFirst {
            it.name.isBlank() && it.wattsText.isBlank() && it.hoursText.isBlank()
        }
        if (emptyIdx >= 0) {
            current[emptyIdx] = current[emptyIdx].copy(
                name = name,
                wattsText = watts,
                quantityText = current[emptyIdx].quantityText.ifBlank { "1" },
                hoursText = hours
            )
            _batchDrafts.value = current
        } else {
            _batchDrafts.value = current + BatchApplianceDraft(
                id = "row_${batchRowSequence++}",
                name = name,
                wattsText = watts,
                quantityText = "1",
                hoursText = hours
            )
        }
        _saveDesignState.value = null
        recalculateDesign()
    }

    fun updateBatchRow(
        rowId: String,
        name: String? = null,
        wattsText: String? = null,
        quantityText: String? = null,
        hoursText: String? = null
    ) {
        _batchDrafts.value = _batchDrafts.value.map { row ->
            if (row.id == rowId) {
                row.copy(
                    name = name ?: row.name,
                    wattsText = wattsText ?: row.wattsText,
                    quantityText = quantityText ?: row.quantityText,
                    hoursText = hoursText ?: row.hoursText
                )
            } else {
                row
            }
        }
        _saveDesignState.value = null
        recalculateDesign()
    }

    fun removeBatchRow(rowId: String) {
        val filtered = _batchDrafts.value.filterNot { it.id == rowId }
        _batchDrafts.value = if (filtered.isEmpty()) {
            listOf(BatchApplianceDraft(id = "row_${batchRowSequence++}"))
        } else {
            filtered
        }
        _saveDesignState.value = null
        recalculateDesign()
    }

    fun clearAllBatchRows() {
        _batchDrafts.value = listOf(BatchApplianceDraft(id = "row_${batchRowSequence++}"))
        _saveDesignState.value = null
        recalculateDesign()
    }

    fun updateDirectConsumption(
        consumptionText: String = _directConsumptionText.value,
        isMonthly: Boolean = _directInputIsMonthly.value,
        peakLoadWattsText: String = _directPeakLoadWattsText.value
    ) {
        _directConsumptionText.value = consumptionText
        _directInputIsMonthly.value = isMonthly
        _directPeakLoadWattsText.value = peakLoadWattsText
        _saveDesignState.value = null
        recalculateDesign()
    }

    fun addAppliance(name: String, watts: Double, quantity: Int, hours: Double) {
        if (name.isBlank() || watts <= 0 || quantity <= 0 || hours <= 0) return
        val wStr = if (watts % 1.0 == 0.0) watts.toInt().toString() else watts.toString()
        val hStr = if (hours % 1.0 == 0.0) hours.toInt().toString() else hours.toString()
        val current = _batchDrafts.value.toMutableList()
        val matchingBlankIdx = current.indexOfFirst {
            it.name.trim() == name.trim() &&
                YemenLocaleUtils.normalizeDigits(it.wattsText).toDoubleOrNull() == watts &&
                YemenLocaleUtils.normalizeDigits(it.hoursText).toDoubleOrNull() == hours
        }
        if (matchingBlankIdx >= 0) {
            // Already entered live in the row (e.g., user typed into row 0 and tapped add button); append a fresh empty row.
            _batchDrafts.value = current + BatchApplianceDraft(id = "row_${batchRowSequence++}")
        } else {
            val emptyIdx = current.indexOfFirst {
                it.name.isBlank() && it.wattsText.isBlank() && it.hoursText.isBlank()
            }
            val newDraft = BatchApplianceDraft(
                id = "row_${batchRowSequence++}",
                name = name.trim(),
                wattsText = wStr,
                quantityText = quantity.toString(),
                hoursText = hStr
            )
            if (emptyIdx >= 0) {
                current[emptyIdx] = newDraft
                _batchDrafts.value = current
            } else {
                _batchDrafts.value = current + newDraft
            }
        }
        _saveDesignState.value = null
        recalculateDesign()
    }

    fun removeAppliance(id: String) {
        removeBatchRow(id)
    }

    fun updateAssumptions(updated: SolarAssumptions) {
        _assumptions.value = updated
        _saveDesignState.value = null
        recalculateDesign()
    }

    private fun recalculateDesign() {
        val currentAssumptions = _assumptions.value
        val validList = _batchDrafts.value.mapIndexedNotNull { index, row ->
            val watts = YemenLocaleUtils.normalizeDigits(row.wattsText).trim().toDoubleOrNull() ?: 0.0
            val qty = YemenLocaleUtils.normalizeDigits(row.quantityText).trim().toIntOrNull() ?: 0
            val hrs = YemenLocaleUtils.normalizeDigits(row.hoursText).trim().toDoubleOrNull() ?: 0.0
            if (watts > 0.0 && qty > 0 && hrs > 0.0) {
                ApplianceLoad(
                    id = row.id,
                    name = row.name.trim().ifBlank { "جهاز ${index + 1}" },
                    powerWatts = watts,
                    quantity = qty,
                    dailyHours = hrs.coerceAtMost(24.0)
                )
            } else {
                null
            }
        }
        _appliances.value = validList

        _designResult.value = when (_calculatorMode.value) {
            CalculatorInputMode.APPLIANCES_BATCH -> SolarSystemCalculator.calculate(validList, currentAssumptions)
            CalculatorInputMode.DIRECT_TOTAL_CONSUMPTION -> {
                val rawConsumption = YemenLocaleUtils.normalizeDigits(_directConsumptionText.value).trim().toDoubleOrNull() ?: 0.0
                val dailyKwh = if (_directInputIsMonthly.value) rawConsumption / 30.0 else rawConsumption
                val peakWatts = YemenLocaleUtils.normalizeDigits(_directPeakLoadWattsText.value).trim().toDoubleOrNull()
                SolarSystemCalculator.calculateFromTotalConsumption(dailyKwh, peakWatts, currentAssumptions)
            }
        }
    }

    fun openSavedDesignInCalculator(saved: SavedSolarDesign) {
        _editingSolarDesign.value = saved
        _saveDesignState.value = null
        _updateDesignState.value = null
        if (saved.panelWatts > 0) {
            _assumptions.value = _assumptions.value.copy(singlePanelWatts = saved.panelWatts)
        }
        if (saved.appliances.isNotEmpty()) {
            _calculatorMode.value = CalculatorInputMode.APPLIANCES_BATCH
            _batchDrafts.value = saved.appliances.map { app ->
                BatchApplianceDraft(
                    id = "row_${batchRowSequence++}",
                    name = app.name,
                    wattsText = formatNumericText(app.powerWatts),
                    quantityText = app.quantity.toString(),
                    hoursText = formatNumericText(app.dailyHours)
                )
            }
        } else {
            _calculatorMode.value = CalculatorInputMode.DIRECT_TOTAL_CONSUMPTION
            _directInputIsMonthly.value = false
            _directConsumptionText.value = formatNumericText(saved.dailyKwh)
            _directPeakLoadWattsText.value = if (saved.totalLoadWatts > 0.0) formatNumericText(saved.totalLoadWatts) else ""
        }
        recalculateDesign()
    }

    fun clearEditingSolarDesign() {
        _editingSolarDesign.value = null
    }

    fun updateSavedSolarDesignFromCalculator(designId: Long, title: String) {
        recalculateDesign()
        val result = _designResult.value
        if (result.dailyConsumptionKwh <= 0.0) {
            _updateDesignState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال الأحمال أو إجمالي الاستهلاك أولاً لتحديث التصميم."
            )
            return
        }
        viewModelScope.launch {
            _updateDesignState.value = NetworkResult.Loading
            val res = servicesRepository.updateSolarDesign(designId, title, result, _appliances.value)
            _updateDesignState.value = res
            if (res is NetworkResult.Success) {
                _editingSolarDesign.value = res.data
                loadSavedSolarDesigns()
            }
        }
    }

    fun updateSavedSolarDesignMetadata(
        original: SavedSolarDesign,
        newTitle: String,
        newDailyKwhText: String,
        newTotalLoadWattsText: String
    ) {
        val cleanTitle = newTitle.trim()
        if (cleanTitle.length < 2) {
            _updateDesignState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال اسم واضح للتصميم (حرفان على الأقل)."
            )
            return
        }
        val parsedDaily = YemenLocaleUtils.normalizeDigits(newDailyKwhText).trim().toDoubleOrNull()
        val parsedPeak = YemenLocaleUtils.normalizeDigits(newTotalLoadWattsText).trim().toDoubleOrNull()
        if (parsedDaily == null || parsedDaily <= 0.0) {
            _updateDesignState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال الاستهلاك اليومي (kWh) بشكل صحيح."
            )
            return
        }
        val baseAssumptions = _assumptions.value.copy(
            singlePanelWatts = original.panelWatts.takeIf { it > 0 } ?: _assumptions.value.singlePanelWatts
        )
        val sameDailyAndPeak = kotlin.math.abs(parsedDaily - original.dailyKwh) < 0.01 &&
            (parsedPeak == null || kotlin.math.abs(parsedPeak - original.totalLoadWatts) < 1.0)
        val computedResult = if (sameDailyAndPeak && original.appliances.isNotEmpty()) {
            SolarSystemCalculator.calculate(original.appliances, baseAssumptions)
        } else {
            SolarSystemCalculator.calculateFromTotalConsumption(
                dailyConsumptionKwh = parsedDaily,
                peakLoadWatts = parsedPeak?.takeIf { it > 0.0 },
                assumptions = baseAssumptions
            )
        }
        val appliancesToSend = if (sameDailyAndPeak) original.appliances else emptyList()
        viewModelScope.launch {
            _updateDesignState.value = NetworkResult.Loading
            val res = servicesRepository.updateSolarDesign(
                designId = original.id,
                title = cleanTitle,
                design = computedResult,
                appliances = appliancesToSend
            )
            _updateDesignState.value = res
            if (res is NetworkResult.Success) {
                if (_editingSolarDesign.value?.id == original.id) {
                    _editingSolarDesign.value = res.data
                }
                loadSavedSolarDesigns()
            }
        }
    }

    fun clearUpdateDesignState() {
        _updateDesignState.value = null
    }

    private fun formatNumericText(value: Double): String {
        return if (value % 1.0 == 0.0) {
            value.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", value).trimEnd('0').trimEnd('.')
        }
    }

    fun saveSolarDesign(title: String) {
        recalculateDesign()
        val result = _designResult.value
        if (result.dailyConsumptionKwh <= 0.0) {
            _saveDesignState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال الأحمال أو إجمالي الاستهلاك أولاً لحساب وحفظ التصميم."
            )
            return
        }
        viewModelScope.launch {
            _saveDesignState.value = NetworkResult.Loading
            val res = servicesRepository.saveSolarDesign(title, result, _appliances.value)
            _saveDesignState.value = res
            if (res is NetworkResult.Success) {
                loadSavedSolarDesigns()
            }
        }
    }

    fun clearSaveDesignState() {
        _saveDesignState.value = null
    }

    fun loadSavedSolarDesigns() {
        viewModelScope.launch {
            _savedDesignsState.value = NetworkResult.Loading
            _savedDesignsState.value = servicesRepository.fetchSavedSolarDesigns()
        }
    }

    fun deleteSavedSolarDesign(designId: Long) {
        viewModelScope.launch {
            _deleteDesignState.value = NetworkResult.Loading
            val res = servicesRepository.deleteSolarDesign(designId)
            _deleteDesignState.value = res
            if (res is NetworkResult.Success) {
                if (_editingSolarDesign.value?.id == designId) {
                    _editingSolarDesign.value = null
                }
                loadSavedSolarDesigns()
            }
        }
    }

    fun clearDeleteDesignState() {
        _deleteDesignState.value = null
    }

    fun prepareInstallationFromCalculator() {
        val res = _designResult.value
        if (res.dailyConsumptionKwh > 0) {
            _draftInstallationSystemDetails.value =
                "منظومة مقترحة بقدرة ${"%.2f".format(res.recommendedSystemKwp)} kWp | " +
                    "${res.panelCount} لوح (${res.panelWattage}W) | " +
                    "${res.batteryCount} بطارية (${res.singleBatterySpecLabel}) | " +
                    "انفرتر ${res.recommendedInverterWatts}W | استهلاك يومي ${"%.2f".format(res.dailyConsumptionKwh)} kWh"
        }
    }

    fun prepareInstallationFromSavedDesign(saved: SavedSolarDesign) {
        _draftInstallationSystemDetails.value =
            "${saved.title} | قدرة ${"%.2f".format(saved.systemKwp)} kWp | " +
                "${saved.panelCount} لوح (${saved.panelWatts}W) | " +
                "${saved.batteryCount} بطارية (${"%.1f".format(saved.batteryCapacityWh / 1000.0)} kWh) | " +
                "انفرتر ${saved.inverterWatts}W | استهلاك يومي ${"%.2f".format(saved.dailyKwh)} kWh"
    }

    fun clearDraftInstallationDetails() {
        _draftInstallationSystemDetails.value = ""
    }

    // Engineers
    fun loadEngineers(availability: EngineerAvailability? = _engineerAvailabilityFilter.value) {
        _engineerAvailabilityFilter.value = availability
        viewModelScope.launch {
            _engineersState.value = NetworkResult.Loading
            _engineersState.value = servicesRepository.fetchEngineers(availability)
        }
    }

    fun inspectEngineer(engineer: EngineerProfile) {
        _inspectedEngineer.value = engineer
        if (engineer.ratings.isNotEmpty()) {
            _engineerRatingsState.value = NetworkResult.Success(engineer.ratings)
        } else {
            viewModelScope.launch {
                _engineerRatingsState.value = NetworkResult.Loading
                _engineerRatingsState.value = servicesRepository.fetchEngineerRatings(engineer.id)
            }
        }
    }

    fun selectEngineerForRequest(engineer: EngineerProfile?) {
        if (engineer != null && engineer.availability != EngineerAvailability.AVAILABLE) {
            return
        }
        _selectedEngineerForRequest.value = engineer
    }

    // Installation & Maintenance Requests
    fun submitInstallationRequest(
        location: String,
        systemDetails: String,
        description: String,
        requestedDate: String,
        siteImageUri: Uri? = null,
        phone: String = "",
        roofType: String = "مسطح خرساني"
    ) {
        if (_installationSubmitState.value is NetworkResult.Loading) return
        if (location.trim().length < 3 || systemDetails.trim().length < 3) {
            _installationSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال موقع التركيب وتفاصيل المنظومة المطلوبة."
            )
            return
        }
        if (phone.isBlank()) {
            _installationSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال رقم الهاتف للتواصل."
            )
            return
        }
        if (!YemenLocaleUtils.isValidYemeniPhone(phone)) {
            _installationSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال رقم هاتف يمني صحيح للتواصل (مثال: 777123456)."
            )
            return
        }
        val cleanedPhone = YemenLocaleUtils.cleanPhone(phone)
        val effectiveDate = requestedDate.trim().ifBlank { defaultTomorrowDate() }
        viewModelScope.launch {
            _installationSubmitState.value = NetworkResult.Loading
            val res = servicesRepository.createInstallationRequest(
                location = location,
                systemDetails = systemDetails,
                description = description,
                requestedDate = effectiveDate,
                engineerId = _selectedEngineerForRequest.value?.id,
                siteImageUri = siteImageUri,
                phone = cleanedPhone,
                roofType = roofType
            )
            if (res is NetworkResult.Success) {
                _selectedEngineerForRequest.value = null
                loadClientServiceRequests()
                loadNotifications()
            }
            _installationSubmitState.value = res
        }
    }

    fun clearInstallationSubmitState() {
        _installationSubmitState.value = null
    }

    fun submitMaintenanceRequest(
        systemDetails: String,
        issueType: String,
        faultDetails: String,
        location: String,
        requestedDate: String,
        faultImageUri: Uri? = null,
        phone: String = "",
        priority: String = "medium"
    ) {
        if (_maintenanceSubmitState.value is NetworkResult.Loading) return
        if (systemDetails.trim().length < 3 || faultDetails.trim().length < 5 || location.trim().length < 3) {
            _maintenanceSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى استكمال وصف النظام وتفاصيل العطل وموقع الصيانة."
            )
            return
        }
        if (phone.isBlank()) {
            _maintenanceSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال رقم الهاتف للتواصل."
            )
            return
        }
        if (!YemenLocaleUtils.isValidYemeniPhone(phone)) {
            _maintenanceSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "يرجى إدخال رقم هاتف يمني صحيح للتواصل (مثال: 777123456)."
            )
            return
        }
        val cleanedPhone = YemenLocaleUtils.cleanPhone(phone)
        viewModelScope.launch {
            _maintenanceSubmitState.value = NetworkResult.Loading
            val res = servicesRepository.createMaintenanceRequest(
                systemDetails = systemDetails,
                issueType = issueType,
                faultDetails = faultDetails,
                location = location,
                requestedDate = requestedDate,
                engineerId = _selectedEngineerForRequest.value?.id,
                faultImageUri = faultImageUri,
                phone = cleanedPhone,
                priority = priority
            )
            if (res is NetworkResult.Success) {
                _selectedEngineerForRequest.value = null
                loadClientServiceRequests()
                loadNotifications()
            }
            _maintenanceSubmitState.value = res
        }
    }

    fun clearMaintenanceSubmitState() {
        _maintenanceSubmitState.value = null
    }

    private fun defaultTomorrowDate(): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_MONTH, 1)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
    }

    // Ratings
    fun submitEngineerRating(
        task: ServiceTask,
        stars: Int,
        comment: String
    ) {
        val engId = task.engineerId ?: 0L
        if (engId <= 0L) {
            _ratingSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "لا يوجد مهندس معين لهذه الخدمة لتقييمه."
            )
            return
        }
        val key = "${task.serviceType.apiValue}_${task.id}"
        if (task.isRated || key in _locallyRatedServiceKeys.value) {
            _ratingSubmitState.value = NetworkResult.Error(
                NetworkErrorType.VALIDATION_ERROR,
                "تم تقييم هذه الخدمة مسبقاً ولا يمكن تكرار التقييم."
            )
            return
        }
        viewModelScope.launch {
            _ratingSubmitState.value = NetworkResult.Loading
            val res = servicesRepository.submitEngineerRating(
                engineerId = engId,
                serviceId = task.id,
                serviceType = task.serviceType,
                stars = stars,
                comment = comment
            )
            if (res is NetworkResult.Success) {
                _locallyRatedServiceKeys.value = _locallyRatedServiceKeys.value + key
                loadClientServiceRequests()
                loadNotifications()
            }
            _ratingSubmitState.value = res
        }
    }

    fun clearRatingSubmitState() {
        _ratingSubmitState.value = null
    }

    // Notifications
    fun loadNotifications() {
        viewModelScope.launch {
            _notificationsState.value = NetworkResult.Loading
            _notificationsState.value = servicesRepository.fetchNotifications()
        }
    }

    fun markNotificationRead(notificationId: Long) {
        viewModelScope.launch {
            val res = servicesRepository.markNotificationRead(notificationId)
            if (res is NetworkResult.Success) {
                val current = (_notificationsState.value as? NetworkResult.Success)?.data ?: return@launch
                _notificationsState.value = NetworkResult.Success(
                    current.map { if (it.id == notificationId) it.copy(isRead = true) else it }
                )
            }
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            val res = servicesRepository.markAllNotificationsRead()
            if (res is NetworkResult.Success) {
                val current = (_notificationsState.value as? NetworkResult.Success)?.data ?: return@launch
                _notificationsState.value = NetworkResult.Success(
                    current.map { it.copy(isRead = true) }
                )
            }
        }
    }

    fun deleteNotification(notificationId: Long) {
        viewModelScope.launch {
            _notificationActionState.value = NetworkResult.Loading
            val res = servicesRepository.deleteNotification(notificationId)
            if (res is NetworkResult.Success) {
                val current = (_notificationsState.value as? NetworkResult.Success)?.data.orEmpty()
                _notificationsState.value = NetworkResult.Success(
                    current.filterNot { it.id == notificationId }
                )
            }
            _notificationActionState.value = res
        }
    }

    fun deleteAllNotifications() {
        viewModelScope.launch {
            _notificationActionState.value = NetworkResult.Loading
            val res = servicesRepository.deleteAllNotifications()
            if (res is NetworkResult.Success) {
                _notificationsState.value = NetworkResult.Success(emptyList())
            }
            _notificationActionState.value = res
        }
    }

    fun clearNotificationActionState() {
        _notificationActionState.value = null
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ClientViewModel(
                        container.sessionPreferences,
                        container.catalogRepository,
                        container.servicesRepository
                    ) as T
                }
            }
    }
}
