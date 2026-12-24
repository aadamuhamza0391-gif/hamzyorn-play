package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

fun isSafeHttpsUrl(raw: String): Boolean {
    val trimmed = raw.trim()
    if (trimmed.length < 8 || trimmed.length > 500) return false
    return trimmed.startsWith("https://", ignoreCase = true) && !trimmed.any { it.isWhitespace() }
}

@Keep
@IgnoreExtraProperties
data class VaultRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val status: String = "PENDING",
    val adultConfirmed: Boolean = false,
    val birthYear: Long = 0L,
    val note: String = "",
    val adminNote: String = "",
    val reviewedBy: String = "",
    val reviewedAt: Timestamp? = null,
    val requestedAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultMember(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val status: String = "ACTIVE",
    val approvedBy: String = "",
    val approvedAt: Timestamp? = null,
    val revokedAt: Timestamp? = null,
    val revokedBy: String = "",
    val updatedAt: Timestamp? = null
) {
    fun isActive(): Boolean = status == "ACTIVE"
}

@Keep
@IgnoreExtraProperties
data class VaultItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Documentary",
    val durationMinutes: Long = 10L,
    val thumbnailUrl: String = "",
    val videoUrl: String = "",
    val ageRating: String = "PG-13",
    val published: Boolean = true,
    val licenseConfirmed: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VaultLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val eventType: String = "",
    val detail: String = "",
    val createdAt: Timestamp? = null
)
