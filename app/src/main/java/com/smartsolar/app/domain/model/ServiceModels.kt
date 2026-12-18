package com.smartsolar.app.domain.model

enum class EngineerAvailability(val apiValue: String, val arabicLabel: String) {
    AVAILABLE("available", "متاح"),
    BUSY("busy", "مشغول"),
    UNAVAILABLE("inactive", "غير نشط");

    companion object {
        fun fromApi(value: String?): EngineerAvailability {
            return when (value?.trim()?.lowercase()) {
                "busy", "occupied", "مشغول" -> BUSY
                "unavailable", "offline", "inactive", "غير متاح", "غير نشط" -> UNAVAILABLE
                else -> AVAILABLE
            }
        }
    }
}

data class EngineerProfile(
    val id: Long,
    val userId: Long = 0L,
    val fullName: String,
    val email: String = "",
    val phone: String = "",
    val city: String = "",
    val age: Int = 0,
    val specialization: String,
    val qualification: String,
    val yearsOfExperience: Int,
    val bio: String,
    val previousProjects: String = "",
    val avatarUrl: String = "",
    val portfolioImages: List<String> = emptyList(),
    val certificateImages: List<String> = emptyList(),
    val averageRating: Double = 0.0,
    val ratingsCount: Int = 0,
    val availability: EngineerAvailability = EngineerAvailability.AVAILABLE,
    val activeTasksCount: Int = 0,
    val lastAssignedAt: String = "",
    val totalEarnings: Double? = null,
    val commissionDeducted: Double? = null,
    val netDue: Double? = null,
    val rejectedTasksCount: Int = 0,
    val duesHistory: List<EngineerDueEntry> = emptyList(),
    val ratings: List<EngineerRating> = emptyList()
)

data class EngineerDueEntry(
    val id: Long = 0L,
    val requestId: Long? = null,
    val serviceType: String = "",
    val description: String = "",
    val grossFee: Double? = null,
    val commissionAmount: Double? = null,
    val netDue: Double? = null,
    val status: String = "",
    val createdAt: String = ""
)

data class EngineerRating(
    val id: Long,
    val engineerId: Long,
    val clientId: Long = 0L,
    val clientName: String = "عميل",
    val serviceId: Long = 0L,
    val serviceType: String = "",
    val stars: Int,
    val comment: String,
    val createdAt: String = ""
)

enum class TaskStatus(val apiValue: String, val arabicLabel: String) {
    PENDING("pending", "جديد / قيد الانتظار"),
    UNDER_REVIEW("under_review", "قيد مراجعة الطلب"),
    AWAITING_ASSIGNMENT("awaiting_assignment", "بانتظار تعيين مهندس"),
    ASSIGNED("assigned", "تم التعيين (بانتظار القبول)"),
    ACCEPTED("accepted", "تم قبول المهمة"),
    IN_PROGRESS("in_progress", "قيد التنفيذ"),
    REPORT_SUBMITTED("report_submitted", "تم إرسال تقرير الإنجاز"),
    AWAITING_ADMIN_APPROVAL("awaiting_admin_approval", "بانتظار موافقة الإدارة"),
    ADMIN_APPROVED("admin_approved", "معتمد من الإدارة"),
    AWAITING_CLIENT_CONFIRMATION("awaiting_client_confirmation", "بانتظار تأكيد العميل"),
    COMPLETED("completed", "مكتمل"),
    REJECTED("rejected", "مرفوض من المهندس"),
    CANCELLED("cancelled", "ملغي");

    val isEditableByClient: Boolean
        get() = this in setOf(PENDING, UNDER_REVIEW, AWAITING_ASSIGNMENT, ASSIGNED)

    val isCancellableByClient: Boolean
        get() = this != COMPLETED && this != CANCELLED

    val isAwaitingEngineerAction: Boolean
        get() = this in setOf(PENDING, UNDER_REVIEW, AWAITING_ASSIGNMENT, ASSIGNED)

