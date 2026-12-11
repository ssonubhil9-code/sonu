package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val title: String,
    val subtitle: String,
    val avatarInitials: String,
    val avatarColorHex: Long,
    val isGroup: Boolean = false,
    val isOnline: Boolean = false,
    val isPinned: Boolean = false,
    val isMuted: Boolean = false,
    val isArchived: Boolean = false,
    val unreadCount: Int = 0,
    val lastMessageText: String = "",
    val lastMessageTimeMillis: Long = System.currentTimeMillis(),
    val lastMessageFromMe: Boolean = false,
    val lastMessageStatus: String = "READ"
)

@Entity(
    tableName = "messages",
    indices = [Index(value = ["conversationId"])]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val conversationId: String,
    val senderName: String,
    val fromMe: Boolean,
    val body: String,
    val mediaUri: String? = null,
    val messageType: String = TYPE_TEXT,
    val voiceDurationSec: Int = 0,
    val replyToBody: String? = null,
    val replyToSender: String? = null,
    val reactionEmoji: String? = null,
    val isStarred: Boolean = false,
    val status: String = STATUS_READ,
    val timestampMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val TYPE_TEXT = "TEXT"
        const val TYPE_IMAGE = "IMAGE"
        const val TYPE_VOICE = "VOICE"

        const val STATUS_SENT = "SENT"
        const val STATUS_DELIVERED = "DELIVERED"
        const val STATUS_READ = "READ"
    }
}

@Entity(tableName = "status_updates")
data class StatusUpdateEntity(
    @PrimaryKey val id: String,
    val authorName: String,
    val avatarInitials: String,
    val avatarColorHex: Long,
    val caption: String,
    val drawableKey: String? = null,
    val mediaUri: String? = null,
    val backgroundHex: Long = 0xFF008069,
    val isMyStatus: Boolean = false,
    val isViewed: Boolean = false,
    val timestampMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "call_logs")
data class CallLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val contactName: String,
    val avatarInitials: String,
    val avatarColorHex: Long,
    val conversationId: String,
    val isVideo: Boolean = false,
    val direction: String = DIRECTION_OUTGOING,
    val durationText: String = "",
    val timestampMillis: Long = System.currentTimeMillis()
) {
    companion object {
        const val DIRECTION_INCOMING = "INCOMING"
        const val DIRECTION_OUTGOING = "OUTGOING"
        const val DIRECTION_MISSED = "MISSED"
    }
}

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val displayName: String,
    val about: String,
    val phoneNumber: String,
    val themeMode: String = THEME_SYSTEM
) {
    companion object {
        const val THEME_SYSTEM = "SYSTEM"
        const val THEME_LIGHT = "LIGHT"
        const val THEME_DARK = "DARK"
    }
}
