package com.example

import com.example.data.model.Post
import com.example.data.model.UserProfile
import com.example.ui.ElectricalAppTab
import com.example.ui.screens.CommunityFeedView
import com.example.ui.viewmodel.SocialViewModel
import com.example.ui.viewmodel.UserProfileStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class ProfileFeaturesUnitTest {

    @Test
    fun testFilterUserPostsOnlyBelongingToCurrentUser() {
        val currentUserId = "electrician_101"
        val posts = listOf(
            Post(
                id = "p1",
                userId = currentUserId,
                authorName = "م. أحمد الكهربائي",
                content = "فحص لوحة القواطع الرئيسية #تمديدات",
                likesCount = 5
            ),
            Post(
                id = "p2",
                userId = "other_user_202",
                authorName = "فني آخر",
                content = "استفسار عن محول الجهد",
                likesCount = 2
            ),
            Post(
                id = "p3",
                userId = currentUserId,
                authorName = "م. أحمد الكهربائي",
                content = "تركيب قاطع تفاضلي 30mA لضمان السلامة",
                likesCount = 12
            ),
            Post(
                id = "p4",
                userId = "other_user_303",
                authorName = "مهندس طاقة",
                content = "حساب مقطع كابل 16 ملم",
                likesCount = 8
            )
        )

        val userPosts = SocialViewModel.filterUserPosts(posts, currentUserId)

        assertEquals(2, userPosts.size)
        assertTrue(userPosts.all { it.userId == currentUserId })
        assertEquals("p1", userPosts[0].id)
        assertEquals("p3", userPosts[1].id)
    }

    @Test
    fun testFilterUserPostsWithNullOrEmptyUserId() {
        val posts = listOf(
            Post(id = "p1", userId = "u1", content = "Test 1"),
            Post(id = "p2", userId = "u2", content = "Test 2")
        )

        val nullUserPosts = SocialViewModel.filterUserPosts(posts, null)
        assertTrue(nullUserPosts.isEmpty())

        val emptyUserPosts = SocialViewModel.filterUserPosts(posts, "")
        assertTrue(emptyUserPosts.isEmpty())
    }

    @Test
    fun testUserProfileStatsCalculation() {
        val currentUserId = "technician_777"
        val posts = listOf(
            Post(id = "p1", userId = currentUserId, likesCount = 10),
            Post(id = "p2", userId = currentUserId, likesCount = 25),
            Post(id = "p3", userId = "other_user", likesCount = 100), // should not count towards user
            Post(id = "p4", userId = currentUserId, likesCount = 7)
        )
        val friendsCount = 14

        val stats = SocialViewModel.calculateStats(posts, currentUserId, friendsCount)

        assertEquals(3, stats.postsCount)
        assertEquals(42, stats.totalLikes) // 10 + 25 + 7
        assertEquals(14, stats.friendsCount)
    }

    @Test
    fun testUserProfileModelPropertiesAndBio() {
        val now = Date()
        val profile = UserProfile(
            userId = "user_abc",
            displayName = "م. سامي العتيبي",
            email = "sami@example.com",
            avatarUrl = "https://example.com/avatar.png",
            coverUrl = "https://example.com/cover.png",
            bio = "فني تمديدات وصيانة لوحات تحكم صناعية بخبرة 8 سنوات",
            createdAt = now,
            updatedAt = now,
            isFriend = false
        )

        assertEquals("user_abc", profile.userId)
        assertEquals("م. سامي العتيبي", profile.displayName)
        assertEquals("sami@example.com", profile.email)
        assertEquals("https://example.com/avatar.png", profile.avatarUrl)
        assertEquals("https://example.com/cover.png", profile.coverUrl)
        assertEquals("فني تمديدات وصيانة لوحات تحكم صناعية بخبرة 8 سنوات", profile.bio)
        assertEquals(now, profile.createdAt)
        assertFalse(profile.isFriend)
    }

    @Test
    fun testUserProfileCopyAndBioUpdate() {
        val initialProfile = UserProfile(
            userId = "user_123",
            displayName = "أحمد",
            bio = "مبتدئ"
        )
        assertEquals("", initialProfile.coverUrl)

        val updatedProfile = initialProfile.copy(
            displayName = "م. أحمد المحترف",
            bio = "خبير طاقة شمسية وتمديدات ذكية KNX",
            avatarUrl = "https://example.com/new_avatar.jpg",
            coverUrl = "https://example.com/new_cover.jpg"
        )

        assertEquals("user_123", updatedProfile.userId)
        assertEquals("م. أحمد المحترف", updatedProfile.displayName)
        assertEquals("خبير طاقة شمسية وتمديدات ذكية KNX", updatedProfile.bio)
        assertEquals("https://example.com/new_avatar.jpg", updatedProfile.avatarUrl)
        assertEquals("https://example.com/new_cover.jpg", updatedProfile.coverUrl)
    }

    @Test
    fun testCommunityFeedViewNavigationStates() {
        var currentFeedView = CommunityFeedView.ALL_POSTS
        assertEquals(CommunityFeedView.ALL_POSTS, currentFeedView)

        // Switch to Profile View
        currentFeedView = CommunityFeedView.MY_PROFILE
        assertEquals(CommunityFeedView.MY_PROFILE, currentFeedView)

        // Switch back to Home Feed
        currentFeedView = CommunityFeedView.ALL_POSTS
        assertEquals(CommunityFeedView.ALL_POSTS, currentFeedView)

        // Check enum entries coverage
        assertTrue(CommunityFeedView.entries.contains(CommunityFeedView.MY_PROFILE))
        assertTrue(CommunityFeedView.entries.contains(CommunityFeedView.ALL_POSTS))
        assertTrue(CommunityFeedView.entries.contains(CommunityFeedView.FRIENDS_POSTS))
    }

    @Test
    fun testElectricalAppTabNavigationStates() {
        var currentTab = ElectricalAppTab.COMMUNITY
        assertEquals(ElectricalAppTab.COMMUNITY, currentTab)

        // Switch to Profile tab
        currentTab = ElectricalAppTab.PROFILE
        assertEquals(ElectricalAppTab.PROFILE, currentTab)
        assertEquals("tab_profile", currentTab.testTag)
        assertEquals("ملفي", currentTab.title)

        // Switch back to Community (Home Feed)
        currentTab = ElectricalAppTab.COMMUNITY
        assertEquals(ElectricalAppTab.COMMUNITY, currentTab)
        assertEquals("tab_community", currentTab.testTag)
    }

    @Test
    fun testEmptySharedPostsStats() {
        val emptyPosts = emptyList<Post>()
        val stats = SocialViewModel.calculateStats(emptyPosts, "any_user", 0)

        assertEquals(0, stats.postsCount)
        assertEquals(0, stats.totalLikes)
        assertEquals(0, stats.friendsCount)
    }

    @Test
    fun testProfileDisplayFallbackAndBioPreservation() {
        val profile = UserProfile(
            userId = "uid_55",
            displayName = "  م. خالد التميمي  ".trim(),
            email = "khaled@example.com",
            avatarUrl = "  https://example.com/khaled.png  ".trim(),
            bio = "  مهندس صيانة أنظمة الطاقة  ".trim()
        )
        assertEquals("م. خالد التميمي", profile.displayName)
        assertEquals("https://example.com/khaled.png", profile.avatarUrl)
        assertEquals("مهندس صيانة أنظمة الطاقة", profile.bio)
        assertTrue(profile.matchesQuery("خالد"))
        assertTrue(profile.matchesQuery("khaled@example.com"))
    }
}
