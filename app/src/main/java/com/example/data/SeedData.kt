package com.example.data

object SeedData {

    fun defaultProfile(): UserProfileEntity = UserProfileEntity(
        id = 1,
        displayName = "Alex Mercer",
        about = "Available • Building things that matter",
        phoneNumber = "+1 (555) 234-8910",
        themeMode = UserProfileEntity.THEME_SYSTEM
    )

    fun initialConversations(now: Long): List<ConversationEntity> = listOf(
        ConversationEntity(
            id = "maya_lin",
            title = "Maya Lin",
            subtitle = "+1 (555) 892-1140 • Product Designer",
            avatarInitials = "ML",
            avatarColorHex = 0xFF00897B,
            isGroup = false,
            isOnline = true,
            isPinned = true,
            unreadCount = 2,
            lastMessageText = "Just sent the updated trail photos from Mount Rainier!",
            lastMessageTimeMillis = now - 4 * 60_000L,
            lastMessageFromMe = false,
            lastMessageStatus = MessageEntity.STATUS_READ
        ),
        ConversationEntity(
            id = "weekend_crew",
            title = "Weekend Trail Crew",
            subtitle = "You, Maya, Liam, Priya, Noah",
            avatarInitials = "WT",
            avatarColorHex = 0xFF2E7D32,
            isGroup = true,
            isOnline = true,
            isPinned = true,
            unreadCount = 3,
            lastMessageText = "Liam: Packing extra espresso shots for sunrise!",
            lastMessageTimeMillis = now - 22 * 60_000L,
            lastMessageFromMe = false,
            lastMessageStatus = MessageEntity.STATUS_READ
        ),
        ConversationEntity(
            id = "liam_okafor",
            title = "Liam Okafor",
            subtitle = "+1 (555) 441-9023 • Coffee & Bikes",
            avatarInitials = "LO",
            avatarColorHex = 0xFF1565C0,
            isGroup = false,
            isOnline = false,
            isPinned = false,
            unreadCount = 0,
            lastMessageText = "Sounds great, let's meet at 8:30 AM sharp.",
            lastMessageTimeMillis = now - 2 * 3_600_000L,
            lastMessageFromMe = true,
            lastMessageStatus = MessageEntity.STATUS_READ
        ),
        ConversationEntity(
            id = "priya_sharma",
            title = "Priya Sharma",
            subtitle = "+1 (555) 603-7712 • At the studio",
            avatarInitials = "PS",
            avatarColorHex = 0xFF8E24AA,
            isGroup = false,
            isOnline = true,
            isPinned = false,
            unreadCount = 1,
            lastMessageText = "Voice message (0:14)",
            lastMessageTimeMillis = now - 5 * 3_600_000L,
            lastMessageFromMe = false,
            lastMessageStatus = MessageEntity.STATUS_DELIVERED
        ),
        ConversationEntity(
            id = "design_sprint",
            title = "Design Sprint 2026",
            subtitle = "You, Maya, Elena, Marcus",
            avatarInitials = "DS",
            avatarColorHex = 0xFFD84315,
            isGroup = true,
            isOnline = false,
            isPinned = false,
            isMuted = true,
            unreadCount = 0,
            lastMessageText = "You: Prototype is ready for review",
            lastMessageTimeMillis = now - 18 * 3_600_000L,
            lastMessageFromMe = true,
            lastMessageStatus = MessageEntity.STATUS_DELIVERED
        ),
        ConversationEntity(
            id = "elena_rostova",
            title = "Elena Rostova",
            subtitle = "+1 (555) 774-3190 • Traveling",
            avatarInitials = "ER",
            avatarColorHex = 0xFF00838F,
            isGroup = false,
            isOnline = false,
            isPinned = false,
            unreadCount = 0,
            lastMessageText = "Thank you for sending the boarding pass details!",
            lastMessageTimeMillis = now - 36 * 3_600_000L,
            lastMessageFromMe = false,
            lastMessageStatus = MessageEntity.STATUS_READ
        ),
        ConversationEntity(
            id = "noah_chen",
            title = "Noah Chen",
            subtitle = "+1 (555) 318-5521 • Hey there!",
            avatarInitials = "NC",
            avatarColorHex = 0xFF5D4037,
            isGroup = false,
            isOnline = false,
            isPinned = false,
            isArchived = true,
            unreadCount = 0,
            lastMessageText = "Catch you next week!",
            lastMessageTimeMillis = now - 72 * 3_600_000L,
            lastMessageFromMe = true,
            lastMessageStatus = MessageEntity.STATUS_READ
        )
    )

