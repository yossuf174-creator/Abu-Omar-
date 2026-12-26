package com.example

import androidx.compose.ui.graphics.Color
import com.example.data.model.Comment
import com.example.data.model.Post
import com.example.data.model.UserProfile
import com.example.data.model.UserSearchFilter
import com.example.ui.util.PostShareHelper
import com.example.ui.util.RichTextParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class PostFeaturesUnitTest {

    @Test
    fun testPostModelLikesCounter() {
        val post = Post(
            id = "p1",
            userId = "u1",
            authorName = "User 1",
            content = "Sample content",
            likesCount = 5,
            commentsCount = 2,
            isLikedByCurrentUser = true
        )

        assertEquals(5, post.likesCount)
        assertEquals(5, post.likes) // alias check
        assertEquals(2, post.commentsCount)
        assertTrue(post.isLikedByCurrentUser)
        assertTrue(post.isLiked) // alias check
    }

    @Test
    fun testCommentModel() {
        val now = Date()
        val comment = Comment(
            id = "c1",
            postId = "p1",
            userId = "u2",
            authorName = "Commenter",
            content = "Great post!",
            createdAt = now
        )

        assertEquals("c1", comment.id)
        assertEquals("p1", comment.postId)
        assertEquals("Great post!", comment.content)
        assertEquals(now, comment.createdAt)
    }

    @Test
    fun testHashtagExtractionArabicAndEnglish() {
        val content = "مرحبا بالجميع في #تطوير و #برمجة مع #Android و #Kotlin! #برمجة مكرر"
        val tags = RichTextParser.extractHashtags(content)

        assertEquals(4, tags.size)
        assertTrue(tags.contains("تطوير"))
        assertTrue(tags.contains("برمجة"))
        assertTrue(tags.contains("Android"))
        assertTrue(tags.contains("Kotlin"))
    }

    @Test
    fun testRichTextParsingMarkup() {
        val content = "هذا **نص عريض** وهذا *نص مائل* مع #هاشتاج وقائمة:\n- عنصر أول\n- عنصر ثان"
        val annotated = RichTextParser.parseRichText(content, Color.Blue)

        val annotations = annotated.getStringAnnotations("HASHTAG", 0, annotated.length)
        assertEquals(1, annotations.size)
        assertEquals("هاشتاج", annotations[0].item)

        // Bullets replaced "- " with "• "
        assertTrue(annotated.text.contains("• عنصر أول"))
        assertTrue(annotated.text.contains("• عنصر ثان"))
    }

    @Test
    fun testPostWithImageAndTextSubmission() {
        val content = "فحص لوحة القواطع الرئيسية باستخدام الملتيميتر #أدوات_الكهرباء"
        val imageUri = "https://example.com/panel_test.jpg"
        val hashtags = RichTextParser.extractHashtags(content)

        val post = Post(
            id = "new_post_1",
            userId = "user_electrician_1",
            authorName = "م. أحمد الكهربائي",
            content = content,
            imageUri = imageUri,
            hashtags = hashtags,
            likesCount = 0,
            commentsCount = 0
        )

        assertEquals("new_post_1", post.id)
        assertEquals("user_electrician_1", post.userId)
        assertEquals("فحص لوحة القواطع الرئيسية باستخدام الملتيميتر #أدوات_الكهرباء", post.content)
        assertEquals("https://example.com/panel_test.jpg", post.imageUri)
        assertTrue(post.hashtags.contains("أدوات_الكهرباء"))
        assertEquals(0, post.likesCount)
    }

    @Test
    fun testLikeHeartTrackingPerPost() {
        val initialPost = Post(
            id = "p_like_1",
            userId = "u1",
            authorName = "Electrician",
            content = "Like test post",
            likesCount = 3,
            isLikedByCurrentUser = false
        )

        assertEquals(3, initialPost.likesCount)
        assertFalse(initialPost.isLikedByCurrentUser)

        // Simulate toggling like on
        val likedPost = initialPost.copy(
            likesCount = initialPost.likesCount + 1,
            isLikedByCurrentUser = true
        )

        assertEquals(4, likedPost.likesCount)
        assertTrue(likedPost.isLikedByCurrentUser)

        // Simulate toggling like off
        val unlikedPost = likedPost.copy(
            likesCount = (likedPost.likesCount - 1).coerceAtLeast(0),
            isLikedByCurrentUser = false
        )

        assertEquals(3, unlikedPost.likesCount)
        assertFalse(unlikedPost.isLikedByCurrentUser)
    }

    @Test
    fun testFriendshipModelsAndStatus() {
        val request = com.example.data.model.FriendRequest(
            id = "req_123",
            senderId = "user_alice",
            senderName = "Alice",
            receiverId = "user_bob",
            receiverName = "Bob",
            status = com.example.data.model.FriendRequestStatus.PENDING
        )

        assertEquals("req_123", request.id)
        assertEquals("user_alice", request.senderId)
        assertEquals("user_bob", request.receiverId)
        assertEquals(com.example.data.model.FriendRequestStatus.PENDING, request.status)

        val acceptedRequest = request.copy(status = com.example.data.model.FriendRequestStatus.ACCEPTED)
        assertEquals(com.example.data.model.FriendRequestStatus.ACCEPTED, acceptedRequest.status)

        val friend = com.example.data.model.Friend(
            friendId = "user_alice",
            displayName = "Alice",
            avatarUrl = "https://example.com/alice.jpg"
        )
        assertEquals("user_alice", friend.friendId)
        assertEquals("Alice", friend.displayName)
    }

    @Test
    fun testFriendsFeedFiltering() {
        val currentUserId = "my_user_id"
        val friendsIds = setOf("friend_1", "friend_2")

        val allPosts = listOf(
            Post(id = "1", userId = "friend_1", authorName = "F1", content = "Friend 1 post", imageUri = "http://img1.jpg"),
            Post(id = "2", userId = "stranger_1", authorName = "S1", content = "Stranger post", imageUri = ""),
            Post(id = "3", userId = "my_user_id", authorName = "Me", content = "My own post", imageUri = "http://myimg.jpg"),
            Post(id = "4", userId = "friend_2", authorName = "F2", content = "Friend 2 post", imageUri = "http://img2.jpg")
        )

        val friendsFeed = allPosts.filter { post ->
            friendsIds.contains(post.userId) || post.userId == currentUserId
        }

        assertEquals(3, friendsFeed.size)
        assertTrue(friendsFeed.any { it.id == "1" && it.imageUri == "http://img1.jpg" })
        assertTrue(friendsFeed.any { it.id == "3" && it.content == "My own post" })
        assertTrue(friendsFeed.any { it.id == "4" && it.imageUri == "http://img2.jpg" })
        assertFalse(friendsFeed.any { it.id == "2" })
    }

    @Test
    fun testUserSearchByNameAndEmail() {
        val user1 = UserProfile(
            userId = "u1",
            displayName = "أحمد الكهربائي",
            email = "ahmed.electrician@example.com"
        )
        val user2 = UserProfile(
            userId = "u2",
            displayName = "خالد المهندس",
            email = "khaled.eng@example.com"
        )
        val user3 = UserProfile(
            userId = "u3",
            displayName = "Salem Tech",
            email = "salem.power@domain.org"
        )
        val userList = listOf(user1, user2, user3)

        // 1. Search by Arabic name
        val nameSearch = userList.filter { it.matchesQuery("أحمد") }
        assertEquals(1, nameSearch.size)
        assertEquals("u1", nameSearch[0].userId)

        // 2. Search by email domain
        val emailSearch = userList.filter { it.matchesQuery("domain.org") }
        assertEquals(1, emailSearch.size)
        assertEquals("u3", emailSearch[0].userId)

        // 3. Search case-insensitive
        val caseInsensitiveSearch = userList.filter { it.matchesQuery("sAlEm") }
        assertEquals(1, caseInsensitiveSearch.size)
        assertEquals("u3", caseInsensitiveSearch[0].userId)

        // 4. Search by prefix in email
        val emailPrefixSearch = userList.filter { it.matchesQuery("khaled.eng") }
        assertEquals(1, emailPrefixSearch.size)
        assertEquals("u2", emailPrefixSearch[0].userId)
    }

    @Test
    fun testUserSearchFilterModes() {
        val user = UserProfile(
            userId = "u10",
            displayName = "طارق المولد",
            email = "tariq.generator@test.com"
        )

        // Filter ALL
        assertTrue(user.matchesQuery("طارق", UserSearchFilter.ALL))
        assertTrue(user.matchesQuery("generator", UserSearchFilter.ALL))

        // Filter NAME only
        assertTrue(user.matchesQuery("طارق", UserSearchFilter.NAME))
        assertFalse(user.matchesQuery("generator", UserSearchFilter.NAME))

        // Filter EMAIL only
        assertFalse(user.matchesQuery("طارق", UserSearchFilter.EMAIL))
        assertTrue(user.matchesQuery("generator", UserSearchFilter.EMAIL))

        // Empty query matches all
        assertTrue(user.matchesQuery("", UserSearchFilter.NAME))
        assertTrue(user.matchesQuery("   ", UserSearchFilter.EMAIL))
    }

    @Test
    fun testTextBasedPostCompositionForFriends() {
        // User composes a text-based post to share with friends
        val textContent = "نصيحة هامة للأصدقاء الفنيين: تأكد دائماً من فصل القاطع الرئيسي قبل بدء العمل #سلامة_مهنية"
        val hashtags = RichTextParser.extractHashtags(textContent)

        val textPost = Post(
            id = "friend_post_text_1",
            userId = "friend_user_1",
            authorName = "محمد الكهربائي",
            content = textContent,
            imageUri = "", // Text-based post without attached image
            hashtags = hashtags,
            likesCount = 0,
            commentsCount = 0
        )

        assertEquals("friend_post_text_1", textPost.id)
        assertEquals("friend_user_1", textPost.userId)
        assertTrue(textPost.imageUri.isEmpty())
        assertTrue(textPost.hashtags.contains("سلامة_مهنية"))
        assertEquals(textContent, textPost.content)

        // Verify sharing in friends feed
        val friendIds = setOf("friend_user_1")
        val isSharedWithFriends = friendIds.contains(textPost.userId)
        assertTrue(isSharedWithFriends)
    }

    @Test
    fun testTextOnlyPostValidation() {
        val blankContent = "   "
        val validTextContent = "فحصت اليوم محول كهربائي بقدرة 100KVA مع قراءة عزل ممتازة."

        assertTrue(blankContent.trim().isBlank())
        assertTrue(validTextContent.trim().isNotBlank())

        val post = Post(
            id = "p_text_only",
            userId = "u_electrician",
            authorName = "فني معتمد",
            content = validTextContent,
            imageUri = ""
        )

        assertEquals(validTextContent, post.content)
        assertEquals("", post.imageUri)
        assertEquals(0, post.likesCount)
    }

    @Test
    fun testPostShareUrlAndFormattedShareText() {
        val post = Post(
            id = "post_987",
            userId = "u_1",
            authorName = "م. خالد التميمي",
            content = "شرح توصيل قاطع الحماية التفاضلي #كهرباء"
        )

        val url = PostShareHelper.buildPostUrl(post.id)
        assertTrue(url.endsWith("/posts/post_987"))

        val shareText = PostShareHelper.buildShareText(post)
        assertTrue(shareText.contains("م. خالد التميمي"))
        assertTrue(shareText.contains("شرح توصيل قاطع الحماية التفاضلي #كهرباء"))
        assertTrue(shareText.contains(url))
    }

    @Test
    fun testCommentReplyModelFields() {
        val parentComment = Comment(
            id = "c_parent",
            postId = "post_1",
            userId = "u_author",
            authorName = "سعد",
            content = "هل القاطع 32 أمبير كافٍ؟"
        )

        val replyComment = Comment(
            id = "c_reply",
            postId = "post_1",
            userId = "u_replier",
            authorName = "أحمد",
            content = "نعم كافٍ للأحمال حتى 7 كيلوواط.",
            replyToCommentId = parentComment.id,
            replyToAuthorName = parentComment.authorName
        )

        assertEquals("c_parent", replyComment.replyToCommentId)
        assertEquals("سعد", replyComment.replyToAuthorName)
        assertEquals("post_1", replyComment.postId)
    }
}

