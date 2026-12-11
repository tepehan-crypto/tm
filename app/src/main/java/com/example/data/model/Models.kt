package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class PublicProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val bio: String = "",
    val hometown: String = "Tepehan",
    val photoUrl: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Post(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorPhotoUrl: String? = null,
    val content: String = "",
    val category: String = "genel",
    val groupId: String? = null,
    val groupName: String? = null,
    val locationTag: String? = null,
    val photoBase64: String? = null,
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val text: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "Kültür",
    val creatorId: String = "",
    val creatorName: String = "",
    val membersCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class GroupMessage(
    @DocumentId val id: String = "",
    val groupId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityEvent(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val locationName: String = "",
    val dateLabel: String = "",
    val category: String = "Kültür",
    val organizerId: String = "",
    val organizerName: String = "",
    val attendeesCount: Long = 0L,
    val visibility: String = "public",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val participantUids: List<String> = emptyList(),
    val participantNames: Map<String, String> = emptyMap(),
    val lastMessage: String = "",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DirectMessage(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val text: String = "",
    val participantUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class HeritageCategory(val label: String) {
    HISTORICAL("Tarihi Yapı"),
    CULTURAL("Kültürel Miras"),
    NATURE("Doğa & Yayla"),
    LANDMARK("Ziyaret Noktası")
}

data class HeritagePlace(
    val id: String,
    val name: String,
    val subtitle: String,
    val era: String,
    val category: HeritageCategory,
    val description: String,
    val culturalHighlights: List<String>,
    val latitude: Double,
    val longitude: Double,
    val mapX: Float, // Normalized 0f..1f on interactive Tepehan valley map
    val mapY: Float, // Normalized 0f..1f on interactive Tepehan valley map
    @DrawableRes val imageRes: Int
)

data class NewsArticle(
    val id: String,
    val title: String,
    val summary: String,
    val fullBody: String,
    val category: String,
    val publishedDate: String,
    val sourceLabel: String,
    val locationLabel: String,
    @DrawableRes val imageRes: Int
)

enum class PostCategory(val key: String, val label: String) {
    ALL("tumu", "Tümü"),
    NEWS("haber", "Haber"),
    HISTORY("tarih", "Tarih"),
    CULTURE("kultur", "Kültür"),
    PHOTO("foto", "Fotoğraf"),
    EVENT("etkinlik", "Etkinlik"),
    GENERAL("genel", "Genel")
}
