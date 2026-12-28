package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.dp
import com.example.data.model.ReadingTheme

val LocalAureaSkin = staticCompositionLocalOf { ReadingTheme.PAPER.toSkin() }

val AureaShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(6.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp)
)

@Composable
fun AureaTheme(
    effectiveTheme: ReadingTheme = ReadingTheme.PAPER,
    content: @Composable () -> Unit
) {
    val skin = effectiveTheme.toSkin()
    val colorScheme = if (skin.isDark) {
        darkColorScheme(
            primary = skin.accent,
            onPrimary = skin.onAccent,
            primaryContainer = skin.accentContainer,
            onPrimaryContainer = skin.ink,
            secondary = skin.mutedInk,
            onSecondary = skin.background,
            secondaryContainer = skin.paperPanel,
            onSecondaryContainer = skin.ink,
            background = skin.background,
            onBackground = skin.ink,
            surface = skin.surface,
            onSurface = skin.ink,
            surfaceVariant = skin.paperPanel,
            onSurfaceVariant = skin.mutedInk,
            surfaceContainerLowest = skin.background,
            surfaceContainerLow = skin.surface,
            surfaceContainer = skin.paperPanel,
            surfaceContainerHigh = skin.paperPanel,
            surfaceContainerHighest = skin.paperPanel,
            outline = skin.border,
            outlineVariant = skin.border,
            error = skin.error,
            onError = skin.onAccent
        )
    } else {
        lightColorScheme(
            primary = skin.ink,
            onPrimary = skin.surface,
            primaryContainer = skin.accentContainer,
            onPrimaryContainer = skin.ink,
            secondary = skin.accent,
            onSecondary = skin.surface,
            secondaryContainer = skin.paperPanel,
            onSecondaryContainer = skin.ink,
            background = skin.background,
            onBackground = skin.ink,
            surface = skin.surface,
            onSurface = skin.ink,
            surfaceVariant = skin.paperPanel,
            onSurfaceVariant = skin.mutedInk,
            surfaceContainerLowest = skin.surface,
            surfaceContainerLow = skin.background,
            surfaceContainer = skin.paperPanel,
            surfaceContainerHigh = skin.paperPanel,
            surfaceContainerHighest = skin.paperPanel,
            outline = skin.border,
            outlineVariant = skin.border,
            error = skin.error,
            onError = skin.surface
        )
    }

    CompositionLocalProvider(LocalAureaSkin provides skin) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AureaTypography,
            shapes = AureaShapes,
            content = content
        )
    }
}
