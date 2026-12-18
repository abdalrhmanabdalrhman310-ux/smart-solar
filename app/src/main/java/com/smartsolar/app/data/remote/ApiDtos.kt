package com.smartsolar.app.data.remote

import com.squareup.moshi.Json

data class ApiBaseResponse<T>(
    val ok: Boolean? = null,
    val success: Boolean? = null,
    val status: String? = null,
    val message: String? = null,
    val error: String? = null,
    val token: String? = null,
    val user: AuthUserDto? = null,
    val data: T? = null,
    @Json(name = "session_expired") val sessionExpired: Boolean? = null
) {
    fun isOperationSuccess(): Boolean {
        if (sessionExpired == true) return false
        if (ok != null) return ok
        if (success != null) return success
        val st = status?.trim()?.lowercase()
        return st == "success" || st == "ok" || st == "1" || st == "true"
    }

    fun resolvedMessage(): String {
        return message?.takeIf { it.isNotBlank() }
            ?: error?.takeIf { it.isNotBlank() }
            ?: ""
    }
}

data class AuthUserDto(
    val id: Long? = null,
    @Json(name = "user_id") val userId: Long? = null,
    val name: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val address: String? = null,
    @Json(name = "store_address") val storeAddress: String? = null,
    val avatar: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    val role: String? = null,
    @Json(name = "approval_status") val approvalStatus: String? = null,
    val status: String? = null,
    @Json(name = "is_approved") val isApproved: Boolean? = null,
    @Json(name = "requires_approval") val requiresApproval: Boolean? = null,
    val token: String? = null,
    val age: Int? = null,
    val specialization: String? = null,
    val qualification: String? = null,
    @Json(name = "experience_years") val experienceYears: Int? = null,
    @Json(name = "years_experience") val yearsExperience: Int? = null,
    val bio: String? = null,
    @Json(name = "previous_works") val previousWorks: String? = null,
    @Json(name = "previous_projects") val previousProjects: String? = null,
    val availability: String? = null,
    @Json(name = "store_name") val storeName: String? = null,
    @Json(name = "business_type") val businessType: String? = null,
    @Json(name = "store_description") val storeDescription: String? = null,
    @Json(name = "store_logo") val storeLogo: String? = null,
    @Json(name = "store_image") val storeImage: String? = null,
    @Json(name = "commercial_register") val commercialRegister: String? = null,
    @Json(name = "engineer_id") val engineerId: Long? = null
)

data class AuthPayloadDto(
    val token: String? = null,
    val user: AuthUserDto? = null,
    @Json(name = "approval_status") val approvalStatus: String? = null,
    val status: String? = null,
    val requiresApproval: Boolean? = null,
    @Json(name = "requires_approval") val requiresApprovalSnake: Boolean? = null,
    val id: Long? = null,
    @Json(name = "user_id") val userId: Long? = null,
    val name: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val address: String? = null,
    @Json(name = "store_address") val storeAddress: String? = null,
    val avatar: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    val role: String? = null,
    @Json(name = "is_approved") val isApproved: Boolean? = null,
    val age: Int? = null,
    val specialization: String? = null,
    val qualification: String? = null,
    @Json(name = "experience_years") val experienceYears: Int? = null,
    @Json(name = "years_experience") val yearsExperience: Int? = null,
    val bio: String? = null,
    @Json(name = "previous_works") val previousWorks: String? = null,
    @Json(name = "previous_projects") val previousProjects: String? = null,
    val availability: String? = null,
    @Json(name = "store_name") val storeName: String? = null,
    @Json(name = "business_type") val businessType: String? = null,
    @Json(name = "store_description") val storeDescription: String? = null,
    @Json(name = "store_logo") val storeLogo: String? = null,
    @Json(name = "store_image") val storeImage: String? = null,
    @Json(name = "commercial_register") val commercialRegister: String? = null,
    @Json(name = "engineer_id") val engineerId: Long? = null
) {
    fun resolvedUser(): AuthUserDto? {
        if (user != null) return user
        if (
            id != null ||
            userId != null ||
            !email.isNullOrBlank() ||
            !name.isNullOrBlank() ||
            !fullName.isNullOrBlank() ||
            !role.isNullOrBlank()
        ) {
            return AuthUserDto(
                id = id,
                userId = userId,
                name = name,
                fullName = fullName,
                email = email,
                phone = phone,
                city = city,
                address = address,
                storeAddress = storeAddress,
                avatar = avatar,
                avatarUrl = avatarUrl,
                role = role,
                approvalStatus = approvalStatus,
                status = status,
                isApproved = isApproved,
                requiresApproval = requiresApproval ?: requiresApprovalSnake,
                token = token,
                age = age,
                specialization = specialization,
                qualification = qualification,
                experienceYears = experienceYears,
                yearsExperience = yearsExperience,
                bio = bio,
                previousWorks = previousWorks,
                previousProjects = previousProjects,
                availability = availability,
                storeName = storeName,
                businessType = businessType,
                storeDescription = storeDescription,
                storeLogo = storeLogo,
                storeImage = storeImage,
                commercialRegister = commercialRegister,
                engineerId = engineerId
            )
        }
        return null
    }
}

