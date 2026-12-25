package com.example.data

import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CurrentAffairsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
    private val collectionName = "current_affairs_questions"

    private fun requireVerifiedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    private fun DocumentSnapshot.toQuestion(): CurrentAffairsQuestion {
        val rawOptions = (get("options") as? List<*>)?.map { it.toString() } ?: emptyList()
        val safeOptions = if (rawOptions.size == 4) rawOptions else listOf("", "", "", "")
        return CurrentAffairsQuestion(
            id = id,
            prompt = getString("prompt") ?: "",
            options = safeOptions,
            correctIndex = (getLong("correctIndex") ?: 0L).toInt().coerceIn(0, 3),
            explanation = getString("explanation") ?: "",
            category = getString("category") ?: CurrentAffairsConstants.CATEGORY_NIGERIA,
            subCategory = getString("subCategory") ?: CurrentAffairsConstants.NIGERIAN_SUBCATEGORIES.first(),
            difficulty = getString("difficulty") ?: GameDifficulty.EASY.name,
            timeSensitive = getBoolean("timeSensitive") ?: false,
            publicationDate = getString("publicationDate") ?: "2026-01-01",
            lastVerifiedDate = getString("lastVerifiedDate") ?: CurrentAffairsConstants.todayIsoDate(),
            sourceName = getString("sourceName") ?: "",
            sourceUrl = getString("sourceUrl") ?: "",
            published = getBoolean("published") ?: false,
            createdAt = getTimestamp("createdAt", est),
            updatedAt = getTimestamp("updatedAt", est)
        )
    }

    // IMPORTANT: Must include whereEqualTo("published", true) to satisfy Firestore rules for non-admin players.
    fun observePublishedQuestions(): Flow<List<CurrentAffairsQuestion>> =
        db.collection(collectionName)
            .whereEqualTo("published", true)
            .snapshots()
            .map { snap -> snap.documents.map { it.toQuestion() } }

    fun observeAllQuestionsAdmin(): Flow<List<CurrentAffairsQuestion>> =
        db.collection(collectionName)
            .snapshots()
            .map { snap ->
                snap.documents
                    .map { it.toQuestion() }
                    .sortedByDescending { it.updatedAt?.seconds ?: 0L }
            }

    suspend fun adminSaveQuestion(question: CurrentAffairsQuestion): Result<Unit> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")

        val prompt = question.prompt.trim()
        val options = question.options.map { it.trim() }
        val explanation = question.explanation.trim()
        val category = if (question.category == CurrentAffairsConstants.CATEGORY_WORLD) {
            CurrentAffairsConstants.CATEGORY_WORLD
        } else {
            CurrentAffairsConstants.CATEGORY_NIGERIA
        }
        val subCategory = question.subCategory.trim()
        val difficulty = GameDifficulty.fromRaw(question.difficulty).name
        val pubDate = question.publicationDate.trim()
        val verDate = question.lastVerifiedDate.trim()
        val sourceName = question.sourceName.trim()
        val sourceUrl = question.sourceUrl.trim()

        if (prompt.length < 8) throw IllegalArgumentException("Question prompt must be at least 8 characters.")
        if (options.size != 4 || options.any { it.isBlank() }) throw IllegalArgumentException("All 4 answer options are required.")
        if (explanation.length < 4) throw IllegalArgumentException("Explanation must be at least 4 characters.")
        if (subCategory.length < 2) throw IllegalArgumentException("Please select a subcategory.")
        if (!CurrentAffairsLogic.isIsoDate(pubDate)) throw IllegalArgumentException("Publication date must use YYYY-MM-DD format.")
        if (!CurrentAffairsLogic.isIsoDate(verDate)) throw IllegalArgumentException("Last verified date must use YYYY-MM-DD format.")
        if (sourceName.length < 2) throw IllegalArgumentException("Reliable source name is required.")
        if (!isSafeHttpsUrl(sourceUrl)) throw IllegalArgumentException("Source URL must start with https:// and contain no spaces.")

        val payload = mapOf(
            "prompt" to prompt.take(500),
            "options" to options.map { it.take(200) },
            "correctIndex" to question.correctIndex.coerceIn(0, 3),
            "explanation" to explanation.take(1000),
            "category" to category,
            "subCategory" to subCategory.take(80),
            "difficulty" to difficulty,
            "timeSensitive" to question.timeSensitive,
            "publicationDate" to pubDate,
            "lastVerifiedDate" to verDate,
            "sourceName" to sourceName.take(120),
            "sourceUrl" to sourceUrl,
            "published" to question.published,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        if (question.id.isBlank()) {
            db.collection(collectionName).add(payload + ("createdAt" to FieldValue.serverTimestamp())).await()
        } else {
            db.collection(collectionName).document(question.id).update(payload).await()
        }
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun adminTogglePublished(id: String, published: Boolean): Result<Unit> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")
        db.collection(collectionName).document(id).update(
            mapOf(
                "published" to published,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun adminDeleteQuestion(id: String): Result<Unit> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")
        db.collection(collectionName).document(id).delete().await()
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun adminSeedStarterBank(): Result<Int> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")
        val existingSnap = db.collection(collectionName).get().await()
        val existingIds = existingSnap.documents.map { it.id }.toSet()
        val existingPrompts = existingSnap.documents.mapNotNull { it.getString("prompt")?.trim()?.lowercase() }.toSet()

        val toAdd = CurrentAffairsStarterBank.questions.filter {
            it.id !in existingIds && it.prompt.trim().lowercase() !in existingPrompts
        }
        if (toAdd.isEmpty()) return@runCatching 0

        toAdd.chunked(300).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { q ->
                val ref = db.collection(collectionName).document(q.id)
                batch.set(
                    ref,
                    mapOf(
                        "prompt" to q.prompt,
                        "options" to q.options,
                        "correctIndex" to q.correctIndex,
                        "explanation" to q.explanation,
                        "category" to q.category,
                        "subCategory" to q.subCategory,
                        "difficulty" to q.difficulty,
                        "timeSensitive" to q.timeSensitive,
                        "publicationDate" to q.publicationDate,
                        "lastVerifiedDate" to q.lastVerifiedDate,
                        "sourceName" to q.sourceName,
                        "sourceUrl" to q.sourceUrl,
                        "published" to q.published,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
        toAdd.size
    }.onFailure { if (it is CancellationException) throw it }
}
