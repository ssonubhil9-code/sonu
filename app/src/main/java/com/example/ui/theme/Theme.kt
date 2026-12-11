package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ChatThemeColors(
    val outgoingBubble: Color,
    val incomingBubble: Color,
    val chatCanvas: Color,
    val unreadBadge: Color,
    val readReceipt: Color,
    val onlineDot: Color,
    val isDark: Boolean
)

val LocalChatColors = staticCompositionLocalOf {
    ChatThemeColors(
        outgoingBubble = LightOutgoingBubble,
        incomingBubble = LightIncomingBubble,
        chatCanvas = LightChatCanvas,
        unreadBadge = VibrantPulse,
        readReceipt = ReadReceiptBlue,
        onlineDot = VibrantPulse,
        isDark = false
    )
}

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldContainerLight,
    onPrimaryContainer = OnEmeraldContainerLight,
    secondary = MintSecondary,
    onSecondary = OnMintSecondary,
    secondaryContainer = MintContainerLight,
    onSecondaryContainer = OnMintContainerLight,
    tertiary = VibrantPulse,
    onTertiary = Color.White,
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceVariant,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLow = LightSurfaceContainer,
    surfaceContainer = LightSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    error = ErrorRed,
    onError = Color.White
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldPrimaryDark,
    onPrimary = OnEmeraldPrimaryDark,
    primaryContainer = EmeraldContainerDark,
    onPrimaryContainer = OnEmeraldContainerDark,
    secondary = MintSecondaryDark,
    onSecondary = OnMintSecondaryDark,
    secondaryContainer = MintContainerDark,
    onSecondaryContainer = OnMintContainerDark,
    tertiary = VibrantPulse,
    onTertiary = OnMintSecondaryDark,
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLow = DarkSurfaceContainer,
    surfaceContainer = DarkSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    error = ErrorRedDark,
    onError = Color(0xFF440010)
)

val PulseChatShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PulseChatTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val chatColors = if (darkTheme) {
        ChatThemeColors(
            outgoingBubble = DarkOutgoingBubble,
            incomingBubble = DarkIncomingBubble,
            chatCanvas = DarkChatCanvas,
            unreadBadge = EmeraldPrimaryDark,
            readReceipt = ReadReceiptBlue,
            onlineDot = VibrantPulse,
            isDark = true
        )
    } else {
        ChatThemeColors(
            outgoingBubble = LightOutgoingBubble,
            incomingBubble = LightIncomingBubble,
            chatCanvas = LightChatCanvas,
            unreadBadge = VibrantPulse,
            readReceipt = ReadReceiptBlue,
            onlineDot = VibrantPulse,
            isDark = false
        )
    }

    CompositionLocalProvider(LocalChatColors provides chatColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = PulseChatShapes,
            content = content
        )
    }
}
