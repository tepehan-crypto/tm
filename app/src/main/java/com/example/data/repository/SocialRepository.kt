package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PublicProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class SocialRepository(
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
            ?: throw IllegalStateException("Devam etmek için Google hesabınızla giriş yapmalısınız.")
    }

    suspend fun ensureUserProfiles(
        displayName: String,
        email: String?,
        photoUrl: String?
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Oturum bulunamadı."))
        val safeName = displayName.trim().ifBlank { "Tepehan Üyesi" }.take(60)
        return try {
            val privateRef = db.collection("users").document(uid)
            val privateSnap = privateRef.get().await()
            if (!privateSnap.exists()) {
                val privatePayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.take(120),
                    "photoUrl" to photoUrl?.take(500),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                privateRef.set(privatePayload).await()
            }

            val publicRef = db.collection("public_profiles").document(uid)
            val publicSnap = publicRef.get().await()
            if (!publicSnap.exists()) {
                val publicPayload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "bio" to "TEPEHAN medya topluluk üyesi",
                    "hometown" to "Tepehan",
                    "photoUrl" to photoUrl?.take(500),
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null } as Map<String, Any>
                publicRef.set(publicPayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    suspend fun updatePublicProfile(displayName: String, bio: String, hometown: String): Result<Unit> {
        var path = "public_profiles"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "İsim boş bırakılamaz." }
            val ref = db.collection("public_profiles").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to cleanName,
                    "bio" to bio.trim().take(240),
                    "hometown" to hometown.trim().ifBlank { "Tepehan" }.take(80),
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

    fun observePublicProfiles(): Flow<List<PublicProfile>> = flow {
        val uid = requireUserId()
        val path = "public_profiles"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.displayName.lowercase() }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    fun observePosts(): Flow<List<Post>> = flow {
        val uid = requireUserId()
        val path = "posts"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(Post::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    fun observeLikedPostIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/liked_posts"
        emitAll(
            db.collection("users").document(userId).collection("liked_posts")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun createPost(
        authorName: String,
        authorPhotoUrl: String?,
        content: String,
        category: String,
        locationTag: String?,
        photoBase64: String?,
        groupId: String? = null,
        groupName: String? = null
    ): Result<Unit> {
        var path = "posts"
        return try {
            val uid = requireUserId()
            val cleanContent = content.trim()
            require(cleanContent.isNotEmpty() && cleanContent.length <= 1500) {
                "Paylaşım metni 1 ile 1500 karakter arasında olmalıdır."
            }
            val safeCategory = if (category in setOf("genel", "tarih", "kultur", "haber", "foto", "etkinlik")) {
                category
            } else {
                "genel"
            }
            val ref = db.collection("posts").document()
            path = ref.path
            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "Tepehan Üyesi" }.take(60),
                "authorPhotoUrl" to authorPhotoUrl?.takeIf { it.isNotBlank() }?.take(500),
                "content" to cleanContent,
                "category" to safeCategory,
                "groupId" to groupId?.takeIf { it.isNotBlank() },
                "groupName" to groupName?.takeIf { it.isNotBlank() }?.take(80),
                "locationTag" to locationTag?.trim()?.takeIf { it.isNotBlank() }?.take(100),
                "photoBase64" to photoBase64?.takeIf { it.isNotBlank() && it.length <= 300_000 },
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "visibility" to "public",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            requireUserId()
            require(postId.isNotBlank()) { "Gönderi kimliği geçersiz." }
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            val uid = requireUserId()
            require(postId.isNotBlank()) { "Gönderi kimliği geçersiz." }
            val postRef = db.collection("posts").document(postId)
            val likeRef = postRef.collection("likes").document(uid)
            val userMarkerRef = db.collection("users").document(uid).collection("liked_posts").document(postId)

            val alreadyLiked = likeRef.get().await().exists()
            val batch = db.batch()
            if (alreadyLiked) {
                batch.delete(likeRef)
                batch.delete(userMarkerRef)
                batch.update(postRef, "likesCount", FieldValue.increment(-1L))
            } else {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "postId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userMarkerRef,
                    mapOf(
                        "userId" to uid,
                        "targetId" to postId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(postRef, "likesCount", FieldValue.increment(1L))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeComments(postId: String): Flow<List<PostComment>> = flow {
        val uid = requireUserId()
        val path = "posts/$postId/comments"
        emitAll(
            db.collection("posts").document(postId).collection("comments")
                .whereEqualTo("visibility", "public")
                .whereEqualTo("postId", postId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun addComment(postId: String, authorName: String, text: String): Result<Unit> {
        val path = "posts/$postId/comments"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 600) {
                "Yorum 1 ile 600 karakter arasında olmalıdır."
            }
            val postRef = db.collection("posts").document(postId)
            val commentRef = postRef.collection("comments").document()
            val batch = db.batch()
            batch.set(
                commentRef,
                mapOf(
                    "postId" to postId,
                    "authorId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Tepehan Üyesi" }.take(60),
                    "text" to cleanText,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(postRef, "commentsCount", FieldValue.increment(1L))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    private fun logStreamErrorIfActive(error: Throwable, expectedUid: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }
}
