package com.smartsolar.app.data.repository

import android.content.Context
import android.net.Uri
import com.smartsolar.app.data.remote.CancellationRequestDto
import com.smartsolar.app.data.remote.ConfirmServiceCompletionRequestDto
import com.smartsolar.app.data.remote.CreateInstallationRequestDto
import com.smartsolar.app.data.remote.CreateMaintenanceRequestDto
import com.smartsolar.app.data.remote.EngineerDto
import com.smartsolar.app.data.remote.EngineerDueEntryDto
import com.smartsolar.app.data.remote.GenericActionRequestDto
import com.smartsolar.app.data.remote.MarkNotificationReadRequestDto
import com.smartsolar.app.data.remote.MultipartUploadHelper
import com.smartsolar.app.data.remote.NetworkClientFactory
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.data.remote.PhpEndpointContract
import com.smartsolar.app.data.remote.PlatformSettingsDto
import com.smartsolar.app.data.remote.RejectTaskRequestDto
import com.smartsolar.app.data.remote.SaveSolarDesignRequestDto
import com.smartsolar.app.data.remote.ServiceTaskDto
import com.smartsolar.app.data.remote.SolarDesignApplianceDto
import com.smartsolar.app.data.remote.StatusHistoryEntryDto
import com.smartsolar.app.data.remote.SubmitRatingRequestDto
import com.smartsolar.app.data.remote.UpdateAvailabilityRequestDto
import com.smartsolar.app.data.remote.UpdateInstallationRequestDto
import com.smartsolar.app.data.remote.UpdateMaintenanceRequestDto
import com.smartsolar.app.data.remote.UpdateSolarDesignRequestDto
import com.smartsolar.app.data.remote.UpdateTaskStatusRequestDto
import com.smartsolar.app.domain.calculator.SolarSystemCalculator
import com.smartsolar.app.domain.model.ApplianceLoad
import com.smartsolar.app.domain.model.AppNotification
import com.smartsolar.app.domain.model.CancellationRequestStatus
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.EngineerDueEntry
import com.smartsolar.app.domain.model.EngineerProfile
import com.smartsolar.app.domain.model.EngineerRating
import com.smartsolar.app.domain.model.SavedSolarDesign
import com.smartsolar.app.domain.model.ServiceTask
import com.smartsolar.app.domain.model.ServiceType
import com.smartsolar.app.domain.model.SolarDesignResult
import com.smartsolar.app.domain.model.StatusHistoryEntry
import com.smartsolar.app.domain.model.TaskStatus
import com.smartsolar.app.data.remote.EngineerRatingDto
import java.util.concurrent.ConcurrentHashMap
import okhttp3.MultipartBody
import kotlin.math.roundToInt

