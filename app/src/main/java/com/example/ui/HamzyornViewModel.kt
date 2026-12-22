package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AchievementRecord
import com.example.data.ActivityLog
import com.example.data.Announcement
import com.example.data.BadgeDefinition
import com.example.data.Competition
import com.example.data.FeedbackReport
import com.example.data.GameCatalogItem
import com.example.data.GameScore
import com.example.data.GameSessionResult
import com.example.data.HamzyornRepository
import com.example.data.LeaderboardEntry
import com.example.data.Lesson
import com.example.data.LessonProgress
import com.example.data.PlatformSettings
import com.example.data.QuizQuestion
import com.example.data.StarterContent
import com.example.data.SyncUiState
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HamzyornViewModel(
    private val repository: HamzyornRepository,
    val currentUserId: String
) : ViewModel() {

    val isVerifiedAdmin: Boolean = repository.isVerifiedAdmin()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _profileReady = MutableStateFlow(false)
    val profileReady: StateFlow<Boolean> = _profileReady.asStateFlow()

    private val _initError = MutableStateFlow<String?>(null)
    val initError: StateFlow<String?> = _initError.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _syncState = MutableStateFlow<SyncUiState>(SyncUiState.Idle)
    val syncState: StateFlow<SyncUiState> = _syncState.asStateFlow()

    private val _adminDataError = MutableStateFlow<String?>(null)
    val adminDataError: StateFlow<String?> = _adminDataError.asStateFlow()

    private val _isDeletingAccount = MutableStateFlow(false)
    val isDeletingAccount: StateFlow<Boolean> = _isDeletingAccount.asStateFlow()

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfileExists()
            res.onFailure {
                _initError.value = it.localizedMessage ?: "Failed to sync player profile."
            }
            _profileReady.value = true
        }
    }

    private fun <T> Flow<T>.safeState(
        tag: String,
        initial: T,
        captureAdminError: Boolean = false
    ): StateFlow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            Log.w("HamzyornVM", "Stream error in $tag", fsError ?: error)
            if (captureAdminError) {
                _adminDataError.value = fsError?.localizedMessage
                    ?: error.localizedMessage
                    ?: "Failed to load $tag from database."
            }
            emit(initial)
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = initial
        )

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .safeState("userProfile", null)

    val leaderboard: StateFlow<List<LeaderboardEntry>> = repository.observeLeaderboard(currentUserId)
        .safeState("leaderboard", emptyList())

    val userScores: StateFlow<List<GameScore>> = repository.observeUserScores(currentUserId)
        .safeState("scores", emptyList())

    val lessonProgress: StateFlow<List<LessonProgress>> = repository.observeUserProgress(currentUserId)
        .safeState("progress", emptyList())

    val achievements: StateFlow<List<AchievementRecord>> = repository.observeUserAchievements(currentUserId)
        .safeState("achievements", emptyList())

    // Raw cloud catalog streams (REAL Firestore documents only — used for Admin Console stats & CRUD)
    val cloudGames: StateFlow<List<GameCatalogItem>> = repository.observeGamesCatalog(currentUserId)
        .map { list -> list.sortedBy { it.orderIndex } }
        .safeState("cloudGames", emptyList(), captureAdminError = isVerifiedAdmin)

    val cloudLessons: StateFlow<List<Lesson>> = repository.observeLessons(currentUserId)
        .map { list -> list.sortedWith(compareBy({ it.subject }, { it.orderIndex })) }
        .safeState("cloudLessons", emptyList(), captureAdminError = isVerifiedAdmin)

    val cloudQuizQuestions: StateFlow<List<QuizQuestion>> = repository.observeQuizQuestions(currentUserId)
        .safeState("cloudQuizQuestions", emptyList(), captureAdminError = isVerifiedAdmin)

    val cloudCompetitions: StateFlow<List<Competition>> = repository.observeCompetitions(currentUserId)
        .safeState("cloudCompetitions", emptyList(), captureAdminError = isVerifiedAdmin)

    val cloudAnnouncements: StateFlow<List<Announcement>> = repository.observeAnnouncements(currentUserId)
        .safeState("cloudAnnouncements", emptyList(), captureAdminError = isVerifiedAdmin)

    val cloudSettingsRaw: StateFlow<PlatformSettings?> = repository.observePlatformSettings(currentUserId)
        .safeState("cloudSettings", null, captureAdminError = isVerifiedAdmin)

    // Player-facing merged catalog streams (seamless gameplay even before first admin sync)
    val gamesCatalog: StateFlow<List<GameCatalogItem>> = cloudGames
        .map { remote ->
            if (remote.isEmpty()) StarterContent.games
            else {
                val remoteByKey = remote.associateBy { it.gameKey }
                val merged = StarterContent.games.map { starter -> remoteByKey[starter.gameKey] ?: starter }
                val extra = remote.filter { r -> StarterContent.games.none { it.gameKey == r.gameKey } }
                (merged + extra).sortedBy { it.orderIndex }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StarterContent.games)

    val lessons: StateFlow<List<Lesson>> = cloudLessons
        .map { remote ->
            if (remote.isEmpty()) StarterContent.lessons
            else {
                val remoteById = remote.associateBy { it.id }
                val merged = StarterContent.lessons.map { starter -> remoteById[starter.id] ?: starter }
                val extra = remote.filter { r -> StarterContent.lessons.none { it.id == r.id } }
                (merged + extra).sortedWith(compareBy({ it.subject }, { it.orderIndex }))
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StarterContent.lessons)

    val quizQuestions: StateFlow<List<QuizQuestion>> = cloudQuizQuestions
        .map { remote ->
            if (remote.isEmpty()) StarterContent.quizQuestions
            else {
                val ids = remote.map { it.id }.toSet()
                remote + StarterContent.quizQuestions.filter { it.id !in ids }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StarterContent.quizQuestions)

    val competitions: StateFlow<List<Competition>> = cloudCompetitions
        .map { remote -> if (remote.isEmpty()) StarterContent.competitions else remote }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StarterContent.competitions)

    val announcements: StateFlow<List<Announcement>> = cloudAnnouncements
        .map { remote -> if (remote.isEmpty()) StarterContent.announcements else remote }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), StarterContent.announcements)

    val platformSettings: StateFlow<PlatformSettings> = cloudSettingsRaw
        .map { it ?: PlatformSettings() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformSettings())

    // Admin streams — only collected when verified admin opens Admin Dashboard
    val adminUsers: StateFlow<List<UserProfile>> =
        if (isVerifiedAdmin) repository.observeAllUsersAdmin(currentUserId).safeState("adminUsers", emptyList(), captureAdminError = true)
        else MutableStateFlow(emptyList())

    val adminFeedback: StateFlow<List<FeedbackReport>> =
        if (isVerifiedAdmin) repository.observeAllFeedbackAdmin(currentUserId).safeState("adminFeedback", emptyList(), captureAdminError = true)
        else MutableStateFlow(emptyList())

    val adminActivityLogs: StateFlow<List<ActivityLog>> =
        if (isVerifiedAdmin) repository.observeActivityLogsAdmin(currentUserId).safeState("adminLogs", emptyList(), captureAdminError = true)
        else MutableStateFlow(emptyList())

    fun clearMessage() {
        _statusMessage.value = null
    }

    fun clearSyncState() {
        _syncState.value = SyncUiState.Idle
    }

    fun clearAdminError() {
        _adminDataError.value = null
    }

    fun showMessage(msg: String) {
        _statusMessage.value = msg
    }

    fun retryProfileSync() {
        viewModelScope.launch {
            _initError.value = null
            val res = repository.ensureUserProfileExists()
            res.onFailure { _initError.value = it.localizedMessage ?: "Retry failed." }
        }
    }

    fun updateProfile(username: String, displayName: String, soundEnabled: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateProfileDetails(username, displayName, soundEnabled)
            _isBusy.value = false
            res.onSuccess { showMessage("Profile updated successfully!") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not update profile.") }
        }
    }

    fun updateActivityTrackingConsent(accepted: Boolean) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updatePrivacyConsent(accepted)
                .onSuccess {
                    if (accepted) showMessage("Activity tracking consent enabled.")
                    else showMessage("Activity tracking disabled. Core scores and progress remain saved.")
                }
                .onFailure {
                    showMessage(it.localizedMessage ?: "Could not update privacy preference.")
                }
            _isBusy.value = false
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        if (_isDeletingAccount.value) return
        viewModelScope.launch {
            _isDeletingAccount.value = true
            repository.deleteCurrentUserAccount()
                .onSuccess {
                    _isDeletingAccount.value = false
                    onDeleted()
                }
                .onFailure {
                    _isDeletingAccount.value = false
                    showMessage(it.localizedMessage ?: "Failed to delete account. Please try again.")
                }
        }
    }

    suspend fun completeGame(result: GameSessionResult): List<BadgeDefinition> {
        val profile = userProfile.value ?: repository.ensureUserProfileExists().getOrNull() ?: run {
            showMessage("Could not sync score: player profile not loaded yet.")
            return emptyList()
        }
        val existingKeys = achievements.value.map { it.badgeKey }.toSet()
        val res = repository.recordGameCompletion(profile, result, existingKeys)
        return res.getOrElse {
            showMessage("Could not save score to cloud: ${it.localizedMessage ?: "offline"}")
            emptyList()
        }
    }

    fun completeLesson(lesson: Lesson, quizScorePercent: Int) {
        val existingKeys = achievements.value.map { it.badgeKey }.toSet()
        val alreadyDone = lessonProgress.value.any { it.lessonId == lesson.id && it.completed }
        viewModelScope.launch {
            val profile = userProfile.value ?: repository.ensureUserProfileExists().getOrNull() ?: run {
                showMessage("Could not save progress: player profile not loaded yet.")
                return@launch
            }
            val res = repository.recordLessonCompletion(profile, lesson, quizScorePercent, alreadyDone, existingKeys)
            res.onSuccess {
                if (!alreadyDone) showMessage("Lesson completed! +${lesson.xpReward} XP earned.")
                else showMessage("Progress updated! Best quiz score: $quizScorePercent%.")
            }.onFailure {
                showMessage(it.localizedMessage ?: "Failed to save progress.")
            }
        }
    }

    fun sendFeedback(category: String, message: String) {
        val name = userProfile.value?.username ?: "player"
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitFeedback(name, category, message)
            _isBusy.value = false
            res.onSuccess { showMessage("Thank you! Your report has been sent to HAMZYORN TECH.") }
                .onFailure { showMessage(it.localizedMessage ?: "Could not send feedback.") }
        }
    }

    // --- ADMIN ACTIONS ---
    fun adminToggleUserStatus(user: UserProfile) {
        if (!isVerifiedAdmin) return
        val next = if (user.isSuspended()) "ACTIVE" else "SUSPENDED"
        viewModelScope.launch {
            repository.adminSetUserStatus(user.userId, next)
                .onSuccess { showMessage("${user.displayName} is now $next.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to update user.") }
        }
    }

    fun adminPublishAnnouncement(title: String, message: String, category: String, pinned: Boolean) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveAnnouncement(title, message, category, pinned)
                .onSuccess { showMessage("Announcement published!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to publish announcement.") }
            _isBusy.value = false
        }
    }

    fun adminRemoveAnnouncement(id: String) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            repository.adminDeleteAnnouncement(id)
                .onSuccess { showMessage("Announcement removed.") }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun adminSaveLesson(lesson: Lesson) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveLesson(lesson)
                .onSuccess { showMessage("Lesson saved to database!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save lesson.") }
            _isBusy.value = false
        }
    }

    fun adminDeleteLesson(id: String) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            repository.adminDeleteLesson(id)
                .onSuccess { showMessage("Lesson deleted.") }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun adminSaveQuestion(q: QuizQuestion) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveQuizQuestion(q)
                .onSuccess { showMessage("Quiz question added!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save question.") }
            _isBusy.value = false
        }
    }

    fun adminDeleteQuestion(id: String) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            repository.adminDeleteQuizQuestion(id)
                .onSuccess { showMessage("Question deleted.") }
                .onFailure { showMessage(it.localizedMessage ?: "Delete failed.") }
        }
    }

    fun adminSaveGame(game: GameCatalogItem) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveGame(game)
                .onSuccess { showMessage("Game updated!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save game.") }
            _isBusy.value = false
        }
    }

    fun adminDeleteGame(id: String) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            repository.adminDeleteGame(id)
                .onSuccess { showMessage("Game removed.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to delete game.") }
        }
    }

    fun adminSaveCompetition(comp: Competition) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveCompetition(comp)
                .onSuccess { showMessage("Competition saved!") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save competition.") }
            _isBusy.value = false
        }
    }

    fun adminDeleteCompetition(id: String) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            repository.adminDeleteCompetition(id)
                .onSuccess { showMessage("Competition deleted.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to delete competition.") }
        }
    }

    fun adminResolveFeedback(id: String, status: String) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            repository.adminUpdateFeedbackStatus(id, status)
                .onSuccess { showMessage("Report marked as $status.") }
                .onFailure { showMessage(it.localizedMessage ?: "Update failed.") }
        }
    }

    fun adminUpdateSettings(settings: PlatformSettings) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            repository.adminSaveSettings(settings)
                .onSuccess { showMessage("Platform settings saved.") }
                .onFailure { showMessage(it.localizedMessage ?: "Failed to save settings.") }
            _isBusy.value = false
        }
    }

    fun adminSeedCatalog() {
        if (!isVerifiedAdmin) {
            val msg = "Administrator authorization required to sync the catalog."
            _syncState.value = SyncUiState.Error(msg)
            showMessage(msg)
            return
        }
        if (_syncState.value is SyncUiState.Syncing) return
        viewModelScope.launch {
            _isBusy.value = true
            _adminDataError.value = null
            _syncState.value = SyncUiState.Syncing("Checking existing records and syncing starter catalog...")
            repository.adminSeedStarterContent()
                .onSuccess { result ->
                    val summary = result.toSummaryMessage()
                    _syncState.value = SyncUiState.Success(result, summary)
                    showMessage(summary)
                }
                .onFailure { error ->
                    val msg = error.localizedMessage ?: "Failed to synchronize starter catalog."
                    _syncState.value = SyncUiState.Error(msg)
                    showMessage("Sync failed: $msg")
                }
            _isBusy.value = false
        }
    }
}