data class LoginRequestDto(
    val action: String = PhpEndpointContract.ACTION_LOGIN,
    val email: String,
    val password: String
)

data class RegisterCustomerRequestDto(
    val action: String = PhpEndpointContract.ACTION_REGISTER_CUSTOMER,
    val name: String,
    val email: String,
    val phone: String,
    val city: String,
    val address: String,
    val password: String
)

data class UpdateProfileRequestDto(
    val action: String = PhpEndpointContract.ACTION_UPDATE_PROFILE,
    val name: String,
    val phone: String,
    val city: String,
    val address: String
)

data class ProductRatingDto(
    val id: Long = 0L,
    @Json(name = "product_id") val productId: Long = 0L,
    @Json(name = "order_id") val orderId: Long? = null,
    @Json(name = "client_id") val clientId: Long? = null,
    @Json(name = "user_id") val userId: Long? = null,
    @Json(name = "client_name") val clientName: String? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "user_name") val userName: String? = null,
    val stars: Int = 5,
    val rating: Int? = null,
    val comment: String? = null,
    val review: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class ProductRatingsPayloadDto(
    val ratings: List<ProductRatingDto>? = null,
    val reviews: List<ProductRatingDto>? = null,
    @Json(name = "product_ratings") val productRatings: List<ProductRatingDto>? = null,
    val items: List<ProductRatingDto>? = null,
    @Json(name = "average_rating") val averageRating: Double? = null,
    @Json(name = "rating_avg") val ratingAvg: Double? = null,
    @Json(name = "ratings_count") val ratingsCount: Int? = null,
    @Json(name = "rating_count") val ratingCount: Int? = null
)

data class SubmitProductRatingRequestDto(
    val action: String = "create",
    @Json(name = "product_id") val productId: Long,
    @Json(name = "order_id") val orderId: Long,
    val stars: Int,
    val comment: String
)

data class ProductDto(
    val id: Long = 0L,
    @Json(name = "vendor_id") val vendorId: Long? = null,
    @Json(name = "seller_id") val sellerId: Long? = null,
    @Json(name = "vendor_name") val vendorName: String? = null,
    @Json(name = "seller_name") val sellerName: String? = null,
    @Json(name = "store_name") val storeName: String? = null,
    val name: String? = null,
    val title: String? = null,
    val description: String? = null,
    val category: String? = null,
    val price: Double? = null,
    val stock: Int? = null,
    val quantity: Int? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    val image: String? = null,
    @Json(name = "is_featured") val isFeatured: Boolean? = null,
    val wattage: String? = null,
    val warranty: String? = null,
    val status: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "average_rating") val averageRating: Double? = null,
    @Json(name = "rating_avg") val ratingAvg: Double? = null,
    val rating: Double? = null,
    @Json(name = "ratings_count") val ratingsCount: Int? = null,
    @Json(name = "rating_count") val ratingCount: Int? = null,
    @Json(name = "seller_rating_avg") val sellerRatingAvg: Double? = null,
    @Json(name = "seller_rating_count") val sellerRatingCount: Int? = null,
    @Json(name = "sales_count") val salesCount: Int? = null,
    @Json(name = "sold_count") val soldCount: Int? = null,
    val images: List<String>? = null,
    val ratings: List<ProductRatingDto>? = null
)

data class ProductsPayloadDto(
    val products: List<ProductDto>? = null,
    val items: List<ProductDto>? = null
)

data class OrderItemDto(
    val id: Long? = null,
    @Json(name = "product_id") val productId: Long = 0L,
    @Json(name = "product_name") val productName: String? = null,
    @Json(name = "seller_id") val sellerId: Long? = null,
    @Json(name = "vendor_id") val vendorId: Long? = null,
    @Json(name = "seller_name") val sellerName: String? = null,
    @Json(name = "vendor_name") val vendorName: String? = null,
    val quantity: Int = 1,
    @Json(name = "unit_price") val unitPrice: Double? = null,
    val price: Double? = null,
    @Json(name = "image_url") val imageUrl: String? = null
)

