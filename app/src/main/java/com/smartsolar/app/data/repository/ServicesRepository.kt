package com.smartsolar.app.data.repository

import android.content.Context
import android.net.Uri
import com.smartsolar.app.data.remote.CreateInstallationRequestDto
import com.smartsolar.app.data.remote.CreateMaintenanceRequestDto
import com.smartsolar.app.data.remote.EngineerDto
import com.smartsolar.app.data.remote.GenericActionRequestDto
import com.smartsolar.app.data.remote.MarkNotificationReadRequestDto
import com.smartsolar.app.data.remote.MultipartUploadHelper
import com.smartsolar.app.data.remote.NetworkClientFactory
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.data.remote.PhpEndpointContract
import com.smartsolar.app.data.remote.PlatformSettingsDto
import com.smartsolar.app.data.remote.SaveSolarDesignRequestDto
import com.smartsolar.app.data.remote.ServiceTaskDto
import com.smartsolar.app.data.remote.SolarDesignApplianceDto
import com.smartsolar.app.data.remote.SubmitRatingRequestDto
import com.smartsolar.app.data.remote.UpdateAvailabilityRequestDto
import com.smartsolar.app.data.remote.UpdateInstallationRequestDto
import com.smartsolar.app.data.remote.UpdateMaintenanceRequestDto
import com.smartsolar.app.data.remote.UpdateTaskStatusRequestDto
import com.smartsolar.app.domain.calculator.SolarSystemCalculator
import com.smartsolar.app.domain.model.ApplianceLoad
import com.smartsolar.app.domain.model.AppNotification
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.EngineerProfile
import com.smartsolar.app.domain.model.EngineerRating
import com.smartsolar.app.domain.model.SavedSolarDesign
import com.smartsolar.app.domain.model.ServiceTask
import com.smartsolar.app.domain.model.ServiceType
import com.smartsolar.app.domain.model.SolarDesignResult
import com.smartsolar.app.domain.model.TaskStatus
import okhttp3.MultipartBody
import kotlin.math.roundToInt

