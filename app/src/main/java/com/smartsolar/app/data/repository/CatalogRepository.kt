package com.smartsolar.app.data.repository

import android.content.Context
import android.net.Uri
import com.smartsolar.app.data.remote.CancellationRequestDto
import com.smartsolar.app.data.remote.ConfirmOrderReceiptRequestDto
import com.smartsolar.app.data.remote.CreateOrderItemRequestDto
import com.smartsolar.app.data.remote.CreateOrderRequestDto
import com.smartsolar.app.data.remote.GenericActionRequestDto
import com.smartsolar.app.data.remote.MultipartUploadHelper
import com.smartsolar.app.data.remote.NetworkClientFactory
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.data.remote.OrderDto
import com.smartsolar.app.data.remote.PhpEndpointContract
import com.smartsolar.app.data.remote.ProductDto
import com.smartsolar.app.data.remote.ProductRatingDto
import com.smartsolar.app.data.remote.SellerRatingsPayloadDto
import com.smartsolar.app.data.remote.SellerReviewDto
import com.smartsolar.app.data.remote.StatusHistoryEntryDto
import com.smartsolar.app.data.remote.SubmitProductRatingRequestDto
import com.smartsolar.app.data.remote.SubmitSellerRatingRequestDto
import com.smartsolar.app.data.remote.UpdateOrderRequestDto
import com.smartsolar.app.data.remote.VendorTransactionDto
import com.smartsolar.app.domain.model.CancellationRequestStatus
import com.smartsolar.app.domain.model.CartItem
import com.smartsolar.app.domain.model.Order
import com.smartsolar.app.domain.model.OrderItem
import com.smartsolar.app.domain.model.OrderStatus
import com.smartsolar.app.domain.model.Product
import com.smartsolar.app.domain.model.ProductCategory
import com.smartsolar.app.domain.model.ProductRating
import com.smartsolar.app.domain.model.ProductRatingsSummary
import com.smartsolar.app.domain.model.SellerRatingSubmitResult
import com.smartsolar.app.domain.model.SellerRatingsSummary
import com.smartsolar.app.domain.model.SellerReview
import com.smartsolar.app.domain.model.StatusHistoryEntry
import com.smartsolar.app.domain.model.VendorDashboardStats
import com.smartsolar.app.domain.model.VendorTransaction
import okhttp3.MultipartBody