class ServicesRepository(
    private val networkFactory: NetworkClientFactory,
    private val context: Context? = null
) {
    private val api get() = networkFactory.apiService
    private val cachedEngineerRatings = ConcurrentHashMap<Long, List<EngineerRating>>()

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
                    list.forEach { profile ->
                        cachedEngineerRatings[profile.id] = profile.ratings
                        if (profile.userId > 0L) {
                            cachedEngineerRatings[profile.userId] = profile.ratings
                        }
                    }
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
        val optionalDate = effectiveDate.takeIf { it.isNotBlank() }
        val effectiveNotes = description.trim()
        val preferredEngId = engineerId?.takeIf { it > 0L }

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_INSTALLATIONS) {
            if (imagePart != null) {
                val engPart = preferredEngId?.let { MultipartUploadHelper.textPart(it.toString()) }
                val datePart = optionalDate?.let { MultipartUploadHelper.textPart(it) }
                api.createInstallationMultipart(
                    action = MultipartUploadHelper.textPart("create"),
                    address = MultipartUploadHelper.textPart(location.trim()),
                    systemCapacity = MultipartUploadHelper.textPart(systemDetails.trim()),
                    roofType = MultipartUploadHelper.textPart(effectiveRoofType),
                    phone = MultipartUploadHelper.textPart(effectivePhone),
                    preferredDate = datePart,
                    notes = MultipartUploadHelper.textPart(effectiveNotes),
                    description = MultipartUploadHelper.textPart(effectiveNotes),
                    requestedDate = datePart,
                    preferredEngineerId = engPart,
                    engineerId = engPart,
                    autoAssign = MultipartUploadHelper.textPart(if (preferredEngId == null) "1" else "0"),
                    assignmentMode = MultipartUploadHelper.textPart(if (preferredEngId != null) "manual" else "auto"),
                    image = imagePart
                )
            } else {
                api.createInstallation(
                    CreateInstallationRequestDto(
                        systemCapacity = systemDetails.trim(),
                        roofType = effectiveRoofType,
                        address = location.trim(),
                        phone = effectivePhone,
                        preferredDate = optionalDate,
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
                        preferredEngineerId = preferredEngId,
                        autoAssigned = preferredEngId == null,
                        assignmentMode = if (preferredEngId != null) "manual" else "auto",
                        assignmentStatus = if (preferredEngId != null) "assigned" else "awaiting_assignment",
                        status = if (preferredEngId != null) TaskStatus.ASSIGNED else TaskStatus.AWAITING_ASSIGNMENT,
                        requestedDate = effectiveDate
                    )
                    val defaultSuccessMsg = when {
                        task.engineerName.isNotBlank() && preferredEngId == null ->
                            "تم إرسال طلب التركيب وتعيين المهندس ${task.engineerName} تلقائياً."
                        task.isAwaitingEngineerAssignment && preferredEngId == null ->
                            "تم إرسال طلب التركيب بنجاح وهو بانتظار توفر مهندس متاح للتعيين التلقائي."
                        else -> "تم إرسال طلب التركيب بنجاح."
                    }
                    NetworkResult.Success(task, resp.resolvedMessage().ifBlank { defaultSuccessMsg })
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
        val optionalDate = effectiveDate.takeIf { it.isNotBlank() }
        val effectiveNotes = description.trim()
        val preferredEngId = engineerId?.takeIf { it > 0L }

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_INSTALLATIONS) {
            if (imagePart != null) {
                val engPart = preferredEngId?.let { MultipartUploadHelper.textPart(it.toString()) }
                val datePart = optionalDate?.let { MultipartUploadHelper.textPart(it) }
                api.updateInstallationMultipart(
                    action = MultipartUploadHelper.textPart("update"),
                    id = MultipartUploadHelper.textPart(id.toString()),
                    address = MultipartUploadHelper.textPart(location.trim()),
                    systemCapacity = MultipartUploadHelper.textPart(systemDetails.trim()),
                    roofType = MultipartUploadHelper.textPart(effectiveRoofType),
                    phone = MultipartUploadHelper.textPart(effectivePhone),
                    preferredDate = datePart,
                    notes = MultipartUploadHelper.textPart(effectiveNotes),
                    description = MultipartUploadHelper.textPart(effectiveNotes),
                    requestedDate = datePart,
                    preferredEngineerId = engPart,
                    engineerId = engPart,
                    autoAssign = MultipartUploadHelper.textPart(if (preferredEngId == null) "1" else "0"),
                    assignmentMode = MultipartUploadHelper.textPart(if (preferredEngId != null) "manual" else "auto"),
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
                        preferredDate = optionalDate,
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
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = msg.ifBlank { "تعذر تعديل طلب التركيب." },
                        phpEndpoint = PhpEndpointContract.FILE_INSTALLATIONS
                    )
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
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteInstallationRequest(
        id: Long,
        allowCancelFallback: Boolean = false
    ): NetworkResult<Unit> {
        return deleteOrCancelServiceTask(id, ServiceType.INSTALLATION, allowCancelFallback)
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
        val effectiveDate = requestedDate.trim()
        val optionalDate = effectiveDate.takeIf { it.isNotBlank() }
        val effectivePriority = priority.trim().lowercase().takeIf { it in setOf("low", "medium", "high") } ?: "medium"
        val preferredEngId = engineerId?.takeIf { it > 0L }

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_MAINTENANCE) {
            if (imagePart != null) {
                val engPart = preferredEngId?.let { MultipartUploadHelper.textPart(it.toString()) }
                val datePart = optionalDate?.let { MultipartUploadHelper.textPart(it) }
                api.createMaintenanceMultipart(
                    action = MultipartUploadHelper.textPart("create"),
                    issueTitle = MultipartUploadHelper.textPart(issueType.trim()),
                    issueDescription = MultipartUploadHelper.textPart(combinedDescription),
                    address = MultipartUploadHelper.textPart(location.trim()),
                    phone = MultipartUploadHelper.textPart(effectivePhone),
                    priority = MultipartUploadHelper.textPart(effectivePriority),
                    preferredEngineerId = engPart,
                    engineerId = engPart,
                    autoAssign = MultipartUploadHelper.textPart(if (preferredEngId == null) "1" else "0"),
                    assignmentMode = MultipartUploadHelper.textPart(if (preferredEngId != null) "manual" else "auto"),
                    image = imagePart,
                    preferredDate = datePart,
                    requestedDate = datePart
                )
            } else {
                api.createMaintenance(
                    CreateMaintenanceRequestDto(
                        issueTitle = issueType.trim(),
                        issueDescription = combinedDescription,
                        address = location.trim(),
                        phone = effectivePhone,
                        priority = effectivePriority,
                        preferredEngineerId = preferredEngId,
                        preferredDate = optionalDate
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
                        preferredEngineerId = preferredEngId,
                        autoAssigned = preferredEngId == null,
                        assignmentMode = if (preferredEngId != null) "manual" else "auto",
                        assignmentStatus = if (preferredEngId != null) "assigned" else "awaiting_assignment",
                        status = if (preferredEngId != null) TaskStatus.ASSIGNED else TaskStatus.AWAITING_ASSIGNMENT,
                        requestedDate = requestedDate.trim()
                    )
                    val defaultSuccessMsg = when {
                        task.engineerName.isNotBlank() && preferredEngId == null ->
                            "تم إرسال طلب الصيانة وتعيين المهندس ${task.engineerName} تلقائياً."
                        task.isAwaitingEngineerAssignment && preferredEngId == null ->
                            "تم إرسال طلب الصيانة بنجاح وهو بانتظار توفر مهندس متاح للتعيين التلقائي."
                        else -> "تم إرسال طلب الصيانة بنجاح."
                    }
                    NetworkResult.Success(task, resp.resolvedMessage().ifBlank { defaultSuccessMsg })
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
        val effectiveDate = requestedDate.trim()
        val optionalDate = effectiveDate.takeIf { it.isNotBlank() }
        val effectivePriority = priority.trim().lowercase().takeIf { it in setOf("low", "medium", "high") } ?: "medium"
        val preferredEngId = engineerId?.takeIf { it > 0L }

        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_MAINTENANCE) {
            if (imagePart != null) {
                val engPart = preferredEngId?.let { MultipartUploadHelper.textPart(it.toString()) }
                val datePart = optionalDate?.let { MultipartUploadHelper.textPart(it) }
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
                    autoAssign = MultipartUploadHelper.textPart(if (preferredEngId == null) "1" else "0"),
                    assignmentMode = MultipartUploadHelper.textPart(if (preferredEngId != null) "manual" else "auto"),
                    image = imagePart,
                    preferredDate = datePart,
                    requestedDate = datePart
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
                        preferredEngineerId = preferredEngId,
                        preferredDate = optionalDate
                    )
                )
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    val msg = resp.resolvedMessage()
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = msg.ifBlank { "تعذر تعديل طلب الصيانة." },
                        phpEndpoint = PhpEndpointContract.FILE_MAINTENANCE
                    )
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
                        requestedDate = effectiveDate
                    )
                    NetworkResult.Success(task, resp.resolvedMessage().ifBlank { "تم تعديل طلب الصيانة بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteMaintenanceRequest(
        id: Long,
        allowCancelFallback: Boolean = false
    ): NetworkResult<Unit> {
        return deleteOrCancelServiceTask(id, ServiceType.MAINTENANCE, allowCancelFallback)
    }

    suspend fun fetchServiceTaskDetail(id: Long, type: ServiceType): NetworkResult<ServiceTask> {
        val endpoint = if (type == ServiceType.INSTALLATION) {
            PhpEndpointContract.FILE_INSTALLATIONS
        } else {
            PhpEndpointContract.FILE_MAINTENANCE
        }
        val result = networkFactory.safeApiCall(endpoint) {
            if (type == ServiceType.INSTALLATION) {
                api.getInstallationDetail(id = id)
            } else {
                api.getMaintenanceDetail(id = id)
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                val dto = resp.data
                if (!resp.isOperationSuccess() || dto == null) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تحميل تفاصيل الطلب من الخادم." },
                        phpEndpoint = endpoint
                    )
                } else {
                    NetworkResult.Success(dto.toDomain(type))
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun requestServiceTaskCancellation(
        id: Long,
        type: ServiceType,
        reason: String
    ): NetworkResult<ServiceTask> {
        val cleanReason = reason.trim()
        if (cleanReason.length < 4) {
            return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "يرجى كتابة سبب واضح لطلب الإلغاء.",
                phpEndpoint = if (type == ServiceType.INSTALLATION) {
                    PhpEndpointContract.FILE_INSTALLATIONS
                } else {
                    PhpEndpointContract.FILE_MAINTENANCE
                },
                needsPhpConfirmation = false
            )
        }
        val endpoint = if (type == ServiceType.INSTALLATION) {
            PhpEndpointContract.FILE_INSTALLATIONS
        } else {
            PhpEndpointContract.FILE_MAINTENANCE
        }
        val req = CancellationRequestDto(id = id, cancellationReason = cleanReason)
        val result = networkFactory.safeApiCall(endpoint) {
            if (type == ServiceType.INSTALLATION) {
                api.requestInstallationCancellation(request = req, idQuery = id)
            } else {
                api.requestMaintenanceCancellation(request = req, idQuery = id)
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر إرسال طلب الإلغاء إلى الإدارة." },
                        phpEndpoint = endpoint
                    )
                } else {
                    val updated = resp.data?.takeIf { it.id > 0L }?.toDomain(type)
                        ?: ServiceTask(
                            id = id,
                            requestNumber = "#$id",
                            serviceType = type,
                            cancellationStatus = CancellationRequestStatus.PENDING,
                            cancellationReason = cleanReason
                        )
                    NetworkResult.Success(
                        updated,
                        resp.resolvedMessage().ifBlank { "تم إرسال طلب الإلغاء إلى الإدارة للمراجعة." }
                    )
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    private suspend fun deleteOrCancelServiceTask(
        id: Long,
        type: ServiceType,
        allowCancelFallback: Boolean = false
    ): NetworkResult<Unit> {
        val endpoint = if (type == ServiceType.INSTALLATION) {
            PhpEndpointContract.FILE_INSTALLATIONS
        } else {
            PhpEndpointContract.FILE_MAINTENANCE
        }
        val deleteFailMsg = if (type == ServiceType.INSTALLATION) "تعذر حذف طلب التركيب." else "تعذر حذف طلب الصيانة."
        val archiveSuccessMsg = if (type == ServiceType.INSTALLATION) {
            "تم حذف طلب التركيب من سجلك بنجاح."
        } else {
            "تم حذف طلب الصيانة من سجلك بنجاح."
        }
        val deleteSuccessMsg = if (type == ServiceType.INSTALLATION) "تم حذف طلب التركيب بنجاح." else "تم حذف طلب الصيانة بنجاح."

        val archiveRes = networkFactory.safeApiCall(endpoint) {
            val req = GenericActionRequestDto(action = PhpEndpointContract.ACTION_ARCHIVE, id = id)
            if (type == ServiceType.INSTALLATION) {
                api.deleteInstallation(request = req, actionQuery = PhpEndpointContract.ACTION_ARCHIVE, idQuery = id)
            } else {
                api.deleteMaintenance(request = req, actionQuery = PhpEndpointContract.ACTION_ARCHIVE, idQuery = id)
            }
        }
        val archiveError = when (archiveRes) {
            is NetworkResult.Success -> {
                if (archiveRes.data.isOperationSuccess()) {
                    return NetworkResult.Success(Unit, archiveRes.data.resolvedMessage().ifBlank { archiveSuccessMsg })
                }
                val msg = archiveRes.data.resolvedMessage()
                val err = NetworkResult.Error(
                    type = NetworkErrorType.SERVER_ERROR,
                    arabicMessage = msg.ifBlank { deleteFailMsg },
                    phpEndpoint = endpoint
                )
                if (!isUnsupportedActionMessage(msg)) return err
                err
            }
            is NetworkResult.Error -> {
                if (isFatalSessionOrNetworkError(archiveRes)) return archiveRes
                if (!isUnsupportedActionMessage("${archiveRes.arabicMessage} ${archiveRes.technicalDetail}")) {
                    return archiveRes
                }
                archiveRes
            }
            NetworkResult.Loading -> return NetworkResult.Loading
        }

        val deleteRes = networkFactory.safeApiCall(endpoint) {
            val req = GenericActionRequestDto(action = PhpEndpointContract.ACTION_DELETE, id = id)
            if (type == ServiceType.INSTALLATION) {
                api.deleteInstallation(request = req, actionQuery = PhpEndpointContract.ACTION_DELETE, idQuery = id)
            } else {
                api.deleteMaintenance(request = req, actionQuery = PhpEndpointContract.ACTION_DELETE, idQuery = id)
            }
        }
        val deleteError = when (deleteRes) {
            is NetworkResult.Success -> {
                if (deleteRes.data.isOperationSuccess()) {
                    return NetworkResult.Success(Unit, deleteRes.data.resolvedMessage().ifBlank { deleteSuccessMsg })
                }
                NetworkResult.Error(
                    type = NetworkErrorType.SERVER_ERROR,
                    arabicMessage = deleteRes.data.resolvedMessage().ifBlank { deleteFailMsg },
                    phpEndpoint = endpoint
                )
            }
            is NetworkResult.Error -> {
                if (isFatalSessionOrNetworkError(deleteRes)) return deleteRes
                deleteRes
            }
            NetworkResult.Loading -> return NetworkResult.Loading
        }

        if (!allowCancelFallback) {
            return if (!isUnsupportedActionMessage("${deleteError.arabicMessage} ${deleteError.technicalDetail}")) {
                deleteError
            } else {
                archiveError
            }
        }

        val cancelRes = networkFactory.safeApiCall(endpoint) {
            val req = GenericActionRequestDto(action = PhpEndpointContract.ACTION_CANCEL, id = id)
            if (type == ServiceType.INSTALLATION) {
                api.deleteInstallation(request = req, actionQuery = PhpEndpointContract.ACTION_CANCEL, idQuery = id)
            } else {
                api.deleteMaintenance(request = req, actionQuery = PhpEndpointContract.ACTION_CANCEL, idQuery = id)
            }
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

        val statusFallback = cancelServiceTaskFallback(id, type)
        if (statusFallback is NetworkResult.Success) {
            return statusFallback
        }
        return if (statusFallback is NetworkResult.Error &&
            !isUnsupportedActionMessage("${statusFallback.arabicMessage} ${statusFallback.technicalDetail}")
        ) {
            statusFallback
        } else {
            deleteError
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
        val primary = fetchServiceTasksRaw(role)
        val shouldRetryWithoutRole = role == "engineer" && when (primary) {
            is NetworkResult.Success -> primary.data.isEmpty()
            is NetworkResult.Error -> !isFatalSessionOrNetworkError(primary)
            NetworkResult.Loading -> false
        }
        if (shouldRetryWithoutRole) {
            val fallback = fetchServiceTasksRaw(null)
            if (fallback is NetworkResult.Success &&
                (fallback.data.isNotEmpty() || primary !is NetworkResult.Success)
            ) {
                return fallback
            }
        }
        return primary
    }

    private suspend fun fetchServiceTasksRaw(role: String?): NetworkResult<List<ServiceTask>> {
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
                ?: installRes.data.data?.rows
                ?: installRes.data.data?.list
                ?: emptyList()
            combined.addAll(items.map { it.toDomain(ServiceType.INSTALLATION) })
        }
        if (maintRes is NetworkResult.Success && maintRes.data.isOperationSuccess()) {
            val items = maintRes.data.data?.maintenance
                ?: maintRes.data.data?.requests
                ?: maintRes.data.data?.tasks
                ?: maintRes.data.data?.items
                ?: maintRes.data.data?.rows
                ?: maintRes.data.data?.list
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

    suspend fun rejectTask(
        task: ServiceTask,
        reason: String
    ): NetworkResult<ServiceTask> {
        val endpoint = if (task.serviceType == ServiceType.INSTALLATION) {
            PhpEndpointContract.FILE_INSTALLATIONS
        } else {
            PhpEndpointContract.FILE_MAINTENANCE
        }
        val cleanReason = reason.trim()
        val req = RejectTaskRequestDto(id = task.id, reason = cleanReason)
        val result = networkFactory.safeApiCall(endpoint) {
            if (task.serviceType == ServiceType.INSTALLATION) {
                api.rejectInstallationTask(req)
            } else {
                api.rejectMaintenanceTask(req)
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر رفض المهمة في الخادم." },
                        phpEndpoint = endpoint
                    )
                } else {
                    val updated = resp.data?.toDomain(task.serviceType)
                        ?: task.copy(status = TaskStatus.REJECTED, rejectionReason = cleanReason)
                    NetworkResult.Success(updated, resp.resolvedMessage().ifBlank { "تم رفض المهمة وإرجاعها لإعادة التعيين." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun confirmServiceCompletion(task: ServiceTask): NetworkResult<ServiceTask> {
        val endpoint = if (task.serviceType == ServiceType.INSTALLATION) {
            PhpEndpointContract.FILE_INSTALLATIONS
        } else {
            PhpEndpointContract.FILE_MAINTENANCE
        }
        val req = ConfirmServiceCompletionRequestDto(id = task.id)
        val result = networkFactory.safeApiCall(endpoint) {
            if (task.serviceType == ServiceType.INSTALLATION) {
                api.confirmInstallationCompletion(req)
            } else {
                api.confirmMaintenanceCompletion(req)
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تأكيد إتمام الخدمة." },
                        phpEndpoint = endpoint
                    )
                } else {
                    val updated = resp.data?.toDomain(task.serviceType)
                        ?: task.copy(status = TaskStatus.COMPLETED, canConfirmCompletionFromServer = false)
                    NetworkResult.Success(updated, resp.resolvedMessage().ifBlank { "تم تأكيد إتمام الخدمة بنجاح. يمكنك الآن تقييم المهندس." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun submitTaskCompletionReport(
        task: ServiceTask,
        reportText: String,
        executionDate: String,
        beforeImageUris: List<Uri>,
        afterImageUris: List<Uri>
    ): NetworkResult<ServiceTask> {
        val endpoint = if (task.serviceType == ServiceType.INSTALLATION) {
            PhpEndpointContract.FILE_INSTALLATIONS
        } else {
            PhpEndpointContract.FILE_MAINTENANCE
        }
        val beforeParts = mutableListOf<MultipartBody.Part>()
        if (beforeImageUris.isNotEmpty()) {
            val ctx = context ?: return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "تعذر قراءة صور قبل العمل في السياق الحالي.",
                phpEndpoint = endpoint,
                needsPhpConfirmation = false
            )
            for (uri in beforeImageUris) {
                when (val prepared = MultipartUploadHelper.prepareImagePart(ctx, uri, "before_images[]")) {
                    is MultipartUploadHelper.PreparedPart.Valid -> beforeParts.add(prepared.part)
                    is MultipartUploadHelper.PreparedPart.Invalid -> return NetworkResult.Error(
                        type = NetworkErrorType.VALIDATION_ERROR,
                        arabicMessage = prepared.arabicReason,
                        phpEndpoint = endpoint,
                        needsPhpConfirmation = false
                    )
                }
            }
        }
        val afterParts = mutableListOf<MultipartBody.Part>()
        if (afterImageUris.isNotEmpty()) {
            val ctx = context ?: return NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "تعذر قراءة صور بعد العمل في السياق الحالي.",
                phpEndpoint = endpoint,
                needsPhpConfirmation = false
            )
            for (uri in afterImageUris) {
                when (val prepared = MultipartUploadHelper.prepareImagePart(ctx, uri, "after_images[]")) {
                    is MultipartUploadHelper.PreparedPart.Valid -> afterParts.add(prepared.part)
                    is MultipartUploadHelper.PreparedPart.Invalid -> return NetworkResult.Error(
                        type = NetworkErrorType.VALIDATION_ERROR,
                        arabicMessage = prepared.arabicReason,
                        phpEndpoint = endpoint,
                        needsPhpConfirmation = false
                    )
                }
            }
        }

        val statusValue = TaskStatus.AWAITING_ADMIN_APPROVAL.apiValue
        val cleanNotes = reportText.trim()
        val cleanDate = executionDate.trim().takeIf { it.isNotBlank() }

        val result = networkFactory.safeApiCall(endpoint) {
            if (task.serviceType == ServiceType.INSTALLATION) {
                api.submitInstallationReportMultipart(
                    action = MultipartUploadHelper.textPart(PhpEndpointContract.ACTION_SUBMIT_REPORT),
                    id = MultipartUploadHelper.textPart(task.id.toString()),
                    status = MultipartUploadHelper.textPart(statusValue),
                    engineerNotes = MultipartUploadHelper.textPart(cleanNotes),
                    executionDate = cleanDate?.let { MultipartUploadHelper.textPart(it) },
                    beforeImages = beforeParts,
                    afterImages = afterParts
                )
            } else {
                api.submitMaintenanceReportMultipart(
                    action = MultipartUploadHelper.textPart(PhpEndpointContract.ACTION_SUBMIT_REPORT),
                    id = MultipartUploadHelper.textPart(task.id.toString()),
                    status = MultipartUploadHelper.textPart(statusValue),
                    engineerNotes = MultipartUploadHelper.textPart(cleanNotes),
                    executionDate = cleanDate?.let { MultipartUploadHelper.textPart(it) },
                    beforeImages = beforeParts,
                    afterImages = afterParts
                )
            }
        }
        return when (result) {
            is NetworkResult.Success -> {
                val resp = result.data
                if (!resp.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر إرسال تقرير الإنجاز." },
                        phpEndpoint = endpoint
                    )
                } else {
                    val updated = resp.data?.toDomain(task.serviceType)
                        ?: task.copy(
                            status = TaskStatus.AWAITING_ADMIN_APPROVAL,
                            technicalReport = cleanNotes,
                            executionDate = cleanDate.orEmpty()
                        )
                    NetworkResult.Success(updated, resp.resolvedMessage().ifBlank { "تم إرسال تقرير الإنجاز والصور لمراجعة الإدارة." })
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
                    val saved = dto?.toSavedDomain(fallbackTitle = cleanTitle, fallbackDesign = design, fallbackAppliances = appliances, fallbackNote = note)
                        ?: SavedSolarDesign(
                            id = 0L,
                            title = cleanTitle,
                            totalLoadWatts = design.totalLoadWatts,
                            dailyKwh = design.dailyConsumptionKwh,
                            systemKwp = design.recommendedSystemKwp,
                            panelCount = design.panelCount,
                            panelWatts = design.panelWattage,
                            batteryCapacityWh = design.requiredBatteryCapacityWh,
                            batteryCount = design.batteryCount,
                            inverterWatts = design.recommendedInverterWatts,
                            estimatedCostYer = design.estimatedTotalCostYer,
                            assumptionsNote = note,
                            createdAt = "",
                            appliances = appliances
                        )
                    NetworkResult.Success(saved, resp.resolvedMessage().ifBlank { "تم حفظ تصميم المنظومة الشمسية بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun updateSolarDesign(
        designId: Long,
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
            api.updateSolarDesign(
                UpdateSolarDesignRequestDto(
                    id = designId,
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
                        arabicMessage = resp.resolvedMessage().ifBlank { "تعذر تعديل التصميم المحفوظ في الخادم." },
                        phpEndpoint = PhpEndpointContract.FILE_SOLAR_DESIGNS
                    )
                } else {
                    val dto = resp.data
                    val updated = dto?.toSavedDomain(
                        fallbackId = designId,
                        fallbackTitle = cleanTitle,
                        fallbackDesign = design,
                        fallbackAppliances = appliances,
                        fallbackNote = note
                    ) ?: SavedSolarDesign(
                        id = designId,
                        title = cleanTitle,
                        totalLoadWatts = design.totalLoadWatts,
                        dailyKwh = design.dailyConsumptionKwh,
                        systemKwp = design.recommendedSystemKwp,
                        panelCount = design.panelCount,
                        panelWatts = design.panelWattage,
                        batteryCapacityWh = design.requiredBatteryCapacityWh,
                        batteryCount = design.batteryCount,
                        inverterWatts = design.recommendedInverterWatts,
                        estimatedCostYer = design.estimatedTotalCostYer,
                        assumptionsNote = note,
                        createdAt = "",
                        appliances = appliances
                    )
                    NetworkResult.Success(updated, resp.resolvedMessage().ifBlank { "تم تحديث التصميم المحفوظ بنجاح." })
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
                        dto.toSavedDomain(fallbackTitle = "تصميم #${dto.id}")
                    }
                    NetworkResult.Success(list)
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    private fun com.smartsolar.app.data.remote.SolarDesignDto.toSavedDomain(
        fallbackId: Long = 0L,
        fallbackTitle: String = "تصميم #${this.id}",
        fallbackDesign: SolarDesignResult? = null,
        fallbackAppliances: List<ApplianceLoad> = emptyList(),
        fallbackNote: String = ""
    ): SavedSolarDesign {
        val resolvedId = id.takeIf { it > 0L } ?: fallbackId
        val mappedAppliances = appliances.orEmpty().mapIndexed { idx, app ->
            ApplianceLoad(
                id = "saved_${resolvedId}_$idx",
                name = app.name,
                powerWatts = app.watts,
                quantity = app.quantity,
                dailyHours = app.hours
            )
        }.ifEmpty { fallbackAppliances }
        return SavedSolarDesign(
            id = resolvedId,
            title = designName?.takeIf { it.isNotBlank() } ?: title?.takeIf { it.isNotBlank() } ?: fallbackTitle,
            totalLoadWatts = totalLoadWatts ?: fallbackDesign?.totalLoadWatts ?: 0.0,
            dailyKwh = dailyConsumptionKwh ?: dailyKwh ?: fallbackDesign?.dailyConsumptionKwh ?: 0.0,
            systemKwp = recommendedKw ?: systemKwp ?: fallbackDesign?.recommendedSystemKwp ?: 0.0,
            panelCount = panelsCount ?: panelCount ?: fallbackDesign?.panelCount ?: 0,
            panelWatts = panelWatts ?: fallbackDesign?.panelWattage ?: 550,
            batteryCapacityWh = batteryCapacityWh ?: fallbackDesign?.requiredBatteryCapacityWh ?: 0.0,
            batteryCount = batteriesCount ?: batteryCount ?: fallbackDesign?.batteryCount ?: 0,
            inverterWatts = inverterWatts ?: inverterSizeKw?.let { (it * 1000.0).roundToInt() }
                ?: fallbackDesign?.recommendedInverterWatts ?: 0,
            estimatedCostYer = estimatedCost ?: fallbackDesign?.estimatedTotalCostYer ?: 0.0,
            assumptionsNote = notes?.takeIf { it.isNotBlank() } ?: assumptionsNote?.takeIf { it.isNotBlank() } ?: fallbackNote,
            createdAt = createdAt.orEmpty(),
            appliances = mappedAppliances
        )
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
        // PHP backend embeds ratings[] in engineers.php and supports POST-only on ratings.php
        return when (val engineersRes = fetchEngineers(availabilityFilter = null)) {
            is NetworkResult.Success -> {
                val matched = engineersRes.data.firstOrNull {
                    it.id == engineerId || (it.userId > 0L && it.userId == engineerId)
                }
                val list = matched?.ratings ?: cachedEngineerRatings[engineerId].orEmpty()
                NetworkResult.Success(list)
            }
            is NetworkResult.Error -> engineersRes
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
                            eventType = dto.eventType.orEmpty(),
                            referenceType = dto.referenceType.orEmpty(),
                            referenceId = dto.referenceId,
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

    suspend fun markAllNotificationsRead(): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_NOTIFICATIONS) {
            api.markNotificationRead(
                request = MarkNotificationReadRequestDto(
                    action = PhpEndpointContract.ACTION_MARK_ALL_READ,
                    id = null
                ),
                actionQuery = PhpEndpointContract.ACTION_MARK_ALL_READ
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (!result.data.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = result.data.resolvedMessage().ifBlank { "تعذر تعليم الإشعارات كمقروءة." },
                        phpEndpoint = PhpEndpointContract.FILE_NOTIFICATIONS
                    )
                } else {
                    NetworkResult.Success(Unit, result.data.resolvedMessage().ifBlank { "تم تحديد جميع الإشعارات كمقروءة." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteNotification(notificationId: Long): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_NOTIFICATIONS) {
            api.deleteNotification(
                request = GenericActionRequestDto(
                    action = PhpEndpointContract.ACTION_DELETE,
                    id = notificationId
                ),
                actionQuery = PhpEndpointContract.ACTION_DELETE,
                idQuery = notificationId
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (!result.data.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = result.data.resolvedMessage().ifBlank { "تعذر حذف الإشعار من الخادم." },
                        phpEndpoint = PhpEndpointContract.FILE_NOTIFICATIONS
                    )
                } else {
                    NetworkResult.Success(Unit, result.data.resolvedMessage().ifBlank { "تم حذف الإشعار بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    suspend fun deleteAllNotifications(): NetworkResult<Unit> {
        val result = networkFactory.safeApiCall(PhpEndpointContract.FILE_NOTIFICATIONS) {
            api.deleteNotification(
                request = GenericActionRequestDto(
                    action = PhpEndpointContract.ACTION_DELETE_ALL,
                    id = null
                ),
                actionQuery = PhpEndpointContract.ACTION_DELETE_ALL,
                idQuery = null
            )
        }
        return when (result) {
            is NetworkResult.Success -> {
                if (!result.data.isOperationSuccess()) {
                    NetworkResult.Error(
                        type = NetworkErrorType.SERVER_ERROR,
                        arabicMessage = result.data.resolvedMessage().ifBlank { "تعذر حذف جميع الإشعارات من الخادم." },
                        phpEndpoint = PhpEndpointContract.FILE_NOTIFICATIONS
                    )
                } else {
                    NetworkResult.Success(Unit, result.data.resolvedMessage().ifBlank { "تم حذف جميع الإشعارات بنجاح." })
                }
            }
            is NetworkResult.Error -> result
            NetworkResult.Loading -> NetworkResult.Loading
        }
    }

    private fun EngineerRatingDto.toDomain(defaultEngineerId: Long = 0L): EngineerRating {
        return EngineerRating(
            id = id,
            engineerId = engineerId.takeIf { it > 0L } ?: defaultEngineerId,
            clientId = clientId ?: 0L,
            clientName = clientName?.takeIf { it.isNotBlank() } ?: "عميل",
            serviceId = requestId ?: serviceId ?: 0L,
            serviceType = serviceType.orEmpty(),
            stars = stars.coerceIn(1, 5),
            comment = comment.orEmpty(),
            createdAt = createdAt.orEmpty()
        )
    }

    private suspend fun EngineerDto.toDomain(): EngineerProfile {
        val certUrls = (certificateUrls ?: certificates ?: certificateImages).orEmpty()
            .map { networkFactory.resolveAssetUrl(it) }
            .filter { it.isNotBlank() }
        val portUrls = (portfolioImageUrls ?: portfolioImages).orEmpty()
            .map { networkFactory.resolveAssetUrl(it) }
            .filter { it.isNotBlank() }
        val mappedRatings = ratings.orEmpty().map { it.toDomain(defaultEngineerId = id) }
        val computedAverage = if (mappedRatings.isNotEmpty()) mappedRatings.map { it.stars }.average() else 0.0
        return EngineerProfile(
            id = id,
            userId = userId ?: 0L,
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
            portfolioImages = portUrls,
            certificateImages = certUrls,
            averageRating = ratingAvg ?: averageRating ?: rating ?: computedAverage,
            ratingsCount = ratingCount ?: ratingsCount ?: mappedRatings.size,
            availability = EngineerAvailability.fromApi(status ?: availability),
            activeTasksCount = activeTasksCount ?: activeTasks ?: currentTasksCount ?: 0,
            lastAssignedAt = lastAssignedAt.orEmpty(),
            totalEarnings = totalEarnings,
            commissionDeducted = commissionDeducted,
            netDue = netDue,
            rejectedTasksCount = rejectedTasksCount ?: 0,
            duesHistory = duesHistory.orEmpty().map { it.toDomain() },
            ratings = mappedRatings
        )
    }

    private fun EngineerDueEntryDto.toDomain(): EngineerDueEntry = EngineerDueEntry(
        id = id,
        requestId = requestId,
        serviceType = serviceType.orEmpty(),
        description = description.orEmpty(),
        grossFee = grossFee,
        commissionAmount = commissionAmount,
        netDue = netDue,
        status = status.orEmpty(),
        createdAt = createdAt.orEmpty()
    )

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

    private suspend fun ServiceTaskDto.toDomain(type: ServiceType): ServiceTask {
        val parsedStatus = TaskStatus.fromApi(status)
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
            engineerId = listOfNotNull(engineerId, assignedEngineerId, preferredEngineerId).firstOrNull { it > 0L },
            preferredEngineerId = preferredEngineerId?.takeIf { it > 0L },
            engineerUserId = engineerUserId,
            engineerName = engineerName.orEmpty(),
            assignmentMode = assignmentMode.orEmpty(),
            assignmentStatus = assignmentStatus.orEmpty(),
            autoAssigned = autoAssigned ?: autoAssign ?: assignmentMode.equals("auto", ignoreCase = true),
            imageUrl = networkFactory.resolveAssetUrl(imageUrl ?: image ?: faultImage ?: siteImage),
            status = parsedStatus,
            technicalReport = engineerNotes?.takeIf { it.isNotBlank() } ?: technicalReport.orEmpty(),
            requestedDate = preferredDate?.takeIf { it.isNotBlank() } ?: requestedDate.orEmpty(),
            createdAt = createdAt.orEmpty(),
            updatedAt = updatedAt.orEmpty(),
            reviewedAt = reviewedAt.orEmpty(),
            assignedAt = assignedAt.orEmpty(),
            acceptedAt = acceptedAt.orEmpty(),
            startedAt = startedAt?.takeIf { it.isNotBlank() } ?: inProgressAt.orEmpty(),
            completedAt = completedAt?.takeIf { it.isNotBlank() } ?: resolvedAt.orEmpty(),
            statusHistory = (statusHistory ?: timeline).orEmpty().map { it.toDomain() },
            cancellationStatus = CancellationRequestStatus.fromApi(cancellationStatus),
            cancellationReason = cancellationReason.orEmpty(),
            cancellationAdminNote = cancellationAdminNote?.takeIf { it.isNotBlank() }
                ?: cancellationDecisionNote.orEmpty(),
            cancellationRequestedAt = cancellationRequestedAt.orEmpty(),
            cancellationDecidedAt = cancellationDecidedAt.orEmpty(),
            isRated = isRated ?: false,
            canAccept = canAccept ?: parsedStatus.isAwaitingEngineerAction,
            beforeImages = beforeImages.orEmpty().map { networkFactory.resolveAssetUrl(it) }.filter { it.isNotBlank() },
            afterImages = afterImages.orEmpty().map { networkFactory.resolveAssetUrl(it) }.filter { it.isNotBlank() },
            executionDate = executionDate.orEmpty(),
            reportStatus = reportStatus.orEmpty(),
            reportSubmittedAt = reportSubmittedAt.orEmpty(),
            adminApprovedAt = adminApprovedAt.orEmpty(),
            clientConfirmedAt = clientConfirmedAt.orEmpty(),
            canConfirmCompletionFromServer = canConfirmCompletion,
            requiresPhotos = requiresPhotos ?: false,
            engineerFee = engineerFee,
            commissionDeducted = commissionDeducted,
            netDue = netDue,
            rejectionReason = rejectionReason.orEmpty()
        )
    }

    private fun buildMaintenanceDescription(systemDetails: String, faultDetails: String): String {
        val sys = systemDetails.trim()
        val fault = faultDetails.trim()
        return when {
            sys.isBlank() -> fault
            fault.isBlank() -> sys
            fault.startsWith("النظام:") || fault.contains(sys) -> fault
            else -> "النظام: $sys\n$fault"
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

    private fun isUnsupportedActionMessage(raw: String): Boolean {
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
}
