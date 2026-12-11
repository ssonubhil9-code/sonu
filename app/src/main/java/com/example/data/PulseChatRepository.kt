package com.example.data

import kotlinx.coroutines.flow.Flow

class PulseChatRepository(private val dao: PulseChatDao) {

    val conversations: Flow<List<ConversationEntity>> = dao.observeConversations()
    val statusUpdates: Flow<List<StatusUpdateEntity>> = dao.observeStatusUpdates()
    val callLogs: Flow<List<CallLogEntity>> = dao.observeCallLogs()
    val starredMessages: Flow<List<MessageEntity>> = dao.observeStarredMessages()
    val userProfile: Flow<UserProfileEntity?> = dao.observeUserProfile()

    fun observeConversation(conversationId: String): Flow<ConversationEntity?> =
        dao.observeConversation(conversationId)

    fun observeMessages(conversationId: String): Flow<List<MessageEntity>> =
        dao.observeMessages(conversationId)

    suspend fun ensureSeeded() {
        if (dao.countConversations() == 0) {
            val now = System.currentTimeMillis()
            dao.upsertUserProfile(SeedData.defaultProfile())
            dao.insertConversations(SeedData.initialConversations(now))
            dao.insertMessages(SeedData.initialMessages(now))
            dao.insertStatusUpdates(SeedData.initialStatuses(now))
            dao.insertCallLogs(SeedData.initialCallLogs(now))
        }
    }

    suspend fun sendMessage(
        conversationId: String,
        body: String,
        mediaUri: String? = null,
        messageType: String = MessageEntity.TYPE_TEXT,
        voiceDurationSec: Int = 0,
        replyToSender: String? = null,
        replyToBody: String? = null
    ): Long {
        val now = System.currentTimeMillis()
        val message = MessageEntity(
            conversationId = conversationId,
            senderName = "You",
            fromMe = true,
            body = body,
            mediaUri = mediaUri,
            messageType = messageType,
            voiceDurationSec = voiceDurationSec,
            replyToSender = replyToSender,
            replyToBody = replyToBody,
            status = MessageEntity.STATUS_SENT,
            timestampMillis = now
        )
        val id = dao.insertMessage(message)
        val previewText = when (messageType) {
            MessageEntity.TYPE_IMAGE -> if (body.isNotBlank()) "Photo: $body" else "Photo"
            MessageEntity.TYPE_VOICE -> "Voice message (0:${voiceDurationSec.toString().padStart(2, '0')})"
            else -> body
        }
        dao.updateConversationPreview(
            conversationId = conversationId,
            text = previewText,
            timeMillis = now,
            fromMe = true,
            status = MessageEntity.STATUS_SENT,
            unreadCount = 0
        )
        return id
    }

    suspend fun updateOutgoingStatus(conversationId: String, messageId: Long, status: String) {
        dao.updateMessageStatus(messageId, status)
        dao.updateLastOutgoingStatus(conversationId, status)
    }

    suspend fun addIncomingReply(conversationId: String, senderName: String, body: String, incrementUnread: Int = 0) {
        val now = System.currentTimeMillis()
        dao.insertMessage(
            MessageEntity(
                conversationId = conversationId,
                senderName = senderName,
                fromMe = false,
                body = body,
                status = MessageEntity.STATUS_READ,
                timestampMillis = now
            )
        )
        val conversation = dao.getConversationById(conversationId)
        val prefix = if (conversation?.isGroup == true) "$senderName: " else ""
        dao.updateConversationPreview(
            conversationId = conversationId,
            text = "$prefix$body",
            timeMillis = now,
            fromMe = false,
            status = MessageEntity.STATUS_READ,
            unreadCount = incrementUnread
        )
    }

    suspend fun markConversationRead(conversationId: String) =
        dao.markConversationRead(conversationId)

    suspend fun togglePin(conversationId: String, pinned: Boolean) =
        dao.setPinned(conversationId, pinned)

    suspend fun toggleMute(conversationId: String, muted: Boolean) =
        dao.setMuted(conversationId, muted)

    suspend fun toggleArchive(conversationId: String, archived: Boolean) =
        dao.setArchived(conversationId, archived)

    suspend fun deleteConversation(conversationId: String) {
        dao.deleteMessagesForConversation(conversationId)
        dao.deleteConversation(conversationId)
    }

    suspend fun setMessageReaction(messageId: Long, emoji: String?) =
        dao.setMessageReaction(messageId, emoji)

    suspend fun setMessageStarred(messageId: Long, starred: Boolean) =
        dao.setMessageStarred(messageId, starred)

    suspend fun deleteMessage(messageId: Long) =
        dao.deleteMessage(messageId)

    suspend fun createConversation(
        title: String,
        subtitle: String,
        isGroup: Boolean
    ): String {
        val now = System.currentTimeMillis()
        val initials = title.trim()
            .split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "PC" }
        val palette = listOf(0xFF00897B, 0xFF1565C0, 0xFF8E24AA, 0xFFD84315, 0xFF2E7D32, 0xFF00838F)
        val color = palette[kotlin.math.abs(title.hashCode()) % palette.size]
        val id = "chat_${now}_${kotlin.math.abs(title.hashCode())}"
        dao.upsertConversation(
            ConversationEntity(
                id = id,
                title = title.trim(),
                subtitle = subtitle.trim().ifEmpty { if (isGroup) "Group chat" else "Available" },
                avatarInitials = initials,
                avatarColorHex = color,
                isGroup = isGroup,
                isOnline = !isGroup,
                lastMessageText = if (isGroup) "Group created" else "Say hello!",
                lastMessageTimeMillis = now,
                lastMessageFromMe = true,
                lastMessageStatus = MessageEntity.STATUS_READ
            )
        )
        return id
    }

    suspend fun postStatusUpdate(caption: String, mediaUri: String?, backgroundHex: Long) {
        val now = System.currentTimeMillis()
        dao.insertStatusUpdate(
            StatusUpdateEntity(
                id = "my_status_$now",
                authorName = "My status",
                avatarInitials = "ME",
                avatarColorHex = 0xFF008069,
                caption = caption,
                mediaUri = mediaUri,
                backgroundHex = backgroundHex,
                isMyStatus = true,
                isViewed = false,
                timestampMillis = now
            )
        )
    }

    suspend fun markStatusViewed(statusId: String) =
        dao.markStatusViewed(statusId)

    suspend fun logCall(
        conversation: ConversationEntity,
        isVideo: Boolean,
        durationText: String
    ) {
        dao.insertCallLog(
            CallLogEntity(
                contactName = conversation.title,
                avatarInitials = conversation.avatarInitials,
                avatarColorHex = conversation.avatarColorHex,
                conversationId = conversation.id,
                isVideo = isVideo,
                direction = CallLogEntity.DIRECTION_OUTGOING,
                durationText = durationText,
                timestampMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteCallLog(callId: Long) =
        dao.deleteCallLog(callId)

    suspend fun updateProfile(displayName: String, about: String, themeMode: String) {
        val current = dao.observeUserProfile()
        dao.upsertUserProfile(
            UserProfileEntity(
                id = 1,
                displayName = displayName.trim().ifEmpty { "Alex Mercer" },
                about = about.trim().ifEmpty { "Available" },
                phoneNumber = "+1 (555) 234-8910",
                themeMode = themeMode
            )
        )
    }
}
