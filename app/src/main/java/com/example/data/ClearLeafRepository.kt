package com.example.data

import android.content.Context
import com.example.R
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

class ClearLeafRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUserId != null) {
            check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)
    private fun dailyLogsCol(uid: String) = userDoc(uid).collection("daily_logs")
    private fun journalCol(uid: String) = userDoc(uid).collection("journal_entries")
    private fun packsCol(uid: String) = userDoc(uid).collection("pack_trackers")

    // --- Observe streams ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeDailyLogs(userId: String): Flow<List<DailyLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/daily_logs"
        emitAll(
            dailyLogsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeJournalEntries(userId: String): Flow<List<JournalEntry>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/journal_entries"
        emitAll(
            journalCol(uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(JournalEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePackTrackers(userId: String): Flow<List<PackTracker>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/pack_trackers"
        emitAll(
            packsCol(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PackTracker::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.active }
                }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // --- Profile mutations ---

    suspend fun ensureDefaultProfile(userId: String): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "quitDateMillis" to System.currentTimeMillis().coerceAtLeast(0L),
                    "dailyGoalCigs" to 0L,
                    "baselineCigsPerDay" to 15L,
                    "pricePerPack" to 10.0,
                    "cigsPerPack" to 20L,
                    "currencyCode" to "USD",
                    "celebratedMilestones" to emptyList<String>(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userDoc(uid).set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        quitDateMillis: Long,
        dailyGoalCigs: Long,
        baselineCigsPerDay: Long,
        pricePerPack: Double,
        cigsPerPack: Long,
        currencyCode: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safePrice = pricePerPack.coerceIn(0.01, 500.0)
            val safeCigsPerPack = cigsPerPack.coerceIn(1L, 100L)
            val safeBaseline = baselineCigsPerDay.coerceIn(1L, 200L)
            val safeGoal = dailyGoalCigs.coerceIn(0L, 200L)
            val safeCurrency = currencyCode.trim().take(8).ifEmpty { "USD" }
            val safeQuit = quitDateMillis.coerceAtLeast(0L)

            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                userDoc(uid).set(
                    mapOf(
                        "userId" to uid,
                        "quitDateMillis" to safeQuit,
                        "dailyGoalCigs" to safeGoal,
                        "baselineCigsPerDay" to safeBaseline,
                        "pricePerPack" to safePrice,
                        "cigsPerPack" to safeCigsPerPack,
                        "currencyCode" to safeCurrency,
                        "celebratedMilestones" to emptyList<String>(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                userDoc(uid).update(
                    mapOf(
                        "quitDateMillis" to safeQuit,
                        "dailyGoalCigs" to safeGoal,
                        "baselineCigsPerDay" to safeBaseline,
                        "pricePerPack" to safePrice,
                        "cigsPerPack" to safeCigsPerPack,
                        "currencyCode" to safeCurrency,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markMilestoneCelebrated(
        userId: String,
        milestoneId: String,
        existingIds: List<String>
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val updated = (existingIds + milestoneId).distinct().take(30)
            userDoc(uid).update(
                mapOf(
                    "celebratedMilestones" to updated,
                    "updatedAt" to FieldValue.serverTimestamp()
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

    // --- Daily logs ---

    suspend fun upsertDailyLog(
        userId: String,
        dateKey: String,
        cigarettesSmoked: Long,
        cravingsResisted: Long,
        goalCigs: Long,
        note: String? = null
    ): Result<Unit> {
        val docPath = "users/$userId/daily_logs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val ref = dailyLogsCol(uid).document(dateKey)
            val safeCigs = cigarettesSmoked.coerceIn(0L, 300L)
            val safeCravings = cravingsResisted.coerceIn(0L, 300L)
            val safeGoal = goalCigs.coerceIn(0L, 300L)
            val cleanNote = note?.trim()?.take(500)?.ifEmpty { null }

            val snap = ref.get().await()
            if (!snap.exists()) {
                val payload = mutableMapOf<String, Any?>(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "cigarettesSmoked" to safeCigs,
                    "cravingsResisted" to safeCravings,
                    "goalCigs" to safeGoal,
                    "note" to cleanNote,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val updates = mutableMapOf<String, Any?>(
                    "cigarettesSmoked" to safeCigs,
                    "cravingsResisted" to safeCravings,
                    "goalCigs" to safeGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanNote != null) {
                    updates["note"] = cleanNote
                }
                ref.update(updates.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Journal entries ---

    suspend fun saveJournalEntry(
        userId: String,
        entryId: String?,
        entryType: JournalEntryType,
        title: String,
        notes: String,
        triggerTag: String?,
        mood: String?,
        intensity: Int,
        resisted: Boolean,
        dateKey: String = todayDateKey()
    ): Result<Unit> {
        var docPath = "users/$userId/journal_entries"
        return try {
            val uid = requireUserId(userId)
            val safeTitle = title.trim().take(120).ifEmpty { entryType.label }
            val safeNotes = notes.trim().take(2000)
            val safeTrigger = triggerTag?.trim()?.take(60)?.ifEmpty { null }
            val safeMood = mood?.trim()?.take(40)?.ifEmpty { null }
            val safeIntensity = intensity.coerceIn(0, 5).toLong()

            if (entryId.isNullOrBlank()) {
                val ref = journalCol(uid).document()
                docPath = ref.path
                val payload = mapOf<String, Any?>(
                    "userId" to uid,
                    "entryType" to entryType.name,
                    "title" to safeTitle,
                    "notes" to safeNotes,
                    "triggerTag" to safeTrigger,
                    "mood" to safeMood,
                    "intensity" to safeIntensity,
                    "resisted" to resisted,
                    "dateKey" to dateKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                ref.set(payload).await()
            } else {
                val ref = journalCol(uid).document(entryId)
                docPath = ref.path
                val updates = mutableMapOf<String, Any?>(
                    "entryType" to entryType.name,
                    "title" to safeTitle,
                    "notes" to safeNotes,
                    "intensity" to safeIntensity,
                    "resisted" to resisted,
                    "dateKey" to dateKey,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (safeTrigger != null) updates["triggerTag"] = safeTrigger
                if (safeMood != null) updates["mood"] = safeMood
                ref.update(updates.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteJournalEntry(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/journal_entries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank())
            journalCol(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Pack trackers ---

    suspend fun savePackTracker(
        userId: String,
        packId: String?,
        name: String,
        pricePerPack: Double,
        cigsPerPack: Long,
        cigsPerDayBefore: Long,
        currencyCode: String,
        startDateMillis: Long,
        active: Boolean
    ): Result<Unit> {
        var docPath = "users/$userId/pack_trackers"
        return try {
            val uid = requireUserId(userId)
            val safeName = name.trim().take(80).ifEmpty { "My Pack" }
            val safePrice = pricePerPack.coerceIn(0.01, 500.0)
            val safeCigsPerPack = cigsPerPack.coerceIn(1L, 100L)
            val safePerDay = cigsPerDayBefore.coerceIn(1L, 200L)
            val safeCurrency = currencyCode.trim().take(8).ifEmpty { "USD" }
            val safeStart = startDateMillis.coerceAtLeast(0L)

            if (packId.isNullOrBlank()) {
                val ref = packsCol(uid).document()
                docPath = ref.path
                val payload = mapOf<String, Any>(
                    "userId" to uid,
                    "name" to safeName,
                    "pricePerPack" to safePrice,
                    "cigsPerPack" to safeCigsPerPack,
                    "cigsPerDayBefore" to safePerDay,
                    "currencyCode" to safeCurrency,
                    "startDateMillis" to safeStart,
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.set(payload).await()
            } else {
                val ref = packsCol(uid).document(packId)
                docPath = ref.path
                ref.update(
                    mapOf(
                        "name" to safeName,
                        "pricePerPack" to safePrice,
                        "cigsPerPack" to safeCigsPerPack,
                        "cigsPerDayBefore" to safePerDay,
                        "currencyCode" to safeCurrency,
                        "startDateMillis" to safeStart,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePackTracker(userId: String, packId: String): Result<Unit> {
        val docPath = "users/$userId/pack_trackers/$packId"
        return try {
            val uid = requireUserId(userId)
            require(packId.isNotBlank())
            packsCol(uid).document(packId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
