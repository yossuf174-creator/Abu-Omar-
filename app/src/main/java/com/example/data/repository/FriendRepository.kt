package com.example.data.repository

import android.net.Uri
import com.example.data.model.Friend
import com.example.data.model.FriendRequest
import com.example.data.model.FriendRequestStatus
import com.example.data.model.UserProfile
import com.example.data.model.UserSearchFilter
import com.example.data.util.FirestoreErrorHandler
import com.example.data.util.OperationType
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await

class FriendRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val notificationRepository: NotificationRepository? = null
) {
    fun requireUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("User is not authenticated")
    }

    val currentUserName: String
        get() = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "مستخدم"

    val currentUserAvatarUrl: String
        get() = auth.currentUser?.photoUrl?.toString() ?: ""

    suspend fun saveUserProfile(user: FirebaseUser) {
        val path = "users/${user.uid}"
        val userRef = db.collection("users").document(user.uid)
        try {
            val snapshot = userRef.get().await()
            if (!snapshot.exists()) {
                val data = hashMapOf(
                    "userId" to user.uid,
                    "displayName" to (user.displayName?.takeIf { it.isNotBlank() } ?: "مستخدم"),
                    "email" to (user.email ?: ""),
                    "avatarUrl" to (user.photoUrl?.toString() ?: ""),
                    "coverUrl" to "",
                    "bio" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                userRef.set(data, SetOptions.merge()).await()
            } else {
                val updates = mutableMapOf<String, Any>()
                val existingEmail = snapshot.getString("email")
                if (existingEmail.isNullOrBlank() && !user.email.isNullOrBlank()) {
                    updates["email"] = user.email!!
                }
                if (updates.isNotEmpty()) {
                    updates["updatedAt"] = FieldValue.serverTimestamp()
                    userRef.update(updates).await()
                }
            }
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth)
            throw e
        }
    }

    suspend fun updateUserProfile(displayName: String, avatarUrl: String, bio: String, coverUrl: String = "") {
        val currentUid = requireUserId()
        val trimmedName = displayName.trim()
        require(trimmedName.isNotEmpty()) { "يرجى إدخال الاسم المعروض" }
        val trimmedAvatar = avatarUrl.trim()
        val trimmedCover = coverUrl.trim()
        val trimmedBio = bio.trim()

        val path = "users/$currentUid"
        val userRef = db.collection("users").document(currentUid)
        try {
            val snapshot = userRef.get().await()
            val data = hashMapOf<String, Any>(
                "userId" to currentUid,
                "displayName" to trimmedName.take(100),
                "avatarUrl" to trimmedAvatar,
                "coverUrl" to trimmedCover,
                "bio" to trimmedBio.take(1000),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!snapshot.exists()) {
                data["createdAt"] = FieldValue.serverTimestamp()
                auth.currentUser?.email?.let { if (it.isNotBlank()) data["email"] = it }
                userRef.set(data, SetOptions.merge()).await()
            } else {
                userRef.set(data, SetOptions.merge()).await()
            }
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth)
            throw e
        }

        auth.currentUser?.let { firebaseUser ->
            try {
                val requestBuilder = UserProfileChangeRequest.Builder()
                    .setDisplayName(trimmedName)
                if (trimmedAvatar.isNotEmpty() && !trimmedAvatar.startsWith("data:") && trimmedAvatar.length <= 1500) {
                    requestBuilder.setPhotoUri(Uri.parse(trimmedAvatar))
                } else if (trimmedAvatar.isEmpty()) {
                    requestBuilder.setPhotoUri(null)
                }
                firebaseUser.updateProfile(requestBuilder.build()).await()
            } catch (_: Exception) {
                // Keep Firestore profile authoritative
            }
        }
    }

    fun observeCurrentUserProfile(userId: String): Flow<UserProfile?> = callbackFlow {
        val path = "users/$userId"
        val registration = db.collection("users").document(userId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.GET, path, auth)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val data = snapshot.data ?: return@addSnapshotListener
                    val profile = UserProfile(
                        userId = snapshot.id,
                        displayName = data["displayName"] as? String ?: (auth.currentUser?.displayName ?: "مستخدم"),
                        email = data["email"] as? String ?: (auth.currentUser?.email ?: ""),
                        avatarUrl = data["avatarUrl"] as? String ?: (auth.currentUser?.photoUrl?.toString() ?: ""),
                        coverUrl = data["coverUrl"] as? String ?: "",
                        bio = data["bio"] as? String ?: "",
                        createdAt = (data["createdAt"] as? Timestamp)?.toDate(),
                        updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()
                    )
                    trySend(profile)
                } else {
                    trySend(
                        UserProfile(
                            userId = userId,
                            displayName = auth.currentUser?.displayName ?: "مستخدم",
                            email = auth.currentUser?.email ?: "",
                            avatarUrl = auth.currentUser?.photoUrl?.toString() ?: "",
                            coverUrl = "",
                            bio = ""
                        )
                    )
                }
            }
        awaitClose { registration.remove() }
    }

    fun observeFriends(userId: String): Flow<List<Friend>> = callbackFlow {
        val path = "users/$userId/friends"
        val registration = db.collection("users").document(userId)
            .collection("friends")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                    close(error)
                    return@addSnapshotListener
                }
                val friends = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    Friend(
                        friendId = doc.id,
                        displayName = data["displayName"] as? String ?: "",
                        avatarUrl = data["avatarUrl"] as? String ?: "",
                        email = data["email"] as? String ?: "",
                        since = (data["since"] as? Timestamp)?.toDate()
                    )
                } ?: emptyList()
                trySend(friends)
            }
        awaitClose { registration.remove() }
    }

    fun observeIncomingRequests(userId: String): Flow<List<FriendRequest>> = callbackFlow {
        val path = "friend_requests"
        val query = db.collection("friend_requests")
            .whereEqualTo("receiverId", userId)
            .whereEqualTo("status", FriendRequestStatus.PENDING.name)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                close(error)
                return@addSnapshotListener
            }
            val requests = snapshot?.documents?.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val statusStr = data["status"] as? String ?: "PENDING"
                val status = try {
                    FriendRequestStatus.valueOf(statusStr)
                } catch (_: Exception) {
                    FriendRequestStatus.PENDING
                }
                FriendRequest(
                    id = doc.id,
                    senderId = data["senderId"] as? String ?: "",
                    senderName = data["senderName"] as? String ?: "",
                    senderAvatarUrl = data["senderAvatarUrl"] as? String ?: "",
                    receiverId = data["receiverId"] as? String ?: "",
                    receiverName = data["receiverName"] as? String ?: "",
                    receiverAvatarUrl = data["receiverAvatarUrl"] as? String ?: "",
                    status = status,
                    createdAt = (data["createdAt"] as? Timestamp)?.toDate(),
                    updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()
                )
            } ?: emptyList()
            trySend(requests)
        }
        awaitClose { registration.remove() }
    }

    fun observeSentRequests(userId: String): Flow<List<FriendRequest>> = callbackFlow {
        val path = "friend_requests"
        val query = db.collection("friend_requests")
            .whereEqualTo("senderId", userId)

        val registration = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                close(error)
                return@addSnapshotListener
            }
            val requests = snapshot?.documents?.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val statusStr = data["status"] as? String ?: "PENDING"
                val status = try {
                    FriendRequestStatus.valueOf(statusStr)
                } catch (_: Exception) {
                    FriendRequestStatus.PENDING
                }
                FriendRequest(
                    id = doc.id,
                    senderId = data["senderId"] as? String ?: "",
                    senderName = data["senderName"] as? String ?: "",
                    senderAvatarUrl = data["senderAvatarUrl"] as? String ?: "",
                    receiverId = data["receiverId"] as? String ?: "",
                    receiverName = data["receiverName"] as? String ?: "",
                    receiverAvatarUrl = data["receiverAvatarUrl"] as? String ?: "",
                    status = status,
                    createdAt = (data["createdAt"] as? Timestamp)?.toDate(),
                    updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()
                )
            } ?: emptyList()
            trySend(requests)
        }
        awaitClose { registration.remove() }
    }

    suspend fun sendFriendRequest(targetUserId: String, targetUserName: String, targetUserAvatar: String): String {
        val currentUid = requireUserId()
        if (currentUid == targetUserId) {
            throw IllegalArgumentException("لا يمكنك إرسال طلب صداقة لنفسك")
        }

        val docRef = db.collection("friend_requests").document()
        val path = "friend_requests/${docRef.id}"
        val data = hashMapOf(
            "id" to docRef.id,
            "senderId" to currentUid,
            "senderName" to currentUserName.take(100),
            "senderAvatarUrl" to currentUserAvatarUrl,
            "receiverId" to targetUserId,
            "receiverName" to targetUserName.take(100).ifBlank { "مستخدم" },
            "receiverAvatarUrl" to targetUserAvatar,
            "status" to FriendRequestStatus.PENDING.name,
            "createdAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(data).await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
            throw e
        }

        try {
            notificationRepository?.sendFriendRequestNotification(
                recipientId = targetUserId,
                requestId = docRef.id
            )
        } catch (_: Exception) {
            // Non-fatal
        }

        return docRef.id
    }

    suspend fun acceptFriendRequest(request: FriendRequest) {
        requireUserId()
        val path = "friend_requests/${request.id}"
        try {
            val batch = db.batch()

            val reqRef = db.collection("friend_requests").document(request.id)
            batch.update(
                reqRef,
                mapOf(
                    "status" to FriendRequestStatus.ACCEPTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val receiverFriendRef = db.collection("users").document(request.receiverId)
                .collection("friends").document(request.senderId)
            val receiverFriendData = hashMapOf(
                "friendId" to request.senderId,
                "displayName" to request.senderName.ifBlank { "مستخدم" },
                "avatarUrl" to request.senderAvatarUrl,
                "since" to FieldValue.serverTimestamp()
            )
            batch.set(receiverFriendRef, receiverFriendData)

            val senderFriendRef = db.collection("users").document(request.senderId)
                .collection("friends").document(request.receiverId)
            val senderFriendData = hashMapOf(
                "friendId" to request.receiverId,
                "displayName" to request.receiverName.ifBlank { "مستخدم" },
                "avatarUrl" to request.receiverAvatarUrl,
                "since" to FieldValue.serverTimestamp()
            )
            batch.set(senderFriendRef, senderFriendData)

            batch.commit().await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.WRITE, path, auth)
            throw e
        }
    }

    suspend fun rejectFriendRequest(request: FriendRequest) {
        requireUserId()
        val path = "friend_requests/${request.id}"
        try {
            val reqRef = db.collection("friend_requests").document(request.id)
            reqRef.update(
                mapOf(
                    "status" to FriendRequestStatus.REJECTED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.UPDATE, path, auth)
            throw e
        }
    }

    suspend fun removeFriend(friendId: String) {
        val currentUid = requireUserId()
        val path = "users/$currentUid/friends/$friendId"
        try {
            val batch = db.batch()
            val myFriendRef = db.collection("users").document(currentUid)
                .collection("friends").document(friendId)
            batch.delete(myFriendRef)

            val theirFriendRef = db.collection("users").document(friendId)
                .collection("friends").document(currentUid)
            batch.delete(theirFriendRef)

            batch.commit().await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path, auth)
            throw e
        }
    }

    fun observeCommunityUsers(currentUserId: String): Flow<List<UserProfile>> {
        val path = "users"
        val rawUsersFlow = callbackFlow<List<UserProfile>> {
            val registration = db.collection("users")
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                        close(error)
                        return@addSnapshotListener
                    }
                    val users = snapshot?.documents?.mapNotNull { doc ->
                        if (doc.id == currentUserId) return@mapNotNull null
                        val data = doc.data ?: return@mapNotNull null
                        UserProfile(
                            userId = doc.id,
                            displayName = data["displayName"] as? String ?: "مستخدم",
                            email = data["email"] as? String ?: "",
                            avatarUrl = data["avatarUrl"] as? String ?: "",
                            coverUrl = data["coverUrl"] as? String ?: "",
                            bio = data["bio"] as? String ?: "",
                            createdAt = (data["createdAt"] as? Timestamp)?.toDate(),
                            updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()
                        )
                    } ?: emptyList()
                    trySend(users)
                }
            awaitClose { registration.remove() }
        }

        val friendsFlow = observeFriends(currentUserId)
        val sentRequestsFlow = observeSentRequests(currentUserId)
        val incomingRequestsFlow = observeIncomingRequests(currentUserId)

        return combine(rawUsersFlow, friendsFlow, sentRequestsFlow, incomingRequestsFlow) { users, friends, sentReqs, incomingReqs ->
            val friendIds = friends.map { it.friendId }.toSet()
            val sentPendingIds = sentReqs.filter { it.status == FriendRequestStatus.PENDING }.map { it.receiverId }.toSet()
            val incomingPendingIds = incomingReqs.filter { it.status == FriendRequestStatus.PENDING }.map { it.senderId }.toSet()

            users.map { user ->
                user.copy(
                    isFriend = friendIds.contains(user.userId),
                    hasPendingSentRequest = sentPendingIds.contains(user.userId),
                    hasPendingIncomingRequest = incomingPendingIds.contains(user.userId)
                )
            }
        }
    }

    suspend fun searchUsers(
        query: String,
        filter: UserSearchFilter = UserSearchFilter.ALL
    ): List<UserProfile> {
        val currentUid = auth.currentUser?.uid
        val path = "users"
        try {
            val snapshot = db.collection("users").get().await()
            val allUsers = snapshot.documents.mapNotNull { doc ->
                if (doc.id == currentUid) return@mapNotNull null
                val data = doc.data ?: return@mapNotNull null
                UserProfile(
                    userId = doc.id,
                    displayName = data["displayName"] as? String ?: "مستخدم",
                    email = data["email"] as? String ?: "",
                    avatarUrl = data["avatarUrl"] as? String ?: "",
                    coverUrl = data["coverUrl"] as? String ?: "",
                    bio = data["bio"] as? String ?: "",
                    createdAt = (data["createdAt"] as? Timestamp)?.toDate(),
                    updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()
                )
            }
            return allUsers.filter { it.matchesQuery(query, filter) }
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.LIST, path, auth)
            throw e
        }
    }
}
