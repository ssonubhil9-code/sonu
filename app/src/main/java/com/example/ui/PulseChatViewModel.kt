package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallLogEntity
import com.example.data.ConversationEntity
import com.example.data.MessageEntity
import com.example.data.PulseChatRepository
import com.example.data.SeedData
import com.example.data.StatusUpdateEntity
import com.example.data.UserProfileEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    CHATS, UPDATES, CALLS
}

enum class ChatFilter {
    ALL, UNREAD, GROUPS
}

data class ActiveCallState(
    val conversation: ConversationEntity,
    val isVideo: Boolean,
    val elapsedSeconds: Int = 0,
    val isMuted: Boolean = false,
    val isSpeaker: Boolean = false
)

data class PulseChatUiState(
    val selectedTab: MainTab = MainTab.CHATS,
    val activeConversationId: String? = null,
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val selectedFilter: ChatFilter = ChatFilter.ALL,
    val showArchivedOnly: Boolean = false,
    val typingConversationId: String? = null,
    val replyingTo: MessageEntity? = null,
    val viewingStatus: StatusUpdateEntity? = null,
    val activeCall: ActiveCallState? = null,
    val showNewChatSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showStarredSheet: Boolean = false,
    val showPostStatusSheet: Boolean = false,
    val fullScreenMediaUri: String? = null,
    val isPlayingVoiceId: Long? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PulseChatViewModel(
    private val repository: PulseChatRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(PulseChatUiState())
    val uiState: StateFlow<PulseChatUiState> = _uiState.asStateFlow()

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val statusUpdates: StateFlow<List<StatusUpdateEntity>> = repository.statusUpdates
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val callLogs: StateFlow<List<CallLogEntity>> = repository.callLogs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val starredMessages: StateFlow<List<MessageEntity>> = repository.starredMessages
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val userProfile: StateFlow<UserProfileEntity> = combine(
        repository.userProfile,
        MutableStateFlow(SeedData.defaultProfile())
    ) { stored, fallback -> stored ?: fallback }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SeedData.defaultProfile())

    val activeConversation: StateFlow<ConversationEntity?> = _uiState
        .flatMapLatest { state ->
            val id = state.activeConversationId
            if (id == null) flowOf(null) else repository.observeConversation(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeMessages: StateFlow<List<MessageEntity>> = _uiState
        .flatMapLatest { state ->
            val id = state.activeConversationId
            if (id == null) flowOf(emptyList()) else repository.observeMessages(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var callTimerJob: Job? = null
    private var voicePlayJob: Job? = null

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(selectedTab = tab, isSearchActive = false, searchQuery = "") }
    }

    fun openConversation(conversationId: String) {
        _uiState.update {
            it.copy(
                activeConversationId = conversationId,
                replyingTo = null,
                showStarredSheet = false
            )
        }
        viewModelScope.launch {
            repository.markConversationRead(conversationId)
        }
    }

    fun closeConversation() {
        _uiState.update { it.copy(activeConversationId = null, replyingTo = null) }
    }

    fun setSearchActive(active: Boolean) {
        _uiState.update {
            it.copy(isSearchActive = active, searchQuery = if (active) it.searchQuery else "")
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectFilter(filter: ChatFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun setShowArchivedOnly(show: Boolean) {
        _uiState.update { it.copy(showArchivedOnly = show) }
    }

    fun setReplyingTo(message: MessageEntity?) {
        _uiState.update { it.copy(replyingTo = message) }
    }

    fun sendTextMessage(conversation: ConversationEntity, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val reply = _uiState.value.replyingTo
        _uiState.update { it.copy(replyingTo = null) }

        viewModelScope.launch {
            val messageId = repository.sendMessage(
                conversationId = conversation.id,
                body = trimmed,
                replyToSender = reply?.let { if (it.fromMe) "You" else it.senderName },
                replyToBody = reply?.body
            )
            simulateDeliveryAndLocalReply(conversation, messageId, trimmed)
        }
    }

    fun sendImageMessage(conversation: ConversationEntity, uriString: String, caption: String) {
        val reply = _uiState.value.replyingTo
        _uiState.update { it.copy(replyingTo = null) }
        viewModelScope.launch {
            val messageId = repository.sendMessage(
                conversationId = conversation.id,
                body = caption.trim(),
                mediaUri = uriString,
                messageType = MessageEntity.TYPE_IMAGE,
                replyToSender = reply?.let { if (it.fromMe) "You" else it.senderName },
                replyToBody = reply?.body
            )
            simulateDeliveryAndLocalReply(conversation, messageId, "photo")
        }
    }

    fun sendVoiceNote(conversation: ConversationEntity, durationSec: Int) {
        val clamped = durationSec.coerceIn(2, 59)
        viewModelScope.launch {
            val messageId = repository.sendMessage(
                conversationId = conversation.id,
                body = "Voice message",
                messageType = MessageEntity.TYPE_VOICE,
                voiceDurationSec = clamped
            )
            simulateDeliveryAndLocalReply(conversation, messageId, "voice note")
        }
    }

    private fun simulateDeliveryAndLocalReply(
        conversation: ConversationEntity,
        messageId: Long,
        userText: String
    ) {
        viewModelScope.launch {
            delay(350)
            repository.updateOutgoingStatus(conversation.id, messageId, MessageEntity.STATUS_DELIVERED)
            delay(450)
            repository.updateOutgoingStatus(conversation.id, messageId, MessageEntity.STATUS_READ)

            // Provide a natural local-device reply so single-device chat testing feels alive
            delay(450)
            _uiState.update { it.copy(typingConversationId = conversation.id) }
            delay(1100)
            _uiState.update { it.copy(typingConversationId = null) }

            val sender = if (conversation.isGroup) {
                listOf("Maya Lin", "Liam Okafor", "Priya Sharma").random()
            } else {
                conversation.title
            }
            val replyBody = buildLocalContextualReply(userText, conversation.isGroup)
            val unread = if (_uiState.value.activeConversationId == conversation.id) 0 else 1
            repository.addIncomingReply(
                conversationId = conversation.id,
                senderName = sender,
                body = replyBody,
                incrementUnread = unread
            )
        }
    }

    private fun buildLocalContextualReply(userText: String, isGroup: Boolean): String {
        val lower = userText.lowercase()
        return when {
            lower == "photo" -> "Love that shot! Looks super crisp."
            lower == "voice note" -> "Got your voice note — loud and clear!"
            "?" in lower -> if (isGroup) "Count me in! Let's lock that in." else "Yes, works great for me! What time suits you best?"
            "hi" in lower || "hey" in lower || "hello" in lower -> "Hey! Good to hear from you. How's your day going?"
            "coffee" in lower || "lunch" in lower || "meet" in lower -> "Sounds like a plan! See you there."
            else -> listOf(
                "Got it, thanks for the update!",
                "Sounds awesome — let's do that.",
                "Totally agree! Keep me posted.",
                "Nice! Just saved that on my end."
            ).random()
        }
    }

    fun togglePin(conversation: ConversationEntity) {
        viewModelScope.launch { repository.togglePin(conversation.id, !conversation.isPinned) }
    }

    fun toggleMute(conversation: ConversationEntity) {
        viewModelScope.launch { repository.toggleMute(conversation.id, !conversation.isMuted) }
    }

    fun toggleArchive(conversation: ConversationEntity) {
        viewModelScope.launch {
            repository.toggleArchive(conversation.id, !conversation.isArchived)
            if (_uiState.value.activeConversationId == conversation.id && !conversation.isArchived) {
                closeConversation()
            }
        }
    }

    fun deleteConversation(conversation: ConversationEntity) {
        viewModelScope.launch {
            if (_uiState.value.activeConversationId == conversation.id) {
                closeConversation()
            }
            repository.deleteConversation(conversation.id)
        }
    }

    fun setReaction(message: MessageEntity, emoji: String) {
        val next = if (message.reactionEmoji == emoji) null else emoji
        viewModelScope.launch { repository.setMessageReaction(message.id, next) }
    }

    fun toggleStarMessage(message: MessageEntity) {
        viewModelScope.launch { repository.setMessageStarred(message.id, !message.isStarred) }
    }

    fun deleteMessage(message: MessageEntity) {
        viewModelScope.launch { repository.deleteMessage(message.id) }
    }

    fun togglePlayVoice(messageId: Long, durationSec: Int) {
        voicePlayJob?.cancel()
        if (_uiState.value.isPlayingVoiceId == messageId) {
            _uiState.update { it.copy(isPlayingVoiceId = null) }
            return
        }
        _uiState.update { it.copy(isPlayingVoiceId = messageId) }
        voicePlayJob = viewModelScope.launch {
            delay((durationSec.coerceAtLeast(2) * 1000L).coerceAtMost(8000L))
            _uiState.update { it.copy(isPlayingVoiceId = null) }
        }
    }

    fun createNewChat(title: String, subtitle: String, isGroup: Boolean) {
        if (title.isBlank()) return
        viewModelScope.launch {
            val id = repository.createConversation(title, subtitle, isGroup)
            _uiState.update { it.copy(showNewChatSheet = false, selectedTab = MainTab.CHATS) }
            openConversation(id)
        }
    }

    fun viewStatus(status: StatusUpdateEntity) {
        _uiState.update { it.copy(viewingStatus = status) }
        if (!status.isViewed) {
            viewModelScope.launch { repository.markStatusViewed(status.id) }
        }
    }

    fun dismissStatusViewer() {
        _uiState.update { it.copy(viewingStatus = null) }
    }

    fun postStatus(caption: String, mediaUri: String?, backgroundHex: Long) {
        if (caption.isBlank() && mediaUri == null) return
        viewModelScope.launch {
            repository.postStatusUpdate(caption.trim(), mediaUri, backgroundHex)
            _uiState.update { it.copy(showPostStatusSheet = false) }
        }
    }

    fun startCall(conversation: ConversationEntity, isVideo: Boolean) {
        callTimerJob?.cancel()
        _uiState.update {
            it.copy(
                activeCall = ActiveCallState(
                    conversation = conversation,
                    isVideo = isVideo,
                    elapsedSeconds = 0
                )
            )
        }
        callTimerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                _uiState.update { state ->
                    state.activeCall?.let { call ->
                        state.copy(activeCall = call.copy(elapsedSeconds = call.elapsedSeconds + 1))
                    } ?: state
                }
            }
        }
    }

    fun toggleCallMute() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isMuted = !call.isMuted))
            } ?: state
        }
    }

    fun toggleCallSpeaker() {
        _uiState.update { state ->
            state.activeCall?.let { call ->
                state.copy(activeCall = call.copy(isSpeaker = !call.isSpeaker))
            } ?: state
        }
    }

    fun endCall() {
        callTimerJob?.cancel()
        val call = _uiState.value.activeCall ?: return
        _uiState.update { it.copy(activeCall = null) }
        val mins = call.elapsedSeconds / 60
        val secs = call.elapsedSeconds % 60
        val durationText = if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
        viewModelScope.launch {
            repository.logCall(call.conversation, call.isVideo, durationText)
        }
    }

    fun deleteCallLog(callId: Long) {
        viewModelScope.launch { repository.deleteCallLog(callId) }
    }

    fun setShowNewChatSheet(show: Boolean) {
        _uiState.update { it.copy(showNewChatSheet = show) }
    }

    fun setShowSettingsSheet(show: Boolean) {
        _uiState.update { it.copy(showSettingsSheet = show) }
    }

    fun setShowStarredSheet(show: Boolean) {
        _uiState.update { it.copy(showStarredSheet = show) }
    }

    fun setShowPostStatusSheet(show: Boolean) {
        _uiState.update { it.copy(showPostStatusSheet = show) }
    }

    fun setFullScreenMediaUri(uri: String?) {
        _uiState.update { it.copy(fullScreenMediaUri = uri) }
    }

    fun updateProfile(displayName: String, about: String, themeMode: String) {
        viewModelScope.launch {
            repository.updateProfile(displayName, about, themeMode)
        }
    }
}
