package com.example

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.FriendRequest
import com.example.data.model.FriendRequestStatus
import com.example.data.model.NotificationType
import com.example.data.repository.FriendRepository
import com.example.data.repository.NotificationRepository
import com.example.data.repository.PostRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Before
import org.junit.Test

class PostRepositoryRuleTest : FirestoreEmulatorTestBase() {

    @Before
    fun checkEmulatorRunning() {
        val emulatorsAvailable = try {
            java.net.Socket().use { socket ->
                socket.connect(java.net.InetSocketAddress("127.0.0.1", 9099), 300)
                true
            }
        } catch (_: Exception) {
            false
        }
        Assume.assumeTrue("Firebase emulator not running, skipping emulator integration tests", emulatorsAvailable)
    }

    @Test
    fun unauthenticatedUser_cannotCreatePost() = runBlocking {
        auth.signOut()
        val repository = PostRepository(firestore, auth)

        try {
            repository.createPost("Test unauthenticated post")
            fail("Expected exception for unauthenticated write")
        } catch (expected: Exception) {
            assertTrue(
                expected is IllegalStateException || expected is FirebaseFirestoreException
            )
        }
    }

    @Test
    fun authenticatedUser_canCreatePost() = runBlocking {
        val aliceUid = signInTestUser("alice@test.com")
        val repository = PostRepository(firestore, auth)

        val postId = repository.createPost(
            content = "Hello world #android #kotlin",
            imageUri = "content://test/photo.jpg",
            hashtags = listOf("android", "kotlin")
        )
        assertNotNull(postId)

        val snapshot = firestore.collection("posts").document(postId).get().await()
        assertTrue(snapshot.exists())
        assertEquals(aliceUid, snapshot.getString("userId"))
        assertEquals("Hello world #android #kotlin", snapshot.getString("content"))
        assertEquals(0L, snapshot.getLong("likesCount"))
        assertEquals(0L, snapshot.getLong("commentsCount"))
    }

    @Test
    fun authenticatedUser_canToggleLikeAndIncrementLikesCount() = runBlocking {
        // Alice creates post
        val aliceUid = signInTestUser("alice_like@test.com")
        val aliceRepo = PostRepository(firestore, auth)
        val postId = aliceRepo.createPost("Post to like")

        // Bob signs in and likes the post
        val bobUid = signInTestUser("bob_like@test.com")
        val bobRepo = PostRepository(firestore, auth)

        bobRepo.toggleLike(postId, currentLikesCount = 0, isCurrentlyLiked = false)

        val postDocAfterLike = firestore.collection("posts").document(postId).get().await()
        assertEquals(1L, postDocAfterLike.getLong("likesCount"))

        val likeDoc = firestore.collection("posts").document(postId)
            .collection("likes").document(bobUid).get().await()
        assertTrue(likeDoc.exists())
        assertEquals(bobUid, likeDoc.getString("userId"))

        // Bob unlikes
        bobRepo.toggleLike(postId, currentLikesCount = 1, isCurrentlyLiked = true)

        val postDocAfterUnlike = firestore.collection("posts").document(postId).get().await()
        assertEquals(0L, postDocAfterUnlike.getLong("likesCount"))
    }

    @Test
    fun authenticatedUser_canAddComment() = runBlocking {
        signInTestUser("alice_comment@test.com")
        val aliceRepo = PostRepository(firestore, auth)
        val postId = aliceRepo.createPost("Post with comments")

        val bobUid = signInTestUser("bob_comment@test.com")
        val bobRepo = PostRepository(firestore, auth)

        val commentId = bobRepo.addComment(postId, "Nice post!")
        assertNotNull(commentId)

        val postDoc = firestore.collection("posts").document(postId).get().await()
        assertEquals(1L, postDoc.getLong("commentsCount"))

        val commentDoc = firestore.collection("posts").document(postId)
            .collection("comments").document(commentId).get().await()
        assertTrue(commentDoc.exists())
        assertEquals("Nice post!", commentDoc.getString("content"))
        assertEquals(bobUid, commentDoc.getString("userId"))
    }

    @Test
    fun unauthorizedUser_cannotDeleteOtherUserPost() = runBlocking {
        signInTestUser("author_del@test.com")
        val authorRepo = PostRepository(firestore, auth)
        val postId = authorRepo.createPost("Author's private post")

        auth.signOut()
        signInTestUser("intruder_del@test.com")
        try {
            firestore.collection("posts").document(postId).delete().await()
            fail("Expected PERMISSION_DENIED when deleting another user's post")
        } catch (e: Exception) {
            assertTrue(
                e is FirebaseFirestoreException ||
                e.message?.contains("PERMISSION_DENIED") == true ||
                e.message?.contains("permission") == true
            )
        }
    }

