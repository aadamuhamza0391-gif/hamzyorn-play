package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class HamzyornRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    @Volatile
    private var activityTrackingConsent: Boolean = true

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    fun isVerifiedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    suspend fun hasAdminRoleInDatabase(): Boolean {
        if (isVerifiedAdmin()) return true
        val uid = auth.currentUser?.uid ?: return false
        return try {
            db.collection("admins").document(uid).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            false
        }
    }

    private fun generateUniqueCode(uid: String): String {
        val hash = abs(uid.hashCode() % 900000) + 100000
        return "HP-$hash"
    }

    private fun sanitizeUsername(raw: String, uid: String): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9_]+"), "_")
            .trim('_')
            .take(24)
        return if (cleaned.length >= 2) cleaned else "player_${uid.take(5).lowercase()}"
    }

    // Ensure user profile and leaderboard doc exist immediately after sign-in
    suspend fun ensureUserProfileExists(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not authenticated"))
        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val lbRef = db.collection("leaderboard").document(uid)
        return try {
            val snap = userRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, est)
                    ?: UserProfile(id = uid, userId = uid)
                activityTrackingConsent = existing.privacyAccepted
                // Backfill leaderboard entry if missing so future score/lesson updates never fail
                val lbSnap = lbRef.get().await()
                if (!lbSnap.exists()) {
                    lbRef.set(
                        mapOf(
                            "userId" to uid,
                            "username" to existing.username.ifBlank { sanitizeUsername(existing.displayName, uid) },
                            "displayName" to existing.displayName.ifBlank { user.displayName ?: "Player" }.take(60),
                            "photoUrl" to existing.photoUrl.ifBlank { user.photoUrl?.toString() ?: "" }.take(500),
                            "xp" to existing.xp,
                            "level" to existing.level.coerceAtLeast(1L),
                            "totalPoints" to existing.totalPoints,
                            "dailyPoints" to existing.dailyPoints,
                            "weeklyPoints" to existing.weeklyPoints,
                            "gamesPlayed" to existing.gamesPlayed,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                if (existing.privacyAccepted) {
                    logActivityInternal(uid, existing.username.ifBlank { "player" }, "SIGN_IN", "Signed in to Hamzyorn Play")
                }
                Result.success(existing)
            } else {
                val displayName = (user.displayName ?: user.email?.substringBefore("@") ?: "Player").take(60)
                val username = sanitizeUsername(displayName, uid)
                val uniqueCode = generateUniqueCode(uid)
                val payload = mapOf(
                    "userId" to uid,
                    "uniqueCode" to uniqueCode,
                    "username" to username,
                    "displayName" to displayName,
                    "email" to (user.email ?: ""),
                    "photoUrl" to (user.photoUrl?.toString() ?: ""),
                    "role" to "USER",
                    "status" to "ACTIVE",
                    "xp" to 0L,
                    "level" to 1L,
                    "totalPoints" to 0L,
                    "dailyPoints" to 0L,
                    "weeklyPoints" to 0L,
                    "gamesPlayed" to 0L,
                    "lessonsCompleted" to 0L,
                    "streakDays" to 1L,
                    "soundEnabled" to true,
                    "privacyAccepted" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                userRef.set(payload).await()

                val lbPayload = mapOf(
                    "userId" to uid,
                    "username" to username,
                    "displayName" to displayName,
                    "photoUrl" to (user.photoUrl?.toString() ?: ""),
                    "xp" to 0L,
                    "level" to 1L,
                    "totalPoints" to 0L,
                    "dailyPoints" to 0L,
                    "weeklyPoints" to 0L,
                    "gamesPlayed" to 0L,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                lbRef.set(lbPayload).await()
                logActivityInternal(uid, username, "SIGN_UP", "Joined Hamzyorn Play")
                val created = userRef.get().await().toObject(UserProfile::class.java, est)
                    ?: UserProfile(id = uid, userId = uid, uniqueCode = uniqueCode, username = username, displayName = displayName)
                Result.success(created)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    // --- REALTIME OBSERVERS ---
    private fun <T> Flow<T>.logAndRethrow(uid: String, op: OperationType, path: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            if (auth.currentUser?.uid == uid) {
                handleFirestoreError(fsError ?: error, op, path)
            }
            throw error
        }

    fun observeUserProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { snap ->
                    snap.toObject(UserProfile::class.java, est)?.also {
                        activityTrackingConsent = it.privacyAccepted
                    }
                }
                .logAndRethrow(uid, OperationType.GET, path)
        )
    }

    fun observeLeaderboard(uid: String): Flow<List<LeaderboardEntry>> = flow {
        emitAll(
            db.collection("leaderboard")
                .orderBy("totalPoints", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(LeaderboardEntry::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "leaderboard")
        )
    }

    fun observeUserScores(uid: String): Flow<List<GameScore>> = flow {
        val path = "users/$uid/scores"
        emitAll(
            db.collection("users").document(uid).collection("scores")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(40)
                .snapshots()
                .map { it.toObjects(GameScore::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeUserProgress(uid: String): Flow<List<LessonProgress>> = flow {
        val path = "users/$uid/progress"
        emitAll(
            db.collection("users").document(uid).collection("progress")
                .snapshots()
                .map { it.toObjects(LessonProgress::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeUserAchievements(uid: String): Flow<List<AchievementRecord>> = flow {
        val path = "users/$uid/achievements"
        emitAll(
            db.collection("users").document(uid).collection("achievements")
                .snapshots()
                .map { it.toObjects(AchievementRecord::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, path)
        )
    }

    fun observeGamesCatalog(uid: String): Flow<List<GameCatalogItem>> = flow {
        emitAll(
            db.collection("games").snapshots()
                .map { it.toObjects(GameCatalogItem::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "games")
        )
    }

    fun observeLessons(uid: String): Flow<List<Lesson>> = flow {
        emitAll(
            db.collection("lessons").snapshots()
                .map { it.toObjects(Lesson::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "lessons")
        )
    }

    fun observeQuizQuestions(uid: String): Flow<List<QuizQuestion>> = flow {
        emitAll(
            db.collection("quiz_questions").snapshots()
                .map { it.toObjects(QuizQuestion::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "quiz_questions")
        )
    }

    fun observeCompetitions(uid: String): Flow<List<Competition>> = flow {
        emitAll(
            db.collection("competitions").snapshots()
                .map { it.toObjects(Competition::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "competitions")
        )
    }

    fun observeAnnouncements(uid: String): Flow<List<Announcement>> = flow {
        emitAll(
            db.collection("announcements")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(30)
                .snapshots()
                .map { it.toObjects(Announcement::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "announcements")
        )
    }

    fun observePlatformSettings(uid: String): Flow<PlatformSettings?> = flow {
        emitAll(
            db.collection("settings").document("platform").snapshots()
                .map { it.toObject(PlatformSettings::class.java, est) }
                .logAndRethrow(uid, OperationType.GET, "settings/platform")
        )
    }

    // --- ADMIN OBSERVERS ---
    fun observeAllUsersAdmin(uid: String): Flow<List<UserProfile>> = flow {
        emitAll(
            db.collection("users").snapshots()
                .map { it.toObjects(UserProfile::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "users")
        )
    }

    fun observeAllFeedbackAdmin(uid: String): Flow<List<FeedbackReport>> = flow {
        emitAll(
            db.collection("feedback")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { it.toObjects(FeedbackReport::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "feedback")
        )
    }

    fun observeActivityLogsAdmin(uid: String): Flow<List<ActivityLog>> = flow {
        emitAll(
            db.collection("activity_logs")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .snapshots()
                .map { it.toObjects(ActivityLog::class.java, est) }
                .logAndRethrow(uid, OperationType.LIST, "activity_logs")
        )
    }

    // --- USER MUTATIONS ---
    suspend fun updateProfileDetails(username: String, displayName: String, soundEnabled: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanUser = username.trim().take(32)
            val cleanDisplay = displayName.trim().take(60)
            require(cleanUser.length >= 2) { "Username must be at least 2 characters." }
            require(cleanDisplay.isNotEmpty()) { "Display name cannot be empty." }
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanUser,
                    "displayName" to cleanDisplay,
                    "soundEnabled" to soundEnabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            db.collection("leaderboard").document(uid).update(
                mapOf(
                    "username" to cleanUser,
                    "displayName" to cleanDisplay,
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

    suspend fun recordGameCompletion(
        profile: UserProfile,
        result: GameSessionResult,
        existingBadgeKeys: Set<String>
    ): Result<List<BadgeDefinition>> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid/scores"
            val scoreRef = db.collection("users").document(uid).collection("scores").document()
            scoreRef.set(
                mapOf(
                    "userId" to uid,
                    "gameKey" to result.gameKey,
                    "gameTitle" to result.gameTitle.take(80),
                    "difficulty" to result.difficulty.name,
                    "score" to result.score.toLong(),
                    "pointsEarned" to result.pointsEarned.toLong(),
                    "xpEarned" to result.xpEarned.toLong(),
                    "durationSeconds" to result.durationSeconds.toLong().coerceAtLeast(1L),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val newGamesPlayed = profile.gamesPlayed + 1L
            val provisionalXp = profile.xp + result.xpEarned.toLong()
            val provisionalLevel = calculateLevelFromXp(provisionalXp)

            // Check newly unlocked badges
            val candidateBadges = StarterContent.badges.filter { badge ->
                badge.key !in existingBadgeKeys && when (badge.key) {
                    "first_victory" -> true
                    "math_whiz" -> result.gameKey == GameKeys.MATH && result.score >= 100
                    "quiz_master" -> result.gameKey in listOf(GameKeys.GENERAL_KNOWLEDGE, GameKeys.SCIENCE, GameKeys.GEOGRAPHY, GameKeys.VOCABULARY) && result.score >= 100
                    "word_smith" -> result.gameKey == GameKeys.WORD_GUESS && result.score >= 60
                    "memory_pro" -> result.gameKey == GameKeys.MEMORY_MATCH && result.score >= 60
                    "puzzle_solver" -> result.gameKey == GameKeys.NUMBER_PUZZLE && result.score >= 80
                    "speed_demon" -> result.gameKey == GameKeys.REACTION_SPEED && result.score >= 140
                    "level_3" -> provisionalLevel >= 3L
                    "streak_5" -> newGamesPlayed >= 5L
                    "current_affairs_rookie" -> result.gameKey == GameKeys.CURRENT_AFFAIRS
                    "nigeria_scholar" -> result.gameKey == GameKeys.CURRENT_AFFAIRS && result.score >= 100
                    "world_observer" -> result.gameKey == GameKeys.CURRENT_AFFAIRS && result.score >= 180
                    else -> false
                }
            }

            var badgeXpBonus = 0L
            for (badge in candidateBadges) {
                badgeXpBonus += badge.xpReward
                db.collection("users").document(uid).collection("achievements").document(badge.key).set(
                    mapOf(
                        "userId" to uid,
                        "badgeKey" to badge.key,
                        "title" to badge.title,
                        "description" to badge.description,
                        "xpReward" to badge.xpReward,
                        "unlockedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            val finalXp = profile.xp + result.xpEarned.toLong() + badgeXpBonus
            val finalLevel = calculateLevelFromXp(finalXp)
            val finalTotalPoints = profile.totalPoints + result.pointsEarned.toLong()
            val finalDaily = profile.dailyPoints + result.pointsEarned.toLong()
            val finalWeekly = profile.weeklyPoints + result.pointsEarned.toLong()

            db.collection("users").document(uid).update(
                mapOf(
                    "xp" to finalXp,
                    "level" to finalLevel,
                    "totalPoints" to finalTotalPoints,
                    "dailyPoints" to finalDaily,
                    "weeklyPoints" to finalWeekly,
                    "gamesPlayed" to newGamesPlayed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            db.collection("leaderboard").document(uid).set(
                mapOf(
                    "userId" to uid,
                    "username" to profile.username.ifBlank { "player" },
                    "displayName" to profile.displayName.ifBlank { "Player" },
                    "photoUrl" to profile.photoUrl,
                    "xp" to finalXp,
                    "level" to finalLevel,
                    "totalPoints" to finalTotalPoints,
                    "dailyPoints" to finalDaily,
                    "weeklyPoints" to finalWeekly,
                    "gamesPlayed" to newGamesPlayed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            logActivityInternal(uid, profile.username.ifBlank { "player" }, "GAME_PLAYED", "${result.gameTitle} (${result.score} pts)")
            Result.success(candidateBadges)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordLessonCompletion(
        profile: UserProfile,
        lesson: Lesson,
        quizScorePercent: Int,
        alreadyCompleted: Boolean,
        existingBadgeKeys: Set<String>
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val progressRef = db.collection("users").document(uid).collection("progress").document(lesson.id)
            path = progressRef.path
            val snap = progressRef.get().await()
            if (snap.exists()) {
                val prevBest = snap.getLong("bestQuizScore") ?: 0L
                progressRef.update(
                    mapOf(
                        "completed" to true,
                        "bestQuizScore" to maxOf(prevBest, quizScorePercent.toLong()),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                progressRef.set(
                    mapOf(
                        "userId" to uid,
                        "lessonId" to lesson.id,
                        "subject" to lesson.subject,
                        "completed" to true,
                        "bestQuizScore" to quizScorePercent.toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }

            if (!alreadyCompleted) {
                val newLessons = profile.lessonsCompleted + 1L
                var extraXp = lesson.xpReward
                if (newLessons >= 3L && "scholar" !in existingBadgeKeys) {
                    val badge = StarterContent.badges.first { it.key == "scholar" }
                    extraXp += badge.xpReward
                    db.collection("users").document(uid).collection("achievements").document(badge.key).set(
                        mapOf(
                            "userId" to uid,
                            "badgeKey" to badge.key,
                            "title" to badge.title,
                            "description" to badge.description,
                            "xpReward" to badge.xpReward,
                            "unlockedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
                val newXp = profile.xp + extraXp
                val newLevel = calculateLevelFromXp(newXp)
                val bonusPoints = extraXp * 2L
                db.collection("users").document(uid).update(
                    mapOf(
                        "xp" to newXp,
                        "level" to newLevel,
                        "totalPoints" to profile.totalPoints + bonusPoints,
                        "dailyPoints" to profile.dailyPoints + bonusPoints,
                        "weeklyPoints" to profile.weeklyPoints + bonusPoints,
                        "lessonsCompleted" to newLessons,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                db.collection("leaderboard").document(uid).set(
                    mapOf(
                        "userId" to uid,
                        "username" to profile.username.ifBlank { "player" }.take(32),
                        "displayName" to profile.displayName.ifBlank { "Player" }.take(60),
                        "photoUrl" to profile.photoUrl.take(500),
                        "xp" to newXp,
                        "level" to newLevel,
                        "totalPoints" to profile.totalPoints + bonusPoints,
                        "dailyPoints" to profile.dailyPoints + bonusPoints,
                        "weeklyPoints" to profile.weeklyPoints + bonusPoints,
                        "gamesPlayed" to profile.gamesPlayed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logActivityInternal(uid, profile.username.ifBlank { "player" }, "LESSON_DONE", lesson.title.take(120))
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitFeedback(username: String, category: String, message: String): Result<Unit> {
        val path = "feedback"
        return try {
            val uid = requireUserId()
            val trimmed = message.trim().take(1500)
            require(trimmed.length >= 4) { "Message must be at least 4 characters." }
            db.collection("feedback").document().set(
                mapOf(
                    "userId" to uid,
                    "username" to username.ifBlank { "player" }.take(60),
                    "category" to category.uppercase(),
                    "message" to trimmed,
                    "status" to "OPEN",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logActivityInternal(uid, username.ifBlank { "player" }, "FEEDBACK", "Submitted $category report")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePrivacyConsent(accepted: Boolean): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "privacyAccepted" to accepted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            activityTrackingConsent = accepted
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(Exception(formatFirestoreFailure(e), e))
        }
    }

    suspend fun deleteCurrentUserAccount(): Result<Unit> {
        var path = "users"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("You must be signed in to delete your account."))
            val uid = user.uid
            path = "users/$uid"

            // Gather all user-owned Firestore documents in parallel before deleting
            val (scoresSnap, progressSnap, achievementsSnap, feedbackSnap, logsSnap) = coroutineScope {
                val s = async { db.collection("users").document(uid).collection("scores").get().await() }
                val p = async { db.collection("users").document(uid).collection("progress").get().await() }
                val a = async { db.collection("users").document(uid).collection("achievements").get().await() }
                val f = async { db.collection("feedback").whereEqualTo("userId", uid).get().await() }
                val l = async { db.collection("activity_logs").whereEqualTo("userId", uid).get().await() }
                DeleteBundle(s.await(), p.await(), a.await(), f.await(), l.await())
            }

            val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
            scoresSnap.documents.forEach { refsToDelete += it.reference }
            progressSnap.documents.forEach { refsToDelete += it.reference }
            achievementsSnap.documents.forEach { refsToDelete += it.reference }
            feedbackSnap.documents.forEach { refsToDelete += it.reference }
            logsSnap.documents.forEach { refsToDelete += it.reference }
            refsToDelete += db.collection("leaderboard").document(uid)
            refsToDelete += db.collection("users").document(uid)

            // Delete user-owned Firestore records safely in chunks under Firestore's 500-op WriteBatch limit
            for (chunk in refsToDelete.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it) }
                batch.commit().await()
            }

            // Permanently remove the Firebase Auth account
            user.delete().await()
            Result.success(Unit)
        } catch (e: FirebaseAuthRecentLoginRequiredException) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(
                Exception("For your security, please verify your Google sign-in again before deleting your account.", e)
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(Exception(formatFirestoreFailure(e), e))
        }
    }

    private data class DeleteBundle(
        val scores: com.google.firebase.firestore.QuerySnapshot,
        val progress: com.google.firebase.firestore.QuerySnapshot,
        val achievements: com.google.firebase.firestore.QuerySnapshot,
        val feedback: com.google.firebase.firestore.QuerySnapshot,
        val logs: com.google.firebase.firestore.QuerySnapshot
    )

    private suspend fun logActivityInternal(uid: String, username: String, eventType: String, detail: String) {
        if (!activityTrackingConsent && eventType != "ADMIN_SYNC" && eventType != "SIGN_UP") return
        try {
            db.collection("activity_logs").document().set(
                mapOf(
                    "userId" to uid,
                    "username" to username.ifBlank { "player" }.take(60),
                    "eventType" to eventType.take(40),
                    "detail" to detail.ifBlank { eventType }.take(240),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "activity_logs")
        }
    }

    // --- ADMIN MUTATIONS ---
    suspend fun adminSetUserStatus(targetUid: String, newStatus: String): Result<Unit> = runAdminWrite("users/$targetUid") {
        db.collection("users").document(targetUid).update(
            mapOf("status" to newStatus, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun adminSaveAnnouncement(title: String, message: String, category: String, pinned: Boolean): Result<Unit> =
        runAdminWrite("announcements") {
            db.collection("announcements").document().set(
                mapOf(
                    "title" to title.trim().take(120),
                    "message" to message.trim().take(1500),
                    "category" to category.uppercase(),
                    "pinned" to pinned,
                    "authorName" to "HAMZYORN TECH",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

    suspend fun adminDeleteAnnouncement(id: String): Result<Unit> = runAdminWrite("announcements/$id") {
        db.collection("announcements").document(id).delete().await()
    }

    suspend fun adminSaveLesson(lesson: Lesson): Result<Unit> = runAdminWrite("lessons") {
        val docRef = if (lesson.id.isBlank()) db.collection("lessons").document()
        else db.collection("lessons").document(lesson.id)
        val exists = lesson.id.isNotBlank() && docRef.get().await().exists()
        val data = mutableMapOf<String, Any>(
            "subject" to lesson.subject.trim().take(64),
            "title" to lesson.title.trim().take(120),
            "summary" to lesson.summary.trim().take(300),
            "content" to lesson.content.trim().take(10000),
            "practicePrompt" to lesson.practicePrompt.trim().take(500),
            "practiceAnswer" to lesson.practiceAnswer.trim().take(300),
            "explanation" to lesson.explanation.trim().take(1000),
            "difficulty" to lesson.difficulty.uppercase(),
            "durationMinutes" to lesson.durationMinutes.coerceIn(1L, 180L),
            "xpReward" to lesson.xpReward.coerceIn(0L, 5000L),
            "published" to lesson.published,
            "orderIndex" to lesson.orderIndex.coerceIn(0L, 1000L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (exists) {
            docRef.update(data).await()
        } else {
            data["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(data).await()
        }
    }

    suspend fun adminDeleteLesson(id: String): Result<Unit> = runAdminWrite("lessons/$id") {
        db.collection("lessons").document(id).delete().await()
    }

    suspend fun adminSaveQuizQuestion(q: QuizQuestion): Result<Unit> = runAdminWrite("quiz_questions") {
        val docRef = if (q.id.isBlank()) db.collection("quiz_questions").document()
        else db.collection("quiz_questions").document(q.id)
        val exists = q.id.isNotBlank() && docRef.get().await().exists()
        val cleanOptions = q.options.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
        val data = mutableMapOf<String, Any>(
            "subject" to q.subject.trim().take(64),
            "category" to q.category.trim().take(64),
            "prompt" to q.prompt.trim().take(500),
            "options" to cleanOptions,
            "correctIndex" to q.correctIndex.coerceIn(0L, (cleanOptions.size - 1).coerceAtLeast(0).toLong()),
            "explanation" to q.explanation.trim().take(600),
            "difficulty" to q.difficulty.uppercase(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (exists) {
            docRef.update(data).await()
        } else {
            data["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(data).await()
        }
    }

    suspend fun adminDeleteQuizQuestion(id: String): Result<Unit> = runAdminWrite("quiz_questions/$id") {
        db.collection("quiz_questions").document(id).delete().await()
    }

    suspend fun adminSaveGame(game: GameCatalogItem): Result<Unit> = runAdminWrite("games/${game.gameKey}") {
        val id = game.id.ifBlank { game.gameKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_") }
        val docRef = db.collection("games").document(id)
        val exists = docRef.get().await().exists()
        val data = mutableMapOf<String, Any>(
            "gameKey" to game.gameKey.trim().take(64),
            "title" to game.title.trim().take(80),
            "subtitle" to game.subtitle.trim().take(160),
            "category" to game.category.trim().take(40),
            "instructions" to game.instructions.trim().take(1000),
            "featured" to game.featured,
            "active" to game.active,
            "hasTimer" to game.hasTimer,
            "orderIndex" to game.orderIndex.coerceIn(0L, 1000L),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (exists) docRef.update(data).await()
        else {
            data["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(data).await()
        }
    }

    suspend fun adminDeleteGame(id: String): Result<Unit> = runAdminWrite("games/$id") {
        db.collection("games").document(id).delete().await()
    }

    suspend fun adminSaveCompetition(comp: Competition): Result<Unit> = runAdminWrite("competitions") {
        val docRef = if (comp.id.isBlank()) db.collection("competitions").document()
        else db.collection("competitions").document(comp.id)
        val exists = comp.id.isNotBlank() && docRef.get().await().exists()
        val data = mutableMapOf<String, Any>(
            "title" to comp.title.trim().take(100),
            "description" to comp.description.trim().take(500),
            "gameKey" to comp.gameKey.trim().take(64),
            "targetScore" to comp.targetScore.coerceIn(1L, 1000000L),
            "xpReward" to comp.xpReward.coerceIn(0L, 10000L),
            "period" to comp.period.uppercase(),
            "active" to comp.active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (exists) {
            docRef.update(data).await()
        } else {
            data["createdAt"] = FieldValue.serverTimestamp()
            docRef.set(data).await()
        }
    }

    suspend fun adminDeleteCompetition(id: String): Result<Unit> = runAdminWrite("competitions/$id") {
        db.collection("competitions").document(id).delete().await()
    }

    suspend fun adminUpdateFeedbackStatus(id: String, status: String): Result<Unit> = runAdminWrite("feedback/$id") {
        db.collection("feedback").document(id).update(
            mapOf("status" to status.uppercase(), "updatedAt" to FieldValue.serverTimestamp())
        ).await()
    }

    suspend fun adminSaveSettings(settings: PlatformSettings): Result<Unit> = runAdminWrite("settings/platform") {
        db.collection("settings").document("platform").set(
            mapOf(
                "welcomeMessage" to settings.welcomeMessage.trim().take(240),
                "dailyChallengeGameKey" to settings.dailyChallengeGameKey.trim().take(64),
                "dailyChallengeBonusXp" to settings.dailyChallengeBonusXp.coerceIn(0L, 5000L),
                "maintenanceMode" to settings.maintenanceMode,
                "supportEmail" to settings.supportEmail.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }

    suspend fun adminSeedStarterContent(): Result<CatalogSyncResult> =
        try {
            val uid = requireUserId()
            if (!hasAdminRoleInDatabase()) {
                return Result.failure(
                    SecurityException("Administrator authorization required to sync the starter catalog.")
                )
            }

            // Ensure auth token is fresh before performing admin batch writes
            auth.currentUser?.getIdToken(false)?.await()

            // Fetch existing docs in parallel (6 reads total instead of 140 sequential round trips)
            val (gamesSnap, lessonsSnap, questionsSnap, compsSnap, annsSnap, settingsSnap) = coroutineScope {
                val g = async { db.collection("games").get().await() }
                val l = async { db.collection("lessons").get().await() }
                val q = async { db.collection("quiz_questions").get().await() }
                val c = async { db.collection("competitions").get().await() }
                val a = async { db.collection("announcements").get().await() }
                val s = async { db.collection("settings").document("platform").get().await() }
                SnapshotBundle(g.await(), l.await(), q.await(), c.await(), a.await(), s.await())
            }

            // Build ID + normalized natural-key sets to strictly avoid duplicates
            val existingGameIds = gamesSnap.documents.map { it.id }.toSet()
            val existingGameKeys = gamesSnap.documents
                .mapNotNull { it.getString("gameKey")?.trim()?.lowercase() }
                .toSet()

            val existingLessonIds = lessonsSnap.documents.map { it.id }.toSet()
            val existingLessonKeys = lessonsSnap.documents
                .mapNotNull { doc ->
                    val subj = doc.getString("subject")?.trim()?.lowercase() ?: return@mapNotNull null
                    val title = doc.getString("title")?.trim()?.lowercase() ?: return@mapNotNull null
                    "$subj|$title"
                }
                .toSet()

            val existingQuestionIds = questionsSnap.documents.map { it.id }.toSet()
            val existingQuestionPrompts = questionsSnap.documents
                .mapNotNull { it.getString("prompt")?.trim()?.lowercase() }
                .toSet()

            val existingCompIds = compsSnap.documents.map { it.id }.toSet()
            val existingCompTitles = compsSnap.documents
                .mapNotNull { it.getString("title")?.trim()?.lowercase() }
                .toSet()

            val existingAnnIds = annsSnap.documents.map { it.id }.toSet()
            val existingAnnTitles = annsSnap.documents
                .mapNotNull { it.getString("title")?.trim()?.lowercase() }
                .toSet()

            val pendingWrites = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()
            var gamesAdded = 0
            var lessonsAdded = 0
            var questionsAdded = 0
            var competitionsAdded = 0
            var announcementsAdded = 0
            var settingsInitialized = false
            var skippedExisting = 0

            // 1. Starter Games
            for (g in StarterContent.games) {
                val docId = g.id.ifBlank { g.gameKey }.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val natKey = g.gameKey.trim().lowercase()
                if (docId in existingGameIds || natKey in existingGameKeys) {
                    skippedExisting++
                    continue
                }
                val payload = mapOf<String, Any>(
                    "gameKey" to g.gameKey.trim().take(64),
                    "title" to g.title.trim().take(80),
                    "subtitle" to g.subtitle.trim().take(160),
                    "category" to g.category.trim().take(40),
                    "instructions" to g.instructions.trim().take(1000),
                    "featured" to g.featured,
                    "active" to g.active,
                    "hasTimer" to g.hasTimer,
                    "orderIndex" to g.orderIndex.coerceIn(0L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                pendingWrites += db.collection("games").document(docId) to payload
                gamesAdded++
            }

            // 2. Starter Lessons
            for (l in StarterContent.lessons) {
                val docId = l.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val natKey = "${l.subject.trim().lowercase()}|${l.title.trim().lowercase()}"
                if (docId in existingLessonIds || natKey in existingLessonKeys) {
                    skippedExisting++
                    continue
                }
                val payload = mapOf<String, Any>(
                    "subject" to l.subject.trim().take(64),
                    "title" to l.title.trim().take(120),
                    "summary" to l.summary.trim().take(300),
                    "content" to l.content.trim().take(10000),
                    "practicePrompt" to l.practicePrompt.trim().take(500),
                    "practiceAnswer" to l.practiceAnswer.trim().take(300),
                    "explanation" to l.explanation.trim().take(1000),
                    "difficulty" to l.difficulty.uppercase(),
                    "durationMinutes" to l.durationMinutes.coerceIn(1L, 180L),
                    "xpReward" to l.xpReward.coerceIn(0L, 5000L),
                    "published" to l.published,
                    "orderIndex" to l.orderIndex.coerceIn(0L, 1000L),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                pendingWrites += db.collection("lessons").document(docId) to payload
                lessonsAdded++
            }

            // 3. Starter Quiz Questions
            for (q in StarterContent.quizQuestions) {
                val docId = q.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val natKey = q.prompt.trim().lowercase()
                if (docId in existingQuestionIds || natKey in existingQuestionPrompts) {
                    skippedExisting++
                    continue
                }
                val cleanOptions = q.options.map { it.trim() }.filter { it.isNotEmpty() }.take(6)
                val payload = mapOf<String, Any>(
                    "subject" to q.subject.trim().take(64),
                    "category" to q.category.trim().take(64),
                    "prompt" to q.prompt.trim().take(500),
                    "options" to cleanOptions,
                    "correctIndex" to q.correctIndex.coerceIn(0L, (cleanOptions.size - 1).coerceAtLeast(0).toLong()),
                    "explanation" to q.explanation.trim().take(600),
                    "difficulty" to q.difficulty.uppercase(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                pendingWrites += db.collection("quiz_questions").document(docId) to payload
                questionsAdded++
            }

            // 4. Starter Competitions / Challenges
            for (c in StarterContent.competitions) {
                val docId = c.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val natKey = c.title.trim().lowercase()
                if (docId in existingCompIds || natKey in existingCompTitles) {
                    skippedExisting++
                    continue
                }
                val payload = mapOf<String, Any>(
                    "title" to c.title.trim().take(100),
                    "description" to c.description.trim().take(500),
                    "gameKey" to c.gameKey.trim().take(64),
                    "targetScore" to c.targetScore.coerceIn(1L, 1000000L),
                    "xpReward" to c.xpReward.coerceIn(0L, 10000L),
                    "period" to c.period.uppercase(),
                    "active" to c.active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                pendingWrites += db.collection("competitions").document(docId) to payload
                competitionsAdded++
            }

            // 5. Starter Announcements
            for (a in StarterContent.announcements) {
                val docId = a.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
                val natKey = a.title.trim().lowercase()
                if (docId in existingAnnIds || natKey in existingAnnTitles) {
                    skippedExisting++
                    continue
                }
                val payload = mapOf<String, Any>(
                    "title" to a.title.trim().take(120),
                    "message" to a.message.trim().take(1500),
                    "category" to a.category.uppercase(),
                    "pinned" to a.pinned,
                    "authorName" to a.authorName.trim().take(80),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                pendingWrites += db.collection("announcements").document(docId) to payload
                announcementsAdded++
            }

            // 6. Platform Settings — only initialize if missing so admin edits are ALWAYS preserved
            if (!settingsSnap.exists()) {
                val defaults = PlatformSettings()
                val payload = mapOf<String, Any>(
                    "welcomeMessage" to defaults.welcomeMessage.trim().take(240),
                    "dailyChallengeGameKey" to defaults.dailyChallengeGameKey.trim().take(64),
                    "dailyChallengeBonusXp" to defaults.dailyChallengeBonusXp.coerceIn(0L, 5000L),
                    "maintenanceMode" to defaults.maintenanceMode,
                    "supportEmail" to defaults.supportEmail.trim().take(120),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                pendingWrites += db.collection("settings").document("platform") to payload
                settingsInitialized = true
            } else {
                skippedExisting++
            }

            // Commit in chunks safely below Firestore's 500-op WriteBatch limit
            for (chunk in pendingWrites.chunked(400)) {
                val batch = db.batch()
                for ((ref, payload) in chunk) {
                    batch.set(ref, payload)
                }
                batch.commit().await()
            }

            val result = CatalogSyncResult(
                gamesAdded = gamesAdded,
                lessonsAdded = lessonsAdded,
                questionsAdded = questionsAdded,
                competitionsAdded = competitionsAdded,
                announcementsAdded = announcementsAdded,
                settingsInitialized = settingsInitialized,
                skippedExisting = skippedExisting
            )

            if (result.totalAdded > 0) {
                val adminName = auth.currentUser?.displayName
                    ?: auth.currentUser?.email?.substringBefore("@")
                    ?: "admin"
                logActivityInternal(
                    uid,
                    adminName,
                    "ADMIN_SYNC",
                    "Synced ${result.totalAdded} starter catalog records (${result.skippedExisting} preserved)"
                )
            }

            Result.success(result)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "catalog_sync")
            val friendly = formatFirestoreFailure(e)
            Result.failure(Exception(friendly, e))
        }

    private data class SnapshotBundle(
        val games: com.google.firebase.firestore.QuerySnapshot,
        val lessons: com.google.firebase.firestore.QuerySnapshot,
        val questions: com.google.firebase.firestore.QuerySnapshot,
        val competitions: com.google.firebase.firestore.QuerySnapshot,
        val announcements: com.google.firebase.firestore.QuerySnapshot,
        val settings: DocumentSnapshot
    )

    private fun formatFirestoreFailure(e: Exception): String {
        val fsError = generateSequence<Throwable>(e) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        return when (fsError?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                "Permission denied by Firestore security rules. Ensure you are signed in with a verified administrator account."
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                "Cloud database is temporarily unreachable. Check your internet connection and retry."
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED ->
                "Sync timed out while connecting to the cloud database. Please retry."
            FirebaseFirestoreException.Code.UNAUTHENTICATED ->
                "Your sign-in session expired. Sign out and sign back in with Google."
            else -> e.localizedMessage ?: "Synchronization failed due to an unexpected database error."
        }
    }

    private suspend fun runAdminWrite(path: String, block: suspend () -> Unit): Result<Unit> =
        try {
            requireUserId()
            if (!hasAdminRoleInDatabase()) {
                return Result.failure(SecurityException("Administrator authorization required."))
            }
            block()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(Exception(formatFirestoreFailure(e), e))
        }
}
