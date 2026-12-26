package com.example

import com.example.data.model.AppNotification
import com.example.data.model.NotificationType
import com.example.data.repository.NotificationRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class NotificationFeaturesUnitTest {

    @Test
    fun testNotificationTypeParsing() {
        assertEquals(NotificationType.FRIEND_REQUEST, NotificationType.fromString("FRIEND_REQUEST"))
        assertEquals(NotificationType.FRIEND_REQUEST, NotificationType.fromString("friend_request"))
        assertEquals(NotificationType.NEW_COMMENT, NotificationType.fromString("NEW_COMMENT"))
        assertEquals(NotificationType.NEW_COMMENT, NotificationType.fromString("new_comment"))
        assertEquals(NotificationType.FRIEND_REQUEST, NotificationType.fromString(null))
        assertEquals(NotificationType.FRIEND_REQUEST, NotificationType.fromString("UNKNOWN"))
    }

    @Test
    fun testBuildFriendRequestNotificationPayload() {
        val payload = NotificationRepository.buildNotificationPayload(
            notificationId = "notif_fr_1",
            recipientId = "receiver_uid",
            senderId = "sender_uid",
            senderName = "م. فهد السبيعي",
            senderAvatarUrl = "https://example.com/fahad.jpg",
            type = NotificationType.FRIEND_REQUEST,
            title = "طلب صداقة جديد",
            body = "أرسل لك م. فهد السبيعي طلب صداقة جديد",
            targetId = "req_999"
        )

        assertEquals("notif_fr_1", payload["id"])
        assertEquals("receiver_uid", payload["recipientId"])
        assertEquals("sender_uid", payload["senderId"])
        assertEquals("م. فهد السبيعي", payload["senderName"])
        assertEquals("FRIEND_REQUEST", payload["type"])
        assertEquals("req_999", payload["targetId"])
        assertFalse(payload["isRead"] as Boolean)
        assertTrue(payload.containsKey("createdAt"))
    }

    @Test
    fun testBuildNewCommentNotificationPayload() {
        val payload = NotificationRepository.buildNotificationPayload(
            notificationId = "notif_comment_1",
            recipientId = "post_author_uid",
            senderId = "commenter_uid",
            senderName = "سالم الكهربائي",
            senderAvatarUrl = "",
            type = NotificationType.NEW_COMMENT,
            title = "تعليق جديد على منشورك",
            body = "علّق سالم الكهربائي: شرح ممتاز جداً!",
            targetId = "post_456"
        )

        assertEquals("notif_comment_1", payload["id"])
        assertEquals("post_author_uid", payload["recipientId"])
        assertEquals("commenter_uid", payload["senderId"])
        assertEquals("NEW_COMMENT", payload["type"])
        assertEquals("post_456", payload["targetId"])
        assertFalse(payload["isRead"] as Boolean)
    }

    @Test
    fun testUnreadNotificationsCountCalculation() {
        val list = listOf(
            AppNotification(id = "1", type = NotificationType.FRIEND_REQUEST, isRead = false, createdAt = Date()),
            AppNotification(id = "2", type = NotificationType.NEW_COMMENT, isRead = true, createdAt = Date()),
            AppNotification(id = "3", type = NotificationType.NEW_COMMENT, isRead = false, createdAt = Date()),
            AppNotification(id = "4", type = NotificationType.FRIEND_REQUEST, isRead = true, createdAt = Date())
        )

        val unreadCount = list.count { !it.isRead }
        assertEquals(2, unreadCount)
    }
}