    @Test
    fun authenticatedUser_canSendAcceptAndListFriendRequests() = runBlocking {
        // Alice signs in and creates her profile
        val aliceUid = signInTestUser("alice_friend@test.com")
        val aliceFriendRepo = FriendRepository(firestore, auth)
        aliceFriendRepo.saveUserProfile(auth.currentUser!!)

        // Bob signs in and creates his profile
        val bobUid = signInTestUser("bob_friend@test.com")
        val bobFriendRepo = FriendRepository(firestore, auth)
        bobFriendRepo.saveUserProfile(auth.currentUser!!)

        // Alice sends friend request to Bob
        signInTestUser("alice_friend@test.com")
        val reqId = aliceFriendRepo.sendFriendRequest(
            targetUserId = bobUid,
            targetUserName = "Bob",
            targetUserAvatar = "https://example.com/bob.jpg"
        )
        assertNotNull(reqId)

        val reqSnapshot = firestore.collection("friend_requests").document(reqId).get().await()
        assertTrue(reqSnapshot.exists())
        assertEquals("PENDING", reqSnapshot.getString("status"))
        assertEquals(aliceUid, reqSnapshot.getString("senderId"))
        assertEquals(bobUid, reqSnapshot.getString("receiverId"))

        // Bob signs in and accepts the friend request
        signInTestUser("bob_friend@test.com")
        val bobIncoming = bobFriendRepo.observeIncomingRequests(bobUid).first()
        assertTrue(bobIncoming.any { it.id == reqId })

        val requestToAccept = bobIncoming.first { it.id == reqId }
        bobFriendRepo.acceptFriendRequest(requestToAccept)

        // Verify request updated to ACCEPTED
        val updatedReq = firestore.collection("friend_requests").document(reqId).get().await()
        assertEquals("ACCEPTED", updatedReq.getString("status"))

        // Verify reciprocal friendship documents
        val bobFriends = bobFriendRepo.observeFriends(bobUid).first()
        assertTrue(bobFriends.any { it.friendId == aliceUid })

        signInTestUser("alice_friend@test.com")
        val aliceFriends = aliceFriendRepo.observeFriends(aliceUid).first()
        assertTrue(aliceFriends.any { it.friendId == bobUid })
    }

    @Test
    fun sendingFriendRequestAndComment_createsNotificationsAndEnforcesPrivacy() = runBlocking {
        // Alice sets up her post
        val aliceUid = signInTestUser("alice_notif@test.com")
        val aliceNotifRepo = NotificationRepository(firestore, auth)
        val alicePostRepo = PostRepository(firestore, auth, aliceNotifRepo)
        val postId = alicePostRepo.createPost("تمديدات لوحة الكهرباء الرئيسية")

        // Bob sends a friend request and comments on Alice's post
        val bobUid = signInTestUser("bob_notif@test.com")
        val bobNotifRepo = NotificationRepository(firestore, auth)
        val bobFriendRepo = FriendRepository(firestore, auth, bobNotifRepo)
        val bobPostRepo = PostRepository(firestore, auth, bobNotifRepo)

        val reqId = bobFriendRepo.sendFriendRequest(aliceUid, "Alice", "")
        bobPostRepo.addComment(postId, "عمل رائع ومرتب!")

        // Bob cannot read Alice's notifications
        try {
            firestore.collection("users").document(aliceUid)
                .collection("notifications").get().await()
            fail("Expected PERMISSION_DENIED when reading another user's notifications")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }

        // Alice signs in and verifies she received both notifications
        signInTestUser("alice_notif@test.com")
        val aliceNotifications = aliceNotifRepo.observeNotifications(aliceUid).first()
        assertTrue(aliceNotifications.any { it.type == NotificationType.FRIEND_REQUEST && it.targetId == reqId && it.senderId == bobUid })
        assertTrue(aliceNotifications.any { it.type == NotificationType.NEW_COMMENT && it.targetId == postId && it.senderId == bobUid })

        // Alice marks notification as read
        val firstNotif = aliceNotifications.first()
        aliceNotifRepo.markAsRead(firstNotif.id)
        val updatedDoc = firestore.collection("users").document(aliceUid)
            .collection("notifications").document(firstNotif.id).get().await()
        assertEquals(true, updatedDoc.getBoolean("isRead"))
    }

    @Test
    fun authenticatedUser_canSaveUpdateAndObserveProfileInFirestore() = runBlocking {
        val aliceUid = signInTestUser("alice_profile@test.com")
        val aliceRepo = FriendRepository(firestore, auth)
        aliceRepo.saveUserProfile(auth.currentUser!!)

        val newName = "م. أليس الكهربائية"
        val newAvatar = "https://example.com/alice_pro.jpg"
        val newBio = "مهندسة تمديدات كهربائية ولوحات تحكم"
        aliceRepo.updateUserProfile(
            displayName = newName,
            avatarUrl = newAvatar,
            bio = newBio
        )

        val profileDoc = firestore.collection("users").document(aliceUid).get().await()
        assertTrue(profileDoc.exists())
        assertEquals(newName, profileDoc.getString("displayName"))
        assertEquals(newAvatar, profileDoc.getString("avatarUrl"))
        assertEquals(newBio, profileDoc.getString("bio"))

        val observedProfile = aliceRepo.observeCurrentUserProfile(aliceUid).first()
        assertNotNull(observedProfile)
        assertEquals(newName, observedProfile?.displayName)
        assertEquals(newAvatar, observedProfile?.avatarUrl)
        assertEquals(newBio, observedProfile?.bio)

        // Another user cannot overwrite Alice's profile
        signInTestUser("bob_profile_intruder@test.com")
        try {
            firestore.collection("users").document(aliceUid)
                .update("bio", "Unauthorized edit")
                .await()
            fail("Expected PERMISSION_DENIED when updating another user's profile")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }
    }
}
