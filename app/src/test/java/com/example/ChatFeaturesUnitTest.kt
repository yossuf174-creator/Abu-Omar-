package com.example

import com.example.data.model.ChatConversation
import com.example.data.model.NotificationType
import com.example.data.util.FirestoreErrorHandler
import com.example.notifications.NotificationHelper
import com.example.ui.ElectricalAppTab
import com.example.ui.auth.AuthViewModel
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.firestore.FirebaseFirestoreException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ChatFeaturesUnitTest {

    @Test
    fun buildConversationId_isDeterministicRegardlessOfOrder() {
        val idAB = ChatConversation.buildConversationId("alice_uid", "bob_uid")
        val idBA = ChatConversation.buildConversationId("bob_uid", "alice_uid")

        assertEquals(idAB, idBA)
        assertEquals("alice_uid_bob_uid", idAB)
    }

    @Test
    fun chatConversation_helperMethodsReturnOtherParticipantInfoAndUnreadCount() {
        val conversation = ChatConversation(
            id = "u1_u2",
            participantIds = listOf("u1", "u2"),
            participantNames = mapOf("u1" to "أحمد", "u2" to "محمد"),
            participantAvatars = mapOf("u1" to "https://a.jpg", "u2" to "https://b.jpg"),
            lastMessage = "مرحباً",
            lastSenderId = "u1",
            unreadCounts = mapOf("u1" to 0, "u2" to 3)
        )

        assertEquals("u2", conversation.otherParticipantId("u1"))
        assertEquals("محمد", conversation.otherParticipantName("u1"))
        assertEquals("https://b.jpg", conversation.otherParticipantAvatar("u1"))
        assertEquals(0, conversation.unreadCountFor("u1"))
        assertEquals(3, conversation.unreadCountFor("u2"))
    }

    @Test
    fun notificationType_andChannel_supportNewMessage() {
        assertEquals(NotificationType.NEW_MESSAGE, NotificationType.fromString("NEW_MESSAGE"))
        assertEquals("social_chat_messages", NotificationHelper.CHANNEL_MESSAGES)
    }

    @Test
    fun electricalAppTab_includesChatWithoutBreakingExistingTags() {
        assertEquals("tab_community", ElectricalAppTab.COMMUNITY.testTag)
        assertEquals("tab_profile", ElectricalAppTab.PROFILE.testTag)
        assertEquals("tab_chat", ElectricalAppTab.CHAT.testTag)
        assertTrue(ElectricalAppTab.CHAT.title.isNotBlank())
    }

    @Test
    fun validateResetEmail_rejectsInvalidAndAcceptsValidEmails() {
        assertNotNull(AuthViewModel.validateResetEmail(""))
        assertNotNull(AuthViewModel.validateResetEmail("   "))
        assertNotNull(AuthViewModel.validateResetEmail("not-an-email"))
        assertNull(AuthViewModel.validateResetEmail("electrician@example.com"))
    }

    @Test
    fun firestoreErrorHandler_mapsExceptionsToArabicMessages() {
        val permDenied = FirebaseFirestoreException(
            "Denied",
            FirebaseFirestoreException.Code.PERMISSION_DENIED
        )
        val unavailable = FirebaseFirestoreException(
            "Unavailable",
            FirebaseFirestoreException.Code.UNAVAILABLE
        )
        val networkErr = FirebaseNetworkException("Offline")

        assertTrue(FirestoreErrorHandler.toArabicErrorMessage(permDenied).contains("صلاحية"))
        assertTrue(FirestoreErrorHandler.toArabicErrorMessage(unavailable).contains("الاتصال"))
        assertTrue(FirestoreErrorHandler.toArabicErrorMessage(networkErr).contains("الإنترنت"))
    }
}
