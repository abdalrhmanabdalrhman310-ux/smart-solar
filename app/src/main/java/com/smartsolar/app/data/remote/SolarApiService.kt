package com.smartsolar.app.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Query

/**
 * Retrofit service mapping the 11 PHP endpoints in solar-admin/api/:
 * auth.php, products.php, orders.php, settings.php, solar_designs.php,
 * engineers.php, installations.php, maintenance.php, ratings.php,
 * notifications.php, _bootstrap.php
 */
interface SolarApiService {

    // 1. _bootstrap.php & settings.php
    @GET(PhpEndpointContract.FILE_BOOTSTRAP)
    suspend fun pingBootstrap(): Response<ResponseBody>

    @GET(PhpEndpointContract.FILE_SETTINGS)
    suspend fun getSettings(): ApiBaseResponse<PlatformSettingsDto>

    // 2. auth.php (Official actions: login, register_customer, register_engineer, register_seller, me, update_profile, logout)
    @POST(PhpEndpointContract.FILE_AUTH)
    suspend fun login(
        @Body request: LoginRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_LOGIN
    ): ApiBaseResponse<AuthPayloadDto>

    @POST(PhpEndpointContract.FILE_AUTH)
    suspend fun registerCustomer(
        @Body request: RegisterCustomerRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REGISTER_CUSTOMER
    ): ApiBaseResponse<AuthPayloadDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_AUTH)
    suspend fun registerCustomerMultipart(
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REGISTER_CUSTOMER,
        @Part("action") action: RequestBody,
        @Part("name") name: RequestBody,
        @Part("email") email: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("city") city: RequestBody,
        @Part("address") address: RequestBody,
        @Part("password") password: RequestBody,
        @Part avatar: MultipartBody.Part?
    ): ApiBaseResponse<AuthPayloadDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_AUTH)
    suspend fun registerEngineerMultipart(
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REGISTER_ENGINEER,
        @Part("action") action: RequestBody,
        @Part("name") name: RequestBody,
        @Part("age") age: RequestBody,
        @Part("experience_years") experienceYears: RequestBody,
        @Part("email") email: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("qualification") qualification: RequestBody,
        @Part("specialization") specialization: RequestBody,
        @Part("city") city: RequestBody,
        @Part("status") status: RequestBody,
        @Part("bio") bio: RequestBody,
        @Part("previous_works") previousWorks: RequestBody,
        @Part("password") password: RequestBody,
        @Part avatar: MultipartBody.Part?,
        @Part portfolioImages: List<MultipartBody.Part>,
        @Part certificates: List<MultipartBody.Part>
    ): ApiBaseResponse<AuthPayloadDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_AUTH)
    suspend fun registerSellerMultipart(
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REGISTER_SELLER,
        @Part("action") action: RequestBody,
        @Part("name") name: RequestBody,
        @Part("store_name") storeName: RequestBody,
        @Part("business_type") businessType: RequestBody,
        @Part("commercial_register") commercialRegister: RequestBody,
        @Part("email") email: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("city") city: RequestBody,
        @Part("address") address: RequestBody,
        @Part("store_description") storeDescription: RequestBody,
        @Part("password") password: RequestBody,
        @Part avatar: MultipartBody.Part?,
        @Part storeImage: MultipartBody.Part?
    ): ApiBaseResponse<AuthPayloadDto>

    @GET(PhpEndpointContract.FILE_AUTH)
    suspend fun fetchMe(
        @Query("action") action: String = PhpEndpointContract.ACTION_ME
    ): ApiBaseResponse<AuthPayloadDto>

    @POST(PhpEndpointContract.FILE_AUTH)
    suspend fun updateProfile(
        @Body request: UpdateProfileRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_UPDATE_PROFILE
    ): ApiBaseResponse<AuthPayloadDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_AUTH)
    suspend fun updateProfileMultipart(
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_UPDATE_PROFILE,
        @Part("action") action: RequestBody,
        @Part("name") name: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("city") city: RequestBody,
        @Part("address") address: RequestBody,
        @Part avatar: MultipartBody.Part?
    ): ApiBaseResponse<AuthPayloadDto>

    @POST(PhpEndpointContract.FILE_AUTH)
    suspend fun logout(
        @Body request: GenericActionRequestDto = GenericActionRequestDto(PhpEndpointContract.ACTION_LOGOUT),
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_LOGOUT
    ): ApiBaseResponse<Any>

    // 3. products.php
    @GET(PhpEndpointContract.FILE_PRODUCTS)
    suspend fun getProducts(
        @Query("category") category: String? = null,
        @Query("q") q: String? = null,
        @Query("mine") mine: Int? = null
    ): ApiBaseResponse<ProductsPayloadDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_PRODUCTS)
    suspend fun saveVendorProductMultipart(
        @Query("action") actionQuery: String,
        @Part("action") action: RequestBody,
        @Part("id") id: RequestBody?,
        @Part("name") name: RequestBody,
        @Part("description") description: RequestBody,
        @Part("category") category: RequestBody,
        @Part("price") price: RequestBody,
        @Part("stock") stock: RequestBody,
        @Part("wattage") wattage: RequestBody? = null,
        @Part("warranty") warranty: RequestBody? = null,
        @Part("status") status: RequestBody? = null,
        @Part image: MultipartBody.Part?
    ): ApiBaseResponse<ProductDto>

    @POST(PhpEndpointContract.FILE_PRODUCTS)
    suspend fun deleteVendorProduct(
        @Body request: GenericActionRequestDto,
        @Query("action") actionQuery: String = "delete",
        @Query("id") idQuery: Long? = request.id
    ): ApiBaseResponse<Any>

    // 4. orders.php
    @GET(PhpEndpointContract.FILE_ORDERS)
    suspend fun getOrders(
        @Query("role") role: String? = null
    ): ApiBaseResponse<OrdersPayloadDto>

    @GET(PhpEndpointContract.FILE_ORDERS)
    suspend fun getOrderDetail(
        @Query("action") action: String = PhpEndpointContract.ACTION_DETAIL,
        @Query("id") id: Long
    ): ApiBaseResponse<OrderDto>

    @POST(PhpEndpointContract.FILE_ORDERS)
    suspend fun createOrder(
        @Body request: CreateOrderRequestDto,
        @Query("action") actionQuery: String = "create"
    ): ApiBaseResponse<OrderDto>

    @POST(PhpEndpointContract.FILE_ORDERS)
    suspend fun updateOrder(
        @Body request: UpdateOrderRequestDto,
        @Query("action") actionQuery: String = "update"
    ): ApiBaseResponse<OrderDto>

    @POST(PhpEndpointContract.FILE_ORDERS)
    suspend fun deleteOrder(
        @Body request: GenericActionRequestDto,
        @Query("action") actionQuery: String = "delete",
        @Query("id") idQuery: Long? = request.id
    ): ApiBaseResponse<Any>

    @POST(PhpEndpointContract.FILE_ORDERS)
    suspend fun updateOrderStatus(
        @Body request: UpdateTaskStatusRequestDto,
        @Query("action") actionQuery: String = request.action,
        @Query("id") idQuery: Long? = request.id
    ): ApiBaseResponse<OrderDto>

    @POST(PhpEndpointContract.FILE_ORDERS)
    suspend fun requestOrderCancellation(
        @Body request: CancellationRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REQUEST_CANCEL,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<OrderDto>

    @POST(PhpEndpointContract.FILE_ORDERS)
    suspend fun confirmOrderReceipt(
        @Body request: ConfirmOrderReceiptRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_CONFIRM_RECEIPT,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<OrderDto>

    // 5. solar_designs.php
    @GET(PhpEndpointContract.FILE_SOLAR_DESIGNS)
    suspend fun getSolarDesigns(): ApiBaseResponse<SolarDesignsPayloadDto>

    @POST(PhpEndpointContract.FILE_SOLAR_DESIGNS)
    suspend fun saveSolarDesign(
        @Body request: SaveSolarDesignRequestDto,
        @Query("action") actionQuery: String = "save"
    ): ApiBaseResponse<SolarDesignDto>

    @POST(PhpEndpointContract.FILE_SOLAR_DESIGNS)
    suspend fun updateSolarDesign(
        @Body request: UpdateSolarDesignRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_UPDATE,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<SolarDesignDto>

    @POST(PhpEndpointContract.FILE_SOLAR_DESIGNS)
    suspend fun deleteSolarDesign(
        @Body request: GenericActionRequestDto,
        @Query("action") actionQuery: String = "delete",
        @Query("id") idQuery: Long? = request.id
    ): ApiBaseResponse<Any>

    // 6. engineers.php
    @GET(PhpEndpointContract.FILE_ENGINEERS)
    suspend fun getEngineers(
        @Query("available") available: Int? = null
    ): ApiBaseResponse<EngineersPayloadDto>

    @POST(PhpEndpointContract.FILE_ENGINEERS)
    suspend fun updateEngineerAvailability(
        @Body request: UpdateAvailabilityRequestDto,
        @Query("action") actionQuery: String = "update_availability"
    ): ApiBaseResponse<EngineerDto>

    // 7. installations.php
    @GET(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun getInstallations(
        @Query("role") role: String? = null
    ): ApiBaseResponse<ServiceTasksPayloadDto>

    @GET(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun getInstallationDetail(
        @Query("action") action: String = PhpEndpointContract.ACTION_DETAIL,
        @Query("id") id: Long
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun createInstallation(
        @Body request: CreateInstallationRequestDto,
        @Query("action") actionQuery: String = "create"
    ): ApiBaseResponse<ServiceTaskDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun createInstallationMultipart(
        @Query("action") actionQuery: String = "create",
        @Part("action") action: RequestBody,
        @Part("address") address: RequestBody,
        @Part("system_capacity") systemCapacity: RequestBody,
        @Part("roof_type") roofType: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("preferred_date") preferredDate: RequestBody?,
        @Part("notes") notes: RequestBody,
        @Part("description") description: RequestBody,
        @Part("requested_date") requestedDate: RequestBody?,
        @Part("preferred_engineer_id") preferredEngineerId: RequestBody?,
        @Part("engineer_id") engineerId: RequestBody?,
        @Part("auto_assign") autoAssign: RequestBody,
        @Part("assignment_mode") assignmentMode: RequestBody,
        @Part image: MultipartBody.Part?
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun updateInstallation(
        @Body request: UpdateInstallationRequestDto,
        @Query("action") actionQuery: String = "update"
    ): ApiBaseResponse<ServiceTaskDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun updateInstallationMultipart(
        @Query("action") actionQuery: String = "update",
        @Part("action") action: RequestBody,
        @Part("id") id: RequestBody,
        @Part("address") address: RequestBody,
        @Part("system_capacity") systemCapacity: RequestBody,
        @Part("roof_type") roofType: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("preferred_date") preferredDate: RequestBody?,
        @Part("notes") notes: RequestBody,
        @Part("description") description: RequestBody,
        @Part("requested_date") requestedDate: RequestBody?,
        @Part("preferred_engineer_id") preferredEngineerId: RequestBody?,
        @Part("engineer_id") engineerId: RequestBody?,
        @Part("auto_assign") autoAssign: RequestBody,
        @Part("assignment_mode") assignmentMode: RequestBody,
        @Part image: MultipartBody.Part?
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun deleteInstallation(
        @Body request: GenericActionRequestDto,
        @Query("action") actionQuery: String = "delete",
        @Query("id") idQuery: Long? = request.id
    ): ApiBaseResponse<Any>

    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun requestInstallationCancellation(
        @Body request: CancellationRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REQUEST_CANCEL,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun updateInstallationTask(
        @Body request: UpdateTaskStatusRequestDto,
        @Query("action") actionQuery: String = request.action
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun rejectInstallationTask(
        @Body request: RejectTaskRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REJECT_TASK,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun confirmInstallationCompletion(
        @Body request: ConfirmServiceCompletionRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_CONFIRM_COMPLETION,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<ServiceTaskDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_INSTALLATIONS)
    suspend fun submitInstallationReportMultipart(
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_SUBMIT_REPORT,
        @Part("action") action: RequestBody,
        @Part("id") id: RequestBody,
        @Part("status") status: RequestBody,
        @Part("engineer_notes") engineerNotes: RequestBody,
        @Part("execution_date") executionDate: RequestBody?,
        @Part beforeImages: List<MultipartBody.Part>,
        @Part afterImages: List<MultipartBody.Part>
    ): ApiBaseResponse<ServiceTaskDto>

    // 8. maintenance.php
    @GET(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun getMaintenanceRequests(
        @Query("role") role: String? = null
    ): ApiBaseResponse<ServiceTasksPayloadDto>

    @GET(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun getMaintenanceDetail(
        @Query("action") action: String = PhpEndpointContract.ACTION_DETAIL,
        @Query("id") id: Long
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun createMaintenance(
        @Body request: CreateMaintenanceRequestDto,
        @Query("action") actionQuery: String = "create"
    ): ApiBaseResponse<ServiceTaskDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun createMaintenanceMultipart(
        @Query("action") actionQuery: String = "create",
        @Part("action") action: RequestBody,
        @Part("issue_title") issueTitle: RequestBody,
        @Part("issue_description") issueDescription: RequestBody,
        @Part("address") address: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("priority") priority: RequestBody,
        @Part("preferred_engineer_id") preferredEngineerId: RequestBody?,
        @Part("engineer_id") engineerId: RequestBody?,
        @Part("auto_assign") autoAssign: RequestBody,
        @Part("assignment_mode") assignmentMode: RequestBody,
        @Part image: MultipartBody.Part?,
        @Part("preferred_date") preferredDate: RequestBody? = null,
        @Part("requested_date") requestedDate: RequestBody? = null
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun updateMaintenance(
        @Body request: UpdateMaintenanceRequestDto,
        @Query("action") actionQuery: String = "update"
    ): ApiBaseResponse<ServiceTaskDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun updateMaintenanceMultipart(
        @Query("action") actionQuery: String = "update",
        @Part("action") action: RequestBody,
        @Part("id") id: RequestBody,
        @Part("issue_title") issueTitle: RequestBody,
        @Part("issue_description") issueDescription: RequestBody,
        @Part("address") address: RequestBody,
        @Part("phone") phone: RequestBody,
        @Part("priority") priority: RequestBody,
        @Part("preferred_engineer_id") preferredEngineerId: RequestBody?,
        @Part("engineer_id") engineerId: RequestBody?,
        @Part("auto_assign") autoAssign: RequestBody,
        @Part("assignment_mode") assignmentMode: RequestBody,
        @Part image: MultipartBody.Part?,
        @Part("preferred_date") preferredDate: RequestBody? = null,
        @Part("requested_date") requestedDate: RequestBody? = null
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun deleteMaintenance(
        @Body request: GenericActionRequestDto,
        @Query("action") actionQuery: String = "delete",
        @Query("id") idQuery: Long? = request.id
    ): ApiBaseResponse<Any>

    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun requestMaintenanceCancellation(
        @Body request: CancellationRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REQUEST_CANCEL,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun updateMaintenanceTask(
        @Body request: UpdateTaskStatusRequestDto,
        @Query("action") actionQuery: String = request.action
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun rejectMaintenanceTask(
        @Body request: RejectTaskRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_REJECT_TASK,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<ServiceTaskDto>

    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun confirmMaintenanceCompletion(
        @Body request: ConfirmServiceCompletionRequestDto,
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_CONFIRM_COMPLETION,
        @Query("id") idQuery: Long = request.id
    ): ApiBaseResponse<ServiceTaskDto>

    @Multipart
    @POST(PhpEndpointContract.FILE_MAINTENANCE)
    suspend fun submitMaintenanceReportMultipart(
        @Query("action") actionQuery: String = PhpEndpointContract.ACTION_SUBMIT_REPORT,
        @Part("action") action: RequestBody,
        @Part("id") id: RequestBody,
        @Part("status") status: RequestBody,
        @Part("engineer_notes") engineerNotes: RequestBody,
        @Part("execution_date") executionDate: RequestBody?,
        @Part beforeImages: List<MultipartBody.Part>,
        @Part afterImages: List<MultipartBody.Part>
    ): ApiBaseResponse<ServiceTaskDto>

    // 9. ratings.php (Engineer ratings POST)
    @POST(PhpEndpointContract.FILE_RATINGS)
    suspend fun submitRating(
        @Body request: SubmitRatingRequestDto,
        @Query("action") actionQuery: String = "create"
    ): ApiBaseResponse<EngineerRatingDto>

    // 9a. seller_ratings.php (Seller ratings GET/POST)
    @GET(PhpEndpointContract.FILE_SELLER_RATINGS)
    suspend fun getSellerRatings(
        @Query("seller_id") sellerId: Long
    ): ApiBaseResponse<SellerRatingsPayloadDto>

    @POST(PhpEndpointContract.FILE_SELLER_RATINGS)
    suspend fun submitSellerRating(
        @Body request: SubmitSellerRatingRequestDto,
        @Query("action") actionQuery: String = request.action
    ): ApiBaseResponse<SellerRatingSubmitResultDto>

    // 9b. product_ratings.php
    @GET(PhpEndpointContract.FILE_PRODUCT_RATINGS)
    suspend fun getProductRatings(
        @Query("product_id") productId: Long
    ): ApiBaseResponse<ProductRatingsPayloadDto>

    @POST(PhpEndpointContract.FILE_PRODUCT_RATINGS)
    suspend fun submitProductRating(
        @Body request: SubmitProductRatingRequestDto,
        @Query("action") actionQuery: String = "create"
    ): ApiBaseResponse<ProductRatingDto>

    // 10. notifications.php
    @GET(PhpEndpointContract.FILE_NOTIFICATIONS)
    suspend fun getNotifications(): ApiBaseResponse<NotificationsPayloadDto>

    @POST(PhpEndpointContract.FILE_NOTIFICATIONS)
    suspend fun markNotificationRead(
        @Body request: MarkNotificationReadRequestDto,
        @Query("action") actionQuery: String = request.action
    ): ApiBaseResponse<Any>

    @POST(PhpEndpointContract.FILE_NOTIFICATIONS)
    suspend fun deleteNotification(
        @Body request: GenericActionRequestDto,
        @Query("action") actionQuery: String = request.action,
        @Query("id") idQuery: Long? = request.id
    ): ApiBaseResponse<Any>
}
