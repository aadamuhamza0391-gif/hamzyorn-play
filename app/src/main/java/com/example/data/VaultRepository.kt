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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.Calendar

class VaultRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val est = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google first.")

    private fun requireVerifiedAdmin(): Boolean {
        val user = auth.currentUser ?: return false
        return user.isEmailVerified && user.email.equals(ADMIN_EMAIL, ignoreCase = true)
    }

    private fun safeName(raw: String, fallback: String = "Member"): String {
        val cleaned = raw.trim()
        return if (cleaned.isEmpty()) fallback else cleaned.take(80)
    }

    private fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    private fun DocumentSnapshot.toVaultRequest(): VaultRequest = VaultRequest(
        id = id,
        userId = getString("userId") ?: id,
        displayName = getString("displayName") ?: "Member",
        email = getString("email") ?: "",
        status = getString("status") ?: "PENDING",
        adultConfirmed = getBoolean("adultConfirmed") ?: false,
        birthYear = getLong("birthYear") ?: 0L,
        note = getString("note") ?: "",
        adminNote = getString("adminNote") ?: "",
        reviewedBy = getString("reviewedBy") ?: "",
        reviewedAt = getTimestamp("reviewedAt", est),
        requestedAt = getTimestamp("requestedAt", est),
        updatedAt = getTimestamp("updatedAt", est)
    )

    private fun DocumentSnapshot.toVaultMember(): VaultMember = VaultMember(
        id = id,
        userId = getString("userId") ?: id,
        displayName = getString("displayName") ?: "Member",
        email = getString("email") ?: "",
        status = getString("status") ?: "REVOKED",
        approvedBy = getString("approvedBy") ?: "",
        approvedAt = getTimestamp("approvedAt", est),
        revokedAt = getTimestamp("revokedAt", est),
        revokedBy = getString("revokedBy") ?: "",
        updatedAt = getTimestamp("updatedAt", est)
    )

    private fun DocumentSnapshot.toVaultItem(): VaultItem = VaultItem(
        id = id,
        title = getString("title") ?: "",
        description = getString("description") ?: "",
        category = getString("category") ?: "Documentary",
        durationMinutes = getLong("durationMinutes") ?: 1L,
        thumbnailUrl = getString("thumbnailUrl") ?: "",
        videoUrl = getString("videoUrl") ?: "",
        ageRating = getString("ageRating") ?: "PG-13",
        published = getBoolean("published") ?: false,
        licenseConfirmed = getBoolean("licenseConfirmed") ?: false,
        createdAt = getTimestamp("createdAt", est),
        updatedAt = getTimestamp("updatedAt", est)
    )

    private fun DocumentSnapshot.toVaultLog(): VaultLog = VaultLog(
        id = id,
        userId = getString("userId") ?: "",
        username = getString("username") ?: "Member",
        eventType = getString("eventType") ?: "",
        detail = getString("detail") ?: "",
        createdAt = getTimestamp("createdAt", est)
    )

    // --- USER STREAMS ---

    fun observeMyVaultRequest(uid: String): Flow<VaultRequest?> =
        db.collection("vault_requests").document(uid).snapshots().map { snap ->
            if (snap.exists()) snap.toVaultRequest() else null
        }

    fun observeMyVaultMember(uid: String): Flow<VaultMember?> =
        db.collection("vault_members").document(uid).snapshots().map { snap ->
            if (snap.exists()) snap.toVaultMember() else null
        }

    // IMPORTANT: Must include whereEqualTo("published", true) so Firestore rules allow list for approved members.
    fun observePublishedVaultItems(isApproved: Boolean): Flow<List<VaultItem>> = flow {
        if (!isApproved && !requireVerifiedAdmin()) {
            emit(emptyList())
            return@flow
        }
        emitAll(
            db.collection("vault_items")
                .whereEqualTo("published", true)
                .snapshots()
                .map { snap ->
                    snap.documents
                        .map { it.toVaultItem() }
                        .sortedByDescending { it.updatedAt?.seconds ?: 0L }
                }
        )
    }

    // --- ADMIN STREAMS ---

    fun observeAllVaultRequestsAdmin(): Flow<List<VaultRequest>> =
        db.collection("vault_requests").snapshots().map { snap ->
            snap.documents
                .map { it.toVaultRequest() }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeAllVaultMembersAdmin(): Flow<List<VaultMember>> =
        db.collection("vault_members").snapshots().map { snap ->
            snap.documents
                .map { it.toVaultMember() }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeAllVaultItemsAdmin(): Flow<List<VaultItem>> =
        db.collection("vault_items").snapshots().map { snap ->
            snap.documents
                .map { it.toVaultItem() }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }

    fun observeVaultLogsAdmin(): Flow<List<VaultLog>> =
        db.collection("vault_logs").snapshots().map { snap ->
            snap.documents
                .map { it.toVaultLog() }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
                .take(80)
        }

    // --- USER MUTATIONS ---

    suspend fun submitVaultRequest(
        displayName: String,
        email: String,
        birthYear: Int,
        adultConfirmed: Boolean,
        note: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        if (!adultConfirmed) {
            throw IllegalArgumentException("You must confirm that you are 18 or older.")
        }
        val maxBirthYear = currentYear() - 18
        if (birthYear < 1900 || birthYear > maxBirthYear) {
            throw IllegalArgumentException("Access is restricted to adults aged 18+ (birth year $maxBirthYear or earlier).")
        }

        val cleanName = safeName(displayName, auth.currentUser?.displayName ?: "Member")
        val cleanEmail = email.trim().take(120)
        val cleanNote = note.trim().take(400)
        val ref = db.collection("vault_requests").document(uid)
        val existing = ref.get().await()

        if (existing.exists()) {
            val status = existing.getString("status") ?: "PENDING"
            if (status == "PENDING") {
                throw IllegalStateException("Your access request is already pending review.")
            }
            if (status == "APPROVED") {
                throw IllegalStateException("Your membership is already approved.")
            }
            if (status == "REVOKED") {
                throw IllegalStateException("Access was revoked by the administrator. Contact support for help.")
            }
            // REJECTED -> PENDING re-request
            ref.update(
                mapOf(
                    "status" to "PENDING",
                    "adultConfirmed" to true,
                    "birthYear" to birthYear,
                    "note" to cleanNote,
                    "requestedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } else {
            ref.set(
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "status" to "PENDING",
                    "adultConfirmed" to true,
                    "birthYear" to birthYear,
                    "note" to cleanNote,
                    "requestedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }

        logVaultEvent(cleanName, "REQUESTED", "Submitted 18+ Vault membership request")
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun logVaultEvent(
        username: String,
        eventType: String,
        detail: String
    ): Result<Unit> = runCatching {
        val uid = requireUserId()
        val allowed = if (requireVerifiedAdmin()) {
            setOf("REQUESTED", "VIEWED", "SIGNED_OUT", "APPROVED", "REJECTED", "REVOKED", "CONTENT_ADDED", "CONTENT_REMOVED")
        } else {
            setOf("REQUESTED", "VIEWED", "SIGNED_OUT")
        }
        if (eventType !in allowed) return@runCatching
        db.collection("vault_logs").add(
            mapOf(
                "userId" to uid,
                "username" to safeName(username),
                "eventType" to eventType,
                "detail" to detail.trim().take(240).ifEmpty { eventType },
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
    }.onFailure { if (it is CancellationException) throw it }

    // --- ADMIN MUTATIONS ---

    suspend fun adminApproveRequest(req: VaultRequest, adminNote: String = ""): Result<Unit> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")
        val adminEmail = (auth.currentUser?.email ?: ADMIN_EMAIL).take(120)
        val cleanNote = adminNote.trim().take(400)
        val batch = db.batch()

        val reqRef = db.collection("vault_requests").document(req.userId)
        batch.update(
            reqRef,
            mapOf(
                "status" to "APPROVED",
                "reviewedBy" to adminEmail,
                "reviewedAt" to FieldValue.serverTimestamp(),
                "adminNote" to cleanNote,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val memberRef = db.collection("vault_members").document(req.userId)
        val existingMember = memberRef.get().await()
        if (existingMember.exists()) {
            // Preserve immutable approvedAt field required by Firestore rules
            batch.update(
                memberRef,
                mapOf(
                    "displayName" to safeName(req.displayName),
                    "email" to req.email.trim().take(120),
                    "status" to "ACTIVE",
                    "approvedBy" to adminEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.set(
                memberRef,
                mapOf(
                    "userId" to req.userId,
                    "displayName" to safeName(req.displayName),
                    "email" to req.email.trim().take(120),
                    "status" to "ACTIVE",
                    "approvedBy" to adminEmail,
                    "approvedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.commit().await()
        logVaultEvent(adminEmail, "APPROVED", "Approved ${safeName(req.displayName)} for The Vault")
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun adminRejectRequest(req: VaultRequest, adminNote: String = ""): Result<Unit> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")
        val adminEmail = (auth.currentUser?.email ?: ADMIN_EMAIL).take(120)
        db.collection("vault_requests").document(req.userId).update(
            mapOf(
                "status" to "REJECTED",
                "reviewedBy" to adminEmail,
                "reviewedAt" to FieldValue.serverTimestamp(),
                "adminNote" to adminNote.trim().take(400),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        logVaultEvent(adminEmail, "REJECTED", "Rejected request from ${safeName(req.displayName)}")
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun adminRevokeMember(userId: String, displayName: String, adminNote: String = ""): Result<Unit> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")
        val adminEmail = (auth.currentUser?.email ?: ADMIN_EMAIL).take(120)
        val batch = db.batch()

        val memberRef = db.collection("vault_members").document(userId)
        batch.update(
            memberRef,
            mapOf(
                "status" to "REVOKED",
                "revokedAt" to FieldValue.serverTimestamp(),
                "revokedBy" to adminEmail,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val reqRef = db.collection("vault_requests").document(userId)
        if (reqRef.get().await().exists()) {
            batch.update(
                reqRef,
                mapOf(
                    "status" to "REVOKED",
                    "reviewedBy" to adminEmail,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "adminNote" to adminNote.trim().take(400),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }

        batch.commit().await()
        logVaultEvent(adminEmail, "REVOKED", "Revoked Vault membership for ${safeName(displayName)}")
        Unit
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun adminSaveVaultItem(item: VaultItem): Result<Unit> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")
        val title = item.title.trim()
        val description = item.description.trim()
        val category = item.category.trim().ifEmpty { "Documentary" }.take(48)
        val videoUrl = item.videoUrl.trim()
        val thumbUrl = item.thumbnailUrl.trim()
        val ageRating = if (item.ageRating == "18+ Licensed") "18+ Licensed" else "PG-13"

        if (title.length < 2) throw IllegalArgumentException("Title must be at least 2 characters.")
        if (description.length < 4) throw IllegalArgumentException("Description must be at least 4 characters.")
        if (!isSafeHttpsUrl(videoUrl)) throw IllegalArgumentException("Video URL must start with https:// and contain no spaces.")
        if (thumbUrl.isNotEmpty() && !isSafeHttpsUrl(thumbUrl)) throw IllegalArgumentException("Thumbnail URL must be empty or start with https://.")
        if (!item.licenseConfirmed) throw IllegalArgumentException("You must confirm you own or license this content.")

        val duration = item.durationMinutes.coerceIn(1L, 600L).toInt()
        val adminEmail = (auth.currentUser?.email ?: ADMIN_EMAIL).take(120)

        if (item.id.isBlank()) {
            db.collection("vault_items").add(
                mapOf(
                    "title" to title.take(120),
                    "description" to description.take(1000),
                    "category" to category,
                    "durationMinutes" to duration,
                    "thumbnailUrl" to thumbUrl,
                    "videoUrl" to videoUrl,
                    "ageRating" to ageRating,
                    "published" to item.published,
                    "licenseConfirmed" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logVaultEvent(adminEmail, "CONTENT_ADDED", "Added Vault title: ${title.take(80)}")
            Unit
        } else {
            db.collection("vault_items").document(item.id).update(
                mapOf(
                    "title" to title.take(120),
                    "description" to description.take(1000),
                    "category" to category,
                    "durationMinutes" to duration,
                    "thumbnailUrl" to thumbUrl,
                    "videoUrl" to videoUrl,
                    "ageRating" to ageRating,
                    "published" to item.published,
                    "licenseConfirmed" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logVaultEvent(adminEmail, "CONTENT_ADDED", "Updated Vault title: ${title.take(80)}")
            Unit
        }
    }.onFailure { if (it is CancellationException) throw it }

    suspend fun adminDeleteVaultItem(itemId: String, title: String): Result<Unit> = runCatching {
        if (!requireVerifiedAdmin()) throw SecurityException("Administrator authorization required.")
        val adminEmail = (auth.currentUser?.email ?: ADMIN_EMAIL).take(120)
        db.collection("vault_items").document(itemId).delete().await()
        logVaultEvent(adminEmail, "CONTENT_REMOVED", "Removed Vault title: ${title.take(80)}")
        Unit
    }.onFailure { if (it is CancellationException) throw it }
}
