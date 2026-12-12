package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ModelUtils
import com.example.data.StatusDoc
import com.example.data.UserProfileDoc
import com.example.ui.components.AvatarBadge
import com.example.ui.components.DataUriOrUrlImage
import com.example.ui.components.formatRelativeMinutes
import com.example.ui.theme.LocalChatColors

@Composable
fun UpdatesTabScreen(
    statuses: List<StatusDoc>,
    currentUserId: String,
    userProfile: UserProfileDoc,
    onPostStatusClick: () -> Unit,
    onStatusClick: (StatusDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val myStatuses = remember(statuses, currentUserId) {
        statuses.filter { it.authorUid == currentUserId }
    }
    val recentStatuses = remember(statuses, currentUserId) {
        statuses.filter { it.authorUid != currentUserId && currentUserId !in it.seenByUids }
    }
    val viewedStatuses = remember(statuses, currentUserId) {
        statuses.filter { it.authorUid != currentUserId && currentUserId in it.seenByUids }
    }
    val photoLabel = stringResource(R.string.photo_label)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item(key = "status_header") {
            Text(
                text = stringResource(R.string.status_title),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }

        item(key = "my_status_row") {
            val latestMyStatus = myStatuses.firstOrNull()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (latestMyStatus != null) onStatusClick(latestMyStatus) else onPostStatusClick()
                    }
                    .padding(horizontal = 16.dp, vertical = 10.dp)
                    .testTag("my_status_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.size(56.dp)) {
                    if (latestMyStatus != null) {
                        StatusRingAvatar(
                            status = latestMyStatus,
                            isViewed = true,
                            size = 56.dp
                        )
                    } else {
                        AvatarBadge(
                            initials = ModelUtils.buildInitials(userProfile.displayName),
                            colorHex = ModelUtils.pickAvatarColor(userProfile.displayName),
                            photoUrl = userProfile.photoUrl,
                            size = 56.dp
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .align(Alignment.BottomEnd)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.add_status_cd),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.my_status),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = latestMyStatus?.let {
                            "${formatRelativeMinutes(ModelUtils.timestampMillis(it.createdAt))} • ${it.caption.ifBlank { photoLabel }}"
                        } ?: stringResource(R.string.tap_to_add_status),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (latestMyStatus != null) {
                    IconButton(
                        onClick = onPostStatusClick,
                        modifier = Modifier.testTag("add_another_status_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.add_status_cd),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        if (recentStatuses.isNotEmpty()) {
            item(key = "recent_label") {
                Text(
                    text = stringResource(R.string.recent_updates),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                )
            }
            items(recentStatuses, key = { it.id }) { status ->
                StatusUpdateRow(
                    status = status,
                    isViewed = false,
                    photoLabel = photoLabel,
                    onClick = { onStatusClick(status) }
                )
            }
        }

        if (viewedStatuses.isNotEmpty()) {
            item(key = "viewed_label") {
                Text(
                    text = stringResource(R.string.viewed_updates),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 6.dp)
                )
            }
            items(viewedStatuses, key = { it.id }) { status ->
                StatusUpdateRow(
                    status = status,
                    isViewed = true,
                    photoLabel = photoLabel,
                    onClick = { onStatusClick(status) }
                )
            }
        }
    }
}

@Composable
private fun StatusUpdateRow(
    status: StatusDoc,
    isViewed: Boolean,
    photoLabel: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("status_row_${status.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusRingAvatar(status = status, isViewed = isViewed, size = 56.dp)
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = status.authorName,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "${formatRelativeMinutes(ModelUtils.timestampMillis(status.createdAt))} • ${status.caption.ifBlank { photoLabel }}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StatusRingAvatar(
    status: StatusDoc,
    isViewed: Boolean,
    size: Dp
) {
    val chatColors = LocalChatColors.current
    val ringColor = if (isViewed) {
        MaterialTheme.colorScheme.outline
    } else {
        chatColors.unreadBadge
    }

    Box(
        modifier = Modifier
            .size(size)
            .border(2.5.dp, ringColor, CircleShape)
            .padding(4.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (!status.mediaData.isNullOrBlank()) {
            DataUriOrUrlImage(
                mediaData = status.mediaData,
                contentDescription = status.authorName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(status.backgroundHex)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = status.caption.take(12).ifBlank { status.avatarInitials },
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
