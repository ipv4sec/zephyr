package com.moejs.zephyr.core.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object Spacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object Radius {
    val xs = 2.dp
    val sm = 3.dp
    val md = 4.dp
    val lg = 6.dp
    val pill = 3.dp
}

/** Paper, ink and metal: a restrained editorial palette adapted for Zephyr. */
object Editorial {
    val Paper = Color(0xFFF5F7F8)
    val Paper2 = Color(0xFFE7EBED)
    val Paper3 = Color(0xFFDDE2E5)
    val Ink = Color(0xFF14171A)
    val Ink2 = Color(0xFF3D444B)
    val Ink3 = Color(0xFF50575E)
    val Metal = Color(0xFF555C63)
    val Line = Color(0xFFCFD3D6)
    val Success = Color(0xFF286548)
    val Warning = Color(0xFF8B580C)
    val Info = Color(0xFF365D76)
    val Error = Color(0xFFB3141B)
}

/** 全局统一语义色彩，解决业务代码私自 hardcode 颜色问题。 */
data class AppSemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val info: Color,
    val onInfo: Color,
    val infoContainer: Color,
    val onInfoContainer: Color,
    val diffAdd: Color,
    val diffAddBg: Color,
    val diffRemove: Color,
    val diffRemoveBg: Color,
    val subtleText: Color,
    val subtleBorder: Color,
    val cardSurface: Color,
    val pageBackground: Color,
    val mutedSurface: Color,
    val capsuleSurface: Color,
    val buttonMutedBg: Color
)

val LightSemanticColors = AppSemanticColors(
    success = Editorial.Success,
    onSuccess = Color.White,
    successContainer = Color(0xFFE2EEE7),
    onSuccessContainer = Editorial.Success,
    warning = Editorial.Warning,
    onWarning = Color.White,
    warningContainer = Color(0xFFF2E9D7),
    onWarningContainer = Editorial.Warning,
    info = Editorial.Info,
    onInfo = Color.White,
    infoContainer = Color(0xFFE0EBF1),
    onInfoContainer = Editorial.Info,
    diffAdd = Editorial.Success,
    diffAddBg = Color(0xFFE2EEE7),
    diffRemove = Editorial.Error,
    diffRemoveBg = Color(0xFFF5E4E4),
    subtleText = Editorial.Ink3,
    subtleBorder = Editorial.Line,
    cardSurface = Editorial.Paper,
    pageBackground = Editorial.Paper,
    mutedSurface = Editorial.Paper2,
    capsuleSurface = Editorial.Paper2,
    buttonMutedBg = Editorial.Paper2
)

val LocalAppSemanticColors = staticCompositionLocalOf { LightSemanticColors }

val MaterialTheme.semanticColors: AppSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppSemanticColors.current

internal val LightColorScheme = lightColorScheme(
    primary = Editorial.Ink,
    onPrimary = Editorial.Paper,
    primaryContainer = Editorial.Paper2,
    onPrimaryContainer = Editorial.Ink,
    secondary = Editorial.Metal,
    onSecondary = Editorial.Paper,
    secondaryContainer = Editorial.Paper3,
    onSecondaryContainer = Editorial.Ink2,
    tertiary = Editorial.Success,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE2EEE7),
    onTertiaryContainer = Editorial.Success,
    background = Editorial.Paper,
    onBackground = Editorial.Ink,
    surface = Editorial.Paper,
    onSurface = Editorial.Ink,
    surfaceVariant = Editorial.Paper2,
    onSurfaceVariant = Editorial.Ink2,
    surfaceTint = Color.Transparent,
    surfaceContainerLowest = Editorial.Paper,
    surfaceContainerLow = Editorial.Paper,
    surfaceContainer = Editorial.Paper2,
    surfaceContainerHigh = Editorial.Paper2,
    surfaceContainerHighest = Editorial.Paper3,
    surfaceBright = Editorial.Paper,
    surfaceDim = Editorial.Paper3,
    outline = Editorial.Metal,
    outlineVariant = Editorial.Line,
    error = Editorial.Error,
    onError = Color.White,
    errorContainer = Color(0xFFF5E4E4),
    onErrorContainer = Editorial.Error
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.xs),
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.lg)
)

private val AppTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 26.sp, lineHeight = 34.sp),
        titleLarge = titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold, fontSize = 24.sp, lineHeight = 32.sp, letterSpacing = 0.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, letterSpacing = 0.sp),
        bodyLarge = bodyLarge.copy(fontSize = 15.sp, lineHeight = 24.sp, letterSpacing = 0.sp),
        bodyMedium = bodyMedium.copy(fontSize = 14.sp, lineHeight = 22.sp, letterSpacing = 0.sp),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp)
    )
}

/** Editorial light theme; terminal uses a corresponding fixed ANSI palette. */
@Composable
fun AIEditorTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppSemanticColors provides LightSemanticColors) {
        MaterialTheme(
            colorScheme = LightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
