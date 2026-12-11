package com.example.ui.viewmodel

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.unwrapFirestoreError
import com.example.data.model.CommunityEvent
import com.example.data.model.CommunityGroup
import com.example.data.model.Conversation
import com.example.data.model.DirectMessage
import com.example.data.model.GroupMessage
import com.example.data.model.Post
import com.example.data.model.PostComment
import com.example.data.model.PublicProfile
import com.example.data.model.UiState
import com.example.data.repository.CommunityRepository
import com.example.data.repository.SocialRepository
import com.example.data.util.PhotoUtils
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class TepehanViewModel(
    private val socialRepo: SocialRepository,
    private val communityRepo: CommunityRepository,
    val currentUserId: String,
    initialDisplayName: String,
    initialEmail: String?,
    initialPhotoUrl: String?
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _selectedPostIdForComments = MutableStateFlow<String?>(null)
    val selectedPostIdForComments: StateFlow<String?> = _selectedPostIdForComments.asStateFlow()

    private val _selectedGroupId = MutableStateFlow<String?>(null)
    val selectedGroupId: StateFlow<String?> = _selectedGroupId.asStateFlow()

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    init {
        viewModelScope.launch {
            socialRepo.ensureUserProfiles(
                displayName = initialDisplayName,
                email = initialEmail,
                photoUrl = initialPhotoUrl
            )
        }
    }

    val postsState: StateFlow<UiState<List<Post>>> = socialRepo.observePosts()
        .map<List<Post>, UiState<List<Post>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing posts", root)
            emit(UiState.Error(root.message ?: "Gönderiler yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val likedPostIds: StateFlow<Set<String>> = socialRepo.observeLikedPostIds(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val profilesState: StateFlow<UiState<List<PublicProfile>>> = socialRepo.observePublicProfiles()
        .map<List<PublicProfile>, UiState<List<PublicProfile>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing profiles", root)
            emit(UiState.Error(root.message ?: "Üyeler yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val groupsState: StateFlow<UiState<List<CommunityGroup>>> = communityRepo.observeGroups()
        .map<List<CommunityGroup>, UiState<List<CommunityGroup>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing groups", root)
            emit(UiState.Error(root.message ?: "Gruplar yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val joinedGroupIds: StateFlow<Set<String>> = communityRepo.observeJoinedGroupIds(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val eventsState: StateFlow<UiState<List<CommunityEvent>>> = communityRepo.observeEvents()
        .map<List<CommunityEvent>, UiState<List<CommunityEvent>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing events", root)
            emit(UiState.Error(root.message ?: "Etkinlikler yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val attendingEventIds: StateFlow<Set<String>> = communityRepo.observeAttendingEventIds(currentUserId)
        .catch { error ->
            unwrapFirestoreError(error)
            emit(emptySet())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val conversationsState: StateFlow<UiState<List<Conversation>>> = communityRepo.observeConversations(currentUserId)
        .map<List<Conversation>, UiState<List<Conversation>>> { UiState.Success(it) }
        .catch { error ->
            val root = unwrapFirestoreError(error)
            Log.w(TAG, "Error observing conversations", root)
            emit(UiState.Error(root.message ?: "Mesajlar yüklenemedi."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val commentsState: StateFlow<UiState<List<PostComment>>> = _selectedPostIdForComments
        .flatMapLatest { postId ->
            if (postId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                socialRepo.observeComments(postId)
                    .map<List<PostComment>, UiState<List<PostComment>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapFirestoreError(error)
                        emit(UiState.Error(root.message ?: "Yorumlar yüklenemedi."))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val groupMessagesState: StateFlow<UiState<List<GroupMessage>>> = _selectedGroupId
        .flatMapLatest { groupId ->
            if (groupId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                communityRepo.observeGroupMessages(groupId)
                    .map<List<GroupMessage>, UiState<List<GroupMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapFirestoreError(error)
                        emit(UiState.Error(root.message ?: "Grup mesajları yüklenemedi."))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    val directMessagesState: StateFlow<UiState<List<DirectMessage>>> = _selectedConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank()) {
                flowOf(UiState.Success(emptyList()))
            } else {
                communityRepo.observeDirectMessages(convId, currentUserId)
                    .map<List<DirectMessage>, UiState<List<DirectMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val root = unwrapFirestoreError(error)
                        emit(UiState.Error(root.message ?: "Sohbet mesajları yüklenemedi."))
                    }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Success(emptyList()))

    fun currentUserProfile(fallbackName: String, fallbackPhoto: String?): PublicProfile {
        val list = (profilesState.value as? UiState.Success)?.data.orEmpty()
        return list.firstOrNull { it.userId == currentUserId }
            ?: PublicProfile(
                userId = currentUserId,
                displayName = fallbackName.ifBlank { "Tepehan Üyesi" },
                bio = "TEPEHAN medya topluluk üyesi",
                hometown = "Tepehan",
                photoUrl = fallbackPhoto.orEmpty()
            )
    }

    fun openComments(postId: String?) {
        _selectedPostIdForComments.value = postId
    }

    fun selectGroup(groupId: String?) {
        _selectedGroupId.value = groupId
    }

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
    }

    fun updateProfile(displayName: String, bio: String, hometown: String) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = socialRepo.updatePublicProfile(displayName, bio, hometown)
            _isSubmitting.value = false
            if (res.isSuccess) _toastEvents.tryEmit("Profil güncellendi.")
            else _toastEvents.tryEmit(res.exceptionOrNull()?.message ?: "Profil güncellenemedi.")
        }
    }

    fun createPost(
        context: Context,
        authorName: String,
        authorPhotoUrl: String?,
        content: String,
        category: String,
        locationTag: String?,
        photoUri: Uri?,
        groupId: String? = null,
        groupName: String? = null,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val encodedPhoto = if (photoUri != null) {
                PhotoUtils.encodeUriToBase64(context, photoUri)
            } else {
                null
            }
            if (photoUri != null && encodedPhoto == null) {
                _isSubmitting.value = false
                _toastEvents.tryEmit("Fotoğraf işlenemedi, lütfen daha küçük bir görsel seçin.")
                return@launch
            }
            val effectiveCategory = if (encodedPhoto != null && category == "genel") "foto" else category
            val res = socialRepo.createPost(
                authorName = authorName,
                authorPhotoUrl = authorPhotoUrl,
                content = content,
                category = effectiveCategory,
                locationTag = locationTag,
                photoBase64 = encodedPhoto,
                groupId = groupId,
                groupName = groupName
            )
            _isSubmitting.value = false
            if (res.isSuccess) {
                _toastEvents.tryEmit("Paylaşım yayınlandı!")
                onSuccess()
            } else {
                _toastEvents.tryEmit(res.exceptionOrNull()?.message ?: "Paylaşım gönderilemedi.")
            }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            val res = socialRepo.deletePost(postId)
            if (res.isSuccess) _toastEvents.tryEmit("Paylaşım silindi.")
            else _toastEvents.tryEmit("Paylaşım silinemedi.")
        }
    }

    fun toggleLike(postId: String) {
        viewModelScope.launch {
            val res = socialRepo.toggleLike(postId)
            if (res.isFailure) {
                _toastEvents.tryEmit("Beğeni güncellenemedi.")
            }
        }
    }

    fun addComment(postId: String, authorName: String, text: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = socialRepo.addComment(postId, authorName, text)
            _isSubmitting.value = false
            if (res.isSuccess) onSuccess()
            else _toastEvents.tryEmit(res.exceptionOrNull()?.message ?: "Yorum gönderilemedi.")
        }
    }

    fun createGroup(name: String, description: String, category: String, creatorName: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = communityRepo.createGroup(name, description, category, creatorName)
            _isSubmitting.value = false
            if (res.isSuccess) {
                _toastEvents.tryEmit("Grup kuruldu!")
                onSuccess()
            } else {
                _toastEvents.tryEmit(res.exceptionOrNull()?.message ?: "Grup oluşturulamadı.")
            }
        }
    }

    fun toggleJoinGroup(groupId: String, displayName: String) {
        viewModelScope.launch {
            val res = communityRepo.toggleJoinGroup(groupId, displayName)
            if (res.isFailure) _toastEvents.tryEmit("Grup üyeliği güncellenemedi.")
        }
    }

    fun sendGroupMessage(groupId: String, senderName: String, text: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            val res = communityRepo.sendGroupMessage(groupId, senderName, text)
            if (res.isSuccess) onSuccess()
            else _toastEvents.tryEmit(res.exceptionOrNull()?.message ?: "Mesaj gönderilemedi (önce gruba katılın).")
        }
    }

    fun createEvent(
        title: String,
        description: String,
        locationName: String,
        dateLabel: String,
        category: String,
        organizerName: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = communityRepo.createEvent(title, description, locationName, dateLabel, category, organizerName)
            _isSubmitting.value = false
            if (res.isSuccess) {
                _toastEvents.tryEmit("Etkinlik oluşturuldu!")
                onSuccess()
            } else {
                _toastEvents.tryEmit(res.exceptionOrNull()?.message ?: "Etkinlik oluşturulamadı.")
            }
        }
    }

    fun toggleRsvpEvent(eventId: String, displayName: String) {
        viewModelScope.launch {
            val res = communityRepo.toggleRsvpEvent(eventId, displayName)
            if (res.isFailure) _toastEvents.tryEmit("Katılım durumu güncellenemedi.")
        }
    }

    fun startConversation(myName: String, otherUser: PublicProfile, onReady: (String) -> Unit) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = communityRepo.getOrCreateConversation(myName, otherUser.userId, otherUser.displayName)
            _isSubmitting.value = false
            res.onSuccess { convId ->
                _selectedConversationId.value = convId
                onReady(convId)
            }.onFailure {
                _toastEvents.tryEmit("Sohbet başlatılamadı.")
            }
        }
    }

    fun sendDirectMessage(
        conversation: Conversation,
        senderName: String,
        text: String,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            val res = communityRepo.sendDirectMessage(
                conversationId = conversation.id,
                participantUids = conversation.participantUids,
                participantNames = conversation.participantNames,
                senderName = senderName,
                text = text
            )
            if (res.isSuccess) onSuccess()
            else _toastEvents.tryEmit(res.exceptionOrNull()?.message ?: "Mesaj gönderilemedi.")
        }
    }

    private companion object {
        const val TAG = "TepehanVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
