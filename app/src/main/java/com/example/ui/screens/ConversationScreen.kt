package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Reply
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SentimentSatisfiedAlt
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ConversationUiModel
import com.example.data.MessageDoc
import com.example.data.ModelUtils
import com.example.data.TypingDoc
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DataUriOrUrlImage
import com.example.ui.components.MessageStatusTicks
import com.example.ui.components.dayBucketKey
import com.example.ui.components.formatConversationTime
import com.example.ui.components.formatDayDividerLabel
import com.example.ui.components.formatMessageClock
import com.example.ui.theme.LocalChatColors
import kotlinx.coroutines.delay

@Composable
fun ConversationScreen(
    conversation: ConversationUiModel,
    currentUserId: String,
    messages: List<MessageDoc>,
    typingUsers: List<TypingDoc>,
    replyingTo: MessageDoc?,
    playingVoiceId: String?,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onMarkRead: (List<MessageDoc>) -> Unit,
    onComposerTextChanged: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSendImage: (Uri, String) -> Unit,
    onSendVoiceNote: (Int) -> Unit,
    onSetReply: (MessageDoc?) -> Unit,
    onReact: (MessageDoc, String) -> Unit,
    onToggleStar: (MessageDoc) -> Unit,
    onDeleteMessage: (MessageDoc) -> Unit,
    onTogglePlayVoice: (String, Int) -> Unit,
    onStartCall: (Boolean) -> Unit,
    onOpenGroupInfo: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleArchive: () -> Unit,
    onDeleteConversation: () -> Unit,
    onOpenMedia: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val doc = conversation.doc
    val context = LocalContext.current
    val chatColors = LocalChatColors.current
    val listState = rememberLazyListState()
    var inputText by remember(doc.id) { mutableStateOf("") }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showEmojiStrip by remember { mutableStateOf(false) }
    var isRecordingVoice by remember { mutableStateOf(false) }
    var recordingSeconds by remember { mutableIntStateOf(0) }
    var actionMessage by remember { mutableStateOf<MessageDoc?>(null) }

    val copiedText = stringResource(R.string.message_copied)
    val canDeleteConversation = doc.createdBy == currentUserId || currentUserId in doc.adminUids

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendImage(uri, inputText)
            inputText = ""
            onComposerTextChanged("")
        }
    }

    LaunchedEffect(messages, doc.id) {
        onMarkRead(messages)
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    LaunchedEffect(isRecordingVoice) {
        if (isRecordingVoice) {
            recordingSeconds = 1
            while (isRecordingVoice && recordingSeconds < 59) {
                delay(1000L)
                recordingSeconds++
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(chatColors.chatCanvas)
            .imePadding()
    ) {
        // Conversation Top Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("conversation_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.back_cd),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(12.dp))
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(enabled = doc.group, onClick = onOpenGroupInfo)
                        .padding(vertical = 2.dp, horizontal = 4.dp)
                        .testTag("conversation_header_info"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AvatarBadge(
                        initials = ModelUtils.buildInitials(conversation.displayTitle),
                        colorHex = doc.avatarColorHex,
                        isGroup = doc.group,
                        isOnline = conversation.peerOnline,
                        photoUrl = conversation.peerPhotoUrl,
                        size = 40.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = conversation.displayTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val isSomeoneTyping = typingUsers.isNotEmpty()
                        val subtitleText = when {
                            isSomeoneTyping && doc.group -> {
                                val names = typingUsers.joinToString(", ") { it.displayName }
                                stringResource(R.string.typing_someone, names)
                            }
                            isSomeoneTyping -> stringResource(R.string.typing_indicator)
                            doc.group -> stringResource(R.string.members_count, doc.memberUids.size)
                            conversation.peerOnline -> stringResource(R.string.online_label)
                            conversation.peerLastSeenMillis != null -> {
                                stringResource(
                                    R.string.last_seen_at,
                                    formatConversationTime(conversation.peerLastSeenMillis)
                                )
                            }
                            else -> stringResource(R.string.offline_label)
                        }
                        Text(
                            text = subtitleText,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSomeoneTyping || conversation.peerOnline) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                IconButton(
                    onClick = { onStartCall(true) },
                    modifier = Modifier.testTag("video_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Videocam,
                        contentDescription = stringResource(R.string.video_call_cd),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                IconButton(
                    onClick = { onStartCall(false) },
                    modifier = Modifier.testTag("voice_call_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = stringResource(R.string.voice_call_cd),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Box {
                    IconButton(
                        onClick = { showMoreMenu = true },
                        modifier = Modifier.testTag("conversation_more_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = stringResource(R.string.more_options_cd),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showMoreMenu,
                        onDismissRequest = { showMoreMenu = false }
                    ) {
                        if (doc.group) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.group_info_title)) },
                                leadingIcon = { Icon(Icons.Filled.Group, contentDescription = null) },
                                onClick = { showMoreMenu = false; onOpenGroupInfo() }
                            )
                        }
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(if (conversation.pinned) R.string.unpin_chat else R.string.pin_chat))
                            },
                            onClick = { showMoreMenu = false; onTogglePin() }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(if (conversation.muted) R.string.unmute_notifications else R.string.mute_notifications))
                            },
                            onClick = { showMoreMenu = false; onToggleMute() }
                        )
                        DropdownMenuItem(
                            text = {
                                Text(stringResource(if (conversation.archived) R.string.unarchive_chat else R.string.archive_chat))
                            },
                            onClick = { showMoreMenu = false; onToggleArchive() }
                        )
                        if (canDeleteConversation) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        stringResource(R.string.delete_conversation),
                                        color = MaterialTheme.colorScheme.error
                                    )
                                },
                                onClick = { showMoreMenu = false; onDeleteConversation() }
                            )
                        }
                    }
                }
            }
        }

        // Messages Canvas with Subtle Wallpaper
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_chat_wallpaper),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(if (chatColors.isDark) 0.06f else 0.78f)
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (messages.isEmpty()) {
                    item(key = "empty_thread") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 36.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                tonalElevation = 1.dp
                            ) {
                                Text(
                                    text = stringResource(R.string.empty_thread_hint, conversation.displayTitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        }
                    }
                } else {
                    itemsIndexed(messages, key = { _, item -> item.id }) { index, msg ->
                        val msgMillis = ModelUtils.timestampMillis(msg.createdAt)
                        val prevMillis = if (index > 0) ModelUtils.timestampMillis(messages[index - 1].createdAt) else null
                        val showDivider = prevMillis == null || dayBucketKey(msgMillis) != dayBucketKey(prevMillis)

                        if (showDivider) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                                    shadowElevation = 0.5.dp
                                ) {
                                    Text(
                                        text = formatDayDividerLabel(msgMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        MessageBubbleRow(
                            message = msg,
                            currentUserId = currentUserId,
                            isGroup = doc.group,
                            isPlayingVoice = playingVoiceId == msg.id,
                            onLongPress = { actionMessage = msg },
                            onPlayVoice = { onTogglePlayVoice(msg.id, msg.voiceDurationSec.toInt()) },
                            onOpenMedia = { msg.mediaData?.let(onOpenMedia) }
                        )
                    }
                }
            }

            // Floating Message Quick-Action Overlay
            actionMessage?.let { selected ->
                MessageQuickActionsOverlay(
                    message = selected,
                    currentUserId = currentUserId,
                    onDismiss = { actionMessage = null },
                    onReact = { emoji ->
                        onReact(selected, emoji)
                        actionMessage = null
                    },
                    onReply = {
                        onSetReply(selected)
                        actionMessage = null
                    },
                    onToggleStar = {
                        onToggleStar(selected)
                        actionMessage = null
                    },
                    onCopy = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        clipboard.setPrimaryClip(ClipData.newPlainText("Message", selected.body))
                        Toast.makeText(context, copiedText, Toast.LENGTH_SHORT).show()
                        actionMessage = null
                    },
                    onDelete = {
                        onDeleteMessage(selected)
                        actionMessage = null
                    }
                )
            }
        }

        // Quick Emoji Strip
        AnimatedVisibility(visible = showEmojiStrip) {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    listOf("😀", "❤️", "👍", "🔥", "🎉", "😂", "🙌", "☕").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 24.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable {
                                    inputText += emoji
                                    onComposerTextChanged(inputText)
                                }
                                .padding(6.dp)
                        )
                    }
                }
            }
        }

        // Reply Quote Banner
        AnimatedVisibility(visible = replyingTo != null) {
            replyingTo?.let { reply ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(34.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (reply.senderId == currentUserId) {
                                    stringResource(R.string.you_label)
                                } else {
                                    reply.senderName
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = reply.body,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(
                            onClick = { onSetReply(null) },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = stringResource(R.string.cancel_reply_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Composer Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars.exclude(WindowInsets.ime))
                .padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (isRecordingVoice) {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.error)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(
                                R.string.recording_voice_note,
                                recordingSeconds.toString().padStart(2, '0')
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = stringResource(R.string.cancel_btn),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { isRecordingVoice = false }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    onClick = {
                        val dur = recordingSeconds
                        isRecordingVoice = false
                        onSendVoiceNote(dur)
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_voice_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.send_message_cd),
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 1.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = { showEmojiStrip = !showEmojiStrip },
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.SentimentSatisfiedAlt,
                                contentDescription = stringResource(R.string.emoji_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (inputText.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.message_input_hint),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            BasicTextField(
                                value = inputText,
                                onValueChange = {
                                    inputText = it
                                    onComposerTextChanged(it)
                                },
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("message_input_field")
                            )
                        }

                        IconButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .size(42.dp)
                                .testTag("attach_photo_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AttachFile,
                                contentDescription = stringResource(R.string.attach_photo_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                val hasText = inputText.isNotBlank()
                Surface(
                    onClick = {
                        if (hasText) {
                            onSendText(inputText)
                            inputText = ""
                            showEmojiStrip = false
                        } else {
                            isRecordingVoice = true
                        }
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag(if (hasText) "send_message_button" else "voice_note_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (hasText) Icons.AutoMirrored.Filled.Send else Icons.Filled.Mic,
                            contentDescription = if (hasText) {
                                stringResource(R.string.send_message_cd)
                            } else {
                                stringResource(R.string.voice_note_cd)
                            },
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MessageBubbleRow(
    message: MessageDoc,
    currentUserId: String,
    isGroup: Boolean,
    isPlayingVoice: Boolean,
    onLongPress: () -> Unit,
    onPlayVoice: () -> Unit,
    onOpenMedia: () -> Unit
) {
    val chatColors = LocalChatColors.current
    val fromMe = message.senderId == currentUserId
    val isStarred = currentUserId in message.starredByUids
    val bubbleColor = if (fromMe) chatColors.outgoingBubble else chatColors.incomingBubble
    val bubbleShape = if (fromMe) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    } else {
        RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    }
    val reactionCounts = remember(message.reactions) {
        message.reactions.values.groupingBy { it }.eachCount()
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (fromMe) Alignment.End else Alignment.Start
    ) {
        Box {
            Surface(
                shape = bubbleShape,
                color = bubbleColor,
                shadowElevation = 0.8.dp,
                modifier = Modifier
                    .widthIn(min = 96.dp, max = 300.dp)
                    .combinedClickable(
                        onClick = {
                            if (message.messageType == MessageDoc.TYPE_IMAGE) onOpenMedia()
                        },
                        onLongClick = onLongPress
                    )
                    .testTag("message_bubble_${message.id}")
            ) {
                Column(modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp)) {
                    if (isGroup && !fromMe) {
                        Text(
                            text = message.senderName,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 2.dp)
                        )
                    }

                    if (!message.replyToBody.isNullOrBlank()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.06f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(3.dp)
                                    .height(28.dp)
                                    .background(MaterialTheme.colorScheme.primary)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(
                                    text = message.replyToSender ?: "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = message.replyToBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    if (message.messageType == MessageDoc.TYPE_IMAGE && !message.mediaData.isNullOrBlank()) {
                        DataUriOrUrlImage(
                            mediaData = message.mediaData,
                            contentDescription = stringResource(R.string.photo_label),
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        if (message.body.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }

                    if (message.messageType == MessageDoc.TYPE_VOICE) {
                        VoiceNoteContent(
                            durationSec = message.voiceDurationSec.toInt(),
                            isPlaying = isPlayingVoice,
                            onPlayToggle = onPlayVoice
                        )
                    } else if (message.body.isNotBlank()) {
                        Text(
                            text = message.body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.height(3.dp))
                    Row(
                        modifier = Modifier.align(Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (isStarred) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = stringResource(R.string.starred_cd),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                        Text(
                            text = formatMessageClock(ModelUtils.timestampMillis(message.createdAt)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 10.sp
                        )
                        if (fromMe) {
                            MessageStatusTicks(status = message.status, size = 14.dp)
                        }
                    }
                }
            }

            if (reactionCounts.isNotEmpty()) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .align(if (fromMe) Alignment.BottomStart else Alignment.BottomEnd)
                        .padding(top = 4.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                ) {
                    val reactionLabel = reactionCounts.entries.joinToString(" ") { (emoji, count) ->
                        if (count > 1) "$emoji$count" else emoji
                    }
                    Text(
                        text = reactionLabel,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
        if (reactionCounts.isNotEmpty()) {
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun VoiceNoteContent(
    durationSec: Int,
    isPlaying: Boolean,
    onPlayToggle: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .width(210.dp)
            .padding(vertical = 4.dp)
    ) {
        Surface(
            onClick = onPlayToggle,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (isPlaying) {
                        stringResource(R.string.pause_voice_cd)
                    } else {
                        stringResource(R.string.play_voice_cd)
                    },
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(22.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val heights = listOf(0.4f, 0.7f, 0.9f, 0.5f, 0.8f, 1.0f, 0.6f, 0.85f, 0.45f, 0.75f, 0.95f, 0.5f, 0.7f, 0.4f)
                heights.forEachIndexed { idx, ratio ->
                    val active = isPlaying && idx % 2 == 0
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(ratio)
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                            )
                    )
                }
            }
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "0:${durationSec.toString().padStart(2, '0')}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun MessageQuickActionsOverlay(
    message: MessageDoc,
    currentUserId: String,
    onDismiss: () -> Unit,
    onReact: (String) -> Unit,
    onReply: () -> Unit,
    onToggleStar: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val isStarred = currentUserId in message.starredByUids
    val isMine = message.senderId == currentUserId

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .padding(24.dp)
                .clickable(enabled = false) {}
        ) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("❤️", "👍", "😂", "😮", "😢", "🙏").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 24.sp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onReact(emoji) }
                                .padding(4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                shadowElevation = 6.dp,
                modifier = Modifier.width(230.dp)
            ) {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    ActionRowItem(
                        icon = Icons.AutoMirrored.Filled.Reply,
                        label = stringResource(R.string.reply_action),
                        onClick = onReply
                    )
                    ActionRowItem(
                        icon = if (isStarred) Icons.Filled.Star else Icons.Filled.StarBorder,
                        label = stringResource(if (isStarred) R.string.unstar_action else R.string.star_action),
                        onClick = onToggleStar
                    )
                    ActionRowItem(
                        icon = Icons.Filled.ContentCopy,
                        label = stringResource(R.string.copy_action),
                        onClick = onCopy
                    )
                    if (isMine) {
                        ActionRowItem(
                            icon = Icons.Filled.DeleteOutline,
                            label = stringResource(R.string.delete_message_action),
                            tint = MaterialTheme.colorScheme.error,
                            onClick = onDelete
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRowItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}
