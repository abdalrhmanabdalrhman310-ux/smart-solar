package com.smartsolar.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsolar.app.AppContainer
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.data.repository.CatalogRepository
import com.smartsolar.app.domain.model.Order
import com.smartsolar.app.domain.model.Product
import com.smartsolar.app.domain.model.ProductCategory
import com.smartsolar.app.domain.model.ProductRatingsSummary
import com.smartsolar.app.domain.model.SellerRatingsSummary
import com.smartsolar.app.domain.model.VendorDashboardStats
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class VendorViewModel(
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val _productsState = MutableStateFlow<NetworkResult<List<Product>>>(NetworkResult.Loading)
    val productsState: StateFlow<NetworkResult<List<Product>>> = _productsState.asStateFlow()

    private val _ordersState = MutableStateFlow<NetworkResult<List<Order>>>(NetworkResult.Loading)
    val ordersState: StateFlow<NetworkResult<List<Order>>> = _ordersState.asStateFlow()

    private val _stats = MutableStateFlow(VendorDashboardStats())
    val stats: StateFlow<VendorDashboardStats> = _stats.asStateFlow()

    private val _productMutationState = MutableStateFlow<NetworkResult<Product>?>(null)
    val productMutationState: StateFlow<NetworkResult<Product>?> = _productMutationState.asStateFlow()

    private val _deleteProductState = MutableStateFlow<NetworkResult<Unit>?>(null)
    val deleteProductState: StateFlow<NetworkResult<Unit>?> = _deleteProductState.asStateFlow()

    private val _orderStatusUpdateState = MutableStateFlow<NetworkResult<Order>?>(null)
    val orderStatusUpdateState: StateFlow<NetworkResult<Order>?> = _orderStatusUpdateState.asStateFlow()

    private val _sellerRatingsState = MutableStateFlow<NetworkResult<SellerRatingsSummary>>(NetworkResult.Loading)
    val sellerRatingsState: StateFlow<NetworkResult<SellerRatingsSummary>> = _sellerRatingsState.asStateFlow()

    private val _productRatingsMap = MutableStateFlow<Map<Long, ProductRatingsSummary>>(emptyMap())
    val productRatingsMap: StateFlow<Map<Long, ProductRatingsSummary>> = _productRatingsMap.asStateFlow()

    private var lastServerSalesTotal: Double? = null
    private var lastFinancials: CatalogRepository.OrdersFetchResult? = null

    fun loadVendorDashboard(vendorId: Long) {
        loadVendorProducts(vendorId)
        loadVendorOrders()
    }

    fun loadVendorProducts(@Suppress("UNUSED_PARAMETER") vendorId: Long) {
        viewModelScope.launch {
            _productsState.value = NetworkResult.Loading
            when (val res = catalogRepository.fetchProducts(mine = true)) {
                is NetworkResult.Success -> {
                    _productsState.value = NetworkResult.Success(res.data)
                    recalculateStats()
                }
                is NetworkResult.Error -> _productsState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun loadVendorOrders(showLoading: Boolean = true) {
        viewModelScope.launch {
            if (showLoading || _ordersState.value !is NetworkResult.Success) {
                _ordersState.value = NetworkResult.Loading
            }
            when (val res = catalogRepository.fetchOrdersWithFinancials("seller")) {
                is NetworkResult.Success -> {
                    _ordersState.value = NetworkResult.Success(res.data.orders)
                    lastServerSalesTotal = res.data.totalSales
                    lastFinancials = res.data
                    recalculateStats()
                }
                is NetworkResult.Error -> {
                    if (showLoading || _ordersState.value !is NetworkResult.Success) {
                        _ordersState.value = res
                    }
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun loadVendorRatings(sellerId: Long) {
        viewModelScope.launch {
            _sellerRatingsState.value = NetworkResult.Loading
            _sellerRatingsState.value = catalogRepository.fetchSellerRatings(sellerId)
        }
        viewModelScope.launch {
            val products = (_productsState.value as? NetworkResult.Success)?.data
                ?: (catalogRepository.fetchProducts(mine = true) as? NetworkResult.Success)?.data
                ?: emptyList()
            val map = mutableMapOf<Long, ProductRatingsSummary>()
            products.take(20).forEach { prod ->
                when (val r = catalogRepository.fetchProductRatings(prod.id)) {
                    is NetworkResult.Success -> map[prod.id] = r.data
                    else -> if (prod.ratingsCount > 0 || prod.averageRating > 0.0) {
                        map[prod.id] = ProductRatingsSummary(
                            ratings = prod.ratings,
                            averageRating = prod.averageRating,
                            ratingsCount = prod.ratingsCount
                        )
                    }
                }
            }
            _productRatingsMap.value = map
        }
    }

    fun updateOrderStatus(order: Order, newStatus: com.smartsolar.app.domain.model.OrderStatus) {
        if (_orderStatusUpdateState.value is NetworkResult.Loading) return
        if (!order.canVendorTransitionTo(newStatus)) {
            _orderStatusUpdateState.value = NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = order.vendorTransitionBlockedReason(newStatus)
                    .ifBlank { "لا يمكن تغيير حالة الطلب إلى ${newStatus.arabicLabel}." }
            )
            return
        }
        viewModelScope.launch {
            _orderStatusUpdateState.value = NetworkResult.Loading
            when (val res = catalogRepository.updateOrderStatus(order.id, newStatus)) {
                is NetworkResult.Success -> {
                    val merged = if (res.data.items.isNotEmpty() && res.data.id > 0L) {
                        res.data
                    } else {
                        val effectiveStatus = if (res.data.id > 0L && res.data.rawStatus.isNotBlank()) {
                            res.data.status
                        } else {
                            newStatus
                        }
                        order.copy(status = effectiveStatus, rawStatus = effectiveStatus.apiValue)
                    }
                    val currentOrders = (_ordersState.value as? NetworkResult.Success)?.data
                    if (currentOrders != null) {
                        _ordersState.value = NetworkResult.Success(
                            currentOrders.map { if (it.id == order.id) merged else it }
                        )
                        recalculateStats()
                    }
                    _orderStatusUpdateState.value = NetworkResult.Success(merged, res.message)
                    loadVendorOrders(showLoading = false)
                }
                is NetworkResult.Error -> {
                    _orderStatusUpdateState.value = res
                }
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun clearOrderStatusUpdateState() {
        _orderStatusUpdateState.value = null
    }

    fun saveProduct(
        currentVendorId: Long,
        editingProduct: Product?,
        name: String,
        description: String,
        category: ProductCategory,
        priceText: String,
        stockText: String,
        imageUri: Uri?,
        wattage: String = "",
        warranty: String = "",
        @Suppress("UNUSED_PARAMETER") status: String = "available"
    ) {
        val price = priceText.trim().toDoubleOrNull()
        val stock = stockText.trim().toIntOrNull()
        val error = when {
            name.trim().length < 2 -> "يرجى إدخال اسم المنتج."
            description.trim().length < 5 -> "يرجى إدخال وصف واضح للمنتج."
            category == ProductCategory.ALL -> "يرجى اختيار تصنيف المنتج."
            price == null || price <= 0.0 -> "يرجى إدخال سعر صحيح."
            stock == null || stock < 0 -> "يرجى إدخال كمية مخزون صحيحة."
            else -> null
        }
        if (error != null) {
            _productMutationState.value = NetworkResult.Error(NetworkErrorType.VALIDATION_ERROR, error)
            return
        }

        val safeStock = stock ?: 0
        val derivedStatus = if (safeStock > 0) "available" else "out_of_stock"
        viewModelScope.launch {
            _productMutationState.value = NetworkResult.Loading
            val res = catalogRepository.saveVendorProduct(
                productId = editingProduct?.id,
                name = name,
                description = description,
                category = category,
                price = price ?: 0.0,
                stock = safeStock,
                imageUri = imageUri,
                wattage = wattage,
                warranty = warranty,
                status = derivedStatus
            )
            if (res is NetworkResult.Success) {
                loadVendorProducts(currentVendorId)
            }
            _productMutationState.value = res
        }
    }

    fun deleteProduct(currentVendorId: Long, product: Product) {
        viewModelScope.launch {
            _deleteProductState.value = NetworkResult.Loading
            val res = catalogRepository.deleteVendorProduct(product.id)
            if (res is NetworkResult.Success) {
                loadVendorProducts(currentVendorId)
            }
            _deleteProductState.value = res
        }
    }

    fun clearProductMutationState() {
        _productMutationState.value = null
    }

    fun clearDeleteState() {
        _deleteProductState.value = null
    }

    private fun recalculateStats() {
        val products = (_productsState.value as? NetworkResult.Success)?.data.orEmpty()
        val orders = (_ordersState.value as? NetworkResult.Success)?.data.orEmpty()
        _stats.value = catalogRepository.computeVendorStats(products, orders, lastServerSalesTotal, lastFinancials)
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return VendorViewModel(container.catalogRepository) as T
                }
            }
    }
}