data class StatusHistoryEntryDto(
    val status: String? = null,
    val label: String? = null,
    val timestamp: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    val note: String? = null,
    val notes: String? = null,
    @Json(name = "updated_by") val updatedBy: String? = null
)

data class CancellationRequestDto(
    val action: String = PhpEndpointContract.ACTION_REQUEST_CANCEL,
    val id: Long,
    @Json(name = "cancellation_reason") val cancellationReason: String,
    val reason: String = cancellationReason
)

data class OrderDto(
    val id: Long = 0L,
    @Json(name = "order_number") val orderNumber: String? = null,
    @Json(name = "client_id") val clientId: Long? = null,
    @Json(name = "user_id") val userId: Long? = null,
    @Json(name = "seller_id") val sellerId: Long? = null,
    @Json(name = "vendor_id") val vendorId: Long? = null,
    @Json(name = "seller_name") val sellerName: String? = null,
    @Json(name = "client_name") val clientName: String? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "client_phone") val clientPhone: String? = null,
    @Json(name = "customer_phone") val customerPhone: String? = null,
    val phone: String? = null,
    @Json(name = "shipping_address") val shippingAddress: String? = null,
    val address: String? = null,
    val notes: String? = null,
    @Json(name = "total_amount") val totalAmount: Double? = null,
    @Json(name = "seller_total") val sellerTotal: Double? = null,
    val total: Double? = null,
    val status: String? = null,
    @Json(name = "can_rate") val canRate: Boolean? = null,
    @Json(name = "is_rated") val isRated: Boolean? = null,
    @Json(name = "rated_seller_ids") val ratedSellerIds: List<Long>? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "reviewed_at") val reviewedAt: String? = null,
    @Json(name = "confirmed_at") val confirmedAt: String? = null,
    @Json(name = "processing_at") val processingAt: String? = null,
    @Json(name = "shipped_at") val shippedAt: String? = null,
    @Json(name = "delivered_at") val deliveredAt: String? = null,
    @Json(name = "status_history") val statusHistory: List<StatusHistoryEntryDto>? = null,
    val timeline: List<StatusHistoryEntryDto>? = null,
    @Json(name = "cancellation_status") val cancellationStatus: String? = null,
    @Json(name = "cancellation_reason") val cancellationReason: String? = null,
    @Json(name = "cancellation_admin_note") val cancellationAdminNote: String? = null,
    @Json(name = "cancellation_decision_note") val cancellationDecisionNote: String? = null,
    @Json(name = "cancellation_requested_at") val cancellationRequestedAt: String? = null,
    @Json(name = "cancellation_decided_at") val cancellationDecidedAt: String? = null,
    @Json(name = "can_confirm_receipt") val canConfirmReceipt: Boolean? = null,
    @Json(name = "receipt_confirmed_at") val receiptConfirmedAt: String? = null,
    @Json(name = "completed_at") val completedAt: String? = null,
    @Json(name = "commission_amount") val commissionAmount: Double? = null,
    @Json(name = "commission_rate") val commissionRate: Double? = null,
    @Json(name = "net_amount") val netAmount: Double? = null,
    @Json(name = "seller_payout") val sellerPayout: Double? = null,
    @Json(name = "gross_profit") val grossProfit: Double? = null,
    val items: List<OrderItemDto>? = null
)