class CatalogRepository(
    private val context: Context,
    private val networkFactory: NetworkClientFactory
) {
    private val api get() = networkFactory.apiService

    suspend fun fetchProducts(
        category: ProductCategory? = null,
        searchQuery: String? = null,
        mine: Boolean = false
    ): NetworkResult<List<Product>> {
        val catParam = category?.takeIf { it != ProductCategory.ALL }?.apiValue
        val searchParam = searchQuery?.trim()?.takeIf { it.isNotBlank() }
        val mineParam = if (mine) 1 else null
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_PRODUCTS) {
            api.getProducts(category = catParam, q = searchParam, mine = mineParam)
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_PRODUCTS
                    )
                } else if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر جلب المنتجات من الخادم." },
                        phpEndpoint = PhpEndpointContract.FILE_PRODUCTS
                    )
                } else {
                    val rawList = resp.data?.products ?: resp.data?.items.orEmpty()
                    NetworkResult.Success(rawList.map { it.toDomain() })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun verifyCartStock(cartItems: List<CartItem>): NetworkResult<List<CartItem>> {
        if (cartItems.isEmpty()) {
            return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "سلة المشتريات فارغة.",
                phpEndpoint = PhpEndpointContract.FILE_PRODUCTS,
                needsPhpConfirmation = false
            )
        }
        return when (val productsRes = fetchProducts()) {
            is NetworkResult.Success -> {
                val liveById = productsRes.data.associateBy { it.id }
                val updated = mutableListOf<CartItem>()
                for (item in cartItems) {
                    val live = liveById[item.productId]
                    if (live == null) {
                        return NetworkResult.Error(
                            type = NetworkErrorType.VALIDATION_ERROR,
                            arabicMessage = "المنتج \"${item.productName}\" لم يعد متوفراً في المتجر.",
                            phpEndpoint = PhpEndpointContract.FILE_PRODUCTS,
                            needsPhpConfirmation = false
                        )
                    }
                    if (live.stock < item.quantity) {
                        return NetworkResult.Error(
                            type = NetworkErrorType.VALIDATION_ERROR,
                            arabicMessage = INSUFFICIENT_STOCK_ARABIC_MESSAGE,
                            phpEndpoint = PhpEndpointContract.FILE_PRODUCTS,
                            needsPhpConfirmation = false
                        )
                    }
                    updated.add(
                        item.copy(
                            unitPrice = live.price,
                            availableStock = live.stock,
                            productName = live.name,
                            imageUrl = live.imageUrl.ifBlank { item.imageUrl }
                        )
                    )
                }
                NetworkResult.Success(updated, "تم التحقق من توفر الكميات في المخزون بنجاح.")
            }
            is NetworkResult.Error -> productsRes
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun createOrder(
        shippingAddress: String,
        phone: String,
        notes: String,
        cartItems: List<CartItem>
    ): NetworkResult<Order> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.createOrder(
                CreateOrderRequestDto(
                    shippingAddress = shippingAddress.trim(),
                    phone = phone.trim(),
                    notes = notes.trim(),
                    items = cartItems.map { CreateOrderItemRequestDto(it.productId, it.quantity) }
                )
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    val rawMsg = resp.resolvedMessage()
                    val safeMsg = sanitizeStockErrorMessage(rawMsg).ifBlank { "تعذر إتمام الطلب على الخادم." }
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = safeMsg,
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else {
                    val order = resp.data?.toDomain() ?: Order(
                        id = 0L,
                        orderNumber = "-",
                        shippingAddress = shippingAddress,
                        clientPhone = phone,
                        notes = notes,
                        totalAmount = cartItems.sumOf { it.lineTotal },
                        status = OrderStatus.PENDING,
                        createdAt = ""
                    )
                    NetworkResult.Success(order, resp.resolvedMessage().ifBlank { "تم إرسال الطلب بنجاح." })
                }
            }
            is NetworkResult.Error -> {
                val safeMsg = sanitizeStockErrorMessage(result.arabicMessage)
                if (safeMsg != result.arabicMessage) {
                    result.copy(arabicMessage = safeMsg)
                } else {
                    result
                }
            }
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    data class OrdersFetchResult(
        val orders: List<Order>,
        val totalSales: Double? = null,
        val newOrdersCount: Int? = null,
        val processingOrdersCount: Int? = null,
        val completedOrdersCount: Int? = null,
        val grossProfit: Double? = null,
        val totalCommission: Double? = null,
        val netDues: Double? = null,
        val transactions: List<VendorTransaction> = emptyList()
    )

    suspend fun confirmOrderReceipt(order: Order): NetworkResult<Order> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.confirmOrderReceipt(ConfirmOrderReceiptRequestDto(id = order.id))
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تأكيد استلام الطلب." },
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else {
                    val updated = resp.data?.toDomain()
                        ?: order.copy(status = OrderStatus.COMPLETED, canConfirmReceiptFromServer = false)
                    NetworkResult.Success(
                        updated,
                        resp.resolvedMessage().ifBlank { "تم تأكيد استلام الطلب بنجاح. يمكنك الآن تقييم المنتج والبائع." }
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchOrdersWithFinancials(role: String): NetworkResult<OrdersFetchResult> {
        val primary = fetchOrdersRawWithFinancials(role)
        val shouldFallbackToSessionRole = when (primary) {
            is NetworkResult.Success -> primary.data.orders.isEmpty()
            is NetworkResult.Error -> !isFatalSessionOrNetworkError(primary)
            NetworkResult.Loading -> false
        }
        if (shouldFallbackToSessionRole && role.isNotBlank()) {
            val fallback = fetchOrdersRawWithFinancials(null)
            if (fallback is NetworkResult.Success &&
                (fallback.data.orders.isNotEmpty() || primary !is NetworkResult.Success)
            ) {
                return fallback
            }
        }
        return primary
    }

    private suspend fun fetchOrdersRawWithFinancials(role: String?): NetworkResult<OrdersFetchResult> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.getOrders(role = role)
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تحميل قائمة الطلبات." },
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else {
                    val payload = resp.data
                    val rawOrders = payload?.orders
                        ?: payload?.sellerOrders
                        ?: payload?.vendorOrders
                        ?: payload?.items
                        ?: payload?.rows
                        ?: emptyList()
                    val list = rawOrders.map { it.toDomain() }
                    val txs = payload?.transactions.orEmpty().map { it.toDomain() }
                    NetworkResult.Success(
                        OrdersFetchResult(
                            orders = list,
                            totalSales = payload?.totalSales,
                            newOrdersCount = payload?.newOrdersCount,
                            processingOrdersCount = payload?.processingOrdersCount,
                            completedOrdersCount = payload?.completedOrdersCount,
                            grossProfit = payload?.grossProfit,
                            totalCommission = payload?.totalCommission,
                            netDues = payload?.netDues,
                            transactions = txs
                        )
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchOrders(role: String): NetworkResult<Pair<List<Order>, Double?>> {
        return when (val res = fetchOrdersWithFinancials(role)) {
            is NetworkResult.Success -> NetworkResult.Success(res.data.orders to res.data.totalSales)
            is NetworkResult.Error -> res
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchOrderDetail(orderId: Long): NetworkResult<Order> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.getOrderDetail(id = orderId)
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                val dto = resp.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else if (!resp.isOperationSuccess() || dto == null) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تحميل تفاصيل الطلب من الخادم." },
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else {
                    NetworkResult.Success(dto.toDomain())
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: OrderStatus): NetworkResult<Order> {
        val primary = performOrderStatusUpdate(
            orderId = orderId,
            action = PhpEndpointContract.ACTION_UPDATE_STATUS,
            apiStatus = newStatus.apiValue,
            targetStatus = newStatus
        )
        if (primary is NetworkResult.Success || (primary is NetworkResult.Error && isFatalSessionOrNetworkError(primary))) {
            return primary
        }
        if (newStatus == OrderStatus.DELIVERED) {
            val completedFallback = performOrderStatusUpdate(
                orderId = orderId,
                action = PhpEndpointContract.ACTION_UPDATE_STATUS,
                apiStatus = "completed",
                targetStatus = OrderStatus.DELIVERED
            )
            if (completedFallback is NetworkResult.Success) {
                return completedFallback
            }
        }
        if (newStatus == OrderStatus.COMPLETED) {
            val deliveredFallback = performOrderStatusUpdate(
                orderId = orderId,
                action = PhpEndpointContract.ACTION_UPDATE_STATUS,
                apiStatus = OrderStatus.DELIVERED.apiValue,
                targetStatus = OrderStatus.COMPLETED
            )
            if (deliveredFallback is NetworkResult.Success) {
                return deliveredFallback
            }
        }
        if (newStatus == OrderStatus.CANCELLED &&
            primary is NetworkResult.Error &&
            !isTerminalOrderConflictText("${primary.arabicMessage} ${primary.technicalDetail}")
        ) {
            val cancelFallback = performOrderStatusUpdate(
                orderId = orderId,
                action = PhpEndpointContract.ACTION_CANCEL,
                apiStatus = OrderStatus.CANCELLED.apiValue,
                targetStatus = OrderStatus.CANCELLED,
                cancellationReason = "إلغاء الطلب من لوحة البائع"
            )
            if (cancelFallback is NetworkResult.Success) {
                return cancelFallback
            }
            if (cancelFallback is NetworkResult.Error && isFatalSessionOrNetworkError(cancelFallback)) {
                return cancelFallback
            }
            val singleLCanceledFallback = performOrderStatusUpdate(
                orderId = orderId,
                action = PhpEndpointContract.ACTION_UPDATE_STATUS,
                apiStatus = "canceled",
                targetStatus = OrderStatus.CANCELLED,
                cancellationReason = "إلغاء الطلب من لوحة البائع"
            )
            if (singleLCanceledFallback is NetworkResult.Success) {
                return singleLCanceledFallback
            }
        }
        return primary
    }

    private fun isTerminalOrderConflictText(raw: String): Boolean {
        val normalized = raw.trim().lowercase()
        return normalized.contains("ملغي مسبق") ||
            normalized.contains("تم تسليم") ||
            normalized.contains("تم التسليم") ||
            normalized.contains("طلب مكتمل") ||
            normalized.contains("already delivered") ||
            normalized.contains("already completed") ||
            normalized.contains("already cancelled") ||
            normalized.contains("already canceled")
    }

    private suspend fun performOrderStatusUpdate(
        orderId: Long,
        action: String,
        apiStatus: String,
        targetStatus: OrderStatus,
        cancellationReason: String? = null
    ): NetworkResult<Order> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.updateOrderStatus(
                request = com.smartsolar.app.data.remote.UpdateTaskStatusRequestDto(
                    action = action,
                    id = orderId,
                    status = apiStatus,
                    engineerNotes = "",
                    cancellationReason = cancellationReason,
                    reason = cancellationReason
                ),
                actionQuery = action,
                idQuery = orderId
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تحديث حالة الطلب." },
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else {
                    val updated = resp.data?.takeIf { it.id > 0L }?.toDomain()
                        ?: Order(
                            id = orderId,
                            orderNumber = "#$orderId",
                            totalAmount = 0.0,
                            status = targetStatus,
                            createdAt = ""
                        )
                    NetworkResult.Success(
                        updated,
                        resp.resolvedMessage().ifBlank { "تم تحديث حالة الطلب إلى ${targetStatus.arabicLabel}." }
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun updateOrder(
        orderId: Long,
        shippingAddress: String,
        notes: String
    ): NetworkResult<Order> {
        val cleanAddress = shippingAddress.trim()
        val cleanNotes = notes.trim()
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.updateOrder(
                UpdateOrderRequestDto(
                    id = orderId,
                    shippingAddress = cleanAddress,
                    notes = cleanNotes
                )
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تعديل الطلب على الخادم." },
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else {
                    val order = resp.data?.toDomain() ?: Order(
                        id = orderId,
                        orderNumber = "#$orderId",
                        shippingAddress = cleanAddress,
                        notes = cleanNotes,
                        totalAmount = 0.0,
                        status = OrderStatus.PENDING,
                        createdAt = ""
                    )
                    NetworkResult.Success(order, resp.resolvedMessage().ifBlank { "تم تعديل الطلب بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun requestOrderCancellation(orderId: Long, reason: String): NetworkResult<Order> {
        val cleanReason = reason.trim()
        if (cleanReason.length < 4) {
            return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "يرجى كتابة سبب واضح لطلب الإلغاء.",
                phpEndpoint = PhpEndpointContract.FILE_ORDERS,
                needsPhpConfirmation = false
            )
        }
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.requestOrderCancellation(
                request = CancellationRequestDto(id = orderId, cancellationReason = cleanReason),
                idQuery = orderId
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر إرسال طلب الإلغاء إلى الإدارة." },
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                } else {
                    val updated = resp.data?.takeIf { it.id > 0L }?.toDomain()
                        ?: Order(
                            id = orderId,
                            orderNumber = "#$orderId",
                            totalAmount = 0.0,
                            status = OrderStatus.PENDING,
                            createdAt = "",
                            cancellationStatus = CancellationRequestStatus.PENDING,
                            cancellationReason = cleanReason
                        )
                    NetworkResult.Success(
                        updated,
                        resp.resolvedMessage().ifBlank { "تم إرسال طلب إلغاء الشراء إلى الإدارة للمراجعة." }
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteOrder(
        orderId: Long,
        allowCancelFallback: Boolean = false
    ): NetworkResult<Unit> {
        val archiveRes = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.deleteOrder(
                request = GenericActionRequestDto(action = PhpEndpointContract.ACTION_ARCHIVE, id = orderId),
                actionQuery = PhpEndpointContract.ACTION_ARCHIVE,
                idQuery = orderId
            )
        }
        val archiveError = when (archiveRes) {
            is NetworkResult.Success -> {
                if (archiveRes.data.isOperationSuccess()) {
                    return NetworkResult.Success(
                        Unit,
                        archiveRes.data.resolvedMessage().ifBlank { "تم حذف الطلب من سجلك بنجاح." }
                    )
                }
                val msg = archiveRes.data.resolvedMessage()
                val err = NetworkResult.Error(
                    type = NetworkErrorType.SERVER_ERROR,
                    arabicMessage = msg.ifBlank { "تعذر حذف الطلب." },
                    phpEndpoint = PhpEndpointContract.FILE_ORDERS
                )
                if (!isUnsupportedActionText(msg)) return err
                err
            }
            is NetworkResult.Error -> {
                if (isFatalSessionOrNetworkError(archiveRes)) return archiveRes
                if (!isUnsupportedActionText("${archiveRes.arabicMessage} ${archiveRes.technicalDetail}")) {
                    return archiveRes
                }
                archiveRes
            }
            NetworkResult.Loading -> return NetworkResult.Loading
        }

        val deleteError = when (
            val deleteRes = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
                api.deleteOrder(
                    request = GenericActionRequestDto(action = PhpEndpointContract.ACTION_DELETE, id = orderId),
                    actionQuery = PhpEndpointContract.ACTION_DELETE,
                    idQuery = orderId
                )
            }
        ) {
            is NetworkResult.Success -> {
                if (deleteRes.data.isOperationSuccess()) {
                    return NetworkResult.Success(
                        Unit,
                        deleteRes.data.resolvedMessage().ifBlank { "تم حذف الطلب بنجاح." }
                    )
                }
                NetworkResult.Error(
                    type = NetworkErrorType.SERVER_ERROR,
                    arabicMessage = deleteRes.data.resolvedMessage().ifBlank { "تعذر حذف الطلب." },
                    phpEndpoint = PhpEndpointContract.FILE_ORDERS
                )
            }
            is NetworkResult.Error -> {
                if (isFatalSessionOrNetworkError(deleteRes)) return deleteRes
                deleteRes
            }
            NetworkResult.Loading -> return NetworkResult.Loading
        }

        if (!allowCancelFallback) {
            return if (!isUnsupportedActionText("${deleteError.arabicMessage} ${deleteError.technicalDetail}")) {
                deleteError
            } else {
                archiveError
            }
        }

        val cancelRes = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.deleteOrder(
                request = GenericActionRequestDto(action = PhpEndpointContract.ACTION_CANCEL, id = orderId),
                actionQuery = PhpEndpointContract.ACTION_CANCEL,
                idQuery = orderId
            )
        }
        when (cancelRes) {
            is NetworkResult.Success -> {
                if (cancelRes.data.isOperationSuccess()) {
                    return NetworkResult.Success(Unit, cancelRes.data.resolvedMessage().ifBlank { "تم إلغاء الطلب بنجاح." })
                }
            }
            is NetworkResult.Error -> {
                if (isFatalSessionOrNetworkError(cancelRes)) return cancelRes
            }
            NetworkResult.Loading -> return NetworkResult.Loading
        }

        val statusFallback = cancelOrderFallback(orderId)
        if (statusFallback is NetworkResult.Success) {
            return statusFallback
        }
        return if (statusFallback is NetworkResult.Error &&
            !isUnsupportedActionText("${statusFallback.arabicMessage} ${statusFallback.technicalDetail}")
        ) {
            statusFallback
        } else {
            deleteError
        }
    }

    private suspend fun cancelOrderFallback(orderId: Long): NetworkResult<Unit> {
        val fallback = networkFactory.safeApiCall(PhpEndpointContract.FILE_ORDERS) {
            api.updateOrderStatus(
                request = com.smartsolar.app.data.remote.UpdateTaskStatusRequestDto(
                    action = PhpEndpointContract.ACTION_UPDATE_STATUS,
                    id = orderId,
                    status = OrderStatus.CANCELLED.apiValue,
                    engineerNotes = ""
                ),
                actionQuery = PhpEndpointContract.ACTION_UPDATE_STATUS,
                idQuery = orderId
            )
        }
        return when (fallback) {
            is NetworkResult.Success -> {
                if (fallback.data.isOperationSuccess()) {
                    NetworkResult.Success(Unit, fallback.data.resolvedMessage().ifBlank { "تم إلغاء الطلب بنجاح." })
                } else {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = fallback.data.resolvedMessage().ifBlank { "تعذر إلغاء أو حذف الطلب." },
                        phpEndpoint = PhpEndpointContract.FILE_ORDERS
                    )
                }
            }
            is NetworkResult.Error -> fallback
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    private fun isFatalSessionOrNetworkError(error: NetworkResult.Error): Boolean {
        return error.type == NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED ||
            error.type == NetworkErrorType.SERVER_URL_NOT_CONFIGURED ||
            error.type == NetworkErrorType.NO_INTERNET ||
            error.type == NetworkErrorType.TIMEOUT ||
            error.type == NetworkErrorType.SSL_OR_SECURITY_ERROR ||
            error.type == NetworkErrorType.HTTP_NOT_FOUND
    }

    private fun isUnsupportedActionText(raw: String): Boolean {
        val normalized = raw.trim().lowercase()
        return normalized.contains("غير مدعوم") ||
            normalized.contains("إجراء غير") ||
            normalized.contains("غير صالح") ||
            normalized.contains("غير معروف") ||
            normalized.contains("غير مسموح") ||
            normalized.contains("غير متاح") ||
            normalized.contains("لا يدعم") ||
            normalized.contains("unsupported") ||
            normalized.contains("invalid") ||
            normalized.contains("unknown") ||
            normalized.contains("not allowed") ||
            normalized.contains("not supported") ||
            normalized.contains("method")
    }

    suspend fun saveVendorProduct(
        productId: Long?,
        name: String,
        description: String,
        category: ProductCategory,
        price: Double,
        stock: Int,
        imageUri: Uri?,
        wattage: String = "",
        warranty: String = "",
        status: String = "available"
    ): NetworkResult<Product> {
        var imagePart: MultipartBody.Part? = null
        if (imageUri != null) {
            when (val prepared = MultipartUploadHelper.prepareImagePart(context, imageUri, "image")) {
                is MultipartUploadHelper.PreparedPart.Valid -> imagePart = prepared.part
                is MultipartUploadHelper.PreparedPart.Invalid -> return NetworkResult.Error(
                    type = NetworkErrorType.VALIDATION_ERROR,
                    arabicMessage = prepared.arabicReason,
                    phpEndpoint = PhpEndpointContract.FILE_PRODUCTS,
                    needsPhpConfirmation = false
                )
            }
        }

        val actionName = if (productId == null || productId <= 0L) "create" else "update"
        val cleanWattage = wattage.trim()
        val cleanWarranty = warranty.trim()
        val cleanStatus = if (stock > 0) "available" else "out_of_stock"

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_PRODUCTS) {
            api.saveVendorProductMultipart(
                actionQuery = actionName,
                action = MultipartUploadHelper.textPart(actionName),
                id = productId?.takeIf { it > 0L }?.let { MultipartUploadHelper.textPart(it.toString()) },
                name = MultipartUploadHelper.textPart(name.trim()),
                description = MultipartUploadHelper.textPart(description.trim()),
                category = MultipartUploadHelper.textPart(category.apiValue),
                price = MultipartUploadHelper.textPart(price.toString()),
                stock = MultipartUploadHelper.textPart(stock.toString()),
                wattage = MultipartUploadHelper.textPart(cleanWattage),
                warranty = MultipartUploadHelper.textPart(cleanWarranty),
                status = MultipartUploadHelper.textPart(cleanStatus),
                image = imagePart
            )
        }

        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر حفظ المنتج." },
                        phpEndpoint = PhpEndpointContract.FILE_PRODUCTS
                    )
                } else {
                    val saved = resp.data?.toDomain() ?: Product(
                        id = productId ?: 0L,
                        name = name,
                        description = description,
                        category = category,
                        price = price,
                        stock = stock,
                        wattage = cleanWattage,
                        warranty = cleanWarranty,
                        status = cleanStatus
                    )
                    NetworkResult.Success(saved, resp.resolvedMessage().ifBlank { "تم حفظ المنتج بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteVendorProduct(productId: Long): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_PRODUCTS) {
            api.deleteVendorProduct(GenericActionRequestDto(action = "delete", id = productId))
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (!result.data.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = result.data.resolvedMessage().ifBlank { "تعذر حذف المنتج." },
                        phpEndpoint = PhpEndpointContract.FILE_PRODUCTS
                    )
                } else {
                    NetworkResult.Success(Unit, result.data.resolvedMessage().ifBlank { "تم حذف المنتج بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchProductRatings(productId: Long): NetworkResult<ProductRatingsSummary> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_PRODUCT_RATINGS) {
            api.getProductRatings(productId = productId)
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_PRODUCT_RATINGS
                    )
                } else if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تحميل تقييمات المنتج." },
                        phpEndpoint = PhpEndpointContract.FILE_PRODUCT_RATINGS
                    )
                } else {
                    val payload = resp.data
                    val rawList = payload?.ratings
                        ?: payload?.productRatings
                        ?: payload?.reviews
                        ?: payload?.items
                        ?: emptyList()
                    val mapped = rawList.map { it.toDomain(defaultProductId = productId) }
                    val computedAvg = if (mapped.isNotEmpty()) mapped.map { it.stars }.average() else 0.0
                    val avg = payload?.ratingAvg ?: payload?.averageRating ?: computedAvg
                    val count = payload?.ratingCount ?: payload?.ratingsCount ?: mapped.size
                    NetworkResult.Success(
                        ProductRatingsSummary(
                            ratings = mapped,
                            averageRating = avg,
                            ratingsCount = count
                        )
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun submitProductRating(
        productId: Long,
        orderId: Long,
        stars: Int,
        comment: String
    ): NetworkResult<ProductRating> {
        val cleanComment = comment.trim()
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_PRODUCT_RATINGS) {
            api.submitProductRating(
                SubmitProductRatingRequestDto(
                    productId = productId,
                    orderId = orderId,
                    stars = stars.coerceIn(1, 5),
                    comment = cleanComment
                )
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_PRODUCT_RATINGS
                    )
                } else if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر إرسال تقييم المنتج." },
                        phpEndpoint = PhpEndpointContract.FILE_PRODUCT_RATINGS
                    )
                } else {
                    val mapped = resp.data?.toDomain(defaultProductId = productId) ?: ProductRating(
                        productId = productId,
                        orderId = orderId,
                        stars = stars.coerceIn(1, 5),
                        comment = cleanComment
                    )
                    NetworkResult.Success(
                        mapped,
                        resp.resolvedMessage().ifBlank { "شكراً لك! تم حفظ تقييمك للمنتج بنجاح." }
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchSellerRatings(sellerId: Long): NetworkResult<SellerRatingsSummary> {
        if (sellerId <= 0L) {
            return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "تعذر تحديد معرف البائع.",
                phpEndpoint = PhpEndpointContract.FILE_SELLER_RATINGS,
                needsPhpConfirmation = false
            )
        }
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_SELLER_RATINGS) {
            api.getSellerRatings(sellerId = sellerId)
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_SELLER_RATINGS
                    )
                } else if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تحميل تقييمات البائع." },
                        phpEndpoint = PhpEndpointContract.FILE_SELLER_RATINGS
                    )
                } else {
                    val payload = resp.data
                    val rawList = payload?.ratings
                        ?: payload?.reviews
                        ?: payload?.items
                        ?: emptyList()
                    val mapped = rawList.map { it.toDomain(defaultSellerId = sellerId) }
                    val computedAvg = if (mapped.isNotEmpty()) mapped.map { it.stars }.average() else 0.0
                    val avg = payload?.ratingAvg ?: payload?.averageRating ?: computedAvg
                    val count = payload?.ratingCount ?: payload?.ratingsCount ?: mapped.size
                    val resolvedSellerName = payload?.sellerName?.takeIf { it.isNotBlank() }
                        ?: payload?.storeName.orEmpty()
                    NetworkResult.Success(
                        SellerRatingsSummary(
                            sellerId = payload?.sellerId ?: sellerId,
                            sellerName = resolvedSellerName,
                            averageRating = avg,
                            ratingsCount = count,
                            ratings = mapped
                        )
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun submitSellerRating(
        sellerId: Long,
        orderId: Long,
        stars: Int,
        comment: String
    ): NetworkResult<SellerRatingSubmitResult> {
        if (sellerId <= 0L) {
            return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "لا تتوفر بيانات البائع لهذا الطلب.",
                phpEndpoint = PhpEndpointContract.FILE_SELLER_RATINGS,
                needsPhpConfirmation = false
            )
        }
        if (orderId <= 0L) {
            return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "معرف الطلب غير صالح للتقييم.",
                phpEndpoint = PhpEndpointContract.FILE_SELLER_RATINGS,
                needsPhpConfirmation = false
            )
        }
        if (stars !in 1..5) {
            return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "يرجى اختيار تقييم من 1 إلى 5 نجوم.",
                phpEndpoint = PhpEndpointContract.FILE_SELLER_RATINGS,
                needsPhpConfirmation = false
            )
        }
        val cleanComment = comment.trim()
        val primary = performSubmitSellerRating(
            action = PhpEndpointContract.ACTION_RATE_SELLER,
            sellerId = sellerId,
            orderId = orderId,
            stars = stars,
            cleanComment = cleanComment
        )
        if (primary is NetworkResult.Success || (primary is NetworkResult.Error && isFatalSessionOrNetworkError(primary))) {
            return primary
        }
        if (primary is NetworkResult.Error && isUnsupportedActionText("${primary.arabicMessage} ${primary.technicalDetail}")) {
            val createFallback = performSubmitSellerRating(
                action = "create",
                sellerId = sellerId,
                orderId = orderId,
                stars = stars,
                cleanComment = cleanComment
            )
            if (createFallback is NetworkResult.Success) {
                return createFallback
            }
        }
        return primary
    }

    private suspend fun performSubmitSellerRating(
        action: String,
        sellerId: Long,
        orderId: Long,
        stars: Int,
        cleanComment: String
    ): NetworkResult<SellerRatingSubmitResult> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_SELLER_RATINGS) {
            api.submitSellerRating(
                SubmitSellerRatingRequestDto(
                    action = action,
                    sellerId = sellerId,
                    orderId = orderId,
                    stars = stars,
                    comment = cleanComment
                )
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (resp.sessionExpired == true) {
                    NetworkResult.Error(
                        type = NetworkErrorType.UNAUTHORIZED_SESSION_EXPIRED,
                        arabicMessage = "انتهت صلاحية الجلسة، يرجى تسجيل الدخول مجدداً.",
                        phpEndpoint = PhpEndpointContract.FILE_SELLER_RATINGS
                    )
                } else if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر إرسال تقييم البائع." },
                        phpEndpoint = PhpEndpointContract.FILE_SELLER_RATINGS
                    )
                } else {
                    val data = resp.data
                    val mapped = SellerRatingSubmitResult(
                        id = data?.id ?: 0L,
                        sellerId = data?.sellerId ?: sellerId,
                        sellerName = data?.sellerName.orEmpty(),
                        orderId = data?.orderId ?: orderId,
                        stars = (data?.stars ?: stars).coerceIn(1, 5),
                        comment = data?.comment?.takeIf { it.isNotBlank() } ?: cleanComment,
                        averageRating = data?.ratingAvg ?: data?.averageRating,
                        ratingsCount = data?.ratingCount ?: data?.ratingsCount
                    )
                    NetworkResult.Success(
                        mapped,
                        resp.resolvedMessage().ifBlank { "شكراً لك! تم حفظ تقييمك للبائع بنجاح." }
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    fun computeVendorStats(
        products: List<Product>,
        orders: List<Order>,
        serverTotalSales: Double?,
        financials: OrdersFetchResult? = null
    ): VendorDashboardStats {
        val availableCount = products.count { it.stock > 0 }
        val outOfStockCount = products.count { it.stock <= 0 }
        val newOrders = financials?.newOrdersCount ?: orders.count { it.status == OrderStatus.PENDING }
        val processingOrders = financials?.processingOrdersCount ?: orders.count {
            it.status in setOf(OrderStatus.CONFIRMED, OrderStatus.PROCESSING, OrderStatus.SHIPPED)
        }
        val completedOrders = financials?.completedOrdersCount ?: orders.count { it.status.isFinished }
        val orderCommissions = orders.mapNotNull { it.commissionAmount }.takeIf { it.isNotEmpty() }?.sum()
        val orderNets = orders.mapNotNull { it.netAmount }.takeIf { it.isNotEmpty() }?.sum()
        val orderProfits = orders.mapNotNull { it.grossProfit }.takeIf { it.isNotEmpty() }?.sum()
        return VendorDashboardStats(
            totalProducts = products.size,
            availableProducts = availableCount,
            outOfStockProducts = outOfStockCount,
            totalOrders = orders.size,
            newOrdersCount = newOrders,
            processingOrdersCount = processingOrders,
            completedOrdersCount = completedOrders,
            totalSalesAmount = financials?.totalSales ?: serverTotalSales,
            grossProfit = financials?.grossProfit ?: orderProfits,
            totalCommission = financials?.totalCommission ?: orderCommissions,
            netDues = financials?.netDues ?: orderNets,
            transactions = financials?.transactions.orEmpty()
        )
    }

    private fun VendorTransactionDto.toDomain(): VendorTransaction = VendorTransaction(
        id = id,
        orderId = orderId,
        orderNumber = orderNumber.orEmpty(),
        type = type.orEmpty(),
        description = description.orEmpty(),
        grossAmount = grossAmount,
        commissionAmount = commissionAmount,
        netAmount = netAmount,
        status = status.orEmpty(),
        createdAt = createdAt.orEmpty()
    )

    private fun SellerReviewDto.toDomain(defaultSellerId: Long = 0L): SellerReview {
        val resolvedComment = comment?.takeIf { it.isNotBlank() } ?: review.orEmpty()
        val resolvedName = customerName?.takeIf { it.isNotBlank() }
            ?: clientName?.takeIf { it.isNotBlank() }
            ?: userName?.takeIf { it.isNotBlank() }
            ?: "عميل"
        val resolvedStars = (stars ?: rating ?: 5).coerceIn(1, 5)
        return SellerReview(
            id = id,
            sellerId = sellerId ?: defaultSellerId,
            orderId = orderId ?: 0L,
            customerName = resolvedName,
            stars = resolvedStars,
            comment = resolvedComment,
            createdAt = createdAt.orEmpty()
        )
    }

    private fun ProductRatingDto.toDomain(defaultProductId: Long = 0L): ProductRating {
        val resolvedComment = comment?.takeIf { it.isNotBlank() } ?: review.orEmpty()
        val resolvedName = clientName?.takeIf { it.isNotBlank() }
            ?: customerName?.takeIf { it.isNotBlank() }
            ?: userName?.takeIf { it.isNotBlank() }
            ?: "عميل"
        val resolvedStars = (rating ?: stars).coerceIn(1, 5)
        return ProductRating(
            id = id,
            productId = productId.takeIf { it > 0L } ?: defaultProductId,
            orderId = orderId ?: 0L,
            clientId = clientId ?: userId ?: 0L,
            clientName = resolvedName,
            stars = resolvedStars,
            comment = resolvedComment,
            createdAt = createdAt.orEmpty()
        )
    }

    private suspend fun ProductDto.toDomain(): Product {
        val cat = ProductCategory.fromApi(category)
        val mappedRatings = ratings.orEmpty().map { it.toDomain(defaultProductId = id) }
        val computedAvg = if (mappedRatings.isNotEmpty()) mappedRatings.map { it.stars }.average() else 0.0
        return Product(
            id = id,
            vendorId = vendorId ?: sellerId ?: 0L,
            vendorName = vendorName?.takeIf { it.isNotBlank() } ?: sellerName.orEmpty(),
            storeName = storeName.orEmpty(),
            name = name ?: title ?: "منتج طاقة شمسية",
            description = description.orEmpty(),
            category = cat,
            rawCategory = category ?: cat.arabicLabel,
            price = price ?: 0.0,
            stock = stock ?: quantity ?: 0,
            wattage = wattage.orEmpty(),
            warranty = warranty.orEmpty(),
            status = status?.takeIf { it.isNotBlank() } ?: "available",
            imageUrl = networkFactory.resolveAssetUrl(imageUrl ?: image),
            isFeatured = isFeatured ?: false,
            createdAt = createdAt.orEmpty(),
            averageRating = ratingAvg ?: averageRating ?: rating ?: computedAvg,
            ratingsCount = ratingCount ?: ratingsCount ?: mappedRatings.size,
            sellerRatingAvg = sellerRatingAvg ?: 0.0,
            sellerRatingCount = sellerRatingCount ?: 0,
            salesCount = salesCount ?: soldCount ?: 0,
            images = images.orEmpty().map { networkFactory.resolveAssetUrl(it) }.filter { it.isNotBlank() },
            ratings = mappedRatings
        )
    }

    private fun StatusHistoryEntryDto.toDomain(): StatusHistoryEntry {
        return StatusHistoryEntry(
            status = status.orEmpty(),
            label = label.orEmpty(),
            timestamp = timestamp?.takeIf { it.isNotBlank() }
                ?: updatedAt?.takeIf { it.isNotBlank() }
                ?: createdAt.orEmpty(),
            note = note?.takeIf { it.isNotBlank() } ?: notes.orEmpty(),
            updatedBy = updatedBy.orEmpty()
        )
    }

    private suspend fun OrderDto.toDomain(): Order {
        val mappedItems = items.orEmpty().map { item ->
            val price = item.unitPrice ?: item.price ?: 0.0
            OrderItem(
                id = item.id ?: 0L,
                productId = item.productId,
                productName = item.productName ?: "منتج #${item.productId}",
                sellerId = item.sellerId ?: item.vendorId ?: 0L,
                sellerName = item.sellerName?.takeIf { it.isNotBlank() } ?: item.vendorName.orEmpty(),
                quantity = item.quantity,
                unitPrice = price,
                subtotal = price * item.quantity,
                imageUrl = networkFactory.resolveAssetUrl(item.imageUrl)
            )
        }
        val resolvedSellerId = sellerId ?: vendorId
            ?: mappedItems.firstNotNullOfOrNull { it.sellerId.takeIf { sid -> sid > 0L } }
            ?: 0L
        val resolvedSellerName = sellerName?.takeIf { it.isNotBlank() }
            ?: mappedItems.firstNotNullOfOrNull { it.sellerName.takeIf(String::isNotBlank) }
            ?: ""
        return Order(
            id = id,
            orderNumber = orderNumber?.takeIf { it.isNotBlank() } ?: "#$id",
            clientId = clientId ?: userId ?: 0L,
            clientName = clientName?.takeIf { it.isNotBlank() } ?: customerName.orEmpty(),
            clientPhone = clientPhone?.takeIf { it.isNotBlank() }
                ?: customerPhone?.takeIf { it.isNotBlank() }
                ?: phone.orEmpty(),
            sellerId = resolvedSellerId,
            sellerName = resolvedSellerName,
            shippingAddress = shippingAddress ?: address.orEmpty(),
            notes = notes.orEmpty(),
            totalAmount = totalAmount ?: total ?: 0.0,
            sellerTotal = sellerTotal,
            status = OrderStatus.fromApi(status),
            rawStatus = status.orEmpty(),
            canRate = canRate,
            isRated = isRated ?: false,
            ratedSellerIds = ratedSellerIds.orEmpty().filter { it > 0L }.toSet(),
            createdAt = createdAt.orEmpty(),
            updatedAt = updatedAt.orEmpty(),
            reviewedAt = reviewedAt?.takeIf { it.isNotBlank() } ?: confirmedAt.orEmpty(),
            processingAt = processingAt.orEmpty(),
            shippedAt = shippedAt.orEmpty(),
            deliveredAt = deliveredAt.orEmpty(),
            statusHistory = (statusHistory ?: timeline).orEmpty().map { it.toDomain() },
            cancellationStatus = CancellationRequestStatus.fromApi(cancellationStatus),
            cancellationReason = cancellationReason.orEmpty(),
            cancellationAdminNote = cancellationAdminNote?.takeIf { it.isNotBlank() }
                ?: cancellationDecisionNote.orEmpty(),
            cancellationRequestedAt = cancellationRequestedAt.orEmpty(),
            cancellationDecidedAt = cancellationDecidedAt.orEmpty(),
            canConfirmReceiptFromServer = canConfirmReceipt,
            receiptConfirmedAt = receiptConfirmedAt.orEmpty(),
            completedAt = completedAt.orEmpty(),
            commissionAmount = commissionAmount,
            commissionRate = commissionRate,
            netAmount = netAmount ?: sellerPayout,
            grossProfit = grossProfit,
            items = mappedItems
        )
    }

    companion object {
        const val INSUFFICIENT_STOCK_ARABIC_MESSAGE =
            "عذراً، الكمية المطلوبة غير متوفرة حالياً. يرجى تقليل الكمية أو اختيار منتج آخر."

        fun sanitizeStockErrorMessage(raw: String): String {
            val lower = raw.trim().lowercase()
            val mentionsStock = lower.contains("stock") ||
                lower.contains("insufficient") ||
                lower.contains("out of stock") ||
                lower.contains("available quantity") ||
                lower.contains("مخزون") ||
                lower.contains("الكمية المطلوبة") ||
                lower.contains("الكمية المتاحة") ||
                lower.contains("غير متوفر") ||
                lower.contains("نفد")
            return if (mentionsStock) INSUFFICIENT_STOCK_ARABIC_MESSAGE else raw
        }
    }
}