    companion object {
        fun fromApi(value: String?): TaskStatus {
            return when (value?.trim()?.lowercase()) {
                "under_review", "reviewing", "reviewed", "قيد المراجعة", "قيد مراجعة الطلب" -> UNDER_REVIEW
                "awaiting_assignment", "waiting_assignment", "no_engineer_available", "انتظار التعيين", "بانتظار تعيين مهندس" -> AWAITING_ASSIGNMENT
                "assigned", "engineer_assigned", "awaiting_acceptance", "تم التعيين", "تم تعيين المهندس" -> ASSIGNED
                "accepted", "engineer_accepted", "approved", "waiting_to_start", "مقبول", "قبل المهندس المهمة" -> ACCEPTED
                "in_progress", "working", "active", "قيد التنفيذ", "بدأ تنفيذ العمل" -> IN_PROGRESS
                "report_submitted", "report_sent", "تم إرسال التقرير" -> REPORT_SUBMITTED
                "awaiting_admin_approval", "pending_admin_approval", "pending_review", "بانتظار موافقة الإدارة" -> AWAITING_ADMIN_APPROVAL
                "admin_approved", "approved_by_admin", "معتمد من الإدارة" -> ADMIN_APPROVED
                "awaiting_client_confirmation", "pending_client_confirmation", "بانتظار تأكيد العميل" -> AWAITING_CLIENT_CONFIRMATION
                "completed", "done", "finished", "resolved", "مكتمل", "تم إكمال العمل" -> COMPLETED
                "rejected", "engineer_rejected", "declined", "مرفوض" -> REJECTED
                "cancelled", "canceled", "ملغي" -> CANCELLED
                else -> PENDING
            }
        }
    }
}

enum class CancellationRequestStatus(val apiValue: String, val arabicLabel: String) {
    NONE("none", ""),
    PENDING("pending", "طلب الإلغاء قيد مراجعة الإدارة"),
    APPROVED("approved", "تمت الموافقة على الإلغاء"),
    REJECTED("rejected", "تم رفض طلب الإلغاء");

    companion object {
        fun fromApi(value: String?): CancellationRequestStatus {
            return when (value?.trim()?.lowercase()) {
                "pending", "requested", "waiting", "قيد المراجعة" -> PENDING
                "approved", "accepted", "cancelled", "موافق", "تمت الموافقة" -> APPROVED
                "rejected", "declined", "denied", "مرفوض" -> REJECTED
                else -> NONE
            }
        }
    }
}

data class StatusHistoryEntry(
    val status: String = "",
    val label: String = "",
    val timestamp: String = "",
    val note: String = "",
    val updatedBy: String = ""
)

enum class TrackingStepState {
    COMPLETED,
    CURRENT,
    WAITING,
    PENDING,
    CANCELLED
}

data class TrackingStepUi(
    val stepNumber: Int,
    val key: String,
    val title: String,
    val state: TrackingStepState,
    val timestamp: String = "",
    val note: String = "",
    val updatedBy: String = ""
)

enum class ServiceType(val apiValue: String, val arabicLabel: String) {
    INSTALLATION("installation", "تركيب منظومة شمسية"),
    MAINTENANCE("maintenance", "صيانة منظومة شمسية")
}

