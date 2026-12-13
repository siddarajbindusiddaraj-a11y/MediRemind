package com.mediremind.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val MediRemindLightColorScheme = lightColorScheme(
    primary = TealPrimary,
    onPrimary = WhiteBackground,
    primaryContainer = TealContainer,
    onPrimaryContainer = TealDark,
    secondary = GreenPrimary,
    onSecondary = WhiteBackground,
    secondaryContainer = GreenContainer,
    onSecondaryContainer = GreenDark,
    tertiary = TealAccent,
    onTertiary = WhiteBackground,
    background = WhiteBackground,
    onBackground = TextPrimary,
    surface = WhiteBackground,
    onSurface = TextPrimary,
    surfaceVariant = SoftSurface,
    onSurfaceVariant = TextSecondary,
    outline = CardBorder,
    outlineVariant = DividerLight,
    error = RedError,
    onError = WhiteBackground,
    errorContainer = RedContainer,
    onErrorContainer = RedError
)

@Composable
fun MediRemindTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MediRemindLightColorScheme,
        typography = MediRemindTypography,
        content = content
    )
}