    fun initialMessages(now: Long): List<MessageEntity> = listOf(
        // Maya Lin
        MessageEntity(
            conversationId = "maya_lin",
            senderName = "Maya Lin",
            fromMe = false,
            body = "Hey! Are we still on for the ridge hike this Saturday?",
            timestampMillis = now - 95 * 60_000L
        ),
        MessageEntity(
            conversationId = "maya_lin",
            senderName = "You",
            fromMe = true,
            body = "Yes! Weather looks super clear all morning.",
            status = MessageEntity.STATUS_READ,
            timestampMillis = now - 85 * 60_000L
        ),
        MessageEntity(
            conversationId = "maya_lin",
            senderName = "Maya Lin",
            fromMe = false,
            body = "Awesome, bringing my camera too. Wait till you see the lake.",
            reactionEmoji = "❤️",
            isStarred = true,
            timestampMillis = now - 10 * 60_000L
        ),
        MessageEntity(
            conversationId = "maya_lin",
            senderName = "Maya Lin",
            fromMe = false,
            body = "Just sent the updated trail photos from Mount Rainier!",
            timestampMillis = now - 4 * 60_000L
        ),

        // Weekend Trail Crew
        MessageEntity(
            conversationId = "weekend_crew",
            senderName = "Priya Sharma",
            fromMe = false,
            body = "Who's bringing snacks for the summit break?",
            timestampMillis = now - 55 * 60_000L
        ),
        MessageEntity(
            conversationId = "weekend_crew",
            senderName = "You",
            fromMe = true,
            body = "I've got trail mix, mandarin oranges, and electrolyte packs!",
            replyToSender = "Priya Sharma",
            replyToBody = "Who's bringing snacks for the summit break?",
            status = MessageEntity.STATUS_READ,
            reactionEmoji = "👍",
            timestampMillis = now - 42 * 60_000L
        ),
        MessageEntity(
            conversationId = "weekend_crew",
            senderName = "Maya Lin",
            fromMe = false,
            body = "Trailhead parking fills up fast, let's roll by 6:45 AM.",
            timestampMillis = now - 30 * 60_000L
        ),
        MessageEntity(
            conversationId = "weekend_crew",
            senderName = "Liam Okafor",
            fromMe = false,
            body = "Packing extra espresso shots for sunrise!",
            timestampMillis = now - 22 * 60_000L
        ),

        // Liam Okafor
        MessageEntity(
            conversationId = "liam_okafor",
            senderName = "Liam Okafor",
            fromMe = false,
            body = "Found that new roastery near Pike Street. Want to grab coffee before work?",
            timestampMillis = now - 3 * 3_600_000L
        ),
        MessageEntity(
            conversationId = "liam_okafor",
            senderName = "You",
            fromMe = true,
            body = "Sounds great, let's meet at 8:30 AM sharp.",
            status = MessageEntity.STATUS_READ,
            timestampMillis = now - 2 * 3_600_000L
        ),

        // Priya Sharma
        MessageEntity(
            conversationId = "priya_sharma",
            senderName = "Priya Sharma",
            fromMe = false,
            body = "Quick update on the acoustic mix for tonight's session",
            messageType = MessageEntity.TYPE_VOICE,
            voiceDurationSec = 14,
            timestampMillis = now - 5 * 3_600_000L
        ),

        // Design Sprint
        MessageEntity(
            conversationId = "design_sprint",
            senderName = "Elena Rostova",
            fromMe = false,
            body = "Updated the typography tokens and dark surface contrast.",
            timestampMillis = now - 20 * 3_600_000L
        ),
        MessageEntity(
            conversationId = "design_sprint",
            senderName = "You",
            fromMe = true,
            body = "Prototype is ready for review",
            status = MessageEntity.STATUS_DELIVERED,
            timestampMillis = now - 18 * 3_600_000L
        ),

        // Elena
        MessageEntity(
            conversationId = "elena_rostova",
            senderName = "Elena Rostova",
            fromMe = false,
            body = "Thank you for sending the boarding pass details!",
            isStarred = true,
            timestampMillis = now - 36 * 3_600_000L
        ),

        // Noah
        MessageEntity(
            conversationId = "noah_chen",
            senderName = "You",
            fromMe = true,
            body = "Catch you next week!",
            status = MessageEntity.STATUS_READ,
            timestampMillis = now - 72 * 3_600_000L
        )
    )

    fun initialStatuses(now: Long): List<StatusUpdateEntity> = listOf(
        StatusUpdateEntity(
            id = "status_maya",
            authorName = "Maya Lin",
            avatarInitials = "ML",
            avatarColorHex = 0xFF00897B,
            caption = "Golden hour above the clouds at 6,800 ft",
            drawableKey = "travel",
            isMyStatus = false,
            isViewed = false,
            timestampMillis = now - 35 * 60_000L
        ),
        StatusUpdateEntity(
            id = "status_liam",
            authorName = "Liam Okafor",
            avatarInitials = "LO",
            avatarColorHex = 0xFF1565C0,
            caption = "Morning ritual before the ride",
            drawableKey = "coffee",
            isMyStatus = false,
            isViewed = false,
            timestampMillis = now - 2 * 3_600_000L
        ),
        StatusUpdateEntity(
            id = "status_priya",
            authorName = "Priya Sharma",
            avatarInitials = "PS",
            avatarColorHex = 0xFF8E24AA,
            caption = "Acoustic set tonight at 8 PM — drop by if you're downtown!",
            backgroundHex = 0xFF512DA8,
            isMyStatus = false,
            isViewed = true,
            timestampMillis = now - 6 * 3_600_000L
        )
    )

    fun initialCallLogs(now: Long): List<CallLogEntity> = listOf(
        CallLogEntity(
            contactName = "Maya Lin",
            avatarInitials = "ML",
            avatarColorHex = 0xFF00897B,
            conversationId = "maya_lin",
            isVideo = true,
            direction = CallLogEntity.DIRECTION_INCOMING,
            durationText = "6m 42s",
            timestampMillis = now - 90 * 60_000L
        ),
        CallLogEntity(
            contactName = "Priya Sharma",
            avatarInitials = "PS",
            avatarColorHex = 0xFF8E24AA,
            conversationId = "priya_sharma",
            isVideo = false,
            direction = CallLogEntity.DIRECTION_MISSED,
            durationText = "Missed",
            timestampMillis = now - 4 * 3_600_000L
        ),
        CallLogEntity(
            contactName = "Liam Okafor",
            avatarInitials = "LO",
            avatarColorHex = 0xFF1565C0,
            conversationId = "liam_okafor",
            isVideo = false,
            direction = CallLogEntity.DIRECTION_OUTGOING,
            durationText = "3m 15s",
            timestampMillis = now - 26 * 3_600_000L
        )
    )
}
