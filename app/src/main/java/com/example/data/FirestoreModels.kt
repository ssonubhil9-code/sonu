package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Locale
import kotlin.math.abs

@Keep
@IgnoreExtraProperties
data class UserProfileDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val about: String = "Available",
    val photoUrl: String? = null,
    val handle: String = "",
    val themeMode: String = THEME_SYSTEM,
    val languageCode: String = LANG_SYSTEM,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    companion object {
        const val THEME_SYSTEM = "SYSTEM"
        const val THEME_LIGHT = "LIGHT"
        const val THEME_DARK = "DARK"

        const val LANG_SYSTEM = "system"
        const val LANG_ENGLISH = "en"
        const val LANG_HINDI = "hi"
    }
}

@Keep
@IgnoreExtraProperties
data class DirectoryHandleDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val handle: String = "",
    val displayName: String = "",
    val about: String = "",
    val photoUrl: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PresenceDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val about: String = "",
    val photoUrl: String? = null,
    val online: Boolean = false,
    @ServerTimestamp val lastSeenAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContactDoc(
    @DocumentId val id: String = "",
    val contactUid: String = "",
    val displayName: String = "",
    val handle: String = "",
    val about: String = "Available",
    val photoUrl: String? = null,
    val avatarColorHex: Long = 0xFF00897B,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val avatarInitials: String = "PC",
    val avatarColorHex: Long = 0xFF00897B,
    val group: Boolean = false,
    val createdBy: String = "",
    val memberUids: List<String> = emptyList(),
    val adminUids: List<String> = emptyList(),
    val lastMessageText: String = "",
    val lastMessageSenderId: String = "",
    val lastMessageSenderName: String = "",
    val lastMessageStatus: String = MessageDoc.STATUS_SENT,
    @ServerTimestamp val lastMessageAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatPrefDoc(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val pinned: Boolean = false,
    val muted: Boolean = false,
    val archived: Boolean = false,
    val unreadCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MessageDoc(
    @DocumentId val id: String = "",
    val conversationId: String = "",
    val memberUids: List<String> = emptyList(),
    val senderId: String = "",
    val senderName: String = "",
    val body: String = "",
    val messageType: String = TYPE_TEXT,
    val mediaData: String? = null,
    val voiceDurationSec: Long = 0L,
    val replyToSender: String? = null,
    val replyToBody: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val starredByUids: List<String> = emptyList(),
    val status: String = STATUS_SENT,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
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

@Keep
@IgnoreExtraProperties
data class TypingDoc(
    @DocumentId val id: String = "",
    val uid: String = "",
    val displayName: String = "",
    val memberUids: List<String> = emptyList(),
    val typing: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StatusDoc(
    @DocumentId val id: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val avatarInitials: String = "ME",
    val avatarColorHex: Long = 0xFF008069,
    val caption: String = "",
    val mediaData: String? = null,
    val backgroundHex: Long = 0xFF008069,
    val visibleToUids: List<String> = emptyList(),
    val seenByUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CallLogDoc(
    @DocumentId val id: String = "",
    val contactUid: String = "",
    val contactName: String = "",
    val avatarInitials: String = "PC",
    val avatarColorHex: Long = 0xFF00897B,
    val conversationId: String = "",
    val video: Boolean = false,
    val direction: String = DIRECTION_OUTGOING,
    val durationText: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    companion object {
        const val DIRECTION_INCOMING = "INCOMING"
        const val DIRECTION_OUTGOING = "OUTGOING"
        const val DIRECTION_MISSED = "MISSED"
    }
}

@Keep
@IgnoreExtraProperties
data class StarredMessageDoc(
    @DocumentId val id: String = "",
    val messageId: String = "",
    val conversationId: String = "",
    val conversationTitle: String = "",
    val senderName: String = "",
    val fromMe: Boolean = false,
    val body: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

/**
 * UI-composed conversation combining shared conversation state, per-user preferences,
 * and live peer presence for 1-on-1 threads.
 */
data class ConversationUiModel(
    val doc: ConversationDoc,
    val displayTitle: String,
    val peerUid: String?,
    val peerOnline: Boolean,
    val peerLastSeenMillis: Long?,
    val peerPhotoUrl: String?,
    val pinned: Boolean,
    val muted: Boolean,
    val archived: Boolean,
    val unreadCount: Int
)

object ModelUtils {
    private val avatarPalette = listOf(
        0xFF00897BL,
        0xFF1565C0L,
        0xFF8E24AAL,
        0xFFD84315L,
        0xFF2E7D32L,
        0xFF00838FL
    )

    fun normalizeHandleKey(raw: String): String {
        val cleaned = raw.trim().lowercase(Locale.US)
            .replace("@", "_at_")
            .replace(".", "_dot_")
            .replace(Regex("[^a-z0-9_\\-]"), "_")
            .replace(Regex("_+"), "_")
            .trim('_')
        return cleaned.take(120).ifEmpty { "user_handle" }
    }

    fun buildInitials(name: String): String {
        val parts = name.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        return parts.take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifEmpty { "PC" }
    }

    fun pickAvatarColor(seed: String): Long =
        avatarPalette[abs(seed.hashCode()) % avatarPalette.size]

    fun directConversationId(uidA: String, uidB: String): String {
        val sorted = listOf(uidA.trim(), uidB.trim()).sorted()
        return "dm_${sorted[0]}_${sorted[1]}".take(128)
    }

    fun timestampMillis(ts: Timestamp?): Long =
        ts?.toDate()?.time ?: System.currentTimeMillis()
}