data class VendorTransactionDto(
    val id: Long = 0L,
    @Json(name = "order_id") val orderId: Long? = null,
    @Json(name = "order_number") val orderNumber: String? = null,
    val type: String? = null,
    val description: String? = null,
    @Json(name = "gross_amount") val grossAmount: Double? = null,
    @Json(name = "commission_amount") val commissionAmount: Double? = null,
    @Json(name = "net_amount") val netAmount: Double? = null,
    val status: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class OrdersPayloadDto(
    val orders: List<OrderDto>? = null,
    @Json(name = "vendor_orders") val vendorOrders: List<OrderDto>? = null,
    @Json(name = "seller_orders") val sellerOrders: List<OrderDto>? = null,
    val items: List<OrderDto>? = null,
    val rows: List<OrderDto>? = null,
    @Json(name = "total_sales") val totalSales: Double? = null,
    @Json(name = "new_orders_count") val newOrdersCount: Int? = null,
    @Json(name = "processing_orders_count") val processingOrdersCount: Int? = null,
    @Json(name = "completed_orders_count") val completedOrdersCount: Int? = null,
    @Json(name = "gross_profit") val grossProfit: Double? = null,
    @Json(name = "total_commission") val totalCommission: Double? = null,
    @Json(name = "net_dues") val netDues: Double? = null,
    val transactions: List<VendorTransactionDto>? = null
)

data class ConfirmOrderReceiptRequestDto(
    val action: String = PhpEndpointContract.ACTION_CONFIRM_RECEIPT,
    val id: Long
)

data class CreateOrderRequestDto(
    val action: String = "create",
    @Json(name = "shipping_address") val shippingAddress: String,
    val phone: String,
    val notes: String,
    val items: List<CreateOrderItemRequestDto>
)

data class CreateOrderItemRequestDto(
    @Json(name = "product_id") val productId: Long,
    val quantity: Int
)

data class UpdateOrderRequestDto(
    val action: String = "update",
    val id: Long,
    @Json(name = "shipping_address") val shippingAddress: String,
    val notes: String
)

data class EngineerDto(
    val id: Long = 0L,
    @Json(name = "user_id") val userId: Long? = null,
    val name: String? = null,
    @Json(name = "full_name") val fullName: String? = null,
    val email: String? = null,
    val phone: String? = null,
    val city: String? = null,
    val age: Int? = null,
    val specialization: String? = null,
    val qualification: String? = null,
    @Json(name = "experience_years") val experienceYears: Int? = null,
    @Json(name = "years_experience") val yearsExperience: Int? = null,
    val bio: String? = null,
    @Json(name = "previous_works") val previousWorks: String? = null,
    @Json(name = "previous_projects") val previousProjects: String? = null,
    @Json(name = "avatar_url") val avatarUrl: String? = null,
    val avatar: String? = null,
    @Json(name = "portfolio_images") val portfolioImages: List<String>? = null,
    @Json(name = "portfolio_image_urls") val portfolioImageUrls: List<String>? = null,
    val certificates: List<String>? = null,
    @Json(name = "certificate_images") val certificateImages: List<String>? = null,
    @Json(name = "certificate_urls") val certificateUrls: List<String>? = null,
    @Json(name = "average_rating") val averageRating: Double? = null,
    @Json(name = "rating_avg") val ratingAvg: Double? = null,
    val rating: Double? = null,
    @Json(name = "ratings_count") val ratingsCount: Int? = null,
    @Json(name = "rating_count") val ratingCount: Int? = null,
    val availability: String? = null,
    val status: String? = null,
    @Json(name = "active_tasks_count") val activeTasksCount: Int? = null,
    @Json(name = "active_tasks") val activeTasks: Int? = null,
    @Json(name = "current_tasks_count") val currentTasksCount: Int? = null,
    @Json(name = "last_assigned_at") val lastAssignedAt: String? = null,
    @Json(name = "total_earnings") val totalEarnings: Double? = null,
    @Json(name = "commission_deducted") val commissionDeducted: Double? = null,
    @Json(name = "net_due") val netDue: Double? = null,
    @Json(name = "rejected_tasks_count") val rejectedTasksCount: Int? = null,
    @Json(name = "dues_history") val duesHistory: List<EngineerDueEntryDto>? = null,
    val ratings: List<EngineerRatingDto>? = null
)

data class EngineerDueEntryDto(
    val id: Long = 0L,
    @Json(name = "request_id") val requestId: Long? = null,
    @Json(name = "service_type") val serviceType: String? = null,
    val description: String? = null,
    @Json(name = "gross_fee") val grossFee: Double? = null,
    @Json(name = "commission_amount") val commissionAmount: Double? = null,
    @Json(name = "net_due") val netDue: Double? = null,
    val status: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class EngineersPayloadDto(
    val engineers: List<EngineerDto>? = null,
    val items: List<EngineerDto>? = null
)

data class UpdateAvailabilityRequestDto(
    val action: String = "update_availability",
    val status: String
)

data class ServiceTaskDto(
    val id: Long = 0L,
    @Json(name = "request_number") val requestNumber: String? = null,
    @Json(name = "client_id") val clientId: Long? = null,
    @Json(name = "client_name") val clientName: String? = null,
    @Json(name = "client_phone") val clientPhone: String? = null,
    val phone: String? = null,
    val address: String? = null,
    val location: String? = null,
    @Json(name = "system_capacity") val systemCapacity: String? = null,
    @Json(name = "system_details") val systemDetails: String? = null,
    @Json(name = "roof_type") val roofType: String? = null,
    val priority: String? = null,
    @Json(name = "issue_title") val issueTitle: String? = null,
    @Json(name = "issue_type") val issueType: String? = null,
    @Json(name = "issue_description") val issueDescription: String? = null,
    val notes: String? = null,
    val description: String? = null,
    @Json(name = "fault_details") val faultDetails: String? = null,
    @Json(name = "engineer_id") val engineerId: Long? = null,
    @Json(name = "assigned_engineer_id") val assignedEngineerId: Long? = null,
    @Json(name = "preferred_engineer_id") val preferredEngineerId: Long? = null,
    @Json(name = "engineer_user_id") val engineerUserId: Long? = null,
    @Json(name = "engineer_name") val engineerName: String? = null,
    @Json(name = "assignment_mode") val assignmentMode: String? = null,
    @Json(name = "assignment_status") val assignmentStatus: String? = null,
    @Json(name = "auto_assign") val autoAssign: Boolean? = null,
    @Json(name = "auto_assigned") val autoAssigned: Boolean? = null,
    val image: String? = null,
    @Json(name = "image_url") val imageUrl: String? = null,
    @Json(name = "site_image") val siteImage: String? = null,
    @Json(name = "fault_image") val faultImage: String? = null,
    val status: String? = null,
    @Json(name = "engineer_notes") val engineerNotes: String? = null,
    @Json(name = "technical_report") val technicalReport: String? = null,
    @Json(name = "preferred_date") val preferredDate: String? = null,
    @Json(name = "requested_date") val requestedDate: String? = null,
    @Json(name = "created_at") val createdAt: String? = null,
    @Json(name = "updated_at") val updatedAt: String? = null,
    @Json(name = "reviewed_at") val reviewedAt: String? = null,
    @Json(name = "assigned_at") val assignedAt: String? = null,
    @Json(name = "accepted_at") val acceptedAt: String? = null,
    @Json(name = "started_at") val startedAt: String? = null,
    @Json(name = "in_progress_at") val inProgressAt: String? = null,
    @Json(name = "completed_at") val completedAt: String? = null,
    @Json(name = "resolved_at") val resolvedAt: String? = null,
    @Json(name = "status_history") val statusHistory: List<StatusHistoryEntryDto>? = null,
    val timeline: List<StatusHistoryEntryDto>? = null,
    @Json(name = "cancellation_status") val cancellationStatus: String? = null,
    @Json(name = "cancellation_reason") val cancellationReason: String? = null,
    @Json(name = "cancellation_admin_note") val cancellationAdminNote: String? = null,
    @Json(name = "cancellation_decision_note") val cancellationDecisionNote: String? = null,
    @Json(name = "cancellation_requested_at") val cancellationRequestedAt: String? = null,
    @Json(name = "cancellation_decided_at") val cancellationDecidedAt: String? = null,
    @Json(name = "is_rated") val isRated: Boolean? = null,
    @Json(name = "can_accept") val canAccept: Boolean? = null,
    @Json(name = "before_images") val beforeImages: List<String>? = null,
    @Json(name = "after_images") val afterImages: List<String>? = null,
    @Json(name = "execution_date") val executionDate: String? = null,
    @Json(name = "report_status") val reportStatus: String? = null,
    @Json(name = "report_submitted_at") val reportSubmittedAt: String? = null,
    @Json(name = "admin_approved_at") val adminApprovedAt: String? = null,
    @Json(name = "client_confirmed_at") val clientConfirmedAt: String? = null,
    @Json(name = "can_confirm_completion") val canConfirmCompletion: Boolean? = null,
    @Json(name = "requires_photos") val requiresPhotos: Boolean? = null,
    @Json(name = "engineer_fee") val engineerFee: Double? = null,
    @Json(name = "commission_deducted") val commissionDeducted: Double? = null,
    @Json(name = "net_due") val netDue: Double? = null,
    @Json(name = "rejection_reason") val rejectionReason: String? = null
)

data class ServiceTasksPayloadDto(
    val installations: List<ServiceTaskDto>? = null,
    val maintenance: List<ServiceTaskDto>? = null,
    val tasks: List<ServiceTaskDto>? = null,
    val requests: List<ServiceTaskDto>? = null,
    val items: List<ServiceTaskDto>? = null,
    val rows: List<ServiceTaskDto>? = null,
    val list: List<ServiceTaskDto>? = null
)

data class CreateInstallationRequestDto(
    val action: String = "create",
    @Json(name = "system_capacity") val systemCapacity: String,
    @Json(name = "roof_type") val roofType: String,
    val address: String,
    val phone: String,
    @Json(name = "preferred_date") val preferredDate: String? = null,
    val notes: String,
    @Json(name = "preferred_engineer_id") val preferredEngineerId: Long? = null,
    val description: String = notes,
    @Json(name = "requested_date") val requestedDate: String? = preferredDate,
    @Json(name = "engineer_id") val engineerId: Long? = preferredEngineerId,
    @Json(name = "auto_assign") val autoAssign: Boolean = (preferredEngineerId == null || preferredEngineerId <= 0L),
    @Json(name = "assignment_mode") val assignmentMode: String = if (preferredEngineerId != null && preferredEngineerId > 0L) "manual" else "auto"
)

data class UpdateInstallationRequestDto(
    val action: String = "update",
    val id: Long,
    @Json(name = "system_capacity") val systemCapacity: String,
    @Json(name = "roof_type") val roofType: String,
    val address: String,
    val phone: String,
    @Json(name = "preferred_date") val preferredDate: String? = null,
    val notes: String,
    @Json(name = "preferred_engineer_id") val preferredEngineerId: Long? = null,
    val description: String = notes,
    @Json(name = "requested_date") val requestedDate: String? = preferredDate,
    @Json(name = "engineer_id") val engineerId: Long? = preferredEngineerId,
    @Json(name = "auto_assign") val autoAssign: Boolean = (preferredEngineerId == null || preferredEngineerId <= 0L),
    @Json(name = "assignment_mode") val assignmentMode: String = if (preferredEngineerId != null && preferredEngineerId > 0L) "manual" else "auto"
)

data class CreateMaintenanceRequestDto(
    val action: String = "create",
    @Json(name = "issue_title") val issueTitle: String,
    @Json(name = "issue_description") val issueDescription: String,
    val address: String,
    val phone: String,
    val priority: String = "medium",
    @Json(name = "preferred_engineer_id") val preferredEngineerId: Long? = null,
    @Json(name = "engineer_id") val engineerId: Long? = preferredEngineerId,
    @Json(name = "auto_assign") val autoAssign: Boolean = (preferredEngineerId == null || preferredEngineerId <= 0L),
    @Json(name = "assignment_mode") val assignmentMode: String = if (preferredEngineerId != null && preferredEngineerId > 0L) "manual" else "auto",
    @Json(name = "preferred_date") val preferredDate: String? = null,
    @Json(name = "requested_date") val requestedDate: String? = preferredDate
)

data class UpdateMaintenanceRequestDto(
    val action: String = "update",
    val id: Long,
    @Json(name = "issue_title") val issueTitle: String,
    @Json(name = "issue_description") val issueDescription: String,
    val address: String,
    val phone: String,
    val priority: String = "medium",
    @Json(name = "preferred_engineer_id") val preferredEngineerId: Long? = null,
    @Json(name = "engineer_id") val engineerId: Long? = preferredEngineerId,
    @Json(name = "auto_assign") val autoAssign: Boolean = (preferredEngineerId == null || preferredEngineerId <= 0L),
    @Json(name = "assignment_mode") val assignmentMode: String = if (preferredEngineerId != null && preferredEngineerId > 0L) "manual" else "auto",
    @Json(name = "preferred_date") val preferredDate: String? = null,
    @Json(name = "requested_date") val requestedDate: String? = preferredDate
)

data class UpdateTaskStatusRequestDto(
    val action: String = PhpEndpointContract.ACTION_UPDATE_STATUS,
    val id: Long,
    val status: String,
    @Json(name = "engineer_notes") val engineerNotes: String = "",
    @Json(name = "cancellation_reason") val cancellationReason: String? = null,
    val reason: String? = null
)

data class RejectTaskRequestDto(
    val action: String = PhpEndpointContract.ACTION_REJECT_TASK,
    val id: Long,
    val reason: String = "",
    @Json(name = "rejection_reason") val rejectionReason: String = reason
)

data class ConfirmServiceCompletionRequestDto(
    val action: String = PhpEndpointContract.ACTION_CONFIRM_COMPLETION,
    val id: Long
)

data class SolarDesignApplianceDto(
    val name: String = "",
    val watts: Double = 0.0,
    val quantity: Int = 1,
    val hours: Double = 1.0
)

data class SaveSolarDesignRequestDto(
    val action: String = "save",
    @Json(name = "design_name") val designName: String,
    val title: String = designName,
    @Json(name = "total_load_watts") val totalLoadWatts: Double,
    @Json(name = "daily_consumption_kwh") val dailyConsumptionKwh: Double,
    @Json(name = "recommended_kw") val recommendedKw: Double,
    @Json(name = "panels_count") val panelsCount: Int,
    @Json(name = "panel_count") val panelCount: Int = panelsCount,
    @Json(name = "panel_watts") val panelWatts: Int,
    @Json(name = "battery_capacity_wh") val batteryCapacityWh: Double,
    @Json(name = "batteries_count") val batteriesCount: Int,
    @Json(name = "battery_count") val batteryCount: Int = batteriesCount,
    @Json(name = "inverter_size_kw") val inverterSizeKw: Double,
    @Json(name = "inverter_watts") val inverterWatts: Int,
    @Json(name = "estimated_cost") val estimatedCost: Double,
    val appliances: List<SolarDesignApplianceDto> = emptyList(),
    val notes: String,
    @Json(name = "assumptions_note") val assumptionsNote: String = notes
)

data class UpdateSolarDesignRequestDto(
    val action: String = PhpEndpointContract.ACTION_UPDATE,
    val id: Long,
    @Json(name = "design_name") val designName: String,
    val title: String = designName,
    @Json(name = "total_load_watts") val totalLoadWatts: Double,
    @Json(name = "daily_consumption_kwh") val dailyConsumptionKwh: Double,
    @Json(name = "recommended_kw") val recommendedKw: Double,
    @Json(name = "panels_count") val panelsCount: Int,
    @Json(name = "panel_count") val panelCount: Int = panelsCount,
    @Json(name = "panel_watts") val panelWatts: Int,
    @Json(name = "battery_capacity_wh") val batteryCapacityWh: Double,
    @Json(name = "batteries_count") val batteriesCount: Int,
    @Json(name = "battery_count") val batteryCount: Int = batteriesCount,
    @Json(name = "inverter_size_kw") val inverterSizeKw: Double,
    @Json(name = "inverter_watts") val inverterWatts: Int,
    @Json(name = "estimated_cost") val estimatedCost: Double,
    val appliances: List<SolarDesignApplianceDto> = emptyList(),
    val notes: String,
    @Json(name = "assumptions_note") val assumptionsNote: String = notes
)

data class SolarDesignDto(
    val id: Long = 0L,
    @Json(name = "design_name") val designName: String? = null,
    val title: String? = null,
    @Json(name = "total_load_watts") val totalLoadWatts: Double? = null,
    @Json(name = "daily_consumption_kwh") val dailyConsumptionKwh: Double? = null,
    @Json(name = "daily_kwh") val dailyKwh: Double? = null,
    @Json(name = "recommended_kw") val recommendedKw: Double? = null,
    @Json(name = "system_kwp") val systemKwp: Double? = null,
    @Json(name = "panels_count") val panelsCount: Int? = null,
    @Json(name = "panel_count") val panelCount: Int? = null,
    @Json(name = "panel_watts") val panelWatts: Int? = null,
    @Json(name = "battery_capacity_wh") val batteryCapacityWh: Double? = null,
    @Json(name = "batteries_count") val batteriesCount: Int? = null,
    @Json(name = "battery_count") val batteryCount: Int? = null,
    @Json(name = "inverter_size_kw") val inverterSizeKw: Double? = null,
    @Json(name = "inverter_watts") val inverterWatts: Int? = null,
    @Json(name = "estimated_cost") val estimatedCost: Double? = null,
    val appliances: List<SolarDesignApplianceDto>? = null,
    val notes: String? = null,
    @Json(name = "assumptions_note") val assumptionsNote: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class SolarDesignsPayloadDto(
    val designs: List<SolarDesignDto>? = null,
    @Json(name = "solar_designs") val solarDesigns: List<SolarDesignDto>? = null,
    val items: List<SolarDesignDto>? = null
)

data class EngineerRatingDto(
    val id: Long = 0L,
    @Json(name = "engineer_id") val engineerId: Long = 0L,
    @Json(name = "client_id") val clientId: Long? = null,
    @Json(name = "client_name") val clientName: String? = null,
    @Json(name = "request_id") val requestId: Long? = null,
    @Json(name = "service_id") val serviceId: Long? = null,
    @Json(name = "service_type") val serviceType: String? = null,
    val stars: Int = 5,
    val comment: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class RatingsPayloadDto(
    val ratings: List<EngineerRatingDto>? = null,
    val items: List<EngineerRatingDto>? = null,
    @Json(name = "average_rating") val averageRating: Double? = null,
    val count: Int? = null
)

data class SubmitRatingRequestDto(
    val action: String = "create",
    @Json(name = "engineer_id") val engineerId: Long,
    @Json(name = "request_id") val requestId: Long,
    @Json(name = "service_type") val serviceType: String,
    val stars: Int,
    val comment: String
)

data class SellerReviewDto(
    val id: Long = 0L,
    @Json(name = "seller_id") val sellerId: Long? = null,
    @Json(name = "order_id") val orderId: Long? = null,
    @Json(name = "client_id") val clientId: Long? = null,
    @Json(name = "user_id") val userId: Long? = null,
    @Json(name = "customer_name") val customerName: String? = null,
    @Json(name = "client_name") val clientName: String? = null,
    @Json(name = "user_name") val userName: String? = null,
    val stars: Int? = null,
    val rating: Int? = null,
    val comment: String? = null,
    val review: String? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class SellerRatingsPayloadDto(
    @Json(name = "seller_id") val sellerId: Long? = null,
    @Json(name = "seller_name") val sellerName: String? = null,
    @Json(name = "store_name") val storeName: String? = null,
    @Json(name = "rating_avg") val ratingAvg: Double? = null,
    @Json(name = "average_rating") val averageRating: Double? = null,
    @Json(name = "rating_count") val ratingCount: Int? = null,
    @Json(name = "ratings_count") val ratingsCount: Int? = null,
    val ratings: List<SellerReviewDto>? = null,
    val reviews: List<SellerReviewDto>? = null,
    val items: List<SellerReviewDto>? = null
)

data class SubmitSellerRatingRequestDto(
    val action: String = PhpEndpointContract.ACTION_RATE_SELLER,
    @Json(name = "seller_id") val sellerId: Long,
    @Json(name = "order_id") val orderId: Long,
    val stars: Int,
    val comment: String
)

data class SellerRatingSubmitResultDto(
    val id: Long? = null,
    @Json(name = "seller_id") val sellerId: Long? = null,
    @Json(name = "seller_name") val sellerName: String? = null,
    @Json(name = "order_id") val orderId: Long? = null,
    val stars: Int? = null,
    val comment: String? = null,
    @Json(name = "rating_avg") val ratingAvg: Double? = null,
    @Json(name = "average_rating") val averageRating: Double? = null,
    @Json(name = "rating_count") val ratingCount: Int? = null,
    @Json(name = "ratings_count") val ratingsCount: Int? = null
)

data class NotificationDto(
    val id: Long = 0L,
    val title: String? = null,
    val message: String? = null,
    val type: String? = null,
    @Json(name = "event_type") val eventType: String? = null,
    @Json(name = "reference_type") val referenceType: String? = null,
    @Json(name = "reference_id") val referenceId: Long? = null,
    @Json(name = "is_read") val isRead: Boolean? = null,
    @Json(name = "created_at") val createdAt: String? = null
)

data class NotificationsPayloadDto(
    val notifications: List<NotificationDto>? = null,
    val items: List<NotificationDto>? = null
)

data class MarkNotificationReadRequestDto(
    val action: String = "mark_read",
    val id: Long? = null
)

data class PlatformSettingsDto(
    @Json(name = "site_name") val siteName: String? = null,
    @Json(name = "site_email") val siteEmail: String? = null,
    @Json(name = "site_phone") val sitePhone: String? = null,
    @Json(name = "site_address") val siteAddress: String? = null,
    @Json(name = "require_engineer_approval") val requireEngineerApproval: Boolean? = null,
    @Json(name = "require_vendor_approval") val requireVendorApproval: Boolean? = null,
    @Json(name = "require_commercial_register") val requireCommercialRegister: Boolean? = null,
    val currency: String? = null,
    @Json(name = "logo_url") val logoUrl: String? = null,
    @Json(name = "background_url") val backgroundUrl: String? = null,
    @Json(name = "dashboard_bg_url") val dashboardBgUrl: String? = null,
    @Json(name = "footer_text") val footerText: String? = null
)

data class GenericActionRequestDto(
    val action: String,
    val id: Long? = null
)
