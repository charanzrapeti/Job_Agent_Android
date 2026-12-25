package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class JobPulseRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireOwnerId(expectedUid: String): String {
        val currentUid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(currentUid == expectedUid) { "Signed-in user changed; refusing cross-user operation." }
        return currentUid
    }

    private fun userDocRef(uid: String) = db.collection("users").document(uid)
    private fun jobsCollection(uid: String) = userDocRef(uid).collection("jobs")
    private fun masterDocsCollection(uid: String) = userDocRef(uid).collection("masterDocuments")

    /**
     * Ensures a user document exists without overwriting any existing fields
     * maintained by the shared web app (such as agentConnected or nextSerialNumber).
     */
    suspend fun ensureUserProfile(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireOwnerId(userId)
            val docRef = userDocRef(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val payload = mapOf(
                    "ownerId" to uid,
                    "displayName" to (displayName?.trim()?.take(200) ?: ""),
                    "nextSerialNumber" to 1L,
                    "sampleSeeded" to false,
                    "agentConnected" to false,
                    "agentLabel" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireOwnerId(userId)
        val path = "users/$uid"
        emitAll(
            userDocRef(uid)
                .snapshots()
                .map { snapshot -> snapshot.toUserProfileSafe() }
                .catch { error ->
                    logListenerError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeJobs(userId: String): Flow<List<JobItem>> = flow {
        val uid = requireOwnerId(userId)
        val path = "users/$uid/jobs"
        emitAll(
            jobsCollection(uid)
                .whereEqualTo("ownerId", uid)
                .limit(QUERY_LIMIT)
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.toJobItemSafe() } }
                .catch { error ->
                    logListenerError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeMasterDocuments(userId: String): Flow<List<MasterDocument>> = flow {
        val uid = requireOwnerId(userId)
        val path = "users/$uid/masterDocuments"
        emitAll(
            masterDocsCollection(uid)
                .whereEqualTo("ownerId", uid)
                .limit(QUERY_LIMIT)
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.toMasterDocumentSafe() } }
                .catch { error ->
                    logListenerError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveHumanInputs(
        userId: String,
        jobId: String,
        humanInputs: String,
    ): Result<Unit> {
        var docPath = "users/$userId/jobs/$jobId"
        return try {
            val uid = requireOwnerId(userId)
            require(jobId.isNotBlank()) { "Job ID cannot be blank" }
            val trimmed = humanInputs.take(MAX_HUMAN_INPUTS_LENGTH)
            val docRef = jobsCollection(uid).document(jobId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "humanInputs" to trimmed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun approveJob(userId: String, jobId: String): Result<Unit> {
        var docPath = "users/$userId/jobs/$jobId"
        return try {
            val uid = requireOwnerId(userId)
            require(jobId.isNotBlank()) { "Job ID cannot be blank" }
            val docRef = jobsCollection(uid).document(jobId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "stage" to JobStage.QUEUED.wireValue,
                    "queueStatus" to QueueStatus.PENDING.wireValue,
                    "approvedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun rejectJob(userId: String, jobId: String): Result<Unit> {
        var docPath = "users/$userId/jobs/$jobId"
        return try {
            val uid = requireOwnerId(userId)
            require(jobId.isNotBlank()) { "Job ID cannot be blank" }
            val docRef = jobsCollection(uid).document(jobId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markUpdateRead(userId: String, jobId: String): Result<Unit> {
        var docPath = "users/$userId/jobs/$jobId"
        return try {
            val uid = requireOwnerId(userId)
            require(jobId.isNotBlank()) { "Job ID cannot be blank" }
            val docRef = jobsCollection(uid).document(jobId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "update.read" to true,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markAllUpdatesRead(userId: String, jobIds: List<String>): Result<Unit> {
        val path = "users/$userId/jobs (batch mark read)"
        return try {
            val uid = requireOwnerId(userId)
            if (jobIds.isEmpty()) return Result.success(Unit)
            val batch = db.batch()
            jobIds.forEach { jobId ->
                if (jobId.isNotBlank()) {
                    batch.update(
                        jobsCollection(uid).document(jobId),
                        mapOf(
                            "update.read" to true,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        ),
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun createMasterDocument(
        userId: String,
        title: String,
        category: DocumentCategory,
        overleafUrl: String,
        description: String,
    ): Result<Unit> {
        var docPath = "users/$userId/masterDocuments"
        return try {
            val uid = requireOwnerId(userId)
            val cleanTitle = title.trim()
            val cleanUrl = overleafUrl.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= MAX_DOC_TITLE_LENGTH) {
                "Title must be between 1 and $MAX_DOC_TITLE_LENGTH characters."
            }
            require(cleanUrl.isNotEmpty() && cleanUrl.length <= MAX_DOC_URL_LENGTH) {
                "Please enter a valid Overleaf URL."
            }
            val docRef = masterDocsCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "ownerId" to uid,
                "title" to cleanTitle,
                "category" to category.wireValue,
                "overleafUrl" to cleanUrl,
                "description" to description.trim().take(MAX_DOC_DESCRIPTION_LENGTH),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMasterDocument(
        userId: String,
        docId: String,
        title: String,
        category: DocumentCategory,
        overleafUrl: String,
        description: String,
    ): Result<Unit> {
        var docPath = "users/$userId/masterDocuments/$docId"
        return try {
            val uid = requireOwnerId(userId)
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            val cleanTitle = title.trim()
            val cleanUrl = overleafUrl.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= MAX_DOC_TITLE_LENGTH) {
                "Title must be between 1 and $MAX_DOC_TITLE_LENGTH characters."
            }
            require(cleanUrl.isNotEmpty() && cleanUrl.length <= MAX_DOC_URL_LENGTH) {
                "Please enter a valid Overleaf URL."
            }
            val docRef = masterDocsCollection(uid).document(docId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category.wireValue,
                    "overleafUrl" to cleanUrl,
                    "description" to description.trim().take(MAX_DOC_DESCRIPTION_LENGTH),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMasterDocument(userId: String, docId: String): Result<Unit> {
        var docPath = "users/$userId/masterDocuments/$docId"
        return try {
            val uid = requireOwnerId(userId)
            require(docId.isNotBlank()) { "Document ID cannot be blank" }
            val docRef = masterDocsCollection(uid).document(docId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logListenerError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        uid: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: error
        if (auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    companion object {
        private const val QUERY_LIMIT = 100L
        const val MAX_HUMAN_INPUTS_LENGTH = 20000
        const val MAX_DOC_TITLE_LENGTH = 200
        const val MAX_DOC_URL_LENGTH = 2000
        const val MAX_DOC_DESCRIPTION_LENGTH = 5000
    }
}