data class ServiceTask(
    val id: Long,
    val requestNumber: String,
    val serviceType: ServiceType,
    val clientId: Long = 0L,
    val clientName: String = "",
    val clientPhone: String? = null, // Only shown when permitted by PHP policy
    val location: String = "",
    val systemDetails: String = "",
    val roofType: String = "",
    val priority: String = "medium",
    val issueType: String = "",
    val description: String = "",
    val engineerId: Long? = null,
    val preferredEngineerId: Long? = null,
    val engineerUserId: Long? = null,
    val engineerName: String = "",
    val assignmentMode: String = "",
    val assignmentStatus: String = "",
    val autoAssigned: Boolean = false,
    val imageUrl: String = "",
    val status: TaskStatus = TaskStatus.PENDING,
    val technicalReport: String = "",
    val requestedDate: String = "",
    val createdAt: String = "",
    val updatedAt: String = "",
    val reviewedAt: String = "",
    val assignedAt: String = "",
    val acceptedAt: String = "",
    val startedAt: String = "",
    val completedAt: String = "",
    val statusHistory: List<StatusHistoryEntry> = emptyList(),
    val cancellationStatus: CancellationRequestStatus = CancellationRequestStatus.NONE,
    val cancellationReason: String = "",
    val cancellationAdminNote: String = "",
    val cancellationRequestedAt: String = "",
    val cancellationDecidedAt: String = "",
    val isRated: Boolean = false,
    val canAccept: Boolean = true,
    val beforeImages: List<String> = emptyList(),
    val afterImages: List<String> = emptyList(),
    val executionDate: String = "",
    val reportStatus: String = "",
    val reportSubmittedAt: String = "",
    val adminApprovedAt: String = "",
    val clientConfirmedAt: String = "",
    val canConfirmCompletionFromServer: Boolean? = null,
    val requiresPhotos: Boolean = false,
    val engineerFee: Double? = null,
    val commissionDeducted: Double? = null,
    val netDue: Double? = null,
    val rejectionReason: String = ""
) {
    val canConfirmCompletion: Boolean
        get() = status != TaskStatus.CANCELLED &&
            status != TaskStatus.COMPLETED &&
            status != TaskStatus.REJECTED &&
            (canConfirmCompletionFromServer == true ||
                status == TaskStatus.AWAITING_CLIENT_CONFIRMATION ||
                status == TaskStatus.ADMIN_APPROVED)
    val isAwaitingEngineerAssignment: Boolean
        get() = status == TaskStatus.AWAITING_ASSIGNMENT ||
            assignmentStatus.equals("awaiting_assignment", ignoreCase = true) ||
            assignmentStatus.equals("waiting_assignment", ignoreCase = true) ||
            ((engineerId == null || engineerId <= 0L) && engineerName.isBlank() &&
                status in setOf(TaskStatus.PENDING, TaskStatus.UNDER_REVIEW))

    val canRequestCancellation: Boolean
        get() = status.isCancellableByClient &&
            cancellationStatus != CancellationRequestStatus.PENDING &&
            cancellationStatus != CancellationRequestStatus.APPROVED

    val canEditByClient: Boolean
        get() = status.isEditableByClient &&
            cancellationStatus != CancellationRequestStatus.PENDING &&
            cancellationStatus != CancellationRequestStatus.APPROVED

    val canHideFromClientList: Boolean
        get() = status == TaskStatus.CANCELLED &&
            cancellationStatus != CancellationRequestStatus.PENDING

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

        val hasAssignedEngineer = (engineerId != null && engineerId > 0L) || engineerName.isNotBlank() ||
            status in setOf(
                TaskStatus.ASSIGNED,
                TaskStatus.ACCEPTED,
                TaskStatus.IN_PROGRESS,
                TaskStatus.REPORT_SUBMITTED,
                TaskStatus.AWAITING_ADMIN_APPROVAL,
                TaskStatus.ADMIN_APPROVED,
                TaskStatus.AWAITING_CLIENT_CONFIRMATION,
                TaskStatus.COMPLETED
            )

        val currentStageIndex = when {
            status == TaskStatus.CANCELLED || status == TaskStatus.REJECTED -> -1
            status == TaskStatus.COMPLETED -> 10
            status == TaskStatus.AWAITING_CLIENT_CONFIRMATION -> 9
            status == TaskStatus.ADMIN_APPROVED -> 8
            status == TaskStatus.AWAITING_ADMIN_APPROVAL -> 7
            status == TaskStatus.REPORT_SUBMITTED -> 6
            status == TaskStatus.IN_PROGRESS -> 5
            status == TaskStatus.ACCEPTED && executionDate.isNotBlank() -> 4
            status == TaskStatus.ACCEPTED -> 3
            status == TaskStatus.ASSIGNED && hasAssignedEngineer -> 2
            status == TaskStatus.AWAITING_ASSIGNMENT -> 1
            status == TaskStatus.UNDER_REVIEW -> 1
            else -> 0
        }

        val newTs = createdAt.ifBlank { histTimestamp("pending", "submitted", "new") }
        val assignedTs = assignedAt.ifBlank { histTimestamp("assigned", "engineer_assigned") }
        val awaitAcceptTs = histTimestamp("awaiting_acceptance")
        val acceptedTs = acceptedAt.ifBlank { histTimestamp("accepted", "engineer_accepted") }
        val waitStartTs = histTimestamp("waiting_to_start")
        val startedTs = startedAt.ifBlank { histTimestamp("in_progress", "working") }
        val reportTs = reportSubmittedAt.ifBlank { histTimestamp("report_submitted", "report_sent") }
        val awaitAdminTs = histTimestamp("awaiting_admin_approval", "pending_admin_approval")
        val adminApprovedTs = adminApprovedAt.ifBlank { histTimestamp("admin_approved", "approved_by_admin") }
        val awaitClientTs = histTimestamp("awaiting_client_confirmation", "pending_client_confirmation")
        val completedTs = clientConfirmedAt.ifBlank { completedAt.ifBlank { histTimestamp("completed", "resolved") } }

        val stageTimestamps = listOf(
            newTs, assignedTs, awaitAcceptTs, acceptedTs, waitStartTs,
            startedTs, reportTs, awaitAdminTs, adminApprovedTs, awaitClientTs, completedTs
        )

        fun resolveState(index: Int): TrackingStepState {
            if (status == TaskStatus.CANCELLED || status == TaskStatus.REJECTED) {
                return if (stageTimestamps[index].isNotBlank() || index == 0) {
                    TrackingStepState.COMPLETED
                } else {
                    TrackingStepState.CANCELLED
                }
            }
            if (index == 1 && !hasAssignedEngineer && currentStageIndex <= 1) {
                return if (isAwaitingEngineerAssignment) TrackingStepState.WAITING else TrackingStepState.PENDING
            }
            return when {
                index < currentStageIndex -> TrackingStepState.COMPLETED
                index == currentStageIndex -> {
                    if (index == 10) TrackingStepState.COMPLETED else TrackingStepState.CURRENT
                }
                stageTimestamps[index].isNotBlank() -> TrackingStepState.COMPLETED
                else -> TrackingStepState.PENDING
            }
        }

        val engAssignNote = when {
            engineerName.isNotBlank() -> buildString {
                append("المهندس: ")
                append(engineerName)
                if (autoAssigned) append(" (تعيين تلقائي)")
                val extra = histNote("assigned", "engineer_assigned")
                if (extra.isNotBlank()) append(" — $extra")
            }
            isAwaitingEngineerAssignment -> histNote("awaiting_assignment", "waiting_assignment")
                .ifBlank { "لا يوجد مهندس متاح حالياً؛ الطلب في قائمة انتظار التعيين التلقائي" }
            else -> histNote("assigned", "engineer_assigned")
        }

        val reportNote = technicalReport.takeIf { it.isNotBlank() }
            ?: histNote("report_submitted", "report_sent")

        return listOf(
            TrackingStepUi(1, "new", "طلب جديد", resolveState(0), newTs, histNote("pending", "submitted", "new"), histActor("pending", "submitted")),
            TrackingStepUi(2, "assigned", "تم تعيين المهندس", resolveState(1), assignedTs, engAssignNote, histActor("assigned", "engineer_assigned")),
            TrackingStepUi(3, "awaiting_acceptance", "بانتظار قبول المهندس", resolveState(2), awaitAcceptTs, if (status == TaskStatus.REJECTED) rejectionReason else histNote("awaiting_acceptance"), histActor("awaiting_acceptance")),
            TrackingStepUi(4, "accepted", "تم قبول المهمة", resolveState(3), acceptedTs, histNote("accepted", "engineer_accepted"), histActor("accepted", "engineer_accepted")),
            TrackingStepUi(5, "waiting_to_start", "بانتظار بدء التنفيذ", resolveState(4), waitStartTs, executionDate.takeIf { it.isNotBlank() }?.let { "تاريخ التنفيذ: $it" } ?: histNote("waiting_to_start"), histActor("waiting_to_start")),
            TrackingStepUi(6, "in_progress", "جاري تنفيذ العمل", resolveState(5), startedTs, histNote("in_progress"), histActor("in_progress")),
            TrackingStepUi(7, "report_submitted", "تم إرسال تقرير الإنجاز", resolveState(6), reportTs, reportNote, histActor("report_submitted", "report_sent")),
            TrackingStepUi(8, "awaiting_admin_approval", "بانتظار موافقة الإدارة", resolveState(7), awaitAdminTs, histNote("awaiting_admin_approval", "pending_admin_approval"), histActor("awaiting_admin_approval")),
            TrackingStepUi(9, "admin_approved", "معتمد من الإدارة", resolveState(8), adminApprovedTs, histNote("admin_approved", "approved_by_admin"), histActor("admin_approved")),
            TrackingStepUi(10, "awaiting_client_confirmation", "بانتظار تأكيد العميل", resolveState(9), awaitClientTs, histNote("awaiting_client_confirmation", "pending_client_confirmation"), histActor("awaiting_client_confirmation")),
            TrackingStepUi(11, "completed", "مكتمل", resolveState(10), completedTs, histNote("completed", "resolved"), histActor("completed", "resolved"))
        )
    }
}

data class AppNotification(
    val id: Long,
    val title: String,
    val message: String,
    val type: String = "",
    val eventType: String = "",
    val referenceType: String = "",
    val referenceId: Long? = null,
    val isRead: Boolean = false,
    val createdAt: String = ""
)
