package com.focus.timemanager.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

val FocusNavyBg = Color(0xFF0B1221)
val FocusNavySurface = Color(0xFF111C33)
val FocusNavyCard = Color(0xFF172542)
val FocusNavyBorder = Color(0xFF23355A)
val FocusBlue = Color(0xFF3B82F6)
val FocusBlueDeep = Color(0xFF1D4ED8)
val FocusGreen = Color(0xFF10B981)
val FocusGreenDark = Color(0xFF059669)
val FocusTextLight = Color(0xFFF8FAFC)
val FocusTextMuted = Color(0xFF94A3B8)
val FocusAmber = Color(0xFFF59E0B)
val FocusDanger = Color(0xFFEF4444)

@Composable
fun FocusTheme(
    themeIndex: Int = 0,
    content: @Composable () -> Unit
) {
    val primaryAccent = when (themeIndex) {
        1 -> Color(0xFF14B8A6) // Teal-Green
        2 -> Color(0xFF22C55E) // Vivid Green
        else -> FocusGreen
    }
    val secondaryAccent = when (themeIndex) {
        1 -> Color(0xFF60A5FA)
        2 -> Color(0xFF38BDF8)
        else -> FocusBlue
    }
    val bgColor = when (themeIndex) {
        1 -> Color(0xFF091326)
        2 -> Color(0xFF0A101E)
        else -> FocusNavyBg
    }

    val colorScheme = darkColorScheme(
        primary = primaryAccent,
        onPrimary = Color.White,
        secondary = secondaryAccent,
        onSecondary = Color.White,
        tertiary = FocusAmber,
        background = bgColor,
        onBackground = FocusTextLight,
        surface = FocusNavySurface,
        onSurface = FocusTextLight,
        surfaceVariant = FocusNavyCard,
        onSurfaceVariant = FocusTextMuted,
        outline = FocusNavyBorder,
        error = FocusDanger,
        onError = Color.White
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
