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
    val ratings: List<EngineerRating> = emptyList()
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
    PENDING("pending", "قيد الانتظار"),
    UNDER_REVIEW("under_review", "قيد مراجعة الطلب"),
    AWAITING_ASSIGNMENT("awaiting_assignment", "بانتظار تعيين مهندس"),
    ASSIGNED("assigned", "تم تعيين المهندس"),
    ACCEPTED("accepted", "قبل المهندس المهمة"),
    IN_PROGRESS("in_progress", "بدأ تنفيذ العمل"),
    COMPLETED("completed", "تم إكمال العمل"),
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
                "assigned", "engineer_assigned", "تم التعيين", "تم تعيين المهندس" -> ASSIGNED
                "accepted", "engineer_accepted", "approved", "مقبول", "قبل المهندس المهمة" -> ACCEPTED
                "in_progress", "working", "active", "قيد التنفيذ", "بدأ تنفيذ العمل" -> IN_PROGRESS
                "completed", "done", "finished", "resolved", "مكتمل", "تم إكمال العمل" -> COMPLETED
                "cancelled", "canceled", "rejected", "ملغي" -> CANCELLED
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
    val canAccept: Boolean = true
) {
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
            status in setOf(TaskStatus.ASSIGNED, TaskStatus.ACCEPTED, TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED)

        val currentStageIndex = when {
            status == TaskStatus.CANCELLED -> -1
            status == TaskStatus.COMPLETED -> 5
            status == TaskStatus.IN_PROGRESS -> 4
            status == TaskStatus.ACCEPTED -> 3
            status == TaskStatus.ASSIGNED || (hasAssignedEngineer && status in setOf(TaskStatus.PENDING, TaskStatus.UNDER_REVIEW)) -> 2
            status == TaskStatus.AWAITING_ASSIGNMENT -> 2
            status == TaskStatus.UNDER_REVIEW -> 1
            else -> 0
        }

        val completedTs = completedAt.ifBlank { histTimestamp("completed", "resolved") }
        val startedTs = startedAt.ifBlank { histTimestamp("in_progress", "working") }
        val acceptedTs = acceptedAt.ifBlank { histTimestamp("accepted", "engineer_accepted") }
        val assignedTs = assignedAt.ifBlank { histTimestamp("assigned", "engineer_assigned") }
        val reviewedTs = reviewedAt.ifBlank { histTimestamp("under_review", "reviewed") }
        val submittedTs = createdAt.ifBlank { histTimestamp("pending", "submitted") }

        val stageTimestamps = listOf(submittedTs, reviewedTs, assignedTs, acceptedTs, startedTs, completedTs)

        fun resolveState(index: Int): TrackingStepState {
            if (status == TaskStatus.CANCELLED) {
                return if (stageTimestamps[index].isNotBlank() || index == 0) {
                    TrackingStepState.COMPLETED
                } else {
                    TrackingStepState.CANCELLED
                }
            }
            if (index == 2 && !hasAssignedEngineer && currentStageIndex <= 2) {
                return if (isAwaitingEngineerAssignment) TrackingStepState.WAITING else TrackingStepState.PENDING
            }
            return when {
                index < currentStageIndex -> TrackingStepState.COMPLETED
                index == currentStageIndex -> {
                    if (index == 5) TrackingStepState.COMPLETED else TrackingStepState.CURRENT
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

        val engExecNote = technicalReport.takeIf { it.isNotBlank() && status in setOf(TaskStatus.IN_PROGRESS, TaskStatus.COMPLETED) }.orEmpty()

        return listOf(
            TrackingStepUi(
                stepNumber = 1,
                key = "submitted",
                title = "تم إرسال الطلب",
                state = resolveState(0),
                timestamp = submittedTs,
                note = histNote("pending", "submitted"),
                updatedBy = histActor("pending", "submitted")
            ),
            TrackingStepUi(
                stepNumber = 2,
                key = "under_review",
                title = "قيد مراجعة الطلب",
                state = resolveState(1),
                timestamp = reviewedTs,
                note = histNote("under_review", "reviewed"),
                updatedBy = histActor("under_review", "reviewed")
            ),
            TrackingStepUi(
                stepNumber = 3,
                key = "assigned",
                title = "تم تعيين المهندس",
                state = resolveState(2),
                timestamp = assignedTs,
                note = engAssignNote,
                updatedBy = histActor("assigned", "engineer_assigned")
            ),
            TrackingStepUi(
                stepNumber = 4,
                key = "accepted",
                title = "قبل المهندس المهمة",
                state = resolveState(3),
                timestamp = acceptedTs,
                note = histNote("accepted", "engineer_accepted"),
                updatedBy = histActor("accepted", "engineer_accepted")
            ),
            TrackingStepUi(
                stepNumber = 5,
                key = "in_progress",
                title = "بدأ تنفيذ العمل",
                state = resolveState(4),
                timestamp = startedTs,
                note = histNote("in_progress").ifBlank { if (status == TaskStatus.IN_PROGRESS) engExecNote else "" },
                updatedBy = histActor("in_progress")
            ),
            TrackingStepUi(
                stepNumber = 6,
                key = "completed",
                title = "تم إكمال العمل",
                state = resolveState(5),
                timestamp = completedTs,
                note = histNote("completed", "resolved").ifBlank { if (status == TaskStatus.COMPLETED) engExecNote else "" },
                updatedBy = histActor("completed", "resolved")
            )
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
