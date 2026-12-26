package com.example

import com.example.base.FirestoreEmulatorTestBase
import com.example.data.model.ChatConversation
import com.example.data.model.NotificationType
import com.example.data.repository.ChatRepository
import com.example.data.repository.NotificationRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.tasks.await
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Assume
import org.junit.Before
import org.junit.Test

class ChatRepositoryRuleTest : FirestoreEmulatorTestBase() {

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
        Assume.assumeTrue("Firebase emulator not running, skipping chat rule tests", emulatorsAvailable)
    }

    @Test
    fun participants_canCreateConversationSendMessagesRestoreHistoryAndMarkRead() = runBlocking {
        val aliceUid = signInTestUser("alice_chat@test.com")
        val aliceNotifRepo = NotificationRepository(firestore, auth)
        val aliceChatRepo = ChatRepository(firestore, auth, aliceNotifRepo)

        val bobUid = signInTestUser("bob_chat@test.com")
        val bobNotifRepo = NotificationRepository(firestore, auth)
        val bobChatRepo = ChatRepository(firestore, auth, bobNotifRepo)

        // Alice initiates conversation and sends two messages
        signInTestUser("alice_chat@test.com")
        val convId = aliceChatRepo.getOrCreateConversation(
            otherUserId = bobUid,
            otherUserName = "Bob Technician",
            otherUserAvatar = "https://example.com/bob.png"
        )
        assertEquals(ChatConversation.buildConversationId(aliceUid, bobUid), convId)

        val msg1 = aliceChatRepo.sendMessage(
            conversationId = convId,
            recipientId = bobUid,
            recipientName = "Bob Technician",
            recipientAvatar = "https://example.com/bob.png",
            content = "السلام عليكم، هل يمكنك المساعدة في لوحة التوزيع؟"
        )
        assertTrue(msg1.isNotBlank())

        // Bob observes conversations, message history, and NEW_MESSAGE notification
        signInTestUser("bob_chat@test.com")
        val bobConvs = bobChatRepo.observeConversations(bobUid).first()
        assertTrue(bobConvs.any { it.id == convId && it.unreadCountFor(bobUid) == 1 })

        val bobHistory = bobChatRepo.observeMessages(convId).first()
        assertEquals(1, bobHistory.size)
        assertEquals("السلام عليكم، هل يمكنك المساعدة في لوحة التوزيع؟", bobHistory.first().content)

        val bobNotifications = bobNotifRepo.observeNotifications(bobUid).first()
        assertTrue(
            bobNotifications.any {
                it.type == NotificationType.NEW_MESSAGE && it.targetId == convId && it.senderId == aliceUid
            }
        )

        // Bob marks conversation read and replies
        bobChatRepo.markConversationAsRead(convId, bobHistory)
        val bobHistoryAfterRead = bobChatRepo.observeMessages(convId).first()
        assertTrue(bobHistoryAfterRead.all { it.isRead })

        bobChatRepo.sendMessage(
            conversationId = convId,
            recipientId = aliceUid,
            recipientName = "Alice",
            recipientAvatar = "",
            content = "وعليكم السلام، بالتأكيد!"
        )

        // Third party Charlie cannot read the conversation messages
        signInTestUser("charlie_intruder@test.com")
        try {
            firestore.collection("conversations").document(convId)
                .collection("messages").get().await()
            fail("Expected PERMISSION_DENIED when non-participant tries to read chat history")
        } catch (e: FirebaseFirestoreException) {
            assertEquals(FirebaseFirestoreException.Code.PERMISSION_DENIED, e.code)
        }
    }
}
