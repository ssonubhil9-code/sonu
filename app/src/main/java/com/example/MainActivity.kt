package com.example

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Chat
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.PulseChatDatabase
import com.example.data.PulseChatRepository
import com.example.data.UserProfileEntity
import com.example.ui.MainTab
import com.example.ui.PulseChatViewModel
import com.example.ui.screens.CallOverlayDialog
import com.example.ui.screens.CallsTabScreen
import com.example.ui.screens.ChatsTabScreen
import com.example.ui.screens.ConversationScreen
import com.example.ui.screens.FullScreenMediaDialog
import com.example.ui.screens.NewChatBottomSheet
import com.example.ui.screens.PostStatusBottomSheet
import com.example.ui.screens.SettingsSheet
import com.example.ui.screens.StarredMessagesSheet
import com.example.ui.screens.StatusViewerDialog
import com.example.ui.screens.UpdatesTabScreen
import com.example.ui.theme.PulseChatTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: PulseChatViewModel = viewModel(
                factory = viewModelFactory {
                    initializer {
                        val app = checkNotNull(this[APPLICATION_KEY])
                        val db = PulseChatDatabase.getInstance(app)
                        PulseChatViewModel(PulseChatRepository(db.pulseChatDao()))
                    }
                }
            )
            val profile by viewModel.userProfile.collectAsStateWithLifecycle()
            val darkTheme = when (profile.themeMode) {
                UserProfileEntity.THEME_DARK -> true
                UserProfileEntity.THEME_LIGHT -> false
                else -> isSystemInDarkTheme()
            }

            PulseChatTheme(darkTheme = darkTheme) {
                PulseChatApp(viewModel = viewModel, isDarkTheme = darkTheme)
            }
        }
    }
}

