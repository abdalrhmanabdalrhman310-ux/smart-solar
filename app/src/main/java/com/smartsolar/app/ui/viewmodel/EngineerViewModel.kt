package com.smartsolar.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.smartsolar.app.AppContainer
import com.smartsolar.app.data.local.SessionPreferencesManager
import com.smartsolar.app.data.remote.NetworkErrorType
import com.smartsolar.app.data.remote.NetworkResult
import com.smartsolar.app.data.repository.ServicesRepository
import com.smartsolar.app.domain.model.EngineerAvailability
import com.smartsolar.app.domain.model.EngineerProfile
import com.smartsolar.app.domain.model.EngineerRating
import com.smartsolar.app.domain.model.ServiceTask
import com.smartsolar.app.domain.model.TaskStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class EngineerViewModel(
    private val servicesRepository: ServicesRepository,
    private val sessionPreferences: SessionPreferencesManager? = null
) : ViewModel() {

    private val _tasksState = MutableStateFlow<NetworkResult<List<ServiceTask>>>(NetworkResult.Loading)
    val tasksState: StateFlow<NetworkResult<List<ServiceTask>>> = _tasksState.asStateFlow()

    private val _availabilityState = MutableStateFlow(EngineerAvailability.AVAILABLE)
    val availabilityState: StateFlow<EngineerAvailability> = _availabilityState.asStateFlow()

    private val _availabilityUpdateResult = MutableStateFlow<NetworkResult<EngineerAvailability>?>(null)
    val availabilityUpdateResult: StateFlow<NetworkResult<EngineerAvailability>?> = _availabilityUpdateResult.asStateFlow()

    private val _taskActionResult = MutableStateFlow<NetworkResult<ServiceTask>?>(null)
    val taskActionResult: StateFlow<NetworkResult<ServiceTask>?> = _taskActionResult.asStateFlow()

    private val _selectedTask = MutableStateFlow<ServiceTask?>(null)
    val selectedTask: StateFlow<ServiceTask?> = _selectedTask.asStateFlow()

    private val _ratingsState = MutableStateFlow<NetworkResult<List<EngineerRating>>>(NetworkResult.Loading)
    val ratingsState: StateFlow<NetworkResult<List<EngineerRating>>> = _ratingsState.asStateFlow()

    private val _engineerProfileState = MutableStateFlow<EngineerProfile?>(null)
    val engineerProfileState: StateFlow<EngineerProfile?> = _engineerProfileState.asStateFlow()

    private var syncedUserId: Long = -1L
    private var cachedResolvedEngineerId: Long = 0L

    fun syncInitialAvailability(availability: EngineerAvailability, userId: Long = -1L) {
        if (userId <= 0L || userId != syncedUserId) {
            if (userId > 0L) syncedUserId = userId
            _availabilityState.value = availability
        }
    }

    fun loadAssignedTasks(
        currentUserId: Long,
        currentEngineerId: Long = 0L,
        currentEmail: String = "",
        currentFullName: String = ""
    ) {
        viewModelScope.launch {
            _tasksState.value = NetworkResult.Loading
            if (currentEngineerId > 0L) {
                cachedResolvedEngineerId = currentEngineerId
            }

            var resolvedName = currentFullName.trim()
            val engRes = servicesRepository.fetchEngineers()
            if (engRes is NetworkResult.Success) {
                val matched = engRes.data.firstOrNull { eng ->
                    currentEngineerId > 0L && eng.id == currentEngineerId
                } ?: engRes.data.firstOrNull { eng ->
                    currentUserId > 0L && eng.userId > 0L && eng.userId == currentUserId
                } ?: engRes.data.firstOrNull { eng ->
                    currentEmail.isNotBlank() && eng.email.equals(currentEmail.trim(), ignoreCase = true)
                } ?: engRes.data.firstOrNull { eng ->
                    resolvedName.isNotBlank() && eng.fullName.equals(resolvedName, ignoreCase = true)
                } ?: engRes.data.firstOrNull { eng ->
                    currentUserId > 0L && eng.id == currentUserId
                }
                if (matched != null) {
                    cachedResolvedEngineerId = matched.id
                    _engineerProfileState.value = matched
                    if (matched.fullName.isNotBlank()) {
                        resolvedName = matched.fullName
                    }
                    if (_availabilityUpdateResult.value !is NetworkResult.Loading) {
                        _availabilityState.value = matched.availability
                        sessionPreferences?.updateEngineerAvailabilityInSession(matched.availability)
                    }
                }
            }

            when (val res = servicesRepository.fetchServiceTasks("engineer")) {
                is NetworkResult.Success -> {
                    _tasksState.value = NetworkResult.Success(res.data)
                }
                is NetworkResult.Error -> _tasksState.value = res
                NetworkResult.Loading -> Unit
            }
        }
    }

    fun selectTask(task: ServiceTask) {
        _selectedTask.value = task
    }

    fun updateAvailability(newAvailability: EngineerAvailability) {
        if (_availabilityUpdateResult.value is NetworkResult.Loading) return
        if (newAvailability == EngineerAvailability.BUSY) {
            _availabilityUpdateResult.value = NetworkResult.Error(
                type = com.smartsolar.app.data.remote.NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "حالة «مشغول» يحددها النظام تلقائياً عند وجود مهمة نشطة؛ يمكنك التبديل يدوياً بين «متاح» و«غير نشط»."
            )
            return
        }
        viewModelScope.launch {
            _availabilityUpdateResult.value = NetworkResult.Loading
            val res = servicesRepository.updateEngineerAvailability(newAvailability)
            if (res is NetworkResult.Success) {
                _availabilityState.value = res.data
                sessionPreferences?.updateEngineerAvailabilityInSession(res.data)
            }
            _availabilityUpdateResult.value = res
        }
    }

    fun clearAvailabilityResult() {
        _availabilityUpdateResult.value = null
    }

    fun acceptTask(
        task: ServiceTask,
        currentUserId: Long,
        currentEngineerId: Long = 0L,
        currentEmail: String = "",
        currentFullName: String = ""
    ) {
        performTaskUpdate(
            task = task,
            action = com.smartsolar.app.data.remote.PhpEndpointContract.ACTION_ACCEPT_TASK,
            newStatus = TaskStatus.ACCEPTED,
            report = task.technicalReport,
            currentUserId = currentUserId,
            currentEngineerId = currentEngineerId,
            currentEmail = currentEmail,
            currentFullName = currentFullName
        )
    }

    fun updateTaskProgress(
        task: ServiceTask,
        newStatus: TaskStatus,
        report: String,
        currentUserId: Long,
        currentEngineerId: Long = 0L,
        currentEmail: String = "",
        currentFullName: String = ""
    ) {
        performTaskUpdate(
            task = task,
            action = com.smartsolar.app.data.remote.PhpEndpointContract.ACTION_UPDATE_STATUS,
            newStatus = newStatus,
            report = report,
            currentUserId = currentUserId,
            currentEngineerId = currentEngineerId,
            currentEmail = currentEmail,
            currentFullName = currentFullName
        )
    }

    fun rejectTask(
        task: ServiceTask,
        reason: String,
        currentUserId: Long,
        currentEngineerId: Long = 0L,
        currentEmail: String = "",
        currentFullName: String = ""
    ) {
        viewModelScope.launch {
            _taskActionResult.value = NetworkResult.Loading
            val res = servicesRepository.rejectTask(task, reason)
            if (res is NetworkResult.Success) {
                _selectedTask.value = res.data
                loadAssignedTasks(currentUserId, currentEngineerId, currentEmail, currentFullName)
            }
            _taskActionResult.value = res
        }
    }

    fun submitCompletionReport(
        task: ServiceTask,
        reportText: String,
        executionDate: String,
        beforeImageUris: List<Uri>,
        afterImageUris: List<Uri>,
        currentUserId: Long,
        currentEngineerId: Long = 0L,
        currentEmail: String = "",
        currentFullName: String = ""
    ) {
        if (reportText.trim().length < 5) {
            _taskActionResult.value = NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "يرجى كتابة وصف واضح للأعمال المنفذة في التقرير (5 أحرف على الأقل)."
            )
            return
        }
        val hasBefore = beforeImageUris.isNotEmpty() || task.beforeImages.isNotEmpty()
        val hasAfter = afterImageUris.isNotEmpty() || task.afterImages.isNotEmpty()
        if (task.requiresPhotos && (!hasBefore || !hasAfter)) {
            _taskActionResult.value = NetworkResult.Error(
                type = NetworkErrorType.VALIDATION_ERROR,
                arabicMessage = "هذا الطلب يتطلب إرفاق صور قبل العمل وبعد العمل قبل إرسال تقرير الإنجاز."
            )
            return
        }
        viewModelScope.launch {
            _taskActionResult.value = NetworkResult.Loading
            val res = servicesRepository.submitTaskCompletionReport(
                task = task,
                reportText = reportText,
                executionDate = executionDate,
                beforeImageUris = beforeImageUris,
                afterImageUris = afterImageUris
            )
            if (res is NetworkResult.Success) {
                _selectedTask.value = res.data
                loadAssignedTasks(currentUserId, currentEngineerId, currentEmail, currentFullName)
            }
            _taskActionResult.value = res
        }
    }

    private fun performTaskUpdate(
        task: ServiceTask,
        action: String,
        newStatus: TaskStatus,
        report: String,
        currentUserId: Long,
        currentEngineerId: Long,
        currentEmail: String,
        currentFullName: String
    ) {
        viewModelScope.launch {
            _taskActionResult.value = NetworkResult.Loading
            val res = servicesRepository.updateTaskStatus(task, action, newStatus, report)
            if (res is NetworkResult.Success) {
                _selectedTask.value = res.data
                loadAssignedTasks(currentUserId, currentEngineerId, currentEmail, currentFullName)
            }
            _taskActionResult.value = res
        }
    }

    fun clearTaskActionResult() {
        _taskActionResult.value = null
    }

    fun loadEngineerRatings(engineerId: Long) {
        viewModelScope.launch {
            _ratingsState.value = NetworkResult.Loading
            val targetId = if (cachedResolvedEngineerId > 0L) cachedResolvedEngineerId else engineerId
            _ratingsState.value = servicesRepository.fetchEngineerRatings(targetId)
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return EngineerViewModel(
                        servicesRepository = container.servicesRepository,
                        sessionPreferences = container.sessionPreferences
                    ) as T
                }
            }
    }
}
