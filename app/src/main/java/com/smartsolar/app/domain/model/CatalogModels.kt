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
    val imageUrl: String = "",
    val isFeatured: Boolean = false,
    val createdAt: String = "",
    val averageRating: Double = 0.0,
    val ratingsCount: Int = 0,
    val ratings: List<ProductRating> = emptyList()
) {
    val isAvailable: Boolean get() = stock > 0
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
    CANCELLED("cancelled", "ملغي");

    val isCancellableByClient: Boolean
        get() = this != DELIVERED && this != CANCELLED

    companion object {
        fun fromApi(value: String?): OrderStatus {
            return when (value?.trim()?.lowercase()) {
                "confirmed", "accepted", "reviewed", "مؤكد", "تمت المراجعة", "تمت مراجعة الطلب" -> CONFIRMED
                "processing", "in_progress", "preparing", "قيد التجهيز", "قيد التنفيذ", "جاري تجهيز المنتجات" -> PROCESSING
                "shipped", "on_the_way", "out_for_delivery", "تم الشحن", "خرج للتوصيل" -> SHIPPED
                "delivered", "completed", "done", "مكتمل", "تم التسليم", "تم تسليم الطلب" -> DELIVERED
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
    val quantity: Int,
    val unitPrice: Double,
    val subtotal: Double = quantity * unitPrice,
    val imageUrl: String = ""
)

data class Order(
    val id: Long,
    val orderNumber: String,
    val clientId: Long = 0L,
    val clientName: String = "",
    val clientPhone: String = "",
    val shippingAddress: String = "",
    val notes: String = "",
    val totalAmount: Double,
    val sellerTotal: Double? = null,
    val status: OrderStatus,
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
    val items: List<OrderItem> = emptyList()
) {
    val effectiveSellerTotal: Double get() = sellerTotal ?: totalAmount

    val canRequestCancellation: Boolean
        get() = status.isCancellableByClient &&
            cancellationStatus != CancellationRequestStatus.PENDING &&
            cancellationStatus != CancellationRequestStatus.APPROVED

    val canDeleteFromClientHistory: Boolean
        get() = status == OrderStatus.DELIVERED || status == OrderStatus.CANCELLED

    val isEditableByClient: Boolean
        get() = status != OrderStatus.DELIVERED &&
            status != OrderStatus.CANCELLED &&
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
            OrderStatus.DELIVERED -> 4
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

data class VendorDashboardStats(
    val totalProducts: Int = 0,
    val availableProducts: Int = 0,
    val totalOrders: Int = 0,
    val totalSalesAmount: Double? = null
)