@Composable
fun PulseChatApp(
    viewModel: PulseChatViewModel,
    isDarkTheme: Boolean
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val statuses by viewModel.statusUpdates.collectAsStateWithLifecycle()
    val callLogs by viewModel.callLogs.collectAsStateWithLifecycle()
    val starredMessages by viewModel.starredMessages.collectAsStateWithLifecycle()
    val profile by viewModel.userProfile.collectAsStateWithLifecycle()
    val activeConversation by viewModel.activeConversation.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()

    val unreadChatsCount = remember(conversations) {
        conversations.count { !it.isArchived && it.unreadCount > 0 }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 720.dp

        if (isExpanded) {
            // Canonical Adaptive List-Detail + NavigationRail Layout for Tablets & Foldables
            Row(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                NavigationRail(
                    modifier = Modifier.statusBarsPadding().navigationBarsPadding(),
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
                    Spacer(modifier = Modifier.weight(1f))
                    IconButton(onClick = { viewModel.setShowSettingsSheet(true) }) {
                        Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                Box(modifier = Modifier.width(360.dp).fillMaxHeight()) {
                    HomeListPane(
                        uiState = uiState,
                        conversations = conversations,
                        statuses = statuses,
                        callLogs = callLogs,
                        isDarkTheme = isDarkTheme,
                        unreadChatsCount = unreadChatsCount,
                        showBottomBar = false,
                        viewModel = viewModel,
                        onToggleDarkQuick = {
                            val next = if (isDarkTheme) UserProfileEntity.THEME_LIGHT else UserProfileEntity.THEME_DARK
                            viewModel.updateProfile(profile.displayName, profile.about, next)
                        }
                    )
                }

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    val currentConvo = activeConversation
                    if (currentConvo != null) {
                        ConversationScreen(
                            conversation = currentConvo,
                            messages = activeMessages,
                            isTyping = uiState.typingConversationId == currentConvo.id,
                            replyingTo = uiState.replyingTo,
                            playingVoiceId = uiState.isPlayingVoiceId,
                            showBackButton = false,
                            onBack = { viewModel.closeConversation() },
                            onSendText = { viewModel.sendTextMessage(currentConvo, it) },
                            onSendImage = { uri, cap -> viewModel.sendImageMessage(currentConvo, uri, cap) },
                            onSendVoiceNote = { viewModel.sendVoiceNote(currentConvo, it) },
                            onSetReply = { viewModel.setReplyingTo(it) },
                            onReact = { msg, emoji -> viewModel.setReaction(msg, emoji) },
                            onToggleStar = { viewModel.toggleStarMessage(it) },
                            onDeleteMessage = { viewModel.deleteMessage(it) },
                            onTogglePlayVoice = { id, dur -> viewModel.togglePlayVoice(id, dur) },
                            onStartCall = { isVideo -> viewModel.startCall(currentConvo, isVideo) },
                            onTogglePin = { viewModel.togglePin(currentConvo) },
                            onToggleMute = { viewModel.toggleMute(currentConvo) },
                            onToggleArchive = { viewModel.toggleArchive(currentConvo) },
                            onDeleteConversation = { viewModel.deleteConversation(currentConvo) },
                            onOpenMedia = { viewModel.setFullScreenMediaUri(it) }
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
            // Compact Phone Single-Pane Layout
            val currentConvo = activeConversation
            if (currentConvo != null) {
                ConversationScreen(
                    conversation = currentConvo,
                    messages = activeMessages,
                    isTyping = uiState.typingConversationId == currentConvo.id,
                    replyingTo = uiState.replyingTo,
                    playingVoiceId = uiState.isPlayingVoiceId,
                    showBackButton = true,
                    onBack = { viewModel.closeConversation() },
                    onSendText = { viewModel.sendTextMessage(currentConvo, it) },
                    onSendImage = { uri, cap -> viewModel.sendImageMessage(currentConvo, uri, cap) },
                    onSendVoiceNote = { viewModel.sendVoiceNote(currentConvo, it) },
                    onSetReply = { viewModel.setReplyingTo(it) },
                    onReact = { msg, emoji -> viewModel.setReaction(msg, emoji) },
                    onToggleStar = { viewModel.toggleStarMessage(it) },
                    onDeleteMessage = { viewModel.deleteMessage(it) },
                    onTogglePlayVoice = { id, dur -> viewModel.togglePlayVoice(id, dur) },
                    onStartCall = { isVideo -> viewModel.startCall(currentConvo, isVideo) },
                    onTogglePin = { viewModel.togglePin(currentConvo) },
                    onToggleMute = { viewModel.toggleMute(currentConvo) },
                    onToggleArchive = { viewModel.toggleArchive(currentConvo) },
                    onDeleteConversation = { viewModel.deleteConversation(currentConvo) },
                    onOpenMedia = { viewModel.setFullScreenMediaUri(it) }
                )
            } else {
                HomeListPane(
                    uiState = uiState,
                    conversations = conversations,
                    statuses = statuses,
                    callLogs = callLogs,
                    isDarkTheme = isDarkTheme,
                    unreadChatsCount = unreadChatsCount,
                    showBottomBar = true,
                    viewModel = viewModel,
                    onToggleDarkQuick = {
                        val next = if (isDarkTheme) UserProfileEntity.THEME_LIGHT else UserProfileEntity.THEME_DARK
                        viewModel.updateProfile(profile.displayName, profile.about, next)
                    }
                )
            }
        }
    }

    // Dialogs & Bottom Sheets
    if (uiState.showNewChatSheet) {
        NewChatBottomSheet(
            onDismiss = { viewModel.setShowNewChatSheet(false) },
            onCreate = { title, subtitle, isGroup ->
                viewModel.createNewChat(title, subtitle, isGroup)
            }
        )
    }

    if (uiState.showPostStatusSheet) {
        PostStatusBottomSheet(
            onDismiss = { viewModel.setShowPostStatusSheet(false) },
            onPost = { caption, uri, bgHex ->
                viewModel.postStatus(caption, uri, bgHex)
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
            conversations = conversations,
            onDismiss = { viewModel.setShowStarredSheet(false) },
            onJumpToChat = { convoId -> viewModel.openConversation(convoId) }
        )
    }

    if (uiState.showSettingsSheet) {
        SettingsSheet(
            profile = profile,
            onDismiss = { viewModel.setShowSettingsSheet(false) },
            onSave = { name, about, mode -> viewModel.updateProfile(name, about, mode) }
        )
    }

    uiState.fullScreenMediaUri?.let { uri ->
        FullScreenMediaDialog(
            uriString = uri,
            onDismiss = { viewModel.setFullScreenMediaUri(null) }
        )
    }
}

@Composable
private fun HomeListPane(
    uiState: com.example.ui.PulseChatUiState,
    conversations: List<com.example.data.ConversationEntity>,
    statuses: List<com.example.data.StatusUpdateEntity>,
    callLogs: List<com.example.data.CallLogEntity>,
    isDarkTheme: Boolean,
    unreadChatsCount: Int,
    showBottomBar: Boolean,
    viewModel: PulseChatViewModel,
    onToggleDarkQuick: () -> Unit
) {
    val context = LocalContext.current
    var showOverflowMenu by remember { mutableStateOf(false) }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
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
                                        Icon(Icons.Filled.Close, contentDescription = "Clear search")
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
                                    text = { Text("Starred messages") },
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
            FloatingActionButton(
                onClick = {
                    when (uiState.selectedTab) {
                        MainTab.CHATS -> viewModel.setShowNewChatSheet(true)
                        MainTab.UPDATES -> viewModel.setShowPostStatusSheet(true)
                        MainTab.CALLS -> {
                            conversations.firstOrNull()?.let { viewModel.startCall(it, isVideo = false) }
                                ?: viewModel.setShowNewChatSheet(true)
                        }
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
                    },
                    contentDescription = when (uiState.selectedTab) {
                        MainTab.CHATS -> stringResource(R.string.new_chat)
                        MainTab.UPDATES -> "Add status update"
                        MainTab.CALLS -> "Start new call"
                    }
                )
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
                    conversations = conversations,
                    activeConversationId = uiState.activeConversationId,
                    searchQuery = uiState.searchQuery,
                    selectedFilter = uiState.selectedFilter,
                    showArchivedOnly = uiState.showArchivedOnly,
                    typingConversationId = uiState.typingConversationId,
                    onSelectFilter = { viewModel.selectFilter(it) },
                    onToggleShowArchived = { viewModel.setShowArchivedOnly(it) },
                    onOpenStarred = { viewModel.setShowStarredSheet(true) },
                    onOpenSearch = { viewModel.setSearchActive(true) },
                    onConversationClick = { viewModel.openConversation(it.id) },
                    onTogglePin = { viewModel.togglePin(it) },
                    onToggleMute = { viewModel.toggleMute(it) },
                    onToggleArchive = { viewModel.toggleArchive(it) },
                    onDeleteConversation = { viewModel.deleteConversation(it) }
                )
                MainTab.UPDATES -> UpdatesTabScreen(
                    statuses = statuses,
                    onPostStatusClick = { viewModel.setShowPostStatusSheet(true) },
                    onStatusClick = { viewModel.viewStatus(it) }
                )
                MainTab.CALLS -> CallsTabScreen(
                    callLogs = callLogs,
                    conversations = conversations,
                    onCallContact = { convo, isVideo -> viewModel.startCall(convo, isVideo) },
                    onCreateCallLink = {
                        Toast.makeText(context, "Local call link copied to clipboard", Toast.LENGTH_SHORT).show()
                    }
                )
            }
        }
    }
}
