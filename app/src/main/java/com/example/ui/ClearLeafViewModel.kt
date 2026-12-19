package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClearLeafRepository
import com.example.data.DailyLog
import com.example.data.HealthMilestone
import com.example.data.JournalEntry
import com.example.data.JournalEntryType
import com.example.data.PackTracker
import com.example.data.UserProfile
import com.example.data.WellnessCatalog
import com.example.data.todayDateKey
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

class ClearLeafViewModel(
    private val repository: ClearLeafRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    private val _celebrationMilestone = MutableStateFlow<HealthMilestone?>(null)
    val celebrationMilestone: StateFlow<HealthMilestone?> = _celebrationMilestone.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing profile", root)
            emit(UiState.Error(root.message ?: "Could not load your profile."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val dailyLogsState: StateFlow<UiState<List<DailyLog>>> = repository.observeDailyLogs(currentUserId)
        .map<List<DailyLog>, UiState<List<DailyLog>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing daily logs", root)
            emit(UiState.Error(root.message ?: "Could not load daily usage logs."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val journalState: StateFlow<UiState<List<JournalEntry>>> = repository.observeJournalEntries(currentUserId)
        .map<List<JournalEntry>, UiState<List<JournalEntry>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing journal entries", root)
            emit(UiState.Error(root.message ?: "Could not load journal entries."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val packsState: StateFlow<UiState<List<PackTracker>>> = repository.observePackTrackers(currentUserId)
        .map<List<PackTracker>, UiState<List<PackTracker>>> { UiState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            Log.w(TAG, "Error observing pack trackers", root)
            emit(UiState.Error(root.message ?: "Could not load pack trackers."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    init {
        viewModelScope.launch {
            repository.ensureDefaultProfile(currentUserId)
        }
        // Keep duration and live savings fresh every 15 seconds while active
        viewModelScope.launch {
            while (true) {
                delay(15_000L)
                _nowMillis.value = System.currentTimeMillis()
            }
        }
    }

    fun checkForNewlyUnlockedMilestone(profile: UserProfile?, now: Long) {
        if (profile == null) return
        val elapsed = (now - profile.quitDateMillis).coerceAtLeast(0L)
        val newlyReached = WellnessCatalog.healthMilestones.lastOrNull { milestone ->
            elapsed >= milestone.durationMillis && !profile.celebratedMilestones.contains(milestone.id)
        }
        if (newlyReached != null && _celebrationMilestone.value == null) {
            _celebrationMilestone.value = newlyReached
        }
    }

    fun openCelebration(milestone: HealthMilestone) {
        _celebrationMilestone.value = milestone
    }

    fun dismissCelebration(markAsCelebrated: Boolean) {
        val milestone = _celebrationMilestone.value
        _celebrationMilestone.value = null
        if (markAsCelebrated && milestone != null) {
            val existing = (profileState.value as? UiState.Success)?.data?.celebratedMilestones ?: emptyList()
            if (!existing.contains(milestone.id)) {
                viewModelScope.launch {
                    repository.markMilestoneCelebrated(currentUserId, milestone.id, existing)
                }
            }
        }
    }

    fun adjustTodayCigarettes(delta: Int) {
        val profile = (profileState.value as? UiState.Success)?.data
        val logs = (dailyLogsState.value as? UiState.Success)?.data ?: emptyList()
        val key = todayDateKey()
        val current = logs.firstOrNull { it.dateKey == key }
        val nextCount = ((current?.cigarettesSmoked ?: 0L) + delta).coerceIn(0L, 300L)
        val cravings = current?.cravingsResisted ?: 0L
        val goal = current?.goalCigs ?: profile?.dailyGoalCigs ?: 0L

        viewModelScope.launch {
            val result = repository.upsertDailyLog(
                userId = currentUserId,
                dateKey = key,
                cigarettesSmoked = nextCount,
                cravingsResisted = cravings,
                goalCigs = goal,
                note = current?.note
            )
            if (result.isFailure) {
                _snackbarMessages.emit("Couldn't save today's count. Please try again.")
            } else if (delta > 0) {
                _snackbarMessages.emit("Logged gently. Every hour forward still counts.")
            } else if (delta < 0 && nextCount == 0L) {
                _snackbarMessages.emit("Zero cigarettes today—beautiful work.")
            }
        }
    }

    fun recordCravingResisted() {
        val profile = (profileState.value as? UiState.Success)?.data
        val logs = (dailyLogsState.value as? UiState.Success)?.data ?: emptyList()
        val key = todayDateKey()
        val current = logs.firstOrNull { it.dateKey == key }
        val smoked = current?.cigarettesSmoked ?: 0L
        val nextCravings = ((current?.cravingsResisted ?: 0L) + 1L).coerceIn(0L, 300L)
        val goal = current?.goalCigs ?: profile?.dailyGoalCigs ?: 0L

        viewModelScope.launch {
            val result = repository.upsertDailyLog(
                userId = currentUserId,
                dateKey = key,
                cigarettesSmoked = smoked,
                cravingsResisted = nextCravings,
                goalCigs = goal,
                note = current?.note
            )
            if (result.isSuccess) {
                _snackbarMessages.emit("Craving resisted! You're building stronger habits.")
            } else {
                _snackbarMessages.emit("Couldn't save that win right now.")
            }
        }
    }

    fun updateQuitPlan(
        quitDateMillis: Long,
        dailyGoalCigs: Long,
        baselineCigsPerDay: Long,
        pricePerPack: Double,
        cigsPerPack: Long,
        currencyCode: String
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.updateProfile(
                userId = currentUserId,
                quitDateMillis = quitDateMillis,
                dailyGoalCigs = dailyGoalCigs,
                baselineCigsPerDay = baselineCigsPerDay,
                pricePerPack = pricePerPack,
                cigsPerPack = cigsPerPack,
                currencyCode = currencyCode
            )
            _isSaving.value = false
            _nowMillis.value = System.currentTimeMillis()
            if (result.isSuccess) {
                _snackbarMessages.emit("Quit plan updated.")
            } else {
                _snackbarMessages.emit("Couldn't update quit plan.")
            }
        }
    }

    fun saveJournalEntry(
        entryId: String?,
        entryType: JournalEntryType,
        title: String,
        notes: String,
        triggerTag: String?,
        mood: String?,
        intensity: Int,
        resisted: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.saveJournalEntry(
                userId = currentUserId,
                entryId = entryId,
                entryType = entryType,
                title = title,
                notes = notes,
                triggerTag = triggerTag,
                mood = mood,
                intensity = intensity,
                resisted = resisted
            )
            _isSaving.value = false
            if (result.isSuccess) {
                _snackbarMessages.emit("Saved to your journal.")
                onComplete()
            } else {
                _snackbarMessages.emit("Couldn't save journal entry.")
            }
        }
    }

    fun deleteJournalEntry(entryId: String) {
        viewModelScope.launch {
            val result = repository.deleteJournalEntry(currentUserId, entryId)
            if (result.isSuccess) {
                _snackbarMessages.emit("Journal entry removed.")
            } else {
                _snackbarMessages.emit("Couldn't delete entry.")
            }
        }
    }

    fun savePackTracker(
        packId: String?,
        name: String,
        pricePerPack: Double,
        cigsPerPack: Long,
        cigsPerDayBefore: Long,
        currencyCode: String,
        startDateMillis: Long,
        active: Boolean,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isSaving.value = true
            val result = repository.savePackTracker(
                userId = currentUserId,
                packId = packId,
                name = name,
                pricePerPack = pricePerPack,
                cigsPerPack = cigsPerPack,
                cigsPerDayBefore = cigsPerDayBefore,
                currencyCode = currencyCode,
                startDateMillis = startDateMillis,
                active = active
            )
            _isSaving.value = false
            if (result.isSuccess) {
                _snackbarMessages.emit("Pack tracker saved.")
                onComplete()
            } else {
                _snackbarMessages.emit("Couldn't save pack tracker.")
            }
        }
    }

    fun deletePackTracker(packId: String) {
        viewModelScope.launch {
            val result = repository.deletePackTracker(currentUserId, packId)
            if (result.isSuccess) {
                _snackbarMessages.emit("Pack tracker deleted.")
            } else {
                _snackbarMessages.emit("Couldn't delete pack tracker.")
            }
        }
    }

    private companion object {
        const val TAG = "ClearLeafVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
