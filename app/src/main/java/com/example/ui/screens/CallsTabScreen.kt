package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CallMade
import androidx.compose.material.icons.automirrored.filled.CallReceived
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CallLogDoc
import com.example.data.ModelUtils
import com.example.ui.components.AvatarBadge
import com.example.ui.components.formatConversationTime

@Composable
fun CallsTabScreen(
    callLogs: List<CallLogDoc>,
    onCallLogClick: (CallLogDoc) -> Unit,
    onDeleteCallLog: (String) -> Unit,
    onCreateCallLink: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item(key = "call_link") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onCreateCallLink)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .testTag("create_call_link_row"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Link,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.create_call_link),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = stringResource(R.string.create_call_link_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "recent_calls_header") {
            Text(
                text = stringResource(R.string.recent_calls),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
        }

        if (callLogs.isEmpty()) {
            item(key = "empty_calls") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 32.dp, vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Filled.Call,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.no_recent_calls),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        } else {
            items(callLogs, key = { it.id }) { log ->
                CallLogRow(
                    log = log,
                    onCallClick = { onCallLogClick(log) },
                    onDeleteClick = { onDeleteCallLog(log.id) }
                )
            }
        }
    }
}

@Composable
private fun CallLogRow(
    log: CallLogDoc,
    onCallClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val isMissed = log.direction == CallLogDoc.DIRECTION_MISSED
    val directionIcon = when (log.direction) {
        CallLogDoc.DIRECTION_OUTGOING -> Icons.AutoMirrored.Filled.CallMade
        else -> Icons.AutoMirrored.Filled.CallReceived
    }
    val directionTint = if (isMissed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onCallClick)
            .padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp)
            .testTag("call_row_${log.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarBadge(
            initials = log.avatarInitials,
            colorHex = log.avatarColorHex,
            size = 50.dp
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = log.contactName,
                style = MaterialTheme.typography.titleMedium,
                color = if (isMissed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(3.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = directionIcon,
                    contentDescription = null,
                    tint = directionTint,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "${formatConversationTime(ModelUtils.timestampMillis(log.createdAt))} • ${log.durationText}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        IconButton(
            onClick = onCallClick,
            modifier = Modifier.testTag("call_action_${log.id}")
        ) {
            Icon(
                imageVector = if (log.video) Icons.Filled.Videocam else Icons.Filled.Call,
                contentDescription = if (log.video) stringResource(R.string.video_call_cd) else stringResource(R.string.voice_call_cd),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        IconButton(
            onClick = onDeleteClick,
            modifier = Modifier.testTag("delete_call_${log.id}")
        ) {
            Icon(
                imageVector = Icons.Filled.DeleteOutline,
                contentDescription = stringResource(R.string.remove_member),
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
