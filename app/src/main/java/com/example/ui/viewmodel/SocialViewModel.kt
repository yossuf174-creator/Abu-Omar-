package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AppNotification
import com.example.data.model.ChatConversation
import com.example.data.model.ChatMessage
import com.example.data.model.Comment
import com.example.data.model.Friend
import com.example.data.model.FriendRequest
import com.example.data.model.Post
import com.example.data.model.UserProfile
import com.example.data.model.UserSearchFilter
import com.example.data.repository.ChatRepository
import com.example.data.repository.FriendRepository
import com.example.data.repository.NotificationRepository
import com.example.data.repository.PostRepository
import com.example.data.util.FirestoreErrorHandler
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class FeedFilterMode {
    ALL,
    FRIENDS
}

sealed interface FeedUiState {
    data object Loading : FeedUiState
    data class Success(val posts: List<Post>) : FeedUiState
    data class Error(val message: String) : FeedUiState
}

data class UserProfileStats(
    val postsCount: Int = 0,
    val totalLikes: Int = 0,
    val friendsCount: Int = 0
)

@OptIn(ExperimentalCoroutinesApi::class)
class SocialViewModel(
    private val repository: PostRepository,
    private val friendRepository: FriendRepository? = null,
    private val notificationRepository: NotificationRepository? = null,
    private val chatRepository: ChatRepository? = null
) : ViewModel() {

    private val currentUserId: String?
        get() = repository.currentUserId

    private val _uiErrorMessage = MutableStateFlow<String?>(null)
    val uiErrorMessage: StateFlow<String?> = _uiErrorMessage.asStateFlow()

    fun clearUiError() {
        _uiErrorMessage.value = null
    }

    private fun reportError(tag: String, e: Throwable, fallback: String) {
        Log.e(tag, fallback, e)
        _uiErrorMessage.value = FirestoreErrorHandler.toArabicErrorMessage(e, fallback)
    }

    private val _feedFilterMode = MutableStateFlow(FeedFilterMode.ALL)
    val feedFilterMode: StateFlow<FeedFilterMode> = _feedFilterMode.asStateFlow()

    private val _selectedHashtag = MutableStateFlow<String?>(null)
    val selectedHashtag: StateFlow<String?> = _selectedHashtag.asStateFlow()

    private val _isPublishing = MutableStateFlow(false)
    val isPublishing: StateFlow<Boolean> = _isPublishing.asStateFlow()

    private val _commentsState = MutableStateFlow<Map<String, List<Comment>>>(emptyMap())
    val commentsState: StateFlow<Map<String, List<Comment>>> = _commentsState.asStateFlow()

    private val _observedCommentPosts = mutableSetOf<String>()

    // Friends observation
    val friendsList: StateFlow<List<Friend>> = if (friendRepository != null && currentUserId != null) {
        friendRepository.observeFriends(currentUserId!!)
            .catch { reportError("SocialViewModel", it, "تعذر تحميل قائمة الأصدقاء"); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    // Incoming friend requests observation
    val incomingRequests: StateFlow<List<FriendRequest>> = if (friendRepository != null && currentUserId != null) {
        friendRepository.observeIncomingRequests(currentUserId!!)
            .catch { reportError("SocialViewModel", it, "تعذر تحميل طلبات الصداقة الواردة"); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    // Sent friend requests observation
    val sentRequests: StateFlow<List<FriendRequest>> = if (friendRepository != null && currentUserId != null) {
        friendRepository.observeSentRequests(currentUserId!!)
            .catch { Log.e("SocialViewModel", "Error loading sent requests", it); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    // Community members discovery
    val communityUsers: StateFlow<List<UserProfile>> = if (friendRepository != null && currentUserId != null) {
        friendRepository.observeCommunityUsers(currentUserId!!)
            .catch { reportError("SocialViewModel", it, "تعذر تحميل قائمة أعضاء المجتمع"); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    // Current user profile observation
    val currentUserProfile: StateFlow<UserProfile?> = if (friendRepository != null && currentUserId != null) {
        friendRepository.observeCurrentUserProfile(currentUserId!!)
            .catch { Log.e("SocialViewModel", "Error loading current user profile", it); emit(null) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)
    } else {
        MutableStateFlow(null)
    }

    private val _isUpdatingProfile = MutableStateFlow(false)
    val isUpdatingProfile: StateFlow<Boolean> = _isUpdatingProfile.asStateFlow()

    // User search state by name or email
    private val _userSearchQuery = MutableStateFlow("")
    val userSearchQuery: StateFlow<String> = _userSearchQuery.asStateFlow()

    private val _userSearchFilter = MutableStateFlow(UserSearchFilter.ALL)
    val userSearchFilter: StateFlow<UserSearchFilter> = _userSearchFilter.asStateFlow()

    val searchedCommunityUsers: StateFlow<List<UserProfile>> = combine(
        communityUsers,
        _userSearchQuery,
        _userSearchFilter
    ) { users, query, filter ->
        if (query.isBlank()) {
            users
        } else {
            users.filter { it.matchesQuery(query, filter) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    fun setUserSearchQuery(query: String) {
        _userSearchQuery.value = query
    }

    fun setUserSearchFilter(filter: UserSearchFilter) {
        _userSearchFilter.value = filter
    }

    fun clearUserSearch() {
        _userSearchQuery.value = ""
    }

    // All posts flow
    private val rawPostsFlow = repository.getPostsFlow()

    val feedState: StateFlow<FeedUiState> = combine(
        rawPostsFlow,
        _selectedHashtag
    ) { allPosts, tagFilter ->
        val filtered = if (tagFilter.isNullOrBlank()) {
            allPosts
        } else {
            allPosts.filter { post ->
                post.hashtags.any { it.equals(tagFilter, ignoreCase = true) } ||
                        post.content.contains("#$tagFilter", ignoreCase = true)
            }
        }
        FeedUiState.Success(filtered) as FeedUiState
    }
        .catch { error ->
            Log.e("SocialViewModel", "Error loading posts", error)
            emit(FeedUiState.Error(FirestoreErrorHandler.toArabicErrorMessage(error, "فشل في تحميل المنشورات")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = FeedUiState.Loading
        )

    val friendsFeedState: StateFlow<FeedUiState> = combine(
        rawPostsFlow,
        friendsList,
        _selectedHashtag
    ) { allPosts, friends, tagFilter ->
        val friendUids = friends.map { it.friendId }.toSet()
        val myUid = currentUserId

        val friendsPosts = allPosts.filter { post ->
            friendUids.contains(post.userId) || (myUid != null && post.userId == myUid)
        }

        val filtered = if (tagFilter.isNullOrBlank()) {
            friendsPosts
        } else {
            friendsPosts.filter { post ->
                post.hashtags.any { it.equals(tagFilter, ignoreCase = true) } ||
                        post.content.contains("#$tagFilter", ignoreCase = true)
            }
        }
        FeedUiState.Success(filtered) as FeedUiState
    }
        .catch { error ->
            Log.e("SocialViewModel", "Error loading friends posts", error)
            emit(FeedUiState.Error(FirestoreErrorHandler.toArabicErrorMessage(error, "فشل في تحميل منشورات الأصدقاء")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = FeedUiState.Loading
        )

    val userSharedPostsState: StateFlow<FeedUiState> = combine(
        rawPostsFlow,
        _selectedHashtag
    ) { allPosts, tagFilter ->
        val myUid = currentUserId
        val myPosts = if (myUid != null) {
            allPosts.filter { it.userId == myUid }
        } else {
            emptyList()
        }
        val filtered = if (tagFilter.isNullOrBlank()) {
            myPosts
        } else {
            myPosts.filter { post ->
                post.hashtags.any { it.equals(tagFilter, ignoreCase = true) } ||
                        post.content.contains("#$tagFilter", ignoreCase = true)
            }
        }
        FeedUiState.Success(filtered) as FeedUiState
    }
        .catch { error ->
            Log.e("SocialViewModel", "Error loading user shared posts", error)
            emit(FeedUiState.Error(FirestoreErrorHandler.toArabicErrorMessage(error, "فشل في تحميل منشوراتك")))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = FeedUiState.Loading
        )

    val profileStats: StateFlow<UserProfileStats> = combine(
        rawPostsFlow,
        friendsList
    ) { allPosts, friends ->
        val myUid = currentUserId
        val myPosts = if (myUid != null) allPosts.filter { it.userId == myUid } else emptyList()
        UserProfileStats(
            postsCount = myPosts.size,
            totalLikes = myPosts.sumOf { it.likesCount },
            friendsCount = friends.size
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UserProfileStats()
    )

    // -----------------------------------------------------------------------
    // Direct Chat & Message History State
    // -----------------------------------------------------------------------
    val conversations: StateFlow<List<ChatConversation>> = if (chatRepository != null && currentUserId != null) {
        chatRepository.observeConversations(currentUserId!!)
            .catch { reportError("SocialViewModel", it, "تعذر تحميل المحادثات"); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val unreadMessagesCount: StateFlow<Int> = conversations
        .map { list ->
            val uid = currentUserId ?: return@map 0
            list.sumOf { it.unreadCountFor(uid) }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    private val _activeConversationId = MutableStateFlow<String?>(null)
    val activeConversationId: StateFlow<String?> = _activeConversationId.asStateFlow()

    private val _pendingChatRecipient = MutableStateFlow<Triple<String, String, String>?>(null)

    val activeConversation: StateFlow<ChatConversation?> = combine(
        conversations,
        _activeConversationId,
        _pendingChatRecipient
    ) { list, activeId, pendingRecipient ->
        if (activeId == null) return@combine null
        list.firstOrNull { it.id == activeId } ?: pendingRecipient?.let { (otherUid, otherName, otherAvatar) ->
            val myUid = currentUserId ?: ""
            ChatConversation(
                id = activeId,
                participantIds = listOf(myUid, otherUid).sorted(),
                participantNames = mapOf(
                    myUid to repository.currentUserName,
                    otherUid to otherName
                ),
                participantAvatars = mapOf(
                    myUid to repository.currentUserPhotoUrl,
                    otherUid to otherAvatar
                )
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeMessages: StateFlow<List<ChatMessage>> = _activeConversationId
        .flatMapLatest { convId ->
            if (convId.isNullOrBlank() || chatRepository == null) {
                flowOf(emptyList())
            } else {
                chatRepository.observeMessages(convId)
                    .catch { reportError("SocialViewModel", it, "تعذر تحميل سجل الرسائل"); emit(emptyList()) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _isSendingMessage = MutableStateFlow(false)
    val isSendingMessage: StateFlow<Boolean> = _isSendingMessage.asStateFlow()

    fun selectConversation(conversationId: String) {
        _pendingChatRecipient.value = null
        _activeConversationId.value = conversationId
    }

    fun closeConversation() {
        _activeConversationId.value = null
        _pendingChatRecipient.value = null
    }

    fun openConversationWith(
        otherUserId: String,
        otherUserName: String,
        otherUserAvatar: String,
        onReady: (String) -> Unit = {}
    ) {
        val myUid = currentUserId ?: return
        if (otherUserId.isBlank() || otherUserId == myUid) return

        val deterministicId = ChatConversation.buildConversationId(myUid, otherUserId)
        val alreadyExistsLocally = conversations.value.any { it.id == deterministicId }
        _pendingChatRecipient.value = Triple(otherUserId, otherUserName.ifBlank { "مستخدم" }, otherUserAvatar)
        if (alreadyExistsLocally) {
            _activeConversationId.value = deterministicId
        }

        viewModelScope.launch {
            try {
                val createdId = chatRepository?.getOrCreateConversation(
                    otherUserId = otherUserId,
                    otherUserName = otherUserName,
                    otherUserAvatar = otherUserAvatar
                ) ?: deterministicId
                _activeConversationId.value = createdId
                onReady(createdId)
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر فتح المحادثة")
            }
        }
    }

    fun sendChatMessage(content: String, onSuccess: () -> Unit = {}) {
        val conv = activeConversation.value ?: return
        val convId = conv.id
        val myUid = currentUserId ?: return
        val recipientId = conv.otherParticipantId(myUid)
        if (recipientId.isBlank() || recipientId == myUid) return
        val recipientName = conv.otherParticipantName(myUid)
        val recipientAvatar = conv.otherParticipantAvatar(myUid)

        viewModelScope.launch {
            _isSendingMessage.value = true
            try {
                chatRepository?.sendMessage(
                    conversationId = convId,
                    recipientId = recipientId,
                    recipientName = recipientName,
                    recipientAvatar = recipientAvatar,
                    content = content
                )
                onSuccess()
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "فشل إرسال الرسالة")
            } finally {
                _isSendingMessage.value = false
            }
        }
    }

    fun markActiveConversationRead() {
        val convId = _activeConversationId.value ?: return
        val myUid = currentUserId ?: return
        val messages = activeMessages.value
        val convUnread = activeConversation.value?.unreadCountFor(myUid) ?: 0
        val hasUnreadIncoming = messages.any { !it.isRead && it.senderId != myUid }
        if (convUnread == 0 && !hasUnreadIncoming) return

        viewModelScope.launch {
            try {
                chatRepository?.markConversationAsRead(convId, messages)
            } catch (e: Exception) {
                Log.w("SocialViewModel", "Unable to mark conversation read: ${e.message}")
            }
        }
    }

    // -----------------------------------------------------------------------
    // Posts, Likes, Comments, Friends, Profile, Notifications
    // -----------------------------------------------------------------------
    fun deletePost(postId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                repository.deletePost(postId)
                onDone()
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر حذف المنشور")
            }
        }
    }

    companion object {
        fun filterUserPosts(posts: List<Post>, userId: String?): List<Post> {
            if (userId.isNullOrBlank()) return emptyList()
            return posts.filter { it.userId == userId }
        }

        fun calculateStats(posts: List<Post>, userId: String?, friendsCount: Int): UserProfileStats {
            val userPosts = filterUserPosts(posts, userId)
            return UserProfileStats(
                postsCount = userPosts.size,
                totalLikes = userPosts.sumOf { it.likesCount },
                friendsCount = friendsCount
            )
        }
    }

    fun setFeedFilterMode(mode: FeedFilterMode) {
        _feedFilterMode.value = mode
    }

    fun filterByHashtag(tag: String) {
        _selectedHashtag.value = tag
    }

    fun clearHashtagFilter() {
        _selectedHashtag.value = null
    }

    fun toggleLike(post: Post) {
        viewModelScope.launch {
            try {
                repository.toggleLike(
                    postId = post.id,
                    currentLikesCount = post.likesCount,
                    isCurrentlyLiked = post.isLikedByCurrentUser
                )
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر تحديث الإعجاب")
            }
        }
    }

    fun createPost(
        content: String,
        imageUri: String?,
        hashtags: List<String>,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isPublishing.value = true
            try {
                repository.createPost(
                    content = content,
                    imageUri = imageUri,
                    hashtags = hashtags
                )
                onSuccess()
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر نشر المنشور")
            } finally {
                _isPublishing.value = false
            }
        }
    }

    fun observeCommentsForPost(postId: String) {
        if (_observedCommentPosts.contains(postId)) return
        _observedCommentPosts.add(postId)

        viewModelScope.launch {
            repository.observeComments(postId)
                .catch { Log.e("SocialViewModel", "Error observing comments for $postId", it) }
                .collect { list ->
                    val currentMap = _commentsState.value.toMutableMap()
                    currentMap[postId] = list
                    _commentsState.value = currentMap
                }
        }
    }

    fun addComment(
        post: Post,
        content: String,
        replyToCommentId: String = "",
        replyToAuthorName: String = ""
    ) {
        viewModelScope.launch {
            try {
                repository.addComment(
                    postId = post.id,
                    content = content,
                    replyToCommentId = replyToCommentId,
                    replyToAuthorName = replyToAuthorName
                )
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر إضافة التعليق")
            }
        }
    }

    fun sendFriendRequest(targetUserId: String, targetUserName: String, targetUserAvatar: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                friendRepository?.sendFriendRequest(targetUserId, targetUserName, targetUserAvatar)
                onDone()
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر إرسال طلب الصداقة")
            }
        }
    }

    fun acceptFriendRequest(request: FriendRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                friendRepository?.acceptFriendRequest(request)
                onDone()
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر قبول طلب الصداقة")
            }
        }
    }

    fun rejectFriendRequest(request: FriendRequest, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                friendRepository?.rejectFriendRequest(request)
                onDone()
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر رفض طلب الصداقة")
            }
        }
    }

    fun removeFriend(friendId: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            try {
                friendRepository?.removeFriend(friendId)
                onDone()
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر إلغاء الصداقة")
            }
        }
    }

    val notifications: StateFlow<List<AppNotification>> = if (notificationRepository != null && currentUserId != null) {
        notificationRepository.observeNotifications(currentUserId!!)
            .catch { Log.e("SocialViewModel", "Error loading notifications", it); emit(emptyList()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    } else {
        MutableStateFlow(emptyList())
    }

    val unreadNotificationsCount: StateFlow<Int> = notifications
        .map { list -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    fun syncUserProfile(user: FirebaseUser) {
        viewModelScope.launch {
            try {
                friendRepository?.saveUserProfile(user)
                notificationRepository?.syncFcmToken()
            } catch (e: Exception) {
                Log.e("SocialViewModel", "Error syncing user profile", e)
            }
        }
    }

    fun markNotificationAsRead(notificationId: String) {
        viewModelScope.launch {
            try {
                notificationRepository?.markAsRead(notificationId)
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر تحديث الإشعار")
            }
        }
    }

    fun markAllNotificationsAsRead() {
        val unreadIds = notifications.value.filter { !it.isRead }.map { it.id }
        if (unreadIds.isEmpty()) return
        viewModelScope.launch {
            try {
                notificationRepository?.markAllAsRead(unreadIds)
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر تحديد الإشعارات كمقروءة")
            }
        }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            try {
                notificationRepository?.deleteNotification(notificationId)
            } catch (e: Exception) {
                reportError("SocialViewModel", e, "تعذر حذف الإشعار")
            }
        }
    }

    fun updateUserProfile(
        displayName: String,
        avatarUrl: String,
        bio: String,
        coverUrl: String = "",
        onSuccess: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            _isUpdatingProfile.value = true
            try {
                friendRepository?.updateUserProfile(
                    displayName = displayName,
                    avatarUrl = avatarUrl,
                    bio = bio,
                    coverUrl = coverUrl
                )
                onSuccess()
            } catch (e: Exception) {
                val msg = FirestoreErrorHandler.toArabicErrorMessage(e, "فشل في تحديث الملف الشخصي")
                Log.e("SocialViewModel", "Error updating user profile", e)
                onError(msg)
            } finally {
                _isUpdatingProfile.value = false
            }
        }
    }
}
