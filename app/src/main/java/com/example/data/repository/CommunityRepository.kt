package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.CommunityEvent
import com.example.data.model.CommunityGroup
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.GroupMessage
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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(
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

    // --- GROUPS ---

    fun observeGroups(): Flow<List<CommunityGroup>> = flow {
        val uid = requireUserId()
        val path = "groups"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.membersCount }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    fun observeJoinedGroupIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/joined_groups"
        emitAll(
            db.collection("users").document(userId).collection("joined_groups")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun createGroup(
        name: String,
        description: String,
        category: String,
        creatorName: String
    ): Result<Unit> {
        var path = "groups"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(80)
            val cleanDesc = description.trim().take(400)
            val cleanCat = category.trim().ifBlank { "Kültür" }.take(40)
            val safeCreator = creatorName.trim().ifBlank { "Tepehan Üyesi" }.take(60)
            require(cleanName.length >= 2) { "Grup adı en az 2 karakter olmalıdır." }
            require(cleanDesc.length >= 2) { "Grup açıklaması en az 2 karakter olmalıdır." }

            val groupRef = db.collection("groups").document()
            path = groupRef.path
            val memberRef = groupRef.collection("members").document(uid)
            val userMarkerRef = db.collection("users").document(uid).collection("joined_groups").document(groupRef.id)

            val batch = db.batch()
            batch.set(
                groupRef,
                mapOf(
                    "name" to cleanName,
                    "description" to cleanDesc,
                    "category" to cleanCat,
                    "creatorId" to uid,
                    "creatorName" to safeCreator,
                    "membersCount" to 1L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                memberRef,
                mapOf(
                    "userId" to uid,
                    "groupId" to groupRef.id,
                    "displayName" to safeCreator,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userMarkerRef,
                mapOf(
                    "userId" to uid,
                    "targetId" to groupRef.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleJoinGroup(groupId: String, displayName: String): Result<Unit> {
        val path = "groups/$groupId"
        return try {
            val uid = requireUserId()
            val groupRef = db.collection("groups").document(groupId)
            val memberRef = groupRef.collection("members").document(uid)
            val userMarkerRef = db.collection("users").document(uid).collection("joined_groups").document(groupId)

            val isMember = memberRef.get().await().exists()
            val batch = db.batch()
            if (isMember) {
                batch.delete(memberRef)
                batch.delete(userMarkerRef)
                batch.update(groupRef, "membersCount", FieldValue.increment(-1L))
            } else {
                batch.set(
                    memberRef,
                    mapOf(
                        "userId" to uid,
                        "groupId" to groupId,
                        "displayName" to displayName.trim().ifBlank { "Tepehan Üyesi" }.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userMarkerRef,
                    mapOf(
                        "userId" to uid,
                        "targetId" to groupId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(groupRef, "membersCount", FieldValue.increment(1L))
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

    fun observeGroupMessages(groupId: String): Flow<List<GroupMessage>> = flow {
        val uid = requireUserId()
        val path = "groups/$groupId/messages"
        emitAll(
            db.collection("groups").document(groupId).collection("messages")
                .whereEqualTo("visibility", "public")
                .whereEqualTo("groupId", groupId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(GroupMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    suspend fun sendGroupMessage(groupId: String, senderName: String, text: String): Result<Unit> {
        val path = "groups/$groupId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 800) {
                "Mesaj 1 ile 800 karakter arasında olmalıdır."
            }
            val msgRef = db.collection("groups").document(groupId).collection("messages").document()
            msgRef.set(
                mapOf(
                    "groupId" to groupId,
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "Tepehan Üyesi" }.take(60),
                    "text" to cleanText,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- EVENTS ---

    fun observeEvents(): Flow<List<CommunityEvent>> = flow {
        val uid = requireUserId()
        val path = "events"
        emitAll(
            db.collection(path)
                .whereEqualTo("visibility", "public")
                .snapshots()
                .map { snap ->
                    snap.toObjects(CommunityEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, uid, path)
                    throw error
                }
        )
    }

    fun observeAttendingEventIds(userId: String): Flow<Set<String>> = flow {
        val path = "users/$userId/attending_events"
        emitAll(
            db.collection("users").document(userId).collection("attending_events")
                .snapshots()
                .map { snap -> snap.documents.map { it.id }.toSet() }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun createEvent(
        title: String,
        description: String,
        locationName: String,
        dateLabel: String,
        category: String,
        organizerName: String
    ): Result<Unit> {
        var path = "events"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            val cleanDesc = description.trim().take(600)
            val cleanLoc = locationName.trim().take(100)
            val cleanDate = dateLabel.trim().take(60)
            val cleanCat = category.trim().ifBlank { "Kültür" }.take(40)
            val safeOrganizer = organizerName.trim().ifBlank { "Tepehan Üyesi" }.take(60)
            require(cleanTitle.length >= 2) { "Etkinlik başlığı en az 2 karakter olmalıdır." }
            require(cleanDesc.length >= 2) { "Açıklama en az 2 karakter olmalıdır." }
            require(cleanLoc.length >= 2) { "Konum en az 2 karakter olmalıdır." }
            require(cleanDate.length >= 2) { "Tarih bilgisi en az 2 karakter olmalıdır." }

            val eventRef = db.collection("events").document()
            path = eventRef.path
            val attendeeRef = eventRef.collection("attendees").document(uid)
            val userMarkerRef = db.collection("users").document(uid).collection("attending_events").document(eventRef.id)

            val batch = db.batch()
            batch.set(
                eventRef,
                mapOf(
                    "title" to cleanTitle,
                    "description" to cleanDesc,
                    "locationName" to cleanLoc,
                    "dateLabel" to cleanDate,
                    "category" to cleanCat,
                    "organizerId" to uid,
                    "organizerName" to safeOrganizer,
                    "attendeesCount" to 1L,
                    "visibility" to "public",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                attendeeRef,
                mapOf(
                    "userId" to uid,
                    "eventId" to eventRef.id,
                    "displayName" to safeOrganizer,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                userMarkerRef,
                mapOf(
                    "userId" to uid,
                    "targetId" to eventRef.id,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRsvpEvent(eventId: String, displayName: String): Result<Unit> {
        val path = "events/$eventId"
        return try {
            val uid = requireUserId()
            val eventRef = db.collection("events").document(eventId)
            val attendeeRef = eventRef.collection("attendees").document(uid)
            val userMarkerRef = db.collection("users").document(uid).collection("attending_events").document(eventId)

            val isAttending = attendeeRef.get().await().exists()
            val batch = db.batch()
            if (isAttending) {
                batch.delete(attendeeRef)
                batch.delete(userMarkerRef)
                batch.update(eventRef, "attendeesCount", FieldValue.increment(-1L))
            } else {
                batch.set(
                    attendeeRef,
                    mapOf(
                        "userId" to uid,
                        "eventId" to eventId,
                        "displayName" to displayName.trim().ifBlank { "Tepehan Üyesi" }.take(60),
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.set(
                    userMarkerRef,
                    mapOf(
                        "userId" to uid,
                        "targetId" to eventId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(eventRef, "attendeesCount", FieldValue.increment(1L))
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

    // --- DIRECT MESSAGING ---

    fun observeConversations(userId: String): Flow<List<Conversation>> = flow {
        val path = "conversations"
        emitAll(
            db.collection(path)
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    fun observeDirectMessages(conversationId: String, userId: String): Flow<List<DirectMessage>> = flow {
        val path = "conversations/$conversationId/messages"
        emitAll(
            db.collection("conversations").document(conversationId).collection("messages")
                .whereArrayContains("participantUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(DirectMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfActive(error, userId, path)
                    throw error
                }
        )
    }

    suspend fun getOrCreateConversation(
        myName: String,
        otherUserId: String,
        otherUserName: String
    ): Result<String> {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }
        val participants = listOf(uid, otherUserId).sorted()
        val conversationId = participants.joinToString("_").take(128)
        val path = "conversations/$conversationId"
        return try {
            val convRef = db.collection("conversations").document(conversationId)
            val snap = convRef.get().await()
            if (!snap.exists()) {
                convRef.set(
                    mapOf(
                        "participantUids" to participants,
                        "participantNames" to mapOf(
                            uid to myName.trim().ifBlank { "Tepehan Üyesi" }.take(60),
                            otherUserId to otherUserName.trim().ifBlank { "Tepehan Üyesi" }.take(60)
                        ),
                        "lastMessage" to "Sohbet başlatıldı",
                        "lastSenderId" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(conversationId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun sendDirectMessage(
        conversationId: String,
        participantUids: List<String>,
        participantNames: Map<String, String>,
        senderName: String,
        text: String
    ): Result<Unit> {
        val path = "conversations/$conversationId/messages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim()
            require(cleanText.isNotEmpty() && cleanText.length <= 800) {
                "Mesaj 1 ile 800 karakter arasında olmalıdır."
            }
            require(participantUids.size == 2 && uid in participantUids) {
                "Geçersiz sohbet katılımcıları."
            }
            val convRef = db.collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document()
            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "conversationId" to conversationId,
                    "senderId" to uid,
                    "senderName" to senderName.trim().ifBlank { "Tepehan Üyesi" }.take(60),
                    "text" to cleanText,
                    "participantUids" to participantUids,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                convRef,
                mapOf(
                    "lastMessage" to cleanText.take(300),
                    "lastSenderId" to uid,
                    "participantNames" to participantNames,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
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
