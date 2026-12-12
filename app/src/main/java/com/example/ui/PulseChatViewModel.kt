package com.example.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CallLogDoc
import com.example.data.ChatPrefDoc
import com.example.data.ContactDoc
import com.example.data.ConversationDoc
import com.example.data.ConversationUiModel
import com.example.data.DirectoryHandleDoc
import com.example.data.MessageDoc
import com.example.data.ModelUtils
import com.example.data.PresenceDoc
import com.example.data.PulseChatRepository
import com.example.data.StarredMessageDoc
import com.example.data.StatusDoc
import com.example.data.TypingDoc
import com.example.data.UserProfileDoc
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MainTab {
    CHATS, UPDATES, CALLS, CONTACTS
}

enum class ChatFilter {
    ALL, UNREAD, GROUPS
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ActiveCallState(
    val conversationId: String,
    val contactUid: String,
    val title: String,
    val avatarInitials: String,
    val avatarColorHex: Long,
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
    val replyingTo: MessageDoc? = null,
    val viewingStatus: StatusDoc? = null,
    val activeCall: ActiveCallState? = null,
    val showNewChatSheet: Boolean = false,
    val showGroupInfoSheet: Boolean = false,
    val showCallPickerSheet: Boolean = false,
    val showSettingsSheet: Boolean = false,
    val showStarredSheet: Boolean = false,
    val showPostStatusSheet: Boolean = false,
    val fullScreenMediaData: String? = null,
    val isPlayingVoiceId: String? = null,
    val contactLookupLoading: Boolean = false,
    val contactLookupResult: DirectoryHandleDoc? = null,
    val contactLookupChecked: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class PulseChatViewModel(
    private val repository: PulseChatRepository,
    val currentUserId: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(PulseChatUiState())
    val uiState: StateFlow<PulseChatUiState> = _uiState.asStateFlow()

    private val retryTrigger = MutableStateFlow(0)

    val userProfile: StateFlow<UserProfileDoc> = repository.observeUserProfile(currentUserId)
        .map { it ?: UserProfileDoc(uid = currentUserId, displayName = "PulseChat User") }
        .catch { error ->
            if (error is CancellationException && error.cause == null) throw error
            emit(UserProfileDoc(uid = currentUserId, displayName = "PulseChat User"))
        }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            UserProfileDoc(uid = currentUserId, displayName = "PulseChat User")
        )

    val contacts: StateFlow<List<ContactDoc>> = retryTrigger
        .flatMapLatest { repository.observeContacts(currentUserId) }
        .catch { error ->
            if (error is CancellationException && error.cause == null) throw error
            _uiState.update { it.copy(errorMessage = error.message ?: "Failed to sync contacts") }
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val rawConversations: Flow<List<ConversationDoc>> = retryTrigger
        .flatMapLatest { repository.observeConversations(currentUserId) }

    private val chatPrefs: Flow<List<ChatPrefDoc>> = retryTrigger
        .flatMapLatest { repository.observeChatPrefs(currentUserId) }
        .catch { error ->
            if (error is CancellationException && error.cause == null) throw error
            emit(emptyList())
        }

    // Dynamically observe live presence for all 1-on-1 chat peers and saved contacts
    val peerPresenceMap: StateFlow<Map<String, PresenceDoc>> = combine(
        rawConversations.catch { emit(emptyList()) },
        contacts
    ) { convos, contactList ->
        val dmPeers = convos.filter { !it.group }
            .mapNotNull { c -> c.memberUids.firstOrNull { it != currentUserId } }
        (dmPeers + contactList.map { it.contactUid }).distinct().take(30)
    }.flatMapLatest { uids ->
        if (uids.isEmpty()) {
            flowOf(emptyMap())
        } else {
            val flows = uids.map { uid ->
                repository.observePresence(uid).map { doc -> uid to doc }
            }
            combine(flows) { pairs ->
                pairs.mapNotNull { (uid, doc) -> doc?.let { uid to it } }.toMap()
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val conversationsState: StateFlow<UiState<List<ConversationUiModel>>> = combine(
        rawConversations,
        chatPrefs,
        peerPresenceMap,
        contacts
    ) { convos, prefs, presence, contactList ->
        val prefById = prefs.associateBy { it.conversationId }
        val contactById = contactList.associateBy { it.contactUid }
        val models = convos.map { doc ->
            val pref = prefById[doc.id]
            val peerUid = if (!doc.group) doc.memberUids.firstOrNull { it != currentUserId } else null
            val peerPres = peerUid?.let { presence[it] }
            val peerContact = peerUid?.let { contactById[it] }
            val resolvedTitle = if (!doc.group) {
                peerPres?.displayName?.takeIf { it.isNotBlank() }
                    ?: peerContact?.displayName?.takeIf { it.isNotBlank() }
                    ?: doc.title
            } else {
                doc.title
            }
            val isUnread = doc.lastMessageSenderId.isNotBlank() &&
                doc.lastMessageSenderId != currentUserId &&
                doc.lastMessageStatus != MessageDoc.STATUS_READ
            ConversationUiModel(
                doc = doc,
                displayTitle = resolvedTitle,
                peerUid = peerUid,
                peerOnline = peerPres?.online == true,
                peerLastSeenMillis = peerPres?.lastSeenAt?.toDate()?.time,
                peerPhotoUrl = peerPres?.photoUrl ?: peerContact?.photoUrl,
                pinned = pref?.pinned ?: false,
                muted = pref?.muted ?: false,
                archived = pref?.archived ?: false,
                unreadCount = if (isUnread) 1 else 0
            )
        }.sortedWith(
            compareByDescending<ConversationUiModel> { it.pinned }
                .thenByDescending { it.doc.lastMessageAt?.toDate()?.time ?: 0L }
        )
        UiState.Success(models) as UiState<List<ConversationUiModel>>
    }.catch { error ->
        if (error is CancellationException && error.cause == null) throw error
        emit(UiState.Error(error.message ?: "Failed to load conversations"))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val activeConversation: StateFlow<ConversationUiModel?> = combine(
        _uiState,
        conversationsState
    ) { state, convosState ->
        val id = state.activeConversationId ?: return@combine null
        (convosState as? UiState.Success)?.data?.firstOrNull { it.doc.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val activeMessages: StateFlow<List<MessageDoc>> = _uiState
        .map { it.activeConversationId }
        .flatMapLatest { cid ->
            if (cid == null) flowOf(emptyList())
            else repository.observeMessages(cid, currentUserId)
                .catch { error ->
                    if (error is CancellationException && error.cause == null) throw error
                    _uiState.update { it.copy(errorMessage = error.message ?: "Failed to load messages") }
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeTypingUsers: StateFlow<List<TypingDoc>> = _uiState
        .map { it.activeConversationId }
        .flatMapLatest { cid ->
            if (cid == null) flowOf(emptyList())
            else repository.observeTyping(cid, currentUserId)
                .map { list -> list.filter { it.uid != currentUserId && it.typing } }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val statuses: StateFlow<List<StatusDoc>> = retryTrigger
        .flatMapLatest { repository.observeStatuses(currentUserId) }
        .catch { error ->
            if (error is CancellationException && error.cause == null) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val callLogs: StateFlow<List<CallLogDoc>> = retryTrigger
        .flatMapLatest { repository.observeCallLogs(currentUserId) }
        .catch { error ->
            if (error is CancellationException && error.cause == null) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val starredMessages: StateFlow<List<StarredMessageDoc>> = retryTrigger
        .flatMapLatest { repository.observeStarredMessages(currentUserId) }
        .catch { error ->
            if (error is CancellationException && error.cause == null) throw error
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var callTimerJob: Job? = null
    private var voicePlayJob: Job? = null
    private var typingClearJob: Job? = null

    fun initializeAccount(firebaseUser: FirebaseUser, savedLang: String) {
        viewModelScope.launch {
            repository.ensureSignedInUserInitialized(firebaseUser, savedLang)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Account setup failed") }
                }
        }
    }

    fun setOnlineStatus(online: Boolean) {
        viewModelScope.launch {
            val profile = userProfile.value
            repository.setPresenceOnline(
                uid = currentUserId,
                online = online,
                displayName = profile.displayName.ifBlank { "PulseChat User" },
                about = profile.about,
                photoUrl = profile.photoUrl
            )
        }
    }

    suspend fun markOfflineBeforeSignOut() {
        typingClearJob?.cancel()
        callTimerJob?.cancel()
        voicePlayJob?.cancel()
        activeConversation.value?.doc?.let { convo ->
            repository.setTyping(convo, isTyping = false, myName = userProfile.value.displayName)
        }
        val profile = userProfile.value
        repository.setPresenceOnline(
            uid = currentUserId,
            online = false,
            displayName = profile.displayName.ifBlank { "PulseChat User" },
            about = profile.about,
            photoUrl = profile.photoUrl
        )
    }

    fun retrySync() {
        retryTrigger.update { it + 1 }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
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
    }

    fun closeConversation() {
        val current = activeConversation.value?.doc
        typingClearJob?.cancel()
        if (current != null) {
            viewModelScope.launch {
                repository.setTyping(current, isTyping = false, myName = userProfile.value.displayName)
            }
        }
        _uiState.update {
            it.copy(
                activeConversationId = null,
                replyingTo = null,
                showGroupInfoSheet = false
            )
        }
    }

    fun markActiveMessagesRead(conversation: ConversationDoc, messages: List<MessageDoc>) {
        val hasUnread = messages.any { it.senderId != currentUserId && it.status != MessageDoc.STATUS_READ } ||
            (conversation.lastMessageSenderId != currentUserId && conversation.lastMessageStatus != MessageDoc.STATUS_READ)
        if (!hasUnread) return
        viewModelScope.launch {
            repository.markConversationMessagesRead(conversation, messages)
        }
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

    fun setReplyingTo(message: MessageDoc?) {
        _uiState.update { it.copy(replyingTo = message) }
    }

    fun onComposerTextChanged(conversation: ConversationDoc, text: String) {
        typingClearJob?.cancel()
        val myName = userProfile.value.displayName
        if (text.isBlank()) {
            viewModelScope.launch { repository.setTyping(conversation, isTyping = false, myName = myName) }
            return
        }
        viewModelScope.launch { repository.setTyping(conversation, isTyping = true, myName = myName) }
        typingClearJob = viewModelScope.launch {
            delay(2500L)
            repository.setTyping(conversation, isTyping = false, myName = myName)
        }
    }

    fun sendTextMessage(conversation: ConversationDoc, text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val reply = _uiState.value.replyingTo
        _uiState.update { it.copy(replyingTo = null) }
        typingClearJob?.cancel()
        viewModelScope.launch {
            repository.sendMessage(
                conversation = conversation,
                myName = userProfile.value.displayName,
                body = trimmed,
                replyToSender = reply?.let { if (it.senderId == currentUserId) "You" else it.senderName },
                replyToBody = reply?.body
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to send message") }
            }
        }
    }

    fun sendImageMessage(context: Context, conversation: ConversationDoc, uri: Uri, caption: String) {
        val reply = _uiState.value.replyingTo
        _uiState.update { it.copy(replyingTo = null) }
        viewModelScope.launch {
            val encoded = repository.encodeCompressedThumbnail(context, uri)
            if (encoded == null) {
                _uiState.update { it.copy(errorMessage = "Image is too large or unreadable") }
                return@launch
            }
            repository.sendMessage(
                conversation = conversation,
                myName = userProfile.value.displayName,
                body = caption.trim(),
                messageType = MessageDoc.TYPE_IMAGE,
                mediaData = encoded,
                replyToSender = reply?.let { if (it.senderId == currentUserId) "You" else it.senderName },
                replyToBody = reply?.body
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to send photo") }
            }
        }
    }

    fun sendVoiceNote(conversation: ConversationDoc, durationSec: Int) {
        val clamped = durationSec.coerceIn(2, 59)
        viewModelScope.launch {
            repository.sendMessage(
                conversation = conversation,
                myName = userProfile.value.displayName,
                body = "Voice message",
                messageType = MessageDoc.TYPE_VOICE,
                voiceDurationSec = clamped
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to send voice note") }
            }
        }
    }

    fun deleteMessage(conversation: ConversationDoc, message: MessageDoc) {
        viewModelScope.launch {
            repository.deleteMessage(conversation, message)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Could not delete message") }
                }
        }
    }

    fun setReaction(conversationId: String, message: MessageDoc, emoji: String) {
        viewModelScope.launch {
            repository.setMessageReaction(conversationId, message, emoji)
        }
    }

    fun toggleStarMessage(conversation: ConversationDoc, message: MessageDoc) {
        viewModelScope.launch {
            repository.toggleStarMessage(conversation, message)
        }
    }

    fun togglePlayVoice(messageId: String, durationSec: Int) {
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

    fun togglePin(item: ConversationUiModel) {
        viewModelScope.launch {
            repository.updateChatPref(item.doc.id, pinned = !item.pinned)
        }
    }

    fun toggleMute(item: ConversationUiModel) {
        viewModelScope.launch {
            repository.updateChatPref(item.doc.id, muted = !item.muted)
        }
    }

    fun toggleArchive(item: ConversationUiModel) {
        viewModelScope.launch {
            val nextArchived = !item.archived
            repository.updateChatPref(item.doc.id, archived = nextArchived)
            if (_uiState.value.activeConversationId == item.doc.id && nextArchived) {
                closeConversation()
            }
        }
    }

    fun deleteConversation(conversation: ConversationDoc) {
        viewModelScope.launch {
            if (_uiState.value.activeConversationId == conversation.id) {
                closeConversation()
            }
            repository.deleteConversation(conversation.id)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Only group creator/admin can delete") }
                }
        }
    }

    // --- Contacts & Group Management ---

    fun lookupContact(rawHandle: String) {
        _uiState.update { it.copy(contactLookupLoading = true, contactLookupChecked = false, contactLookupResult = null) }
        viewModelScope.launch {
            repository.lookupContactByHandle(rawHandle)
                .onSuccess { doc ->
                    _uiState.update {
                        it.copy(
                            contactLookupLoading = false,
                            contactLookupChecked = true,
                            contactLookupResult = doc
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            contactLookupLoading = false,
                            contactLookupChecked = true,
                            errorMessage = err.localizedMessage ?: "Lookup failed"
                        )
                    }
                }
        }
    }

    fun saveFoundContact(handleDoc: DirectoryHandleDoc, savedMsg: String, selfErrorMsg: String) {
        if (handleDoc.uid == currentUserId) {
            _uiState.update { it.copy(errorMessage = selfErrorMsg) }
            return
        }
        viewModelScope.launch {
            repository.saveContact(handleDoc)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            infoMessage = savedMsg,
                            contactLookupResult = null,
                            contactLookupChecked = false
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to save contact") }
                }
        }
    }

    fun removeContact(contactUid: String) {
        viewModelScope.launch {
            repository.deleteContact(contactUid)
        }
    }

    fun startDirectChatWithContact(contact: ContactDoc) {
        viewModelScope.launch {
            repository.startDirectChat(contact, userProfile.value.displayName)
                .onSuccess { cid ->
                    _uiState.update { it.copy(showNewChatSheet = false, selectedTab = MainTab.CHATS) }
                    openConversation(cid)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to start chat") }
                }
        }
    }

    fun createGroup(title: String, members: List<ContactDoc>) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.createGroupChat(title, members, userProfile.value.displayName)
                .onSuccess { cid ->
                    _uiState.update { it.copy(showNewChatSheet = false, selectedTab = MainTab.CHATS) }
                    openConversation(cid)
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to create group") }
                }
        }
    }

    fun addMembersToActiveGroup(members: List<ContactDoc>) {
        val convo = activeConversation.value?.doc ?: return
        viewModelScope.launch {
            repository.addGroupMembers(convo, members)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to add members") }
                }
        }
    }

    fun removeMemberFromActiveGroup(targetUid: String) {
        val convo = activeConversation.value?.doc ?: return
        viewModelScope.launch {
            repository.removeGroupMember(convo, targetUid)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to remove member") }
                }
        }
    }

    fun renameActiveGroup(newTitle: String) {
        val convo = activeConversation.value?.doc ?: return
        viewModelScope.launch {
            repository.renameGroup(convo, newTitle)
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to rename group") }
                }
        }
    }

    fun leaveActiveGroup() {
        val convo = activeConversation.value?.doc ?: return
        viewModelScope.launch {
            repository.leaveGroup(convo)
                .onSuccess { closeConversation() }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to leave group") }
                }
        }
    }

    // --- Statuses & Calls ---

    fun viewStatus(status: StatusDoc) {
        _uiState.update { it.copy(viewingStatus = status) }
        if (currentUserId !in status.seenByUids) {
            viewModelScope.launch { repository.markStatusViewed(status) }
        }
    }

    fun dismissStatusViewer() {
        _uiState.update { it.copy(viewingStatus = null) }
    }

    fun postStatus(context: Context, caption: String, mediaUri: Uri?, backgroundHex: Long) {
        if (caption.isBlank() && mediaUri == null) return
        viewModelScope.launch {
            val encoded = if (mediaUri != null) {
                repository.encodeCompressedThumbnail(context, mediaUri).also {
                    if (it == null) {
                        _uiState.update { s -> s.copy(errorMessage = "Image too large; choose a smaller photo") }
                        return@launch
                    }
                }
            } else null

            val contactUids = contacts.value.map { it.contactUid }
            repository.postStatusUpdate(
                caption = caption.trim(),
                mediaData = encoded,
                backgroundHex = backgroundHex,
                contactUids = contactUids,
                myName = userProfile.value.displayName
            ).onSuccess {
                _uiState.update { it.copy(showPostStatusSheet = false) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to share status") }
            }
        }
    }

    fun startCall(
        conversationId: String,
        contactUid: String,
        title: String,
        avatarInitials: String,
        avatarColorHex: Long,
        isVideo: Boolean
    ) {
        callTimerJob?.cancel()
        _uiState.update {
            it.copy(
                showCallPickerSheet = false,
                activeCall = ActiveCallState(
                    conversationId = conversationId,
                    contactUid = contactUid,
                    title = title,
                    avatarInitials = avatarInitials,
                    avatarColorHex = avatarColorHex,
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
            repository.logCall(
                contactUid = call.contactUid,
                contactName = call.title,
                initials = call.avatarInitials,
                colorHex = call.avatarColorHex,
                conversationId = call.conversationId,
                isVideo = call.isVideo,
                durationText = durationText
            )
        }
    }

    fun deleteCallLog(callId: String) {
        viewModelScope.launch {
            repository.deleteCallLog(callId)
        }
    }

    fun updateProfile(displayName: String, about: String, themeMode: String, languageCode: String) {
        viewModelScope.launch {
            repository.updateProfileAndPreferences(
                currentProfile = userProfile.value,
                displayName = displayName,
                about = about,
                themeMode = themeMode,
                languageCode = languageCode
            ).onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to save settings") }
            }
        }
    }

    fun setShowNewChatSheet(show: Boolean) {
        _uiState.update { it.copy(showNewChatSheet = show) }
    }

    fun setShowGroupInfoSheet(show: Boolean) {
        _uiState.update { it.copy(showGroupInfoSheet = show) }
    }

    fun setShowCallPickerSheet(show: Boolean) {
        _uiState.update { it.copy(showCallPickerSheet = show) }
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

    fun setFullScreenMediaData(data: String?) {
        _uiState.update { it.copy(fullScreenMediaData = data) }
    }

    override fun onCleared() {
        super.onCleared()
        callTimerJob?.cancel()
        voicePlayJob?.cancel()
        typingClearJob?.cancel()
    }
}
