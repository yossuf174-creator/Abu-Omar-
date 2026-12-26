package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.Comment
import com.example.data.model.Post
import com.example.data.util.FirestoreErrorHandler
import com.example.data.util.OperationType
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.tasks.await
import java.util.Collections

class PostRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth,
    private val notificationRepository: NotificationRepository? = null
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        Firebase.auth
    )

    private val _likedPostIds = MutableStateFlow<Set<String>>(emptySet())
    private val checkedLikeKeys = Collections.synchronizedSet(mutableSetOf<String>())

    val currentUserId: String?
        get() = auth.currentUser?.uid

    val currentUserName: String
        get() = auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "مستخدم"

    val currentUserPhotoUrl: String
        get() = auth.currentUser?.photoUrl?.toString() ?: ""

    fun requireUserId(): String {
        return auth.currentUser?.uid ?: throw IllegalStateException("User is not authenticated")
    }

    /**
     * Observes raw posts from Firestore and checks per-user like status cleanly
     * without repeating N queries on every snapshot emission for already-inspected posts.
     */
    fun getPostsFlow(): Flow<List<Post>> {
        val rawPostsFlow = callbackFlow<List<Post>> {
            val path = "posts"
            val query = db.collection("posts")
                .orderBy("createdAt", Query.Direction.DESCENDING)

            val registration = query.addSnapshotListener { snapshot, error ->
                if (error != null) {
                    FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                    close(error)
                    return@addSnapshotListener
                }

                val posts = snapshot?.documents?.mapNotNull { doc ->
                    val data = doc.data ?: return@mapNotNull null
                    val hashtagsRaw = data["hashtags"] as? List<*> ?: emptyList<Any>()
                    val hashtagsList = hashtagsRaw.mapNotNull { it?.toString() }

                    val likesCount = (data["likesCount"] as? Number)?.toInt() ?: 0
                    val commentsCount = (data["commentsCount"] as? Number)?.toInt() ?: 0

                    Post(
                        id = doc.id,
                        userId = data["userId"] as? String ?: "",
                        authorName = data["authorName"] as? String ?: "",
                        authorAvatarUrl = data["authorAvatarUrl"] as? String ?: "",
                        content = data["content"] as? String ?: "",
                        imageUri = data["imageUri"] as? String ?: "",
                        hashtags = hashtagsList,
                        likesCount = likesCount,
                        commentsCount = commentsCount,
                        createdAt = (data["createdAt"] as? Timestamp)?.toDate(),
                        updatedAt = (data["updatedAt"] as? Timestamp)?.toDate()
                    )
                } ?: emptyList()

                // Inspect like status only once per (uid, postId) unless toggled explicitly
                val currentUid = auth.currentUser?.uid
                if (currentUid != null && posts.isNotEmpty()) {
                    posts.forEach { post ->
                        val cacheKey = "${currentUid}:${post.id}"
                        if (checkedLikeKeys.add(cacheKey)) {
                            db.collection("posts").document(post.id)
                                .collection("likes").document(currentUid)
                                .get()
                                .addOnSuccessListener { likeDoc ->
                                    if (likeDoc.exists()) {
                                        _likedPostIds.value = _likedPostIds.value + post.id
                                    } else {
                                        _likedPostIds.value = _likedPostIds.value - post.id
                                    }
                                }
                                .addOnFailureListener {
                                    checkedLikeKeys.remove(cacheKey)
                                }
                        }
                    }
                }

                trySend(posts)
            }

            awaitClose { registration.remove() }
        }

        return combine(rawPostsFlow, _likedPostIds) { posts, likedIds ->
            posts.map { post ->
                post.copy(isLikedByCurrentUser = likedIds.contains(post.id))
            }
        }
    }

    suspend fun toggleLike(postId: String, currentLikesCount: Int, isCurrentlyLiked: Boolean) {
        val uid = requireUserId()
        val postRef = db.collection("posts").document(postId)
        val likeRef = postRef.collection("likes").document(uid)
        val path = "posts/$postId/likes/$uid"
        checkedLikeKeys.add("$uid:$postId")

        if (isCurrentlyLiked) {
            _likedPostIds.value = _likedPostIds.value - postId
            try {
                likeRef.delete().await()
                val newCount = (currentLikesCount - 1).coerceAtLeast(0)
                postRef.update("likesCount", newCount).await()
            } catch (e: Exception) {
                _likedPostIds.value = _likedPostIds.value + postId
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path, auth)
                throw e
            }
        } else {
            _likedPostIds.value = _likedPostIds.value + postId
            try {
                val likeData = hashMapOf(
                    "userId" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                likeRef.set(likeData).await()
                val newCount = currentLikesCount + 1
                postRef.update("likesCount", newCount).await()
            } catch (e: Exception) {
                _likedPostIds.value = _likedPostIds.value - postId
                FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
                throw e
            }
        }
    }

    suspend fun createPost(content: String, imageUri: String? = null, hashtags: List<String> = emptyList()): String {
        val uid = requireUserId()
        val docRef = db.collection("posts").document()
        val path = "posts/${docRef.id}"
        val postData = hashMapOf(
            "id" to docRef.id,
            "userId" to uid,
            "authorName" to currentUserName.take(100),
            "authorAvatarUrl" to currentUserPhotoUrl,
            "content" to content.trim(),
            "imageUri" to (imageUri ?: ""),
            "hashtags" to hashtags.take(20),
            "likesCount" to 0,
            "commentsCount" to 0,
            "createdAt" to FieldValue.serverTimestamp()
        )
        try {
            docRef.set(postData).await()
            return docRef.id
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
            throw e
        }
    }

    fun observeComments(postId: String): Flow<List<Comment>> = callbackFlow {
        val path = "posts/$postId/comments"
        val commentsRef = db.collection("posts").document(postId)
            .collection("comments")
            .orderBy("createdAt", Query.Direction.ASCENDING)

        val registration = commentsRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                FirestoreErrorHandler.handleFirestoreError(error, OperationType.LIST, path, auth)
                close(error)
                return@addSnapshotListener
            }

            val comments = snapshot?.documents?.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                Comment(
                    id = doc.id,
                    postId = postId,
                    userId = data["userId"] as? String ?: "",
                    authorName = data["authorName"] as? String ?: "",
                    authorAvatarUrl = data["authorAvatarUrl"] as? String ?: "",
                    content = data["content"] as? String ?: "",
                    replyToCommentId = data["replyToCommentId"] as? String ?: "",
                    replyToAuthorName = data["replyToAuthorName"] as? String ?: "",
                    createdAt = (data["createdAt"] as? Timestamp)?.toDate()
                )
            } ?: emptyList()

            trySend(comments)
        }

        awaitClose { registration.remove() }
    }

    suspend fun addComment(
        postId: String,
        content: String,
        replyToCommentId: String = "",
        replyToAuthorName: String = ""
    ): String {
        val uid = requireUserId()
        val postRef = db.collection("posts").document(postId)
        val commentRef = postRef.collection("comments").document()
        val path = "posts/$postId/comments/${commentRef.id}"

        val commentData = hashMapOf<String, Any>(
            "id" to commentRef.id,
            "postId" to postId,
            "userId" to uid,
            "authorName" to currentUserName.take(100),
            "authorAvatarUrl" to currentUserPhotoUrl,
            "content" to content.trim(),
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (replyToCommentId.isNotBlank()) {
            commentData["replyToCommentId"] = replyToCommentId
        }
        if (replyToAuthorName.isNotBlank()) {
            commentData["replyToAuthorName"] = replyToAuthorName
        }

        try {
            commentRef.set(commentData).await()
            postRef.update("commentsCount", FieldValue.increment(1)).await()
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.CREATE, path, auth)
            throw e
        }

        try {
            val postSnapshot = postRef.get().await()
            val postAuthorId = postSnapshot.getString("userId")
            if (!postAuthorId.isNullOrBlank() && postAuthorId != uid) {
                notificationRepository?.sendCommentNotification(
                    postAuthorId = postAuthorId,
                    postId = postId,
                    commentContent = content
                )
            }
        } catch (_: Exception) {
            // Non-fatal
        }

        return commentRef.id
    }

    suspend fun deletePost(postId: String) {
        val uid = requireUserId()
        val path = "posts/$postId"
        val postRef = db.collection("posts").document(postId)
        try {
            val snapshot = postRef.get().await()
            if (snapshot.getString("userId") == uid) {
                postRef.delete().await()
            }
        } catch (e: Exception) {
            FirestoreErrorHandler.handleFirestoreError(e, OperationType.DELETE, path, auth)
            throw e
        }
    }
}
