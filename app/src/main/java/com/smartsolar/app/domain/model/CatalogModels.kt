package com.smartsolar.app.domain.model

enum class ProductCategory(val apiValue: String, val arabicLabel: String) {
    ALL("all", "الكل"),
    SOLAR_PANELS("solar_panels", "الألواح الشمسية"),
    BATTERIES("batteries", "البطاريات"),
    INVERTERS("inverters", "الانفرترات"),
    CHARGE_CONTROLLERS("charge_controllers", "منظمات الشحن"),
    ACCESSORIES("accessories", "ملحقات الطاقة الشمسية");

    companion object {
        fun fromApi(value: String?): ProductCategory {
            val normalized = value?.trim()?.lowercase().orEmpty()
            return when {
                normalized.contains("panel") || normalized.contains("ألواح") || normalized.contains("لوح") -> SOLAR_PANELS
                normalized.contains("batter") || normalized.contains("بطار") -> BATTERIES
                normalized.contains("invert") || normalized.contains("انفرتر") || normalized.contains("محول") -> INVERTERS
                normalized.contains("control") || normalized.contains("منظم") -> CHARGE_CONTROLLERS
                normalized.contains("access") || normalized.contains("ملحق") -> ACCESSORIES
                else -> ACCESSORIES
            }
        }
    }
}

enum class ProductSortOption(val arabicLabel: String) {
    NEWEST("الأحدث"),
    PRICE_ASC("الأقل سعراً"),
    PRICE_DESC("الأعلى سعراً"),
    HIGHEST_RATED("الأعلى تقييماً")
}

data class ProductRating(
    val id: Long = 0L,
    val productId: Long = 0L,
    val orderId: Long = 0L,
    val clientId: Long = 0L,
    val clientName: String = "عميل",
    val stars: Int = 5,
    val comment: String = "",
    val createdAt: String = ""
)

data class ProductRatingsSummary(
    val ratings: List<ProductRating> = emptyList(),
    val averageRating: Double = 0.0,
    val ratingsCount: Int = 0
)

data class SellerReview(
    val id: Long = 0L,
    val sellerId: Long = 0L,
    val orderId: Long = 0L,
    val customerName: String = "عميل",
    val stars: Int = 5,
    val comment: String = "",
    val createdAt: String = ""
)

data class SellerRatingsSummary(
    val sellerId: Long = 0L,
    val sellerName: String = "",
    val averageRating: Double = 0.0,
    val ratingsCount: Int = 0,
    val ratings: List<SellerReview> = emptyList()
)

data class SellerRatingSubmitResult(
    val id: Long = 0L,
    val sellerId: Long = 0L,
    val sellerName: String = "",
    val orderId: Long = 0L,
    val stars: Int = 5,
    val comment: String = "",
    val averageRating: Double? = null,
    val ratingsCount: Int? = null
)

data class Product(
    val id: Long,
    val vendorId: Long = 0L,
    val vendorName: String = "",
    val storeName: String = "",
    val name: String,
    val description: String,
    val category: ProductCategory,
    val rawCategory: String = category.arabicLabel,
    val price: Double,
    val stock: Int,
    val wattage: String = "",
    val warranty: String = "",
    val status: String = "available",
    val imageUrl: String = "",
    val isFeatured: Boolean = false,
    val createdAt: String = "",
    val averageRating: Double = 0.0,
    val ratingsCount: Int = 0,
    val sellerRatingAvg: Double = 0.0,
    val sellerRatingCount: Int = 0,
    val salesCount: Int = 0,
    val images: List<String> = emptyList(),
    val ratings: List<ProductRating> = emptyList()
) {
    val effectiveSellerDisplayName: String
        get() = storeName.ifBlank { vendorName }

    val galleryImages: List<String>
        get() = buildList {
            if (imageUrl.isNotBlank()) add(imageUrl)
            images.forEach { if (it.isNotBlank() && it !in this) add(it) }
        }

    val isOutOfStock: Boolean
        get() = stock <= 0

    val isProductStatusAvailable: Boolean
        get() = stock > 0

    val isAvailable: Boolean
        get() = stock > 0
}

data class CartItem(
    val productId: Long,
    val productName: String,
    val imageUrl: String,
    val unitPrice: Double,
    val quantity: Int,
    val availableStock: Int,
    val vendorId: Long = 0L
) {
    val lineTotal: Double get() = unitPrice * quantity
}

