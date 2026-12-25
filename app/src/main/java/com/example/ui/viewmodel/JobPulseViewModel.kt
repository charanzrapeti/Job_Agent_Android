package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DocumentCategory
import com.example.data.JobItem
import com.example.data.JobPulseRepository
import com.example.data.MasterDocument
import com.example.data.QueueFilter
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class NewUpdateBanner(
    val jobId: String,
    val title: String,
    val headline: String,
)

enum class SaveStatus {
    IDLE,
    SAVING,
    SAVED,
    ERROR,
}

class JobPulseViewModel(
    private val repository: JobPulseRepository,
    val currentUserId: String,
    displayName: String?,
) : ViewModel() {

    private var hasLoadedInitialJobs = false
    private var lastKnownUpdateKeys: Map<String, String> = emptyMap()
    private var humanInputSaveJob: Job? = null

    private val _selectedQueueFilter = MutableStateFlow(QueueFilter.ALL)
    val selectedQueueFilter: StateFlow<QueueFilter> = _selectedQueueFilter.asStateFlow()

    private val _newUpdateBanner = MutableStateFlow<NewUpdateBanner?>(null)
    val newUpdateBanner: StateFlow<NewUpdateBanner?> = _newUpdateBanner.asStateFlow()

    private val _humanInputSaveStatus = MutableStateFlow(SaveStatus.IDLE)
    val humanInputSaveStatus: StateFlow<SaveStatus> = _humanInputSaveStatus.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, displayName)
        }
    }

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            if (isPureCancellation(error)) throw error
            Log.w(TAG, "Error observing user profile", unwrapFirestoreError(error) ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null,
        )

    val jobsState: StateFlow<UiState<List<JobItem>>> = repository.observeJobs(currentUserId)
        .onEach { jobs -> detectNewRealTimeUpdates(jobs) }
        .map<List<JobItem>, UiState<List<JobItem>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = unwrapFirestoreError(error)
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing jobs", root)
            emit(UiState.Error(friendlyFirestoreMessage(root)))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val masterDocumentsState: StateFlow<UiState<List<MasterDocument>>> =
        repository.observeMasterDocuments(currentUserId)
            .map<List<MasterDocument>, UiState<List<MasterDocument>>> { docs ->
                val sorted = docs.sortedWith(
                    compareBy<MasterDocument> { it.categoryEnum.ordinal }
                        .thenBy { it.title.lowercase() }
                )
                UiState.Success(sorted)
            }
            .catch { error ->
                val fsError = unwrapFirestoreError(error)
                if (fsError == null && error is CancellationException) throw error
                val root = fsError ?: error
                Log.w(TAG, "Error observing master documents", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    private fun detectNewRealTimeUpdates(jobs: List<JobItem>) {
        val currentKeys = jobs.mapNotNull { job ->
            val upd = job.update ?: return@mapNotNull null
            if (!upd.hasContent) return@mapNotNull null
            val stamp = upd.updatedAt?.toDate()?.time?.toString() ?: ""
            job.id to "${upd.status}|${upd.headline}|$stamp|${upd.read}"
        }.toMap()

        if (!hasLoadedInitialJobs) {
            hasLoadedInitialJobs = true
            lastKnownUpdateKeys = currentKeys
            return
        }

        val newlyUpdatedJob = jobs.firstOrNull { job ->
            val upd = job.update ?: return@firstOrNull false
            val newKey = currentKeys[job.id] ?: return@firstOrNull false
            val oldKey = lastKnownUpdateKeys[job.id]
            newKey != oldKey && !upd.read && upd.hasContent
        }

        lastKnownUpdateKeys = currentKeys

        if (newlyUpdatedJob != null) {
            val upd = newlyUpdatedJob.update!!
            _newUpdateBanner.value = NewUpdateBanner(
                jobId = newlyUpdatedJob.id,
                title = newlyUpdatedJob.title,
                headline = upd.headline.ifBlank { "New ${upd.statusEnum.label.lowercase()} update" },
            )
        }
    }

    fun dismissUpdateBanner() {
        _newUpdateBanner.value = null
    }

    fun selectQueueFilter(filter: QueueFilter) {
        _selectedQueueFilter.value = filter
    }

    fun clearToastMessage() {
        _toastMessage.value = null
    }

    fun resetSaveStatus() {
        humanInputSaveJob?.cancel()
        _humanInputSaveStatus.value = SaveStatus.IDLE
    }

    fun scheduleHumanInputsSave(jobId: String, text: String) {
        humanInputSaveJob?.cancel()
        _humanInputSaveStatus.value = SaveStatus.SAVING
        humanInputSaveJob = viewModelScope.launch {
            delay(DEBOUNCE_SAVE_MS)
            persistHumanInputs(jobId, text, showToast = false)
        }
    }

    fun saveHumanInputsNow(jobId: String, text: String) {
        humanInputSaveJob?.cancel()
        viewModelScope.launch {
            persistHumanInputs(jobId, text, showToast = true)
        }
    }

    private suspend fun persistHumanInputs(jobId: String, text: String, showToast: Boolean) {
        _humanInputSaveStatus.value = SaveStatus.SAVING
        val result = repository.saveHumanInputs(currentUserId, jobId, text)
        if (result.isSuccess) {
            _humanInputSaveStatus.value = SaveStatus.SAVED
            if (showToast) _toastMessage.value = "Notes saved"
        } else {
            _humanInputSaveStatus.value = SaveStatus.ERROR
            _toastMessage.value = result.exceptionOrNull()?.let(::friendlyFirestoreMessage)
                ?: "Failed to save notes"
        }
    }

    fun approveJob(jobId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.approveJob(currentUserId, jobId)
            if (result.isSuccess) {
                _toastMessage.value = "Moved to Queue"
                onSuccess()
            } else {
                _toastMessage.value = result.exceptionOrNull()?.let(::friendlyFirestoreMessage)
                    ?: "Failed to approve job"
            }
        }
    }

    fun rejectJob(jobId: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val result = repository.rejectJob(currentUserId, jobId)
            if (result.isSuccess) {
                _toastMessage.value = "Job removed"
                onSuccess()
            } else {
                _toastMessage.value = result.exceptionOrNull()?.let(::friendlyFirestoreMessage)
                    ?: "Failed to remove job"
            }
        }
    }

    fun markUpdateRead(jobId: String) {
        viewModelScope.launch {
            val result = repository.markUpdateRead(currentUserId, jobId)
            if (result.isFailure) {
                _toastMessage.value = result.exceptionOrNull()?.let(::friendlyFirestoreMessage)
                    ?: "Failed to mark as read"
            }
        }
    }

    fun markAllUpdatesRead(unreadJobIds: List<String>) {
        if (unreadJobIds.isEmpty()) return
        viewModelScope.launch {
            val result = repository.markAllUpdatesRead(currentUserId, unreadJobIds)
            if (result.isSuccess) {
                _toastMessage.value = "All updates marked read"
            } else {
                _toastMessage.value = result.exceptionOrNull()?.let(::friendlyFirestoreMessage)
                    ?: "Failed to mark all read"
            }
        }
    }

    fun createMasterDocument(
        title: String,
        category: DocumentCategory,
        overleafUrl: String,
        description: String,
        onComplete: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.createMasterDocument(
                userId = currentUserId,
                title = title,
                category = category,
                overleafUrl = overleafUrl,
                description = description,
            )
            if (result.isSuccess) {
                _toastMessage.value = "Document added"
                onComplete(true)
            } else {
                _toastMessage.value = result.exceptionOrNull()?.let(::friendlyFirestoreMessage)
                    ?: "Failed to add document"
                onComplete(false)
            }
        }
    }

    fun updateMasterDocument(
        docId: String,
        title: String,
        category: DocumentCategory,
        overleafUrl: String,
        description: String,
        onComplete: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            val result = repository.updateMasterDocument(
                userId = currentUserId,
                docId = docId,
                title = title,
                category = category,
                overleafUrl = overleafUrl,
                description = description,
            )
            if (result.isSuccess) {
                _toastMessage.value = "Document updated"
                onComplete(true)
            } else {
                _toastMessage.value = result.exceptionOrNull()?.let(::friendlyFirestoreMessage)
                    ?: "Failed to update document"
                onComplete(false)
            }
        }
    }

    fun deleteMasterDocument(docId: String) {
        viewModelScope.launch {
            val result = repository.deleteMasterDocument(currentUserId, docId)
            if (result.isSuccess) {
                _toastMessage.value = "Document deleted"
            } else {
                _toastMessage.value = result.exceptionOrNull()?.let(::friendlyFirestoreMessage)
                    ?: "Failed to delete document"
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private fun isPureCancellation(error: Throwable): Boolean =
        unwrapFirestoreError(error) == null && error is CancellationException

    companion object {
        private const val TAG = "JobPulseVM"
        private const val STOP_TIMEOUT_MS = 5000L
        private const val DEBOUNCE_SAVE_MS = 900L
    }
}
