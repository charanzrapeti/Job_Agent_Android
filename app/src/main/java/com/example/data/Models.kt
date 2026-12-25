package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class JobStage(val wireValue: String) {
    FILTERED("filtered"),
    QUEUED("queued");

    companion object {
        fun fromWire(value: String?): JobStage =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: FILTERED
    }
}

enum class QueueStatus(val wireValue: String, val label: String) {
    PENDING("pending", "Pending"),
    WORKING("working", "Working"),
    DONE("done", "Done");

    companion object {
        fun fromWire(value: String?): QueueStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class QueueFilter(val label: String) {
    ALL("All"),
    PENDING("Pending"),
    WORKING("Working"),
    DONE("Done"),
}

enum class DocumentCategory(val wireValue: String, val label: String) {
    CV("cv", "CV"),
    MOTIVATION_LETTER("motivation_letter", "Motivation Letter"),
    OTHERS("others", "Others");

    companion object {
        fun fromWire(value: String?): DocumentCategory =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: OTHERS
    }
}

enum class UpdateStatus(val wireValue: String, val label: String) {
    WAITING("waiting", "Waiting"),
    UPDATE("update", "Update"),
    INTERVIEW("interview", "Interview"),
    REJECTED("rejected", "Rejected");

    companion object {
        fun fromWire(value: String?): UpdateStatus =
            entries.firstOrNull { it.wireValue.equals(value, ignoreCase = true) } ?: WAITING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    val ownerId: String = "",
    val displayName: String = "",
    val nextSerialNumber: Long = 1L,
    val sampleSeeded: Boolean = false,
    val agentConnected: Boolean = false,
    val agentLabel: String = "",
    @ServerTimestamp val agentLastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class JobDocumentItem(
    val id: String = "",
    val category: String = DocumentCategory.OTHERS.wireValue,
    val title: String = "",
    val overleafUrl: String = "",
    val description: String = "",
) {
    val categoryEnum: DocumentCategory get() = DocumentCategory.fromWire(category)
}

@Keep
@IgnoreExtraProperties
data class JobUpdateInfo(
    val status: String = UpdateStatus.WAITING.wireValue,
    val headline: String = "",
    val summary: String = "",
    val updatedAt: Timestamp? = null,
    val read: Boolean = true,
) {
    val statusEnum: UpdateStatus get() = UpdateStatus.fromWire(status)
    val hasContent: Boolean get() = headline.isNotBlank() || summary.isNotBlank() || status != UpdateStatus.WAITING.wireValue
}

@Keep
@IgnoreExtraProperties
data class JobItem(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val serialNumber: Long = 0L,
    val title: String = "",
    val company: String = "",
    val location: String = "",
    val workMode: String = "",
    val postedDate: String = "",
    val description: String = "",
    val aiModifications: String = "",
    val humanInputs: String = "",
    val documents: List<JobDocumentItem> = emptyList(),
    val stage: String = JobStage.FILTERED.wireValue,
    val queueStatus: String = QueueStatus.PENDING.wireValue,
    val createdByAgent: Boolean = false,
    val approvedAt: Timestamp? = null,
    val processedAt: Timestamp? = null,
    val update: JobUpdateInfo? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val stageEnum: JobStage get() = JobStage.fromWire(stage)
    val queueStatusEnum: QueueStatus get() = QueueStatus.fromWire(queueStatus)
}

@Keep
@IgnoreExtraProperties
data class MasterDocument(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val title: String = "",
    val category: String = DocumentCategory.CV.wireValue,
    val overleafUrl: String = "",
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val categoryEnum: DocumentCategory get() = DocumentCategory.fromWire(category)
}

/**
 * Type-safe DocumentSnapshot mappers that tolerate schema drift from the shared web app
 * and always resolve pending server timestamps via ServerTimestampBehavior.ESTIMATE.
 */
fun DocumentSnapshot.toUserProfileSafe(): UserProfile? {
    if (!exists()) return null
    val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    val data = getData(est) ?: return null
    return UserProfile(
        ownerId = data["ownerId"] as? String ?: id,
        displayName = data["displayName"] as? String ?: "",
        nextSerialNumber = (data["nextSerialNumber"] as? Number)?.toLong() ?: 1L,
        sampleSeeded = data["sampleSeeded"] as? Boolean ?: false,
        agentConnected = data["agentConnected"] as? Boolean ?: false,
        agentLabel = data["agentLabel"] as? String ?: "",
        agentLastSeenAt = data["agentLastSeenAt"] as? Timestamp,
        createdAt = data["createdAt"] as? Timestamp,
        updatedAt = data["updatedAt"] as? Timestamp,
    )
}

fun DocumentSnapshot.toJobItemSafe(): JobItem {
    val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    val data = getData(est) ?: emptyMap()

    val rawDocs = data["documents"] as? List<*>
    val docs = rawDocs?.mapIndexedNotNull { idx, entry ->
        val map = entry as? Map<*, *> ?: return@mapIndexedNotNull null
        JobDocumentItem(
            id = map["id"] as? String ?: "doc_$idx",
            category = map["category"] as? String ?: DocumentCategory.OTHERS.wireValue,
            title = map["title"] as? String ?: "",
            overleafUrl = map["overleafUrl"] as? String ?: "",
            description = map["description"] as? String ?: "",
        )
    } ?: emptyList()

    val rawUpdate = data["update"] as? Map<*, *>
    val updateInfo = rawUpdate?.let { map ->
        JobUpdateInfo(
            status = map["status"] as? String ?: UpdateStatus.WAITING.wireValue,
            headline = map["headline"] as? String ?: "",
            summary = map["summary"] as? String ?: "",
            updatedAt = map["updatedAt"] as? Timestamp,
            read = map["read"] as? Boolean ?: true,
        )
    }

    return JobItem(
        id = id,
        ownerId = data["ownerId"] as? String ?: "",
        serialNumber = (data["serialNumber"] as? Number)?.toLong() ?: 0L,
        title = data["title"] as? String ?: "Untitled Role",
        company = data["company"] as? String ?: "",
        location = data["location"] as? String ?: "",
        workMode = data["workMode"] as? String ?: "",
        postedDate = data["postedDate"] as? String ?: "",
        description = data["description"] as? String ?: "",
        aiModifications = data["aiModifications"] as? String ?: "",
        humanInputs = data["humanInputs"] as? String ?: "",
        documents = docs,
        stage = data["stage"] as? String ?: JobStage.FILTERED.wireValue,
        queueStatus = data["queueStatus"] as? String ?: QueueStatus.PENDING.wireValue,
        createdByAgent = data["createdByAgent"] as? Boolean ?: false,
        approvedAt = data["approvedAt"] as? Timestamp,
        processedAt = data["processedAt"] as? Timestamp,
        update = updateInfo,
        createdAt = data["createdAt"] as? Timestamp,
        updatedAt = data["updatedAt"] as? Timestamp,
    )
}

fun DocumentSnapshot.toMasterDocumentSafe(): MasterDocument {
    val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    val data = getData(est) ?: emptyMap()
    return MasterDocument(
        id = id,
        ownerId = data["ownerId"] as? String ?: "",
        title = data["title"] as? String ?: "Untitled Document",
        category = data["category"] as? String ?: DocumentCategory.OTHERS.wireValue,
        overleafUrl = data["overleafUrl"] as? String ?: "",
        description = data["description"] as? String ?: "",
        createdAt = data["createdAt"] as? Timestamp,
        updatedAt = data["updatedAt"] as? Timestamp,
    )
}