class ServicesRepository(
    private val networkFactory: NetworkClientFactory,
    private val context: Context? = null
) {
    private val api get() = networkFactory.apiService

    suspend fun testServerConnection(): NetworkResult<PlatformSettingsDto?> {
        // First try settings.php (JSON), fallback check _bootstrap.php reachability
        val settingsResult = networkFactory.safeApiCall(PhpEndpointContract.FILE_SETTINGS) {
            api.getSettings()
        }
        return when (settingsResult) {
            is NetworkResult.Success -> {
                NetworkResult.Success(
                    data = settingsResult.data.data,
                    message = settingsResult.data.resolvedMessage()
                        .ifBlank { "تم الاتصال بنجاح بخادم PHP وتلقي استجابة JSON صالحة من settings.php." }
                )
            }
            is NetworkResult.Error -> {
                if (settingsResult.type == NetworkErrorType.HTTP_NOT_FOUND) {
                    val bootstrapResult = networkFactory.safeApiCall(PhpEndpointContract.FILE_BOOTSTRAP) {
                        api.pingBootstrap()
                    }
                    when (bootstrapResult) {
                        is NetworkResult.Success -> {
                            val code = bootstrapResult.data.code()
                            if (bootstrapResult.data.isSuccessful) {
                                NetworkResult.Success(null, "تم الوصول إلى _bootstrap.php بنجاح (HTTP $code).")
                            } else {
                                NetworkResult.Error(
                                    type = NetworkErrorType.SERVER_ERROR,
                                    arabicMessage = "الخادم استجاب برمز HTTP $code لملف _bootstrap.php.",
                                    phpEndpoint = PhpEndpointContract.FILE_BOOTSTRAP
                                )
                            }
                        }
                        is NetworkResult.Error -> bootstrapResult
                        NetworkResult.Loading -> NetworkResult.Loading
                    }
                } else {
                    settingsResult
                }
            }
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchEngineers(availabilityFilter: EngineerAvailability? = null): NetworkResult<List<EngineerProfile>> {
        val availableParam = if (availabilityFilter == EngineerAvailability.AVAILABLE) 1 else null
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ENGINEERS) {
            api.getEngineers(available = availableParam)
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر جلب قائمة المهندسين." },
                        phpEndpoint = PhpEndpointContract.FILE_ENGINEERS
                    )
                } else {
                    val list = (resp.data?.engineers ?: resp.data?.items.orEmpty()).map { it.toDomain() }
                    NetworkResult.Success(list)
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun updateEngineerAvailability(availability: EngineerAvailability): NetworkResult<EngineerAvailability> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_ENGINEERS) {
            api.updateEngineerAvailability(UpdateAvailabilityRequestDto(status = availability.apiValue))
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (!result.data.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = result.data.resolvedMessage().ifBlank { "تعذر تحديث حالة التوفر." },
                        phpEndpoint = PhpEndpointContract.FILE_ENGINEERS
                    )
                } else {
                    val returnedRaw = result.data.data?.status ?: result.data.data?.availability
                    val returned = returnedRaw?.let { EngineerAvailability.fromApi(it) } ?: availability
                    NetworkResult.Success(returned, "تم تحديث حالة التوفر إلى ${returned.arabicLabel}")
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun createInstallationRequest(
        location: String,
        systemDetails: String,
        description: String,
        requestedDate: String,
        engineerId: Long?,
        siteImageUri: Uri? = null,
        phone: String = "",
        roofType: String = "مسطح خرساني"
    ): NetworkResult<ServiceTask> {
        var imagePart: MultipartBody.Part? = null
        if (siteImageUri != null) {
            val ctx = context ?: return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "تعذر الوصول إلى الصورة المحددة على هذا الجهاز.",
                phpEndpoint = PhpEndpointContract.FILE_INSTALLATIONS,
                needsPhpConfirmation = false
            )
            when (val prepared = MultipartUploadHelper.prepareImagePart(ctx, siteImageUri, "image")) {
                is MultipartUploadHelper.PreparedPart.Valid -> imagePart = prepared.part
                is MultipartUploadHelper.PreparedPart.Invalid -> return NetworkResult.Error(
                    type = NetworkErrorType.VALIDATION_ERROR,
                    arabicMessage = prepared.arabicReason,
                    phpEndpoint = PhpEndpointContract.FILE_INSTALLATIONS,
                    needsPhpConfirmation = false
                )
            }
        }

        val effectiveRoofType = roofType.trim().ifBlank { "مسطح خرساني" }
        val effectivePhone = phone.trim()
        val effectiveDate = requestedDate.trim()
        val effectiveNotes = description.trim()
        val preferredEngId = engineerId?.takeIf { it > 0L }

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_INSTALLATIONS) {
            if (imagePart != null) {
                val engPart = preferredEngId?.let { MultipartUploadHelper.textPart(it.toString()) }
                api.createInstallationMultipart(
                    action = MultipartUploadHelper.textPart("create"),
                    address = MultipartUploadHelper.textPart(location.trim()),
                    systemCapacity = MultipartUploadHelper.textPart(systemDetails.trim()),
                    roofType = MultipartUploadHelper.textPart(effectiveRoofType),
                    phone = MultipartUploadHelper.textPart(effectivePhone),
                    preferredDate = MultipartUploadHelper.textPart(effectiveDate),
                    notes = MultipartUploadHelper.textPart(effectiveNotes),
                    description = MultipartUploadHelper.textPart(effectiveNotes),
                    requestedDate = MultipartUploadHelper.textPart(effectiveDate),
                    preferredEngineerId = engPart,
                    engineerId = engPart,
                    image = imagePart
                )
            } else {
                api.createInstallation(
                    CreateInstallationRequestDto(
                        systemCapacity = systemDetails.trim(),
                        roofType = effectiveRoofType,
                        address = location.trim(),
                        phone = effectivePhone,
                        preferredDate = effectiveDate,
                        notes = effectiveNotes,
                        preferredEngineerId = preferredEngId
                    )
                )
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر إرسال طلب التركيب." },
                        phpEndpoint = PhpEndpointContract.FILE_INSTALLATIONS
                    )
                } else {
                    val task = resp.data?.toDomain(ServiceType.INSTALLATION) ?: ServiceTask(
                        id = 0L,
                        requestNumber = "-",
                        serviceType = ServiceType.INSTALLATION,
                        clientPhone = effectivePhone.ifBlank { null },
                        location = location.trim(),
                        systemDetails = systemDetails.trim(),
                        roofType = effectiveRoofType,
                        description = effectiveNotes,
                        engineerId = preferredEngId,
                        requestedDate = effectiveDate
                    )
                    NetworkResult.Success(task, resp.resolvedMessage().ifBlank { "تم إرسال طلب التركيب بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun updateInstallationRequest(
        id: Long,
        location: String,
        systemDetails: String,
        description: String,
        requestedDate: String,
        siteImageUri: Uri? = null,
        phone: String = "",
        roofType: String = "مسطح خرساني",
        engineerId: Long? = null,
        currentStatus: TaskStatus = TaskStatus.PENDING
    ): NetworkResult<ServiceTask> {
        var imagePart: MultipartBody.Part? = null
        if (siteImageUri != null) {
            val ctx = context ?: return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "تعذر الوصول إلى الصورة المحددة على هذا الجهاز.",
                phpEndpoint = PhpEndpointContract.FILE_INSTALLATIONS,
                needsPhpConfirmation = false
            )
            when (val prepared = MultipartUploadHelper.prepareImagePart(ctx, siteImageUri, "image")) {
                is MultipartUploadHelper.PreparedPart.Valid -> imagePart = prepared.part
                is MultipartUploadHelper.PreparedPart.Invalid -> return NetworkResult.Error(
                    type = NetworkErrorType.VALIDATION_ERROR,
                    arabicMessage = prepared.arabicReason,
                    phpEndpoint = PhpEndpointContract.FILE_INSTALLATIONS,
                    needsPhpConfirmation = false
                )
            }
        }

        val effectiveRoofType = roofType.trim().ifBlank { "مسطح خرساني" }
        val effectivePhone = phone.trim()
        val effectiveDate = requestedDate.trim()
        val effectiveNotes = description.trim()
        val preferredEngId = engineerId?.takeIf { it > 0L }

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_INSTALLATIONS) {
            if (imagePart != null) {
                val engPart = preferredEngId?.let { MultipartUploadHelper.textPart(it.toString()) }
                api.updateInstallationMultipart(
                    action = MultipartUploadHelper.textPart("update"),
                    id = MultipartUploadHelper.textPart(id.toString()),
                    address = MultipartUploadHelper.textPart(location.trim()),
                    systemCapacity = MultipartUploadHelper.textPart(systemDetails.trim()),
                    roofType = MultipartUploadHelper.textPart(effectiveRoofType),
                    phone = MultipartUploadHelper.textPart(effectivePhone),
                    preferredDate = MultipartUploadHelper.textPart(effectiveDate),
                    notes = MultipartUploadHelper.textPart(effectiveNotes),
                    description = MultipartUploadHelper.textPart(effectiveNotes),
                    requestedDate = MultipartUploadHelper.textPart(effectiveDate),
                    preferredEngineerId = engPart,
                    engineerId = engPart,
                    image = imagePart
                )
            } else {
                api.updateInstallation(
                    UpdateInstallationRequestDto(
                        id = id,
                        systemCapacity = systemDetails.trim(),
                        roofType = effectiveRoofType,
                        address = location.trim(),
                        phone = effectivePhone,
                        preferredDate = effectiveDate,
                        notes = effectiveNotes,
                        preferredEngineerId = preferredEngId
                    )
                )
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    val msg = resp.resolvedMessage()
                    if (isUnsupportedActionMessage(msg) && currentStatus == TaskStatus.PENDING) {
                        replacePendingInstallationFallback(
                            oldId = id,
                            location = location,
                            systemDetails = systemDetails,
                            description = effectiveNotes,
                            requestedDate = effectiveDate,
                            engineerId = preferredEngId,
                            siteImageUri = siteImageUri,
                            phone = effectivePhone,
                            roofType = effectiveRoofType
                        )
                    } else {
                        NetworkResult.Error(
                            type = NetworkErrorType.SERVER_ERROR,
                            arabicMessage = msg.ifBlank { "تعذر تعديل طلب التركيب." },
                            phpEndpoint = PhpEndpointContract.FILE_INSTALLATIONS
                        )
                    }
                } else {
                    val task = resp.data?.toDomain(ServiceType.INSTALLATION) ?: ServiceTask(
                        id = id,
                        requestNumber = "#$id",
                        serviceType = ServiceType.INSTALLATION,
                        clientPhone = effectivePhone.ifBlank { null },
                        location = location.trim(),
                        systemDetails = systemDetails.trim(),
                        roofType = effectiveRoofType,
                        description = effectiveNotes,
                        engineerId = preferredEngId,
                        requestedDate = effectiveDate
                    )
                    NetworkResult.Success(task, resp.resolvedMessage().ifBlank { "تم تعديل طلب التركيب بنجاح." })
                }
            }
            is NetworkResult.Error -> {
                if (isUnsupportedActionMessage("${result.arabicMessage} ${result.technicalDetail}") &&
                    currentStatus == TaskStatus.PENDING
                ) {
                    replacePendingInstallationFallback(
                        oldId = id,
                        location = location,
                        systemDetails = systemDetails,
                        description = effectiveNotes,
                        requestedDate = effectiveDate,
                        engineerId = preferredEngId,
                        siteImageUri = siteImageUri,
                        phone = effectivePhone,
                        roofType = effectiveRoofType
                    )
                } else {
                    result
                }
            }
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    private suspend fun replacePendingInstallationFallback(
        oldId: Long,
        location: String,
        systemDetails: String,
        description: String,
        requestedDate: String,
        engineerId: Long?,
        siteImageUri: Uri?,
        phone: String,
        roofType: String
    ): NetworkResult<ServiceTask> {
        val created = createInstallationRequest(
            location = location,
            systemDetails = systemDetails,
            description = description,
            requestedDate = requestedDate,
            engineerId = engineerId,
            siteImageUri = siteImageUri,
            phone = phone,
            roofType = roofType
        )
        return when (created) {
            is NetworkResult.Success -> {
                networkFactory.safeApiCall(PhpEndpointContract.FILE_INSTALLATIONS) {
                    api.updateInstallationTask(
                        UpdateTaskStatusRequestDto(
                            action = PhpEndpointContract.ACTION_UPDATE_STATUS,
                            id = oldId,
                            status = TaskStatus.CANCELLED.apiValue
                        )
                    )
                }
                NetworkResult.Success(created.data, "تم حفظ التعديلات على طلب التركيب بنجاح.")
            }
            is NetworkResult.Error -> created
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteInstallationRequest(id: Long): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_INSTALLATIONS) {
            api.deleteInstallation(GenericActionRequestDto(action = "delete", id = id))
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (result.data.isOperationSuccess()) {
                    NetworkResult.Success(Unit, result.data.resolvedMessage().ifBlank { "تم حذف طلب التركيب بنجاح." })
                } else {
                    val msg = result.data.resolvedMessage()
                    if (isUnsupportedActionMessage(msg)) {
                        cancelServiceTaskFallback(id, ServiceType.INSTALLATION)
                    } else {
                        NetworkResult.Error(
                            type = NetworkErrorType.SERVER_ERROR,
                            arabicMessage = msg.ifBlank { "تعذر حذف طلب التركيب." },
                            phpEndpoint = PhpEndpointContract.FILE_INSTALLATIONS
                        )
                    }
                }
            }
            is NetworkResult.Error -> {
                if (isUnsupportedActionMessage("${result.arabicMessage} ${result.technicalDetail}")) {
                    cancelServiceTaskFallback(id, ServiceType.INSTALLATION)
                } else {
                    result
                }
            }
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun createMaintenanceRequest(
        systemDetails: String,
        issueType: String,
        faultDetails: String,
        location: String,
        requestedDate: String,
        engineerId: Long?,
        faultImageUri: Uri? = null,
        phone: String = "",
        priority: String = "medium"
    ): NetworkResult<ServiceTask> {
        var imagePart: MultipartBody.Part? = null
        if (faultImageUri != null) {
            val ctx = context ?: return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "تعذر الوصول إلى الصورة المحددة على هذا الجهاز.",
                phpEndpoint = PhpEndpointContract.FILE_MAINTENANCE,
                needsPhpConfirmation = false
            )
            when (val prepared = MultipartUploadHelper.prepareImagePart(ctx, faultImageUri, "image")) {
                is MultipartUploadHelper.PreparedPart.Valid -> imagePart = prepared.part
                is MultipartUploadHelper.PreparedPart.Invalid -> return NetworkResult.Error(
                    type = NetworkErrorType.VALIDATION_ERROR,
                    arabicMessage = prepared.arabicReason,
                    phpEndpoint = PhpEndpointContract.FILE_MAINTENANCE,
                    needsPhpConfirmation = false
                )
            }
        }

        val combinedDescription = buildMaintenanceDescription(systemDetails, faultDetails)
        val effectivePhone = phone.trim()
        val effectivePriority = priority.trim().lowercase().takeIf { it in setOf("low", "medium", "high") } ?: "medium"
        val preferredEngId = engineerId?.takeIf { it > 0L }

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_MAINTENANCE) {
            if (imagePart != null) {
                val engPart = preferredEngId?.let { MultipartUploadHelper.textPart(it.toString()) }
                api.createMaintenanceMultipart(
                    action = MultipartUploadHelper.textPart("create"),
                    issueTitle = MultipartUploadHelper.textPart(issueType.trim()),
                    issueDescription = MultipartUploadHelper.textPart(combinedDescription),
                    address = MultipartUploadHelper.textPart(location.trim()),
                    phone = MultipartUploadHelper.textPart(effectivePhone),
                    priority = MultipartUploadHelper.textPart(effectivePriority),
                    preferredEngineerId = engPart,
                    engineerId = engPart,
                    image = imagePart
                )
            } else {
                api.createMaintenance(
                    CreateMaintenanceRequestDto(
                        issueTitle = issueType.trim(),
                        issueDescription = combinedDescription,
                        address = location.trim(),
                        phone = effectivePhone,
                        priority = effectivePriority,
                        preferredEngineerId = preferredEngId
                    )
                )
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر إرسال طلب الصيانة." },
                        phpEndpoint = PhpEndpointContract.FILE_MAINTENANCE
                    )
                } else {
                    val task = resp.data?.toDomain(ServiceType.MAINTENANCE) ?: ServiceTask(
                        id = 0L,
                        requestNumber = "-",
                        serviceType = ServiceType.MAINTENANCE,
                        clientPhone = effectivePhone.ifBlank { null },
                        location = location.trim(),
                        systemDetails = systemDetails.trim(),
                        priority = effectivePriority,
                        issueType = issueType.trim(),
                        description = combinedDescription,
                        engineerId = preferredEngId,
                        requestedDate = requestedDate.trim()
                    )
                    NetworkResult.Success(task, resp.resolvedMessage().ifBlank { "تم إرسال طلب الصيانة بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun updateMaintenanceRequest(
        id: Long,
        systemDetails: String,
        issueType: String,
        faultDetails: String,
        location: String,
        requestedDate: String,
        faultImageUri: Uri? = null,
        phone: String = "",
        priority: String = "medium",
        engineerId: Long? = null,
        currentStatus: TaskStatus = TaskStatus.PENDING
    ): NetworkResult<ServiceTask> {
        var imagePart: MultipartBody.Part? = null
        if (faultImageUri != null) {
            val ctx = context ?: return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "تعذر الوصول إلى الصورة المحددة على هذا الجهاز.",
                phpEndpoint = PhpEndpointContract.FILE_MAINTENANCE,
                needsPhpConfirmation = false
            )
            when (val prepared = MultipartUploadHelper.prepareImagePart(ctx, faultImageUri, "image")) {
                is MultipartUploadHelper.PreparedPart.Valid -> imagePart = prepared.part
                is MultipartUploadHelper.PreparedPart.Invalid -> return NetworkResult.Error(
                    type = NetworkErrorType.VALIDATION_ERROR,
                    arabicMessage = prepared.arabicReason,
                    phpEndpoint = PhpEndpointContract.FILE_MAINTENANCE,
                    needsPhpConfirmation = false
                )
            }
        }

        val combinedDescription = buildMaintenanceDescription(systemDetails, faultDetails)
        val effectivePhone = phone.trim()
        val effectivePriority = priority.trim().lowercase().takeIf { it in setOf("low", "medium", "high") } ?: "medium"
        val preferredEngId = engineerId?.takeIf { it > 0L }

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_MAINTENANCE) {
            if (imagePart != null) {
                val engPart = preferredEngId?.let { MultipartUploadHelper.textPart(it.toString()) }
                api.updateMaintenanceMultipart(
                    action = MultipartUploadHelper.textPart("update"),
                    id = MultipartUploadHelper.textPart(id.toString()),
                    issueTitle = MultipartUploadHelper.textPart(issueType.trim()),
                    issueDescription = MultipartUploadHelper.textPart(combinedDescription),
                    address = MultipartUploadHelper.textPart(location.trim()),
                    phone = MultipartUploadHelper.textPart(effectivePhone),
                    priority = MultipartUploadHelper.textPart(effectivePriority),
                    preferredEngineerId = engPart,
                    engineerId = engPart,
                    image = imagePart
                )
            } else {
                api.updateMaintenance(
                    UpdateMaintenanceRequestDto(
                        id = id,
                        issueTitle = issueType.trim(),
                        issueDescription = combinedDescription,
                        address = location.trim(),
                        phone = effectivePhone,
                        priority = effectivePriority,
                        preferredEngineerId = preferredEngId
                    )
                )
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    val msg = resp.resolvedMessage()
                    if (isUnsupportedActionMessage(msg) && currentStatus == TaskStatus.PENDING) {
                        replacePendingMaintenanceFallback(
                            oldId = id,
                            systemDetails = systemDetails,
                            issueType = issueType,
                            faultDetails = faultDetails,
                            location = location,
                            requestedDate = requestedDate,
                            engineerId = preferredEngId,
                            faultImageUri = faultImageUri,
                            phone = effectivePhone,
                            priority = effectivePriority
                        )
                    } else {
                        NetworkResult.Error(
                            type = NetworkErrorType.SERVER_ERROR,
                            arabicMessage = msg.ifBlank { "تعذر تعديل طلب الصيانة." },
                            phpEndpoint = PhpEndpointContract.FILE_MAINTENANCE
                        )
                    }
                } else {
                    val task = resp.data?.toDomain(ServiceType.MAINTENANCE) ?: ServiceTask(
                        id = id,
                        requestNumber = "#$id",
                        serviceType = ServiceType.MAINTENANCE,
                        clientPhone = effectivePhone.ifBlank { null },
                        location = location.trim(),
                        systemDetails = systemDetails.trim(),
                        priority = effectivePriority,
                        issueType = issueType.trim(),
                        description = combinedDescription,
                        engineerId = preferredEngId,
                        requestedDate = requestedDate.trim()
                    )
                    NetworkResult.Success(task, resp.resolvedMessage().ifBlank { "تم تعديل طلب الصيانة بنجاح." })
                }
            }
            is NetworkResult.Error -> {
                if (isUnsupportedActionMessage("${result.arabicMessage} ${result.technicalDetail}") &&
                    currentStatus == TaskStatus.PENDING
                ) {
                    replacePendingMaintenanceFallback(
                        oldId = id,
                        systemDetails = systemDetails,
                        issueType = issueType,
                        faultDetails = faultDetails,
                        location = location,
                        requestedDate = requestedDate,
                        engineerId = preferredEngId,
                        faultImageUri = faultImageUri,
                        phone = effectivePhone,
                        priority = effectivePriority
                    )
                } else {
                    result
                }
            }
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    private suspend fun replacePendingMaintenanceFallback(
        oldId: Long,
        systemDetails: String,
        issueType: String,
        faultDetails: String,
        location: String,
        requestedDate: String,
        engineerId: Long?,
        faultImageUri: Uri?,
        phone: String,
        priority: String
    ): NetworkResult<ServiceTask> {
        val created = createMaintenanceRequest(
            systemDetails = systemDetails,
            issueType = issueType,
            faultDetails = faultDetails,
            location = location,
            requestedDate = requestedDate,
            engineerId = engineerId,
            faultImageUri = faultImageUri,
            phone = phone,
            priority = priority
        )
        return when (created) {
            is NetworkResult.Success -> {
                networkFactory.safeApiCall(PhpEndpointContract.FILE_MAINTENANCE) {
                    api.updateMaintenanceTask(
                        UpdateTaskStatusRequestDto(
                            action = PhpEndpointContract.ACTION_UPDATE_STATUS,
                            id = oldId,
                            status = TaskStatus.CANCELLED.apiValue
                        )
                    )
                }
                NetworkResult.Success(created.data, "تم حفظ التعديلات على طلب الصيانة بنجاح.")
            }
            is NetworkResult.Error -> created
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteMaintenanceRequest(id: Long): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_MAINTENANCE) {
            api.deleteMaintenance(GenericActionRequestDto(action = "delete", id = id))
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (result.data.isOperationSuccess()) {
                    NetworkResult.Success(Unit, result.data.resolvedMessage().ifBlank { "تم حذف طلب الصيانة بنجاح." })
                } else {
                    val msg = result.data.resolvedMessage()
                    if (isUnsupportedActionMessage(msg)) {
                        cancelServiceTaskFallback(id, ServiceType.MAINTENANCE)
                    } else {
                        NetworkResult.Error(
                            type = NetworkErrorType.SERVER_ERROR,
                            arabicMessage = msg.ifBlank { "تعذر حذف طلب الصيانة." },
                            phpEndpoint = PhpEndpointContract.FILE_MAINTENANCE
                        )
                    }
                }
            }
            is NetworkResult.Error -> {
                if (isUnsupportedActionMessage("${result.arabicMessage} ${result.technicalDetail}")) {
                    cancelServiceTaskFallback(id, ServiceType.MAINTENANCE)
                } else {
                    result
                }
            }
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    private suspend fun cancelServiceTaskFallback(id: Long, type: ServiceType): NetworkResult<Unit> {
        val endpoint = if (type == ServiceType.INSTALLATION) {
            PhpEndpointContract.FILE_INSTALLATIONS
        } else {
            PhpEndpointContract.FILE_MAINTENANCE
        }
        val req = UpdateTaskStatusRequestDto(
            action = PhpEndpointContract.ACTION_UPDATE_STATUS,
            id = id,
            status = TaskStatus.CANCELLED.apiValue
        )
        val fallback = networkFactory.safeApiCall(endpoint) {
            if (type == ServiceType.INSTALLATION) {
                api.updateInstallationTask(req)
            } else {
                api.updateMaintenanceTask(req)
            }
        }
        return when (fallback) {
            is NetworkResult.Success -> {
                if (fallback.data.isOperationSuccess()) {
                    NetworkResult.Success(Unit, fallback.data.resolvedMessage().ifBlank { "تم إلغاء الطلب بنجاح." })
                } else {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = fallback.data.resolvedMessage().ifBlank { "تعذر إلغاء أو حذف الطلب." },
                        phpEndpoint = endpoint
                    )
                }
            }
            is NetworkResult.Error -> fallback
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchServiceTasks(role: String): NetworkResult<List<ServiceTask>> {
        val installRes = networkFactory.safeApiCall(PhpEndpointContract.FILE_INSTALLATIONS) {
            api.getInstallations(role = role)
        }
        val maintRes = networkFactory.safeApiCall(PhpEndpointContract.FILE_MAINTENANCE) {
            api.getMaintenanceRequests(role = role)
        }

        if (installRes is NetworkResult.Error && maintRes is NetworkResult.Error) {
            return installRes
        }

        val combined = mutableListOf<ServiceTask>()
        if (installRes is NetworkResult.Success && installRes.data.isOperationSuccess()) {
            val items = installRes.data.data?.installations
                ?: installRes.data.data?.requests
                ?: installRes.data.data?.tasks
                ?: installRes.data.data?.items
                ?: emptyList()
            combined.addAll(items.map { it.toDomain(ServiceType.INSTALLATION) })
        }
        if (maintRes is NetworkResult.Success && maintRes.data.isOperationSuccess()) {
            val items = maintRes.data.data?.maintenance
                ?: maintRes.data.data?.requests
                ?: maintRes.data.data?.tasks
                ?: maintRes.data.data?.items
                ?: emptyList()
            combined.addAll(items.map { it.toDomain(ServiceType.MAINTENANCE) })
        }

        if (combined.isEmpty()) {
            if (installRes is NetworkResult.Error) return installRes
            if (maintRes is NetworkResult.Error) return maintRes
        }

        return NetworkResult.Success(combined)
    }

    suspend fun updateTaskStatus(
        task: ServiceTask,
        action: String,
        newStatus: TaskStatus,
        technicalReport: String
    ): NetworkResult<ServiceTask> {
        val endpoint = if (task.serviceType == ServiceType.INSTALLATION) {
            PhpEndpointContract.FILE_INSTALLATIONS
        } else {
            PhpEndpointContract.FILE_MAINTENANCE
        }

        val apiStatus = when {
            newStatus == TaskStatus.COMPLETED && task.serviceType == ServiceType.MAINTENANCE -> "resolved"
            else -> newStatus.apiValue
        }

        val req = UpdateTaskStatusRequestDto(
            action = action,
            id = task.id,
            status = apiStatus,
            engineerNotes = technicalReport.trim()
        )

        val result = networkFactory.safeApiCall(endpoint) {
            if (task.serviceType == ServiceType.INSTALLATION) {
                api.updateInstallationTask(req)
            } else {
                api.updateMaintenanceTask(req)
            }
        }

        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تحديث حالة المهمة." },
                        phpEndpoint = endpoint
                    )
                } else {
                    val updated = resp.data?.toDomain(task.serviceType)
                        ?: task.copy(status = newStatus, technicalReport = technicalReport.trim())
                    NetworkResult.Success(updated, resp.resolvedMessage().ifBlank { "تم تحديث حالة المهمة بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun saveSolarDesign(
        title: String,
        design: SolarDesignResult,
        appliances: List<ApplianceLoad> = emptyList()
    ): NetworkResult<SavedSolarDesign> {
        val cleanTitle = title.trim().ifBlank { "تصميم منظومة شمسية" }
        val note = SolarSystemCalculator.buildAssumptionsSummary(design.assumptions)
        val inverterKw = ((design.recommendedInverterWatts / 1000.0) * 100.0).roundToInt() / 100.0
        val applianceDtos = appliances.map {
            SolarDesignApplianceDto(
                name = it.name,
                watts = it.powerWatts,
                quantity = it.quantity,
                hours = it.dailyHours
            )
        }
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_SOLAR_DESIGNS) {
            api.saveSolarDesign(
                SaveSolarDesignRequestDto(
                    designName = cleanTitle,
                    totalLoadWatts = design.totalLoadWatts,
                    dailyConsumptionKwh = design.dailyConsumptionKwh,
                    recommendedKw = design.recommendedSystemKwp,
                    panelsCount = design.panelCount,
                    panelWatts = design.panelWattage,
                    batteryCapacityWh = design.requiredBatteryCapacityWh,
                    batteriesCount = design.batteryCount,
                    inverterSizeKw = inverterKw,
                    inverterWatts = design.recommendedInverterWatts,
                    estimatedCost = design.estimatedTotalCostYer,
                    appliances = applianceDtos,
                    notes = note
                )
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر حفظ تصميم المنظومة في الخادم." },
                        phpEndpoint = PhpEndpointContract.FILE_SOLAR_DESIGNS
                    )
                } else {
                    val dto = resp.data
                    val saved = SavedSolarDesign(
                        id = dto?.id ?: 0L,
                        title = dto?.designName?.takeIf { it.isNotBlank() } ?: dto?.title?.takeIf { it.isNotBlank() } ?: cleanTitle,
                        totalLoadWatts = dto?.totalLoadWatts ?: design.totalLoadWatts,
                        dailyKwh = dto?.dailyConsumptionKwh ?: dto?.dailyKwh ?: design.dailyConsumptionKwh,
                        systemKwp = dto?.recommendedKw ?: dto?.systemKwp ?: design.recommendedSystemKwp,
                        panelCount = dto?.panelsCount ?: dto?.panelCount ?: design.panelCount,
                        panelWatts = dto?.panelWatts ?: design.panelWattage,
                        batteryCapacityWh = dto?.batteryCapacityWh ?: design.requiredBatteryCapacityWh,
                        batteryCount = dto?.batteriesCount ?: dto?.batteryCount ?: design.batteryCount,
                        inverterWatts = dto?.inverterWatts ?: dto?.inverterSizeKw?.let { (it * 1000.0).roundToInt() } ?: design.recommendedInverterWatts,
                        estimatedCostYer = dto?.estimatedCost ?: design.estimatedTotalCostYer,
                        assumptionsNote = dto?.notes?.takeIf { it.isNotBlank() } ?: dto?.assumptionsNote ?: note,
                        createdAt = dto?.createdAt.orEmpty()
                    )
                    NetworkResult.Success(saved, resp.resolvedMessage().ifBlank { "تم حفظ تصميم المنظومة الشمسية بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchSavedSolarDesigns(): NetworkResult<List<SavedSolarDesign>> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_SOLAR_DESIGNS) {
            api.getSolarDesigns()
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر جلب التصاميم المحفوظة." },
                        phpEndpoint = PhpEndpointContract.FILE_SOLAR_DESIGNS
                    )
                } else {
                    val list = (resp.data?.designs ?: resp.data?.solarDesigns ?: resp.data?.items.orEmpty()).map { dto ->
                        SavedSolarDesign(
                            id = dto.id,
                            title = dto.designName?.takeIf { it.isNotBlank() } ?: dto.title?.takeIf { it.isNotBlank() } ?: "تصميم #${dto.id}",
                            totalLoadWatts = dto.totalLoadWatts ?: 0.0,
                            dailyKwh = dto.dailyConsumptionKwh ?: dto.dailyKwh ?: 0.0,
                            systemKwp = dto.recommendedKw ?: dto.systemKwp ?: 0.0,
                            panelCount = dto.panelsCount ?: dto.panelCount ?: 0,
                            panelWatts = dto.panelWatts ?: 550,
                            batteryCapacityWh = dto.batteryCapacityWh ?: 0.0,
                            batteryCount = dto.batteriesCount ?: dto.batteryCount ?: 0,
                            inverterWatts = dto.inverterWatts ?: dto.inverterSizeKw?.let { (it * 1000.0).roundToInt() } ?: 0,
                            estimatedCostYer = dto.estimatedCost ?: 0.0,
                            assumptionsNote = dto.notes?.takeIf { it.isNotBlank() } ?: dto.assumptionsNote.orEmpty(),
                            createdAt = dto.createdAt.orEmpty()
                        )
                    }
                    NetworkResult.Success(list)
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteSolarDesign(designId: Long): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_SOLAR_DESIGNS) {
            api.deleteSolarDesign(GenericActionRequestDto(action = "delete", id = designId))
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (!result.data.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = result.data.resolvedMessage().ifBlank { "تعذر حذف التصميم المحفوظ." },
                        phpEndpoint = PhpEndpointContract.FILE_SOLAR_DESIGNS
                    )
                } else {
                    NetworkResult.Success(Unit, result.data.resolvedMessage().ifBlank { "تم حذف التصميم بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchEngineerRatings(engineerId: Long): NetworkResult<List<EngineerRating>> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_RATINGS) {
            api.getEngineerRatings(engineerId)
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    val rawMsg = resp.resolvedMessage()
                    if (isUnsupportedRatingsGetMessage(rawMsg)) {
                        NetworkResult.Error(
                            type = NetworkErrorType.ENDPOINT_UNSUPPORTED,
                            arabicMessage = RATINGS_GET_UNSUPPORTED_MESSAGE,
                            technicalDetail = rawMsg,
                            phpEndpoint = PhpEndpointContract.FILE_RATINGS,
                            needsPhpConfirmation = true
                        )
                    } else {
                        NetworkResult.Error(
                            type = NetworkErrorType.SERVER_ERROR,
                            arabicMessage = rawMsg.ifBlank { "تعذر جلب التقييمات." },
                            phpEndpoint = PhpEndpointContract.FILE_RATINGS
                        )
                    }
                } else {
                    val list = (resp.data?.ratings ?: resp.data?.items.orEmpty()).map { dto ->
                        EngineerRating(
                            id = dto.id,
                            engineerId = dto.engineerId,
                            clientId = dto.clientId ?: 0L,
                            clientName = dto.clientName ?: "عميل",
                            serviceId = dto.requestId ?: dto.serviceId ?: 0L,
                            serviceType = dto.serviceType.orEmpty(),
                            stars = dto.stars.coerceIn(1, 5),
                            comment = dto.comment.orEmpty(),
                            createdAt = dto.createdAt.orEmpty()
                        )
                    }
                    NetworkResult.Success(list)
                }
            }
            is NetworkResult.Error -> {
                val combined = "${result.arabicMessage} ${result.technicalDetail}"
                if (
                    result.type == NetworkErrorType.VALIDATION_ERROR ||
                    result.type == NetworkErrorType.HTTP_NOT_FOUND ||
                    result.type == NetworkErrorType.INVALID_SERVER_RESPONSE ||
                    isUnsupportedRatingsGetMessage(combined)
                ) {
                    NetworkResult.Error(
                        type = NetworkErrorType.ENDPOINT_UNSUPPORTED,
                        arabicMessage = RATINGS_GET_UNSUPPORTED_MESSAGE,
                        technicalDetail = result.technicalDetail.ifBlank { result.arabicMessage },
                        phpEndpoint = PhpEndpointContract.FILE_RATINGS,
                        needsPhpConfirmation = true
                    )
                } else {
                    result
                }
            }
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun submitEngineerRating(
        engineerId: Long,
        serviceId: Long,
        serviceType: ServiceType,
        stars: Int,
        comment: String
    ): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_RATINGS) {
            api.submitRating(
                SubmitRatingRequestDto(
                    engineerId = engineerId,
                    requestId = serviceId,
                    serviceType = serviceType.apiValue,
                    stars = stars.coerceIn(1, 5),
                    comment = comment.trim()
                )
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (!result.data.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = result.data.resolvedMessage().ifBlank { "تعذر إرسال التقييم أو تم تقييم هذه الخدمة مسبقاً." },
                        phpEndpoint = PhpEndpointContract.FILE_RATINGS
                    )
                } else {
                    NetworkResult.Success(Unit, result.data.resolvedMessage().ifBlank { "شكراً لك! تم إرسال تقييم المهندس بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun fetchNotifications(): NetworkResult<List<AppNotification>> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_NOTIFICATIONS) {
            api.getNotifications()
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر جلب الإشعارات." },
                        phpEndpoint = PhpEndpointContract.FILE_NOTIFICATIONS
                    )
                } else {
                    val list = (resp.data?.notifications ?: resp.data?.items.orEmpty()).map { dto ->
                        AppNotification(
                            id = dto.id,
                            title = dto.title ?: "إشعار",
                            message = dto.message.orEmpty(),
                            type = dto.type.orEmpty(),
                            isRead = dto.isRead ?: false,
                            createdAt = dto.createdAt.orEmpty()
                        )
                    }
                    NetworkResult.Success(list)
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun markNotificationRead(notificationId: Long): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_NOTIFICATIONS) {
            api.markNotificationRead(MarkNotificationReadRequestDto(id = notificationId))
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (!result.data.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = result.data.resolvedMessage().ifBlank { "تعذر تحديث حالة الإشعار." },
                        phpEndpoint = PhpEndpointContract.FILE_NOTIFICATIONS
                    )
                } else {
                    NetworkResult.Success(Unit)
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    private suspend fun EngineerDto.toDomain(): EngineerProfile {
        val certUrls = (certificates ?: certificateImages).orEmpty()
            .map { networkFactory.resolveAssetUrl(it) }
            .filter { it.isNotBlank() }
        return EngineerProfile(
            id = id,
            userId = userId ?: id,
            fullName = name?.takeIf { it.isNotBlank() } ?: fullName?.takeIf { it.isNotBlank() } ?: "مهندس طاقة شمسية",
            email = email.orEmpty(),
            phone = phone.orEmpty(),
            city = city.orEmpty(),
            age = age ?: 0,
            specialization = specialization ?: "أنظمة الطاقة الشمسية",
            qualification = qualification.orEmpty(),
            yearsOfExperience = experienceYears ?: yearsExperience ?: 0,
            bio = bio.orEmpty(),
            previousProjects = previousWorks?.takeIf { it.isNotBlank() } ?: previousProjects.orEmpty(),
            avatarUrl = networkFactory.resolveAssetUrl(avatarUrl ?: avatar),
            portfolioImages = portfolioImages.orEmpty().map { networkFactory.resolveAssetUrl(it) }.filter { it.isNotBlank() },
            certificateImages = certUrls,
            averageRating = averageRating ?: rating ?: 0.0,
            ratingsCount = ratingsCount ?: 0,
            availability = EngineerAvailability.fromApi(status ?: availability)
        )
    }

    private suspend fun ServiceTaskDto.toDomain(type: ServiceType): ServiceTask {
        return ServiceTask(
            id = id,
            requestNumber = requestNumber?.takeIf { it.isNotBlank() } ?: "#$id",
            serviceType = type,
            clientId = clientId ?: 0L,
            clientName = clientName.orEmpty(),
            clientPhone = clientPhone?.takeIf { it.isNotBlank() } ?: phone?.takeIf { it.isNotBlank() },
            location = address?.takeIf { it.isNotBlank() } ?: location.orEmpty(),
            systemDetails = systemCapacity?.takeIf { it.isNotBlank() } ?: systemDetails.orEmpty(),
            roofType = roofType.orEmpty(),
            priority = priority?.takeIf { it.isNotBlank() } ?: "medium",
            issueType = issueTitle?.takeIf { it.isNotBlank() } ?: issueType.orEmpty(),
            description = issueDescription?.takeIf { it.isNotBlank() }
                ?: notes?.takeIf { it.isNotBlank() }
                ?: description?.takeIf { it.isNotBlank() }
                ?: faultDetails.orEmpty(),
            engineerId = engineerId ?: assignedEngineerId ?: preferredEngineerId,
            engineerUserId = engineerUserId,
            engineerName = engineerName.orEmpty(),
            imageUrl = networkFactory.resolveAssetUrl(imageUrl ?: image ?: faultImage ?: siteImage),
            status = TaskStatus.fromApi(status),
            technicalReport = engineerNotes?.takeIf { it.isNotBlank() } ?: technicalReport.orEmpty(),
            requestedDate = preferredDate?.takeIf { it.isNotBlank() } ?: requestedDate.orEmpty(),
            createdAt = createdAt.orEmpty(),
            isRated = isRated ?: false,
            canAccept = canAccept ?: (TaskStatus.fromApi(status) == TaskStatus.PENDING)
        )
    }

    private fun buildMaintenanceDescription(systemDetails: String, faultDetails: String): String {
        val sys = systemDetails.trim()
        val fault = faultDetails.trim()
        return when {
            sys.isBlank() -> fault
            fault.isBlank() -> sys
            fault.contains(sys) -> fault
            else -> "النظام: $sys\n$fault"
        }
    }

    private fun isUnsupportedActionMessage(raw: String): Boolean {
        val normalized = raw.trim().lowercase()
        return normalized.contains("غير مدعوم") ||
            normalized.contains("إجراء غير") ||
            normalized.contains("unsupported") ||
            normalized.contains("invalid action") ||
            normalized.contains("unknown action") ||
            normalized.contains("not allowed")
    }

    private fun isUnsupportedRatingsGetMessage(raw: String): Boolean {
        val normalized = raw.trim().lowercase()
        return normalized.contains("غير مدعوم") ||
            normalized.contains("unsupported") ||
            normalized.contains("not allowed") ||
            normalized.contains("405") ||
            normalized.contains("method") ||
            normalized.contains("action")
    }

    companion object {
        const val RATINGS_GET_UNSUPPORTED_MESSAGE =
            "عرض قائمة التقييمات التفصيلية عبر GET ratings.php غير مدعوم حالياً في خادم PHP. يظهر المتوسط العام للتقييم في ملف المهندس عند توفره."
    }
}
