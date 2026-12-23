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
data class UnionSemanticColors(
    val headerDeep: Color,
    val noticeBackground: Color,
    val noticeContent: Color,
    val statusReviewBg: Color,
    val statusReviewInk: Color,
    val statusActionBg: Color,
    val statusActionInk: Color,
    val statusDoneBg: Color,
    val statusDoneInk: Color,
    val dangerBg: Color,
    val dangerInk: Color
)

private val LightSemanticColors = UnionSemanticColors(
    headerDeep = ForestGreen,
    noticeBackground = AmberNoticeBg,
    noticeContent = AmberNoticeInk,
    statusReviewBg = AmberNoticeBg,
    statusReviewInk = AmberStatusInk,
    statusActionBg = ActionBlueBg,
    statusActionInk = ActionBlueInk,
    statusDoneBg = DoneGreenBg,
    statusDoneInk = DoneGreenInk,
    dangerBg = DangerRedBg,
    dangerInk = DangerRed
)

private val DarkSemanticColors = UnionSemanticColors(
    headerDeep = Color(0xFF0E2F29),
    noticeBackground = DarkAmberBg,
    noticeContent = DarkAmberInk,
    statusReviewBg = DarkAmberBg,
    statusReviewInk = DarkAmberInk,
    statusActionBg = DarkBlueBg,
    statusActionInk = DarkBlueInk,
    statusDoneBg = DarkDoneBg,
    statusDoneInk = DarkDoneInk,
    dangerBg = Color(0xFF421C19),
    dangerInk = Color(0xFFFFB4AB)
)

val LocalUnionColors = staticCompositionLocalOf { LightSemanticColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = MintContainer,
    onPrimaryContainer = ForestGreen,
    secondary = ForestGreen,
    onSecondary = Color.White,
    secondaryContainer = SoftSageChip,
    onSecondaryContainer = ForestGreen,
    tertiary = WarmGold,
    onTertiary = InkDark,
    background = SageCanvas,
    onBackground = InkDark,
    surface = Color.White,
    onSurface = InkDark,
    surfaceVariant = SoftSageChip,
    onSurfaceVariant = MutedSlate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAF9),
    surfaceContainer = Color(0xFFF0F5F2),
    surfaceContainerHigh = Color(0xFFE7EFEA),
    surfaceContainerHighest = Color(0xFFDDE7E2),
    outline = InputBorderSage,
    outlineVariant = LineSage,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedBg,
    onErrorContainer = DangerRed
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    onPrimary = DarkOnPrimary,
    primaryContainer = Color(0xFF174537),
    onPrimaryContainer = Color(0xFFD2F3E4),
    secondary = CanopyGreen,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF1D352E),
    onSecondaryContainer = Color(0xFFD0E7DE),
    tertiary = WarmGold,
    onTertiary = InkDark,
    background = DarkCanvas,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkTextMuted,
    surfaceContainerLowest = Color(0xFF0B1210),
    surfaceContainerLow = Color(0xFF121D1A),
    surfaceContainer = DarkSurface,
    surfaceContainerHigh = DarkSurfaceElevated,
    surfaceContainerHighest = Color(0xFF233832),
    outline = Color(0xFF3E5951),
    outlineVariant = DarkOutline,
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF5A1D18),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val AmaderUnionShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun AmaderUnionTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val semanticColors = if (darkTheme) DarkSemanticColors else LightSemanticColors

    CompositionLocalProvider(LocalUnionColors provides semanticColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AmaderUnionTypography,
            shapes = AmaderUnionShapes,
            content = content
        )
    }
}
