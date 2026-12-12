package com.example

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.DonutLarge
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.CallLogDoc
import com.example.data.ContactDoc
import com.example.data.ConversationUiModel
import com.example.data.ModelUtils
import com.example.data.PulseChatRepository
import com.example.data.StarredMessageDoc
import com.example.data.StatusDoc
import com.example.data.UserProfileDoc
import com.example.data.authStateFlow
import com.example.data.signOutSafely
import com.example.ui.LocaleHelper
import com.example.ui.MainTab
import com.example.ui.PulseChatUiState
import com.example.ui.PulseChatViewModel
import com.example.ui.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CallOverlayDialog
import com.example.ui.screens.CallPickerSheet
import com.example.ui.screens.CallsTabScreen
import com.example.ui.screens.ChatsTabScreen
import com.example.ui.screens.ContactsTabScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.FullScreenMediaDialog
import com.example.ui.screens.GroupInfoBottomSheet
import com.example.ui.screens.NewChatBottomSheet
import com.example.ui.screens.PostStatusBottomSheet
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.StarredMessagesSheet
import com.example.ui.screens.StatusViewerDialog
import com.example.ui.screens.UpdatesTabScreen
import com.example.ui.theme.PulseChatTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val baseContext = LocalContext.current
            var selectedLanguage by remember {
                mutableStateOf(LocaleHelper.getSavedLanguage(baseContext))
            }
            val localizedContext = remember(baseContext, selectedLanguage) {
                LocaleHelper.createLocalizedContext(baseContext, selectedLanguage)
            }
            val localizedConfig = remember(localizedContext) {
                localizedContext.resources.configuration
            }
            val currentUser by remember { Firebase.auth.authStateFlow() }
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedConfig
            ) {
                val user = currentUser
                if (user == null) {
                    PulseChatTheme {
                        AuthScreen(
                            selectedLanguage = selectedLanguage,
                            onSelectLanguage = { lang ->
                                LocaleHelper.saveLanguage(baseContext, lang)
                                selectedLanguage = lang
                            },
                            onAuthSuccess = {}
                        )
                    }
                } else {
                    key(user.uid) {
                        val viewModel: PulseChatViewModel = viewModel(
                            key = user.uid,
                            factory = viewModelFactory {
                                initializer {
                                    val app = checkNotNull(this[APPLICATION_KEY])
                                    PulseChatViewModel(
                                        repository = PulseChatRepository(app),
                                        currentUserId = user.uid
                                    )
                                }
                            }
                        )

                        LaunchedEffect(user.uid) {
                            viewModel.initializeAccount(user, LocaleHelper.getSavedLanguage(baseContext))
                        }

                        val profile by viewModel.userProfile.collectAsStateWithLifecycle()
                        LaunchedEffect(profile.uid, profile.languageCode) {
                            if (profile.uid == user.uid &&
                                profile.languageCode.isNotBlank() &&
                                profile.languageCode != selectedLanguage
                            ) {
                                LocaleHelper.saveLanguage(baseContext, profile.languageCode)
                                selectedLanguage = profile.languageCode
                            }
                        }

                        val lifecycleOwner = LocalLifecycleOwner.current
                        DisposableEffect(lifecycleOwner, user.uid) {
                            val observer = LifecycleEventObserver { _, event ->
                                when (event) {
                                    Lifecycle.Event.ON_START -> viewModel.setOnlineStatus(true)
                                    Lifecycle.Event.ON_STOP -> viewModel.setOnlineStatus(false)
                                    else -> Unit
                                }
                            }
                            lifecycleOwner.lifecycle.addObserver(observer)
                            onDispose {
                                lifecycleOwner.lifecycle.removeObserver(observer)
                            }
                        }

                        val darkTheme = when (profile.themeMode) {
                            UserProfileDoc.THEME_DARK -> true
                            UserProfileDoc.THEME_LIGHT -> false
                            else -> isSystemInDarkTheme()
                        }

                        PulseChatTheme(darkTheme = darkTheme) {
                            PulseChatApp(
                                viewModel = viewModel,
                                isDarkTheme = darkTheme,
                                currentLanguage = selectedLanguage,
                                onLanguageChanged = { lang ->
                                    LocaleHelper.saveLanguage(baseContext, lang)
                                    selectedLanguage = lang
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PulseChatApp(
    viewModel: PulseChatViewModel,
    isDarkTheme: Boolean,
    currentLanguage: String,
    onLanguageChanged: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val conversationsState by viewModel.conversationsState.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val presenceMap by viewModel.peerPresenceMap.collectAsStateWithLifecycle()
    val statuses by viewModel.statuses.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val starredMessages by viewModel.starredMessages.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeConversation by viewModel.activeConversation.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val activeTypingUsers by viewModel.activeTypingUsers.collectAsStateWithLifecycle()

    val conversations = (conversationsState as? UiState.Success)?.data ?: emptyList()
    val unreadChatsCount = remember(conversations) {
        conversations.count { !it.archived && it.unreadCount > 0 }
    }

    val contactSavedMsg = stringResource(R.string.contact_added)
    val contactSelfErrMsg = stringResource(R.string.contact_self_error)
    val callLinkCopiedMsg = stringResource(R.string.call_link_copied)

    LaunchedEffect(uiState.errorMessage, uiState.infoMessage) {
        val message = uiState.errorMessage ?: uiState.infoMessage
        if (message != null) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearMessages()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isExpanded = maxWidth >= 720.dp

            if (isExpanded) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                    NavigationRail(
                        modifier = Modifier
                            .statusBarsPadding()
                            .navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        NavigationRailItem(
                            selected = uiState.selectedTab == MainTab.CHATS,
                            onClick = { viewModel.selectTab(MainTab.CHATS) },
                            icon = {
                                BadgedBox(badge = {
                                    if (unreadChatsCount > 0) {
                                        Badge { Text(unreadChatsCount.toString()) }
                                    }
                                }) {
                                    Icon(
                                        if (uiState.selectedTab == MainTab.CHATS) Icons.Filled.Chat else Icons.Outlined.Chat,
                                        contentDescription = stringResource(R.string.tab_chats)
                                    )
                                }
                            },
                            label = { Text(stringResource(R.string.tab_chats)) }
                        )
                        NavigationRailItem(
                            selected = uiState.selectedTab == MainTab.UPDATES,
                            onClick = { viewModel.selectTab(MainTab.UPDATES) },
                            icon = {
                                Icon(
                                    if (uiState.selectedTab == MainTab.UPDATES) Icons.Filled.DonutLarge else Icons.Outlined.DonutLarge,
                                    contentDescription = stringResource(R.string.tab_updates)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_updates)) }
                        )
                        NavigationRailItem(
                            selected = uiState.selectedTab == MainTab.CALLS,
                            onClick = { viewModel.selectTab(MainTab.CALLS) },
                            icon = {
                                Icon(
                                    if (uiState.selectedTab == MainTab.CALLS) Icons.Filled.Call else Icons.Outlined.Call,
                                    contentDescription = stringResource(R.string.tab_calls)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_calls)) }
                        )
                        NavigationRailItem(
                            selected = uiState.selectedTab == MainTab.CONTACTS,
                            onClick = { viewModel.selectTab(MainTab.CONTACTS) },
                            icon = {
                                Icon(
                                    if (uiState.selectedTab == MainTab.CONTACTS) Icons.Filled.Contacts else Icons.Outlined.Contacts,
                                    contentDescription = stringResource(R.string.tab_contacts)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_contacts)) }
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        IconButton(onClick = { viewModel.setShowSettingsSheet(true) }) {
                            Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    Box(
                        modifier = Modifier
                            .width(360.dp)
                            .fillMaxHeight()
                    ) {
                        HomeListPane(
                            uiState = uiState,
                            conversationsState = conversationsState,
                            contacts = contacts,
                            presenceMap = presenceMap,
                            userProfile = profile,
                            statuses = statuses,
                            callLogs = callLogs,
                            isDarkTheme = isDarkTheme,
                            unreadChatsCount = unreadChatsCount,
                            showBottomBar = false,
                            viewModel = viewModel,
                            onToggleDarkQuick = {
                                val next = if (isDarkTheme) UserProfileDoc.THEME_LIGHT else UserProfileDoc.THEME_DARK
                                viewModel.updateProfile(profile.displayName, profile.about, next, currentLanguage)
                            },
                            onSaveContact = { doc ->
                                viewModel.saveFoundContact(doc, contactSavedMsg, contactSelfErrMsg)
                            },
                            onCallLinkCopied = {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("Call Link", "https://pulsechat.app/call/${viewModel.currentUserId.take(8)}"))
                                Toast.makeText(context, callLinkCopiedMsg, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }

                    VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        val currentConvo = activeConversation
                        if (currentConvo != null) {
                            ConversationScreen(
                                conversation = currentConvo,
                                currentUserId = viewModel.currentUserId,
                                messages = activeMessages,
                                typingUsers = activeTypingUsers,
                                replyingTo = uiState.replyingTo,
                                playingVoiceId = uiState.isPlayingVoiceId,
                                showBackButton = false,
                                onBack = { viewModel.closeConversation() },
                                onMarkRead = { viewModel.markActiveMessagesRead(currentConvo.doc, it) },
                                onComposerTextChanged = { viewModel.onComposerTextChanged(currentConvo.doc, it) },
                                onSendText = { viewModel.sendTextMessage(currentConvo.doc, it) },
                                onSendImage = { uri, cap -> viewModel.sendImageMessage(context, currentConvo.doc, uri, cap) },
                                onSendVoiceNote = { viewModel.sendVoiceNote(currentConvo.doc, it) },
                                onSetReply = { viewModel.setReplyingTo(it) },
                                onReact = { msg, emoji -> viewModel.setReaction(currentConvo.doc.id, msg, emoji) },
                                onToggleStar = { viewModel.toggleStarMessage(currentConvo.doc, it) },
                                onDeleteMessage = { viewModel.deleteMessage(currentConvo.doc, it) },
                                onTogglePlayVoice = { id, dur -> viewModel.togglePlayVoice(id, dur) },
                                onStartCall = { isVideo ->
                                    viewModel.startCall(
                                        conversationId = currentConvo.doc.id,
                                        contactUid = currentConvo.peerUid ?: currentConvo.doc.id,
                                        title = currentConvo.displayTitle,
                                        avatarInitials = ModelUtils.buildInitials(currentConvo.displayTitle),
                                        avatarColorHex = currentConvo.doc.avatarColorHex,
                                        isVideo = isVideo
                                    )
                                },
                                onOpenGroupInfo = { viewModel.setShowGroupInfoSheet(true) },
                                onTogglePin = { viewModel.togglePin(currentConvo) },
                                onToggleMute = { viewModel.toggleMute(currentConvo) },
                                onToggleArchive = { viewModel.toggleArchive(currentConvo) },
                                onDeleteConversation = { viewModel.deleteConversation(currentConvo.doc) },
                                onOpenMedia = { viewModel.setFullScreenMediaData(it) }
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Box(
                                        modifier = Modifier
                                            .size(72.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ChatBubbleOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(34.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = stringResource(R.string.select_chat_prompt),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val currentConvo = activeConversation
                if (currentConvo != null) {
                    ConversationScreen(
                        conversation = currentConvo,
                        currentUserId = viewModel.currentUserId,
                        messages = activeMessages,
                        typingUsers = activeTypingUsers,
                        replyingTo = uiState.replyingTo,
                        playingVoiceId = uiState.isPlayingVoiceId,
                        showBackButton = true,
                        onBack = { viewModel.closeConversation() },
                        onMarkRead = { viewModel.markActiveMessagesRead(currentConvo.doc, it) },
                        onComposerTextChanged = { viewModel.onComposerTextChanged(currentConvo.doc, it) },
                        onSendText = { viewModel.sendTextMessage(currentConvo.doc, it) },
                        onSendImage = { uri, cap -> viewModel.sendImageMessage(context, currentConvo.doc, uri, cap) },
                        onSendVoiceNote = { viewModel.sendVoiceNote(currentConvo.doc, it) },
                        onSetReply = { viewModel.setReplyingTo(it) },
                        onReact = { msg, emoji -> viewModel.setReaction(currentConvo.doc.id, msg, emoji) },
                        onToggleStar = { viewModel.toggleStarMessage(currentConvo.doc, it) },
                        onDeleteMessage = { viewModel.deleteMessage(currentConvo.doc, it) },
                        onTogglePlayVoice = { id, dur -> viewModel.togglePlayVoice(id, dur) },
                        onStartCall = { isVideo ->
                            viewModel.startCall(
                                conversationId = currentConvo.doc.id,
                                contactUid = currentConvo.peerUid ?: currentConvo.doc.id,
                                title = currentConvo.displayTitle,
                                avatarInitials = ModelUtils.buildInitials(currentConvo.displayTitle),
                                avatarColorHex = currentConvo.doc.avatarColorHex,
                                isVideo = isVideo
                            )
                        },
                        onOpenGroupInfo = { viewModel.setShowGroupInfoSheet(true) },
                        onTogglePin = { viewModel.togglePin(currentConvo) },
                        onToggleMute = { viewModel.toggleMute(currentConvo) },
                        onToggleArchive = { viewModel.toggleArchive(currentConvo) },
                        onDeleteConversation = { viewModel.deleteConversation(currentConvo.doc) },
                        onOpenMedia = { viewModel.setFullScreenMediaData(it) }
                    )
                } else {
                    HomeListPane(
                        uiState = uiState,
                        conversationsState = conversationsState,
                        contacts = contacts,
                        presenceMap = presenceMap,
                        userProfile = profile,
                        statuses = statuses,
                        callLogs = callLogs,
                        isDarkTheme = isDarkTheme,
                        unreadChatsCount = unreadChatsCount,
                        showBottomBar = true,
                        viewModel = viewModel,
                        onToggleDarkQuick = {
                            val next = if (isDarkTheme) UserProfileDoc.THEME_LIGHT else UserProfileDoc.THEME_DARK
                            viewModel.updateProfile(profile.displayName, profile.about, next, currentLanguage)
                        },
                        onSaveContact = { doc ->
                            viewModel.saveFoundContact(doc, contactSavedMsg, contactSelfErrMsg)
                        },
                        onCallLinkCopied = {
                            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("Call Link", "https://pulsechat.app/call/${viewModel.currentUserId.take(8)}"))
                            Toast.makeText(context, callLinkCopiedMsg, Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            val bottomSnackbarPadding = if (activeConversation == null && !isExpanded) 86.dp else 16.dp
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = bottomSnackbarPadding, start = 16.dp, end = 16.dp)
            )
        }
    }

    // Dialogs & Bottom Sheets
    if (uiState.showNewChatSheet) {
        NewChatBottomSheet(
            contacts = contacts,
            lookupLoading = uiState.contactLookupLoading,
            lookupResult = uiState.contactLookupResult,
            lookupChecked = uiState.contactLookupChecked,
            onDismiss = { viewModel.setShowNewChatSheet(false) },
            onLookupHandle = { viewModel.lookupContact(it) },
            onSaveContact = { doc -> viewModel.saveFoundContact(doc, contactSavedMsg, contactSelfErrMsg) },
            onStartDirectChat = { viewModel.startDirectChatWithContact(it) },
            onCreateGroup = { title, members -> viewModel.createGroup(title, members) }
        )
    }

    if (uiState.showGroupInfoSheet) {
        val currentGroup = activeConversation
        if (currentGroup != null && currentGroup.doc.group) {
            GroupInfoBottomSheet(
                conversation = currentGroup,
                currentUserId = viewModel.currentUserId,
                userProfile = profile,
                contacts = contacts,
                presenceMap = presenceMap,
                onDismiss = { viewModel.setShowGroupInfoSheet(false) },
                onRenameGroup = { viewModel.renameActiveGroup(it) },
                onAddMembers = { viewModel.addMembersToActiveGroup(it) },
                onRemoveMember = { viewModel.removeMemberFromActiveGroup(it) },
                onLeaveGroup = { viewModel.leaveActiveGroup() }
            )
        }
    }

    if (uiState.showCallPickerSheet) {
        CallPickerSheet(
            contacts = contacts,
            conversations = conversations,
            onDismiss = { viewModel.setShowCallPickerSheet(false) },
            onStartCall = { convoId, contactUid, title, initials, colorHex, isVideo ->
                viewModel.startCall(convoId, contactUid, title, initials, colorHex, isVideo)
            }
        )
    }

    if (uiState.showPostStatusSheet) {
        PostStatusBottomSheet(
            onDismiss = { viewModel.setShowPostStatusSheet(false) },
            onPost = { caption, uri, bgHex ->
                viewModel.postStatus(context, caption, uri, bgHex)
            }
        )
    }

    uiState.viewingStatus?.let { status ->
        StatusViewerDialog(
            status = status,
            onDismiss = { viewModel.dismissStatusViewer() }
        )
    }

    uiState.activeCall?.let { call ->
        CallOverlayDialog(
            callState = call,
            onToggleMute = { viewModel.toggleCallMute() },
            onToggleSpeaker = { viewModel.toggleCallSpeaker() },
            onEndCall = { viewModel.endCall() }
        )
    }

    if (uiState.showStarredSheet) {
        StarredMessagesSheet(
            starredMessages = starredMessages,
            onDismiss = { viewModel.setShowStarredSheet(false) },
            onJumpToChat = { convoId -> viewModel.openConversation(convoId) }
        )
    }

    if (uiState.showSettingsSheet) {
        SettingsSheet(
            profile = profile,
            currentLanguage = currentLanguage,
            onDismiss = { viewModel.setShowSettingsSheet(false) },
            onSave = { name, about, mode, lang ->
                onLanguageChanged(lang)
                viewModel.updateProfile(name, about, mode, lang)
            },
            onSignOut = {
                signOutSafely(
                    credentialManager = credentialManager,
                    scope = scope,
                    beforeSignOut = { viewModel.markOfflineBeforeSignOut() },
                    onSignOutComplete = { viewModel.setShowSettingsSheet(false) }
                )
            }
        )
    }

    uiState.fullScreenMediaData?.let { mediaData ->
        FullScreenMediaDialog(
            mediaData = mediaData,
            onDismiss = { viewModel.setFullScreenMediaData(null) }
        )
    }
}

@Composable
private fun HomeListPane(
    uiState: PulseChatUiState,
    conversationsState: UiState<List<ConversationUiModel>>,
    contacts: List<ContactDoc>,
    presenceMap: Map<String, com.example.data.PresenceDoc>,
    userProfile: UserProfileDoc,
    statuses: List<StatusDoc>,
    callLogs: List<CallLogDoc>,
    isDarkTheme: Boolean,
    unreadChatsCount: Int,
    showBottomBar: Boolean,
    viewModel: PulseChatViewModel,
    onToggleDarkQuick: () -> Unit,
    onSaveContact: (com.example.data.DirectoryHandleDoc) -> Unit,
    onCallLinkCopied: () -> Unit
) {
    var showOverflowMenu by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                if (uiState.isSearchActive && uiState.selectedTab == MainTab.CHATS) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(onClick = { viewModel.setSearchActive(false) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.back_cd)
                                    )
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    if (uiState.searchQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.search_chats_hint),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    BasicTextField(
                                        value = uiState.searchQuery,
                                        onValueChange = { viewModel.updateSearchQuery(it) },
                                        singleLine = true,
                                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                                            color = MaterialTheme.colorScheme.onSurface
                                        ),
                                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("search_input_field")
                                    )
                                }
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                        Icon(
                                            Icons.Filled.Close,
                                            contentDescription = stringResource(R.string.clear_search_cd)
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(start = 18.dp, end = 6.dp, top = 10.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = when (uiState.selectedTab) {
                                MainTab.CHATS -> stringResource(R.string.app_name)
                                MainTab.UPDATES -> stringResource(R.string.tab_updates)
                                MainTab.CALLS -> stringResource(R.string.tab_calls)
                                MainTab.CONTACTS -> stringResource(R.string.tab_contacts)
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = if (uiState.selectedTab == MainTab.CHATS && !isDarkTheme) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )

                        IconButton(
                            onClick = onToggleDarkQuick,
                            modifier = Modifier.testTag("theme_toggle_button")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = stringResource(R.string.theme_toggle_cd),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        if (uiState.selectedTab == MainTab.CHATS) {
                            IconButton(
                                onClick = { viewModel.setSearchActive(true) },
                                modifier = Modifier.testTag("top_search_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Search,
                                    contentDescription = stringResource(R.string.search_cd),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Box {
                            IconButton(
                                onClick = { showOverflowMenu = true },
                                modifier = Modifier.testTag("home_more_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.MoreVert,
                                    contentDescription = stringResource(R.string.more_options_cd),
                                    tint = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            DropdownMenu(
                                expanded = showOverflowMenu,
                                onDismissRequest = { showOverflowMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.new_chat)) },
                                    onClick = { showOverflowMenu = false; viewModel.setShowNewChatSheet(true) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.starred_messages_title)) },
                                    onClick = { showOverflowMenu = false; viewModel.setShowStarredSheet(true) }
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.settings_title)) },
                                    onClick = { showOverflowMenu = false; viewModel.setShowSettingsSheet(true) }
                                )
                            }
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            }
        },
        floatingActionButton = {
            if (uiState.selectedTab != MainTab.CONTACTS) {
                FloatingActionButton(
                    onClick = {
                        when (uiState.selectedTab) {
                            MainTab.CHATS -> viewModel.setShowNewChatSheet(true)
                            MainTab.UPDATES -> viewModel.setShowPostStatusSheet(true)
                            MainTab.CALLS -> viewModel.setShowCallPickerSheet(true)
                            MainTab.CONTACTS -> Unit
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("primary_fab")
                ) {
                    Icon(
                        imageVector = when (uiState.selectedTab) {
                            MainTab.CHATS -> Icons.Filled.AddComment
                            MainTab.UPDATES -> Icons.Filled.Edit
                            MainTab.CALLS -> Icons.Filled.Call
                            MainTab.CONTACTS -> Icons.Filled.Contacts
                        },
                        contentDescription = when (uiState.selectedTab) {
                            MainTab.CHATS -> stringResource(R.string.new_chat)
                            MainTab.UPDATES -> stringResource(R.string.add_status_cd)
                            MainTab.CALLS -> stringResource(R.string.start_call_cd)
                            MainTab.CONTACTS -> stringResource(R.string.tab_contacts)
                        }
                    )
                }
            }
        },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 3.dp
                ) {
                    NavigationBarItem(
                        selected = uiState.selectedTab == MainTab.CHATS,
                        onClick = { viewModel.selectTab(MainTab.CHATS) },
                        icon = {
                            BadgedBox(badge = {
                                if (unreadChatsCount > 0) {
                                    Badge { Text(unreadChatsCount.toString()) }
                                }
                            }) {
                                Icon(
                                    imageVector = if (uiState.selectedTab == MainTab.CHATS) Icons.Filled.Chat else Icons.Outlined.Chat,
                                    contentDescription = stringResource(R.string.tab_chats)
                                )
                            }
                        },
                        label = { Text(stringResource(R.string.tab_chats)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_tab_chats")
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == MainTab.UPDATES,
                        onClick = { viewModel.selectTab(MainTab.UPDATES) },
                        icon = {
                            Icon(
                                imageVector = if (uiState.selectedTab == MainTab.UPDATES) Icons.Filled.DonutLarge else Icons.Outlined.DonutLarge,
                                contentDescription = stringResource(R.string.tab_updates)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_updates)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_tab_updates")
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == MainTab.CALLS,
                        onClick = { viewModel.selectTab(MainTab.CALLS) },
                        icon = {
                            Icon(
                                imageVector = if (uiState.selectedTab == MainTab.CALLS) Icons.Filled.Call else Icons.Outlined.Call,
                                contentDescription = stringResource(R.string.tab_calls)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_calls)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_tab_calls")
                    )
                    NavigationBarItem(
                        selected = uiState.selectedTab == MainTab.CONTACTS,
                        onClick = { viewModel.selectTab(MainTab.CONTACTS) },
                        icon = {
                            Icon(
                                imageVector = if (uiState.selectedTab == MainTab.CONTACTS) Icons.Filled.Contacts else Icons.Outlined.Contacts,
                                contentDescription = stringResource(R.string.tab_contacts)
                            )
                        },
                        label = { Text(stringResource(R.string.tab_contacts)) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.testTag("nav_tab_contacts")
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (uiState.selectedTab) {
                MainTab.CHATS -> ChatsTabScreen(
                    conversationsState = conversationsState,
                    currentUserId = viewModel.currentUserId,
                    activeConversationId = uiState.activeConversationId,
                    searchQuery = uiState.searchQuery,
                    selectedFilter = uiState.selectedFilter,
                    showArchivedOnly = uiState.showArchivedOnly,
                    onRetry = { viewModel.retrySync() },
                    onSelectFilter = { viewModel.selectFilter(it) },
                    onToggleShowArchived = { viewModel.setShowArchivedOnly(it) },
                    onOpenStarred = { viewModel.setShowStarredSheet(true) },
                    onOpenSearch = { viewModel.setSearchActive(true) },
                    onConversationClick = { viewModel.openConversation(it.doc.id) },
                    onTogglePin = { viewModel.togglePin(it) },
                    onToggleMute = { viewModel.toggleMute(it) },
                    onToggleArchive = { viewModel.toggleArchive(it) },
                    onDeleteConversation = { viewModel.deleteConversation(it.doc) }
                )
                MainTab.UPDATES -> UpdatesTabScreen(
                    statuses = statuses,
                    currentUserId = viewModel.currentUserId,
                    userProfile = userProfile,
                    onPostStatusClick = { viewModel.setShowPostStatusSheet(true) },
                    onStatusClick = { viewModel.viewStatus(it) }
                )
                MainTab.CALLS -> CallsTabScreen(
                    callLogs = callLogs,
                    onCallLogClick = { log ->
                        viewModel.startCall(
                            conversationId = log.conversationId,
                            contactUid = log.contactUid,
                            title = log.contactName,
                            avatarInitials = log.avatarInitials,
                            avatarColorHex = log.avatarColorHex,
                            isVideo = log.video
                        )
                    },
                    onDeleteCallLog = { viewModel.deleteCallLog(it) },
                    onCreateCallLink = onCallLinkCopied
                )
                MainTab.CONTACTS -> ContactsTabScreen(
                    userProfile = userProfile,
                    contacts = contacts,
                    presenceMap = presenceMap,
                    lookupLoading = uiState.contactLookupLoading,
                    lookupResult = uiState.contactLookupResult,
                    lookupChecked = uiState.contactLookupChecked,
                    onLookupHandle = { viewModel.lookupContact(it) },
                    onSaveContact = onSaveContact,
                    onDeleteContact = { viewModel.removeContact(it) },
                    onStartChat = { viewModel.startDirectChatWithContact(it) }
                )
            }
        }
    }
}