enum class OrderStatus(val apiValue: String, val arabicLabel: String) {
    PENDING("pending", "تم استلام الطلب"),
    CONFIRMED("confirmed", "تمت مراجعة الطلب"),
    PROCESSING("processing", "جاري تجهيز المنتجات"),
    SHIPPED("shipped", "خرج للتوصيل"),
    DELIVERED("delivered", "تم تسليم الطلب"),
    COMPLETED("completed", "مكتمل"),
    CANCELLED("cancelled", "ملغي");

    val isFinished: Boolean
        get() = this == DELIVERED || this == COMPLETED

    val isTerminalForVendor: Boolean
        get() = this == DELIVERED || this == COMPLETED || this == CANCELLED

    val vendorStageOrder: Int
        get() = when (this) {
            PENDING -> 0
            CONFIRMED -> 1
            PROCESSING -> 2
            SHIPPED -> 3
            DELIVERED, COMPLETED -> 4
            CANCELLED -> -1
        }

    val isCancellableByClient: Boolean
        get() = !isFinished && this != CANCELLED

    companion object {
        fun fromApi(value: String?): OrderStatus {
            return when (value?.trim()?.lowercase()) {
                "confirmed", "accepted", "reviewed", "مؤكد", "تمت المراجعة", "تمت مراجعة الطلب" -> CONFIRMED
                "processing", "in_progress", "preparing", "قيد التجهيز", "قيد التنفيذ", "جاري تجهيز المنتجات" -> PROCESSING
                "shipped", "on_the_way", "out_for_delivery", "تم الشحن", "خرج للتوصيل" -> SHIPPED
                "completed", "مكتمل" -> COMPLETED
                "delivered", "done", "تم التسليم", "تم تسليم الطلب" -> DELIVERED
                "cancelled", "canceled", "rejected", "ملغي" -> CANCELLED
                else -> PENDING
            }
        }
    }
}

data class OrderItem(
    val id: Long = 0L,
    val productId: Long,
    val productName: String,
    val sellerId: Long = 0L,
    val sellerName: String = "",
    val quantity: Int,
    val unitPrice: Double,
    val subtotal: Double = quantity * unitPrice,
    val imageUrl: String = ""
)

data class OrderSellerTarget(
    val sellerId: Long,
    val sellerName: String,
    val isRated: Boolean = false
)

