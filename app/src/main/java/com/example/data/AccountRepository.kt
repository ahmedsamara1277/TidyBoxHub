package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.model.AppLanguage
import com.example.model.SortingRule
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val REPO_TAG = "AccountRepository"

class AccountRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_-]"), "")
        return cleaned.take(128).ifEmpty { "default_id" }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId cannot be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    fun observeDevices(userId: String): Flow<List<UserDevice>> = flow {
        require(userId.isNotBlank()) { "userId cannot be blank" }
        val path = "users/$userId/devices"
        emitAll(
            db.collection("users").document(userId).collection("devices")
                .orderBy("lastSeenAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserDevice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    fun observeCloudRules(userId: String): Flow<List<CloudSortingRule>> = flow {
        require(userId.isNotBlank()) { "userId cannot be blank" }
        val path = "users/$userId/rules"
        emitAll(
            db.collection("users").document(userId).collection("rules")
                .orderBy("priorityOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CloudSortingRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val toLog = firestoreError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw (firestoreError ?: error)
                }
        )
    }

    suspend fun ensureUserProfileAndRegisterDevice(
        userId: String,
        displayName: String,
        email: String?,
        language: AppLanguage,
        deviceId: String,
        deviceName: String,
        appVersion: String
    ): Result<Unit> {
        val safeUserId = sanitizeId(userId)
        val safeDeviceId = sanitizeId(deviceId)
        var currentPath = "users/$safeUserId"
        return try {
            val uid = requireUserId()
            check(uid == safeUserId) { "Signed-in user mismatch" }

            val cleanName = displayName.trim().take(80).ifEmpty { "TidyBoxHub User" }
            val cleanEmail = email?.trim()?.take(160)?.takeIf { it.isNotEmpty() }
            val cleanDeviceName = deviceName.trim().take(80).ifEmpty { "Android Device" }
            val cleanVersion = appVersion.trim().take(32).ifEmpty { "1.0" }

            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (!userSnap.exists()) {
                val createMap = mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "planTier" to "FREE",
                    "preferredLanguage" to language.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(createMap).await()
            } else {
                val updateMap = mapOf(
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.update(updateMap).await()
            }

            currentPath = "users/$uid/devices/$safeDeviceId"
            val deviceRef = userRef.collection("devices").document(safeDeviceId)
            val deviceSnap = deviceRef.get().await()
            if (!deviceSnap.exists()) {
                deviceRef.set(
                    mapOf(
                        "deviceName" to cleanDeviceName,
                        "platform" to "ANDROID",
                        "appVersion" to cleanVersion,
                        "lastSeenAt" to FieldValue.serverTimestamp(),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                deviceRef.update(
                    mapOf(
                        "deviceName" to cleanDeviceName,
                        "platform" to "ANDROID",
                        "appVersion" to cleanVersion,
                        "lastSeenAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, currentPath)
            Log.w(REPO_TAG, "Failed profile/device sync", e)
            Result.failure(e)
        }
    }

    suspend fun updatePreferredLanguage(userId: String, language: AppLanguage): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).update(
                mapOf(
                    "preferredLanguage" to language.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeDevice(userId: String, deviceId: String): Result<Unit> {
        val safeDeviceId = sanitizeId(deviceId)
        val path = "users/$userId/devices/$safeDeviceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            db.collection("users").document(uid).collection("devices").document(safeDeviceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun pushRulesToCloud(userId: String, rules: List<SortingRule>): Result<Unit> {
        var path = "users/$userId/rules"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch" }
            val rulesCol = db.collection("users").document(uid).collection("rules")
            val existingDocs = rulesCol.get().await().documents.associateBy { it.id }

            val targetIds = linkedSetOf<String>()
            rules.take(500).forEachIndexed { index, rule ->
                val rawVal = rule.rawValue.trim().take(500)
                val target = rule.targetFolder.trim().take(120)
                if (rawVal.isEmpty() || target.isEmpty()) return@forEachIndexed
                val ruleDocId = sanitizeId("rule_${rule.id}")
                targetIds.add(ruleDocId)
                path = "users/$uid/rules/$ruleDocId"
                val docRef = rulesCol.document(ruleDocId)
                if (existingDocs.containsKey(ruleDocId)) {
                    docRef.update(
                        mapOf(
                            "ruleType" to rule.type.name,
                            "rawValue" to rawVal,
                            "targetFolder" to target,
                            "priorityOrder" to index.toLong(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                } else {
                    docRef.set(
                        mapOf(
                            "ruleType" to rule.type.name,
                            "rawValue" to rawVal,
                            "targetFolder" to target,
                            "priorityOrder" to index.toLong(),
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            existingDocs.keys.filterNot { targetIds.contains(it) }.forEach { staleId ->
                path = "users/$uid/rules/$staleId"
                rulesCol.document(staleId).delete().await()
            }

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }
}
