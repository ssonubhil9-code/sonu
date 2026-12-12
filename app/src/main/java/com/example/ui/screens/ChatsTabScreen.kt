package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Unarchive
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConversationUiModel
import com.example.data.ModelUtils
import com.example.ui.ChatFilter
import com.example.ui.UiState
import com.example.ui.components.AvatarBadge
import com.example.ui.components.MessageStatusTicks
import com.example.ui.components.formatConversationTime
import com.example.ui.theme.LocalChatColors

@Composable
fun ChatsTabScreen(
    conversationsState: UiState<List<ConversationUiModel>>,
    currentUserId: String,
    activeConversationId: String?,
    searchQuery: String,
    selectedFilter: ChatFilter,
    showArchivedOnly: Boolean,
    onRetry: () -> Unit,
    onSelectFilter: (ChatFilter) -> Unit,
    onToggleShowArchived: (Boolean) -> Unit,
    onOpenStarred: () -> Unit,
    onOpenSearch: () -> Unit,
    onConversationClick: (ConversationUiModel) -> Unit,
    onTogglePin: (ConversationUiModel) -> Unit,
    onToggleMute: (ConversationUiModel) -> Unit,
    onToggleArchive: (ConversationUiModel) -> Unit,
    onDeleteConversation: (ConversationUiModel) -> Unit,
    modifier: Modifier = Modifier
) {
    if (showArchivedOnly) {
        BackHandler { onToggleShowArchived(false) }
    }

    when (conversationsState) {
        is UiState.Loading -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.loading_chats),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            return
        }
        is UiState.Error -> {
            Box(modifier = modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = conversationsState.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(onClick = onRetry) {
                        Text(stringResource(R.string.retry_btn))
                    }
                }
            }
            return
        }
        is UiState.Success -> Unit
    }

    val conversations = conversationsState.data
    val archivedCount = remember(conversations) { conversations.count { it.archived } }
    val filteredConversations = remember(conversations, searchQuery, selectedFilter, showArchivedOnly) {
        conversations.filter { item ->
            val matchesArchive = if (showArchivedOnly) item.archived else !item.archived
            val matchesSearch = searchQuery.isBlank() ||
                item.displayTitle.contains(searchQuery, ignoreCase = true) ||
                item.doc.lastMessageText.contains(searchQuery, ignoreCase = true)
            val matchesFilter = when (selectedFilter) {
                ChatFilter.ALL -> true
                ChatFilter.UNREAD -> item.unreadCount > 0
                ChatFilter.GROUPS -> item.doc.group
            }
            matchesArchive && matchesSearch && matchesFilter
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        if (!showArchivedOnly) {
            item(key = "search_pill") {
                Surface(
                    onClick = onOpenSearch,
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("search_bar_pill")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = stringResource(R.string.search_cd),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = if (searchQuery.isBlank()) stringResource(R.string.search_chats_hint) else searchQuery,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            item(key = "filter_chips") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        ChatFilterChip(
                            label = stringResource(R.string.filter_all),
                            selected = selectedFilter == ChatFilter.ALL,
                            onClick = { onSelectFilter(ChatFilter.ALL) },
                            tag = "filter_all_chip"
                        )
                    }
                    item {
                        val unreadTotal = conversations.count { !it.archived && it.unreadCount > 0 }
                        ChatFilterChip(
                            label = if (unreadTotal > 0) "${stringResource(R.string.filter_unread)} ($unreadTotal)" else stringResource(R.string.filter_unread),
                            selected = selectedFilter == ChatFilter.UNREAD,
                            onClick = { onSelectFilter(ChatFilter.UNREAD) },
                            tag = "filter_unread_chip"
                        )
                    }
                    item {
                        ChatFilterChip(
                            label = stringResource(R.string.filter_groups),
                            selected = selectedFilter == ChatFilter.GROUPS,
                            onClick = { onSelectFilter(ChatFilter.GROUPS) },
                            tag = "filter_groups_chip"
                        )
                    }
                    item {
                        FilterChip(
                            selected = false,
                            onClick = onOpenStarred,
                            label = { Text(stringResource(R.string.filter_starred)) },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.testTag("filter_starred_chip")
                        )
                    }
                }
            }

            if (archivedCount > 0 && searchQuery.isBlank() && selectedFilter == ChatFilter.ALL) {
                item(key = "archived_row") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onToggleShowArchived(true) }
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .testTag("archived_chats_row"),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier.size(36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Archive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(
                            text = stringResource(R.string.archived_chats),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = archivedCount.toString(),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        } else {
            item(key = "archived_banner") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.archived_chats),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    TextButton(onClick = { onToggleShowArchived(false) }) {
                        Text(stringResource(R.string.back_to_all))
                    }
                }
            }
        }

        if (filteredConversations.isEmpty()) {
            item(key = "empty_chats") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ChatBubbleOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.empty_chats_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.empty_chats_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filteredConversations, key = { it.doc.id }) { item ->
                ConversationListRow(
                    item = item,
                    currentUserId = currentUserId,
                    isSelected = item.doc.id == activeConversationId,
                    onClick = { onConversationClick(item) },
                    onTogglePin = { onTogglePin(item) },
                    onToggleMute = { onToggleMute(item) },
                    onToggleArchive = { onToggleArchive(item) },
                    onDelete = { onDeleteConversation(item) }
                )
            }
        }

        item(key = "privacy_footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = stringResource(R.string.encrypted_footer),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        shape = RoundedCornerShape(20.dp),
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        modifier = Modifier.testTag(tag)
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConversationListRow(
    item: ConversationUiModel,
    currentUserId: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    val chatColors = LocalChatColors.current
    val doc = item.doc
    val fromMe = doc.lastMessageSenderId == currentUserId
    val canDelete = doc.createdBy == currentUserId || currentUserId in doc.adminUids
    val rowBg = if (isSelected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
    } else {
        Color.Transparent
    }

    Box {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(rowBg)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = { showMenu = true }
                )
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .testTag("chat_row_${doc.id}"),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AvatarBadge(
                initials = ModelUtils.buildInitials(item.displayTitle),
                colorHex = doc.avatarColorHex,
                isGroup = doc.group,
                isOnline = item.peerOnline,
                photoUrl = item.peerPhotoUrl,
                size = 52.dp
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = item.displayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formatConversationTime(ModelUtils.timestampMillis(doc.lastMessageAt)),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.unreadCount > 0) {
                            chatColors.unreadBadge
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        fontWeight = if (item.unreadCount > 0) FontWeight.SemiBold else FontWeight.Medium
                    )
                }
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (fromMe && doc.lastMessageText.isNotBlank()) {
                        MessageStatusTicks(
                            status = doc.lastMessageStatus,
                            size = 16.dp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    val preview = if (doc.lastMessageText.isNotBlank()) {
                        if (doc.group && !fromMe && doc.lastMessageSenderName.isNotBlank()) {
                            "${doc.lastMessageSenderName}: ${doc.lastMessageText}"
                        } else {
                            doc.lastMessageText
                        }
                    } else {
                        doc.subtitle
                    }
                    Text(
                        text = preview,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    Spacer(modifier = Modifier.width(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        AnimatedVisibility(visible = item.muted) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeOff,
                                contentDescription = stringResource(R.string.muted_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        AnimatedVisibility(visible = item.pinned) {
                            Icon(
                                imageVector = Icons.Filled.PushPin,
                                contentDescription = stringResource(R.string.pinned_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        if (item.unreadCount > 0) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(chatColors.unreadBadge)
                            )
                        }
                    }
                }
            }
        }

        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            DropdownMenuItem(
                text = { Text(stringResource(if (item.pinned) R.string.unpin_chat else R.string.pin_chat)) },
                leadingIcon = { Icon(Icons.Filled.PushPin, contentDescription = null) },
                onClick = { showMenu = false; onTogglePin() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (item.muted) R.string.unmute_notifications else R.string.mute_notifications)) },
                leadingIcon = { Icon(Icons.AutoMirrored.Filled.VolumeOff, contentDescription = null) },
                onClick = { showMenu = false; onToggleMute() }
            )
            DropdownMenuItem(
                text = { Text(stringResource(if (item.archived) R.string.unarchive_chat else R.string.archive_chat)) },
                leadingIcon = {
                    Icon(
                        if (item.archived) Icons.Filled.Unarchive else Icons.Filled.Archive,
                        contentDescription = null
                    )
                },
                onClick = { showMenu = false; onToggleArchive() }
            )
            if (canDelete) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.delete_chat), color = MaterialTheme.colorScheme.error) },
                    leadingIcon = {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                    },
                    onClick = { showMenu = false; onDelete() }
                )
            }
        }
    }
}
