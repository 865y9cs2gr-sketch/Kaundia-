package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.auth.isBootstrapAdmin
import com.example.data.model.BanglaUtils
import com.example.data.model.Complaint
import com.example.data.model.ComplaintStatus
import com.example.data.model.PrivacyMode
import com.example.data.remote.OperationType
import com.example.data.remote.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.QuerySnapshot
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.atomic.AtomicBoolean

class ComplaintRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        }
        return uid
    }

    private fun mapSnapshotSafely(snapshot: QuerySnapshot): List<Complaint> {
        return snapshot.documents.mapNotNull { doc ->
            try {
                doc.toObject(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } catch (_: Exception) {
                null
            }
        }.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }

    suspend fun syncUserProfile(user: FirebaseUser): Result<Unit> {
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch." }
            withTimeout(10_000L) {
                val docRef = db.collection("users").document(uid)
                val existing = docRef.get().await()
                val profileUpdates = buildMap<String, Any> {
                    put("userId", uid)
                    user.displayName?.takeIf { it.isNotBlank() }?.let { put("displayName", it.take(120)) }
                    user.email?.takeIf { it.isNotBlank() }?.let { put("email", it.take(200)) }
                    user.photoUrl?.toString()?.takeIf { it.isNotBlank() }?.let { put("photoUrl", it.take(500)) }
                    put("updatedAt", FieldValue.serverTimestamp())
                    if (!existing.exists()) {
                        put("createdAt", FieldValue.serverTimestamp())
                    }
                }
                if (existing.exists()) {
                    val allowedUpdate = profileUpdates.filterKeys { it != "userId" && it != "createdAt" }
                    docRef.update(allowedUpdate).await()
                } else {
                    docRef.set(profileUpdates).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                handleFirestoreError(e, OperationType.WRITE, path)
                Result.failure(e)
            } else {
                throw e
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun checkIsAdmin(user: FirebaseUser): Boolean {
        if (isBootstrapAdmin(user)) return true
        val path = "admins/${user.uid}"
        return try {
            withTimeoutOrNull(8_000L) {
                db.collection("admins").document(user.uid).get().await().exists()
            } ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    fun observeComplaints(userId: String, isAdmin: Boolean): Flow<List<Complaint>> = callbackFlow {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            close(e)
            return@callbackFlow
        }
        if (uid != userId) {
            close(IllegalStateException("Authenticated user changed."))
            return@callbackFlow
        }

        val query = if (isAdmin) {
            db.collection("complaints")
        } else {
            // Rules are NOT filters: non-admins must filter strictly by userId
            db.collection("complaints").whereEqualTo("userId", uid)
        }

        val emittedAny = AtomicBoolean(false)

        // 1) Attach real-time listener immediately (including metadata so cache hits appear instantly)
        val registration = query.addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
            if (error != null) {
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(error, OperationType.LIST, "complaints")
                }
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                // Emit immediately if we have server data or non-empty cached data
                if (!snapshot.metadata.isFromCache || !snapshot.isEmpty) {
                    emittedAny.set(true)
                    trySend(mapSnapshotSafely(snapshot))
                }
            }
        }

        // 2) Parallel fast one-shot server fetch with timeout so cold watch streams never spin forever
        val timeoutJob = launch {
            val serverResult = try {
                withTimeoutOrNull(12_000L) {
                    query.get(Source.SERVER).await()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (auth.currentUser?.uid == uid) {
                    handleFirestoreError(e, OperationType.LIST, "complaints")
                }
                if (!emittedAny.get()) {
                    close(e)
                }
                return@launch
            }

            if (serverResult != null) {
                if (!emittedAny.get()) {
                    emittedAny.set(true)
                    trySend(mapSnapshotSafely(serverResult))
                }
            } else if (!emittedAny.get()) {
                // Check cache as last resort before timing out
                val cached = try {
                    query.get(Source.CACHE).await()
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                if (cached != null && !cached.isEmpty) {
                    emittedAny.set(true)
                    trySend(mapSnapshotSafely(cached))
                } else {
                    close(IllegalStateException("SERVER_TIMEOUT"))
                }
            }
        }

        awaitClose {
            timeoutJob.cancel()
            registration.remove()
        }
    }

    suspend fun submitComplaint(
        ward: String,
        village: String,
        category: String,
        details: String,
        privacyMode: PrivacyMode,
        reporterName: String,
        reporterPhone: String
    ): Result<Complaint> {
        var docPath = "complaints"
        return try {
            val uid = requireUserId()
            val cleanWard = ward.trim()
            val cleanVillage = village.trim()
            val cleanCategory = category.trim()
            val cleanDetails = details.trim()
            val nowMillis = System.currentTimeMillis()
            val displayDate = BanglaUtils.formatDateBn(nowMillis)

            val trackingId = BanglaUtils.generateTrackingId()
            docPath = "complaints/$trackingId"
            val docRef = db.collection("complaints").document(trackingId)

            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("ward", cleanWard)
                put("village", cleanVillage)
                put("category", cleanCategory)
                put("details", cleanDetails)
                put("privacy", privacyMode.storageKey)
                if (privacyMode == PrivacyMode.NAMED) {
                    val cleanName = reporterName.trim()
                    val cleanPhone = reporterPhone.trim()
                    if (cleanName.isNotEmpty()) put("reporterName", cleanName)
                    if (cleanPhone.isNotEmpty()) put("reporterPhone", cleanPhone)
                }
                put("status", ComplaintStatus.REVIEW.storageKey)
                put("displayDate", displayDate)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }

            withTimeout(15_000L) {
                docRef.set(payload).await()
            }

            Result.success(
                Complaint(
                    id = trackingId,
                    userId = uid,
                    ward = cleanWard,
                    village = cleanVillage,
                    category = cleanCategory,
                    details = cleanDetails,
                    privacy = privacyMode.storageKey,
                    reporterName = if (privacyMode == PrivacyMode.NAMED) reporterName.trim() else "",
                    reporterPhone = if (privacyMode == PrivacyMode.NAMED) reporterPhone.trim() else "",
                    status = ComplaintStatus.REVIEW.storageKey,
                    displayDate = displayDate,
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
            )
        } catch (e: CancellationException) {
            if (e is TimeoutCancellationException) {
                handleFirestoreError(e, OperationType.CREATE, docPath)
                Result.failure(IllegalStateException("SUBMIT_TIMEOUT"))
            } else {
                throw e
            }
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateStatus(trackingId: String, newStatus: ComplaintStatus): Result<Unit> {
        val docPath = "complaints/$trackingId"
        return try {
            requireUserId()
            require(trackingId.isNotBlank()) { "Tracking ID cannot be blank" }
            db.collection("complaints").document(trackingId)
                .update(
                    mapOf(
                        "status" to newStatus.storageKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateComplaintDetails(trackingId: String, newDetails: String): Result<Unit> {
        val docPath = "complaints/$trackingId"
        return try {
            requireUserId()
            val trimmed = newDetails.trim()
            require(trimmed.isNotEmpty() && trimmed.length <= 1200) { "Invalid details length" }
            db.collection("complaints").document(trackingId)
                .update(
                    mapOf(
                        "details" to trimmed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteComplaint(trackingId: String): Result<Unit> {
        val docPath = "complaints/$trackingId"
        return try {
            requireUserId()
            require(trackingId.isNotBlank()) { "Tracking ID cannot be blank" }
            db.collection("complaints").document(trackingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
