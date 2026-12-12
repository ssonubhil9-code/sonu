package com.example.ui.components

import android.graphics.BitmapFactory
import android.util.Base64
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Done
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Group
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.MessageDoc
import com.example.ui.theme.LocalChatColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun AvatarBadge(
    initials: String,
    colorHex: Long,
    isGroup: Boolean = false,
    isOnline: Boolean = false,
    photoUrl: String? = null,
    size: Dp = 50.dp,
    modifier: Modifier = Modifier
) {
    val chatColors = LocalChatColors.current
    Box(modifier = modifier.size(size)) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(Color(colorHex)),
            contentAlignment = Alignment.Center
        ) {
            if (!photoUrl.isNullOrBlank() && !isGroup) {
                AsyncImage(
                    model = photoUrl,
                    contentDescription = initials,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else if (isGroup && initials.isBlank()) {
                Icon(
                    imageVector = Icons.Filled.Group,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(size * 0.52f)
                )
            } else {
                Text(
                    text = initials.take(2).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = (size.value * 0.36f).sp,
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
        if (isOnline && !isGroup) {
            Box(
                modifier = Modifier
                    .size((size.value * 0.28f).coerceIn(11f, 15f).dp)
                    .align(Alignment.BottomEnd)
                    .clip(CircleShape)
                    .background(chatColors.onlineDot)
                    .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
            )
        }
    }
}

@Composable
fun DataUriOrUrlImage(
    mediaData: String,
    contentDescription: String?,
    contentScale: ContentScale = ContentScale.Crop,
    modifier: Modifier = Modifier
) {
    if (mediaData.startsWith("data:image/")) {
        val bitmap = remember(mediaData) {
            try {
                val base64Part = mediaData.substringAfter("base64,", "")
                if (base64Part.isNotEmpty()) {
                    val bytes = Base64.decode(base64Part, Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                } else null
            } catch (_: Exception) {
                null
            }
        }
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = contentDescription,
                contentScale = contentScale,
                modifier = modifier
            )
        }
    } else {
        AsyncImage(
            model = mediaData,
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    }
}

@Composable
fun MessageStatusTicks(
    status: String,
    modifier: Modifier = Modifier,
    size: Dp = 16.dp
) {
    val chatColors = LocalChatColors.current
    val icon = when (status) {
        MessageDoc.STATUS_SENT -> Icons.Filled.Done
        else -> Icons.Filled.DoneAll
    }
    val tint = when (status) {
        MessageDoc.STATUS_READ -> chatColors.readReceipt
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    Icon(
        imageVector = icon,
        contentDescription = status,
        tint = tint,
        modifier = modifier.size(size)
    )
}

@Composable
fun formatConversationTime(timestampMillis: Long): String {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales.get(0) ?: Locale.getDefault()
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> {
            SimpleDateFormat("h:mm a", locale).format(Date(timestampMillis))
        }
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> {
            stringResource(R.string.yesterday)
        }
        else -> {
            SimpleDateFormat("MMM d", locale).format(Date(timestampMillis))
        }
    }
}

@Composable
fun formatDayDividerLabel(timestampMillis: Long): String {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales.get(0) ?: Locale.getDefault()
    val now = Calendar.getInstance()
    val target = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    return when {
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == target.get(Calendar.DAY_OF_YEAR) -> {
            SimpleDateFormat("EEE, MMM d", locale).format(Date(timestampMillis))
        }
        now.get(Calendar.YEAR) == target.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) - target.get(Calendar.DAY_OF_YEAR) == 1 -> {
            stringResource(R.string.yesterday)
        }
        else -> {
            SimpleDateFormat("MMM d, yyyy", locale).format(Date(timestampMillis))
        }
    }
}

fun dayBucketKey(timestampMillis: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    return "${cal.get(Calendar.YEAR)}_${cal.get(Calendar.DAY_OF_YEAR)}"
}

@Composable
fun formatMessageClock(timestampMillis: Long): String {
    val context = LocalContext.current
    val locale = context.resources.configuration.locales.get(0) ?: Locale.getDefault()
    return SimpleDateFormat("h:mm a", locale).format(Date(timestampMillis))
}

@Composable
fun formatRelativeMinutes(timestampMillis: Long): String {
    val diffMins = ((System.currentTimeMillis() - timestampMillis) / 60_000L).coerceAtLeast(0L)
    return when {
        diffMins < 1 -> stringResource(R.string.just_now)
        diffMins < 60 -> "${diffMins}m"
        diffMins < 24 * 60 -> "${diffMins / 60}h"
        else -> formatConversationTime(timestampMillis)
    }
}