data class Order(
    val id: Long,
    val orderNumber: String,
    val clientId: Long = 0L,
    val clientName: String = "",
    val clientPhone: String = "",
    val sellerId: Long = 0L,
    val sellerName: String = "",
    val shippingAddress: String = "",
    val notes: String = "",
    val totalAmount: Double,
    val sellerTotal: Double? = null,
    val status: OrderStatus,
    val rawStatus: String = status.apiValue,
    val canRate: Boolean? = null,
    val isRated: Boolean = false,
    val ratedSellerIds: Set<Long> = emptySet(),
    val createdAt: String,
    val updatedAt: String = "",
    val reviewedAt: String = "",
    val processingAt: String = "",
    val shippedAt: String = "",
    val deliveredAt: String = "",
    val statusHistory: List<StatusHistoryEntry> = emptyList(),
    val cancellationStatus: CancellationRequestStatus = CancellationRequestStatus.NONE,
    val cancellationReason: String = "",
    val cancellationAdminNote: String = "",
    val cancellationRequestedAt: String = "",
    val cancellationDecidedAt: String = "",
    val canConfirmReceiptFromServer: Boolean? = null,
    val receiptConfirmedAt: String = "",
    val completedAt: String = "",
    val commissionAmount: Double? = null,
    val commissionRate: Double? = null,
    val netAmount: Double? = null,
    val grossProfit: Double? = null,
    val items: List<OrderItem> = emptyList()
) {
    val canConfirmReceipt: Boolean
        get() = status != OrderStatus.CANCELLED &&
            status != OrderStatus.COMPLETED &&
            receiptConfirmedAt.isBlank() &&
            (canConfirmReceiptFromServer == true ||
                (canConfirmReceiptFromServer == null &&
                    (status == OrderStatus.SHIPPED || status == OrderStatus.DELIVERED)))

    val effectiveSellerTotal: Double get() = sellerTotal ?: totalAmount

    val effectiveSellerId: Long
        get() = sellerId.takeIf { it > 0L }
            ?: items.firstNotNullOfOrNull { it.sellerId.takeIf { sid -> sid > 0L } }
            ?: 0L

    val effectiveSellerName: String
        get() = sellerName.ifBlank {
            items.firstNotNullOfOrNull { it.sellerName.takeIf(String::isNotBlank) }.orEmpty()
        }

    fun sellerTargets(
        locallyRatedOrderSellerKeys: Set<String> = emptySet(),
        locallyRatedOrderIds: Set<Long> = emptySet()
    ): List<OrderSellerTarget> {
        val rawPairs = mutableListOf<Pair<Long, String>>()
        items.forEach { item ->
            if (item.sellerId > 0L) {
                val existingIdx = rawPairs.indexOfFirst { it.first == item.sellerId }
                if (existingIdx < 0) {
                    rawPairs.add(item.sellerId to item.sellerName)
                } else if (rawPairs[existingIdx].second.isBlank() && item.sellerName.isNotBlank()) {
                    rawPairs[existingIdx] = item.sellerId to item.sellerName
                }
            }
        }
        if (rawPairs.isEmpty() && sellerId > 0L) {
            rawPairs.add(sellerId to sellerName)
        } else if (rawPairs.size == 1 && rawPairs[0].second.isBlank() && sellerName.isNotBlank()) {
            rawPairs[0] = rawPairs[0].first to sellerName
        }
        val singleSeller = rawPairs.size <= 1
        return rawPairs.map { (sid, sname) ->
            val key = "${id}_${sid}"
            val rated = sid in ratedSellerIds ||
                key in locallyRatedOrderSellerKeys ||
                (singleSeller && (isRated || id in locallyRatedOrderIds)) ||
                (!singleSeller && isRated && ratedSellerIds.isEmpty())
            OrderSellerTarget(
                sellerId = sid,
                sellerName = sname.ifBlank { if (singleSeller) sellerName else "بائع #$sid" },
                isRated = rated
            )
        }
    }

    fun canRateSellerFor(
        targetSellerId: Long,
        locallyRatedOrderSellerKeys: Set<String> = emptySet(),
        locallyRatedOrderIds: Set<Long> = emptySet()
    ): Boolean {
        if (status == OrderStatus.CANCELLED || targetSellerId <= 0L) return false
        if (!(canRate == true || status.isFinished)) return false
        val target = sellerTargets(locallyRatedOrderSellerKeys, locallyRatedOrderIds)
            .firstOrNull { it.sellerId == targetSellerId }
            ?: return !isRated && id !in locallyRatedOrderIds && "${id}_${targetSellerId}" !in locallyRatedOrderSellerKeys
        return !target.isRated
    }

    val canRateSeller: Boolean
        get() = status != OrderStatus.CANCELLED &&
            (canRate == true || status.isFinished) &&
            sellerTargets().any { !it.isRated }

    fun canVendorTransitionTo(target: OrderStatus): Boolean {
        if (status == target) return false
        if (status.isTerminalForVendor) return false
        if (target == OrderStatus.PENDING) return false
        if (target == OrderStatus.CANCELLED) return true
        return target.vendorStageOrder >= status.vendorStageOrder
    }

    fun vendorTransitionBlockedReason(target: OrderStatus): String {
        return when {
            status == target -> "الطلب بالفعل في حالة ${target.arabicLabel}."
            status.isTerminalForVendor -> "تم إغلاق الطلب بحالة ${status.arabicLabel} ولا يمكن تعديل حالته بعد ذلك."
            target == OrderStatus.PENDING -> "لا يمكن إرجاع الطلب إلى حالة \"تم استلام الطلب\" بعد تقدمه."
            target.vendorStageOrder < status.vendorStageOrder ->
                "لا يمكن إرجاع الطلب من حالة ${status.arabicLabel} إلى ${target.arabicLabel}."
            else -> ""
        }
    }

    val canRequestCancellation: Boolean
        get() = status.isCancellableByClient &&
            cancellationStatus != CancellationRequestStatus.PENDING &&
            cancellationStatus != CancellationRequestStatus.APPROVED

    val canHideFromClientList: Boolean
        get() = status == OrderStatus.CANCELLED &&
            cancellationStatus != CancellationRequestStatus.PENDING

    val isEditableByClient: Boolean
        get() = status == OrderStatus.PENDING &&
            cancellationStatus != CancellationRequestStatus.PENDING &&
            cancellationStatus != CancellationRequestStatus.APPROVED

    fun buildTrackingSteps(): List<TrackingStepUi> {
        val historyByStatus = statusHistory.associateBy { it.status.trim().lowercase() }
        fun histTimestamp(vararg keys: String): String =
            keys.firstNotNullOfOrNull { k ->
                historyByStatus[k]?.timestamp?.takeIf { it.isNotBlank() }
            }.orEmpty()

        fun histNote(vararg keys: String): String =
            keys.firstNotNullOfOrNull { k ->
                historyByStatus[k]?.note?.takeIf { it.isNotBlank() }
            }.orEmpty()

        fun histActor(vararg keys: String): String =
            keys.firstNotNullOfOrNull { k ->
                historyByStatus[k]?.updatedBy?.takeIf { it.isNotBlank() }
            }.orEmpty()

        val currentStageIndex = when (status) {
            OrderStatus.PENDING -> 0
            OrderStatus.CONFIRMED -> 1
            OrderStatus.PROCESSING -> 2
            OrderStatus.SHIPPED -> 3
            OrderStatus.DELIVERED, OrderStatus.COMPLETED -> 4
            OrderStatus.CANCELLED -> -1
        }

        val receivedTs = createdAt.ifBlank { histTimestamp("pending", "received") }
        val reviewedTs = reviewedAt.ifBlank { histTimestamp("confirmed", "reviewed") }
        val processingTs = processingAt.ifBlank { histTimestamp("processing", "preparing") }
        val shippedTs = shippedAt.ifBlank { histTimestamp("shipped", "out_for_delivery") }
        val deliveredTs = deliveredAt.ifBlank { histTimestamp("delivered", "completed") }
        val timestamps = listOf(receivedTs, reviewedTs, processingTs, shippedTs, deliveredTs)

        fun resolveState(index: Int): TrackingStepState {
            if (status == OrderStatus.CANCELLED) {
                return if (timestamps[index].isNotBlank() || index == 0) {
                    TrackingStepState.COMPLETED
                } else {
                    TrackingStepState.CANCELLED
                }
            }
            return when {
                index < currentStageIndex -> TrackingStepState.COMPLETED
                index == currentStageIndex -> {
                    if (index == 4) TrackingStepState.COMPLETED else TrackingStepState.CURRENT
                }
                timestamps[index].isNotBlank() -> TrackingStepState.COMPLETED
                else -> TrackingStepState.PENDING
            }
        }

        return listOf(
            TrackingStepUi(
                stepNumber = 1,
                key = "pending",
                title = "تم استلام الطلب",
                state = resolveState(0),
                timestamp = receivedTs,
                note = histNote("pending", "received"),
                updatedBy = histActor("pending", "received")
            ),
            TrackingStepUi(
                stepNumber = 2,
                key = "confirmed",
                title = "تمت مراجعة الطلب",
                state = resolveState(1),
                timestamp = reviewedTs,
                note = histNote("confirmed", "reviewed"),
                updatedBy = histActor("confirmed", "reviewed")
            ),
            TrackingStepUi(
                stepNumber = 3,
                key = "processing",
                title = "جاري تجهيز المنتجات",
                state = resolveState(2),
                timestamp = processingTs,
                note = histNote("processing", "preparing"),
                updatedBy = histActor("processing", "preparing")
            ),
            TrackingStepUi(
                stepNumber = 4,
                key = "shipped",
                title = "خرج الطلب للتوصيل",
                state = resolveState(3),
                timestamp = shippedTs,
                note = histNote("shipped", "out_for_delivery"),
                updatedBy = histActor("shipped", "out_for_delivery")
            ),
            TrackingStepUi(
                stepNumber = 5,
                key = "delivered",
                title = "تم تسليم الطلب",
                state = resolveState(4),
                timestamp = deliveredTs,
                note = histNote("delivered", "completed"),
                updatedBy = histActor("delivered", "completed")
            )
        )
    }
}

data class VendorTransaction(
    val id: Long = 0L,
    val orderId: Long? = null,
    val orderNumber: String = "",
    val type: String = "",
    val description: String = "",
    val grossAmount: Double? = null,
    val commissionAmount: Double? = null,
    val netAmount: Double? = null,
    val status: String = "",
    val createdAt: String = ""
)

data class VendorDashboardStats(
    val totalProducts: Int = 0,
    val availableProducts: Int = 0,
    val outOfStockProducts: Int = 0,
    val totalOrders: Int = 0,
    val newOrdersCount: Int = 0,
    val processingOrdersCount: Int = 0,
    val completedOrdersCount: Int = 0,
    val totalSalesAmount: Double? = null,
    val grossProfit: Double? = null,
    val totalCommission: Double? = null,
    val netDues: Double? = null,
    val transactions: List<VendorTransaction> = emptyList()
)
