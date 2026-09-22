package com.moejs.zephyr.core.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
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
    val xs = 4.dp
    val sm = 6.dp
    val md = 8.dp
    val lg = 12.dp
    /** 胶囊形态：Now UI 输入框 / 标签（原 radius 32 / 54）统一取全圆。 */
    val pill = 999.dp
}

/**
 * Now UI Kit 语义色板（纯浅色设计，应用不跟随系统深色模式）。
 *
 * 值对照 now-ui（Creative Tim Now UI Kit Flutter）`lib/constants/Theme.dart`：
 * primary #F96332、info #2CA8FF、success #18CE0F、error #FF3636、warning #FFB236、
 * text #2C2C2C、muted #8898AA、time #9A9A9A、border #E7E7E7、input #DCDCDC。
 */
object NowUI {
    val Primary = Color(0xFFF96332)
    val Info = Color(0xFF2CA8FF)
    val Success = Color(0xFF18CE0F)
    val Error = Color(0xFFFF3636)
    val Warning = Color(0xFFFFB236)
    val Text = Color(0xFF2C2C2C)
    val Muted = Color(0xFF8898AA)
    val Time = Color(0xFF9A9A9A)
    val Border = Color(0xFFE7E7E7)
    val Input = Color(0xFFDCDCDC)
    val SwitchOff = Color(0xFF898989)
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
    success = NowUI.Success,
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFE3FBE0),
    onSuccessContainer = Color(0xFF0B7A0B),
    warning = NowUI.Warning,
    onWarning = Color(0xFFFFFFFF),
    warningContainer = Color(0xFFFFF3DC),
    onWarningContainer = Color(0xFF8A5A00),
    info = NowUI.Info,
    onInfo = Color(0xFFFFFFFF),
    infoContainer = Color(0xFFE1F2FF),
    onInfoContainer = Color(0xFF0B6BA8),
    diffAdd = NowUI.Success,
    diffAddBg = Color(0x2618CE0F),
    diffRemove = NowUI.Error,
    diffRemoveBg = Color(0x26FF3636),
    subtleText = NowUI.Time,
    subtleBorder = NowUI.Border,
    cardSurface = Color(0xFFFFFFFF),
    pageBackground = Color(0xFFFFFFFF),
    mutedSurface = Color(0xFFF2F2F4),
    capsuleSurface = Color(0xFFEDEDED),
    buttonMutedBg = Color(0xFFF0F0F2)
)

val LocalAppSemanticColors = staticCompositionLocalOf { LightSemanticColors }

val MaterialTheme.semanticColors: AppSemanticColors
    @Composable
    @ReadOnlyComposable
    get() = LocalAppSemanticColors.current

internal val LightColorScheme = lightColorScheme(
    primary = NowUI.Primary,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFEDECF),
    onPrimaryContainer = Color(0xFFB23A17),
    secondary = NowUI.Info,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFD8EEFF),
    onSecondaryContainer = Color(0xFF0B6BA8),
    tertiary = NowUI.Success,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE3FBE0),
    onTertiaryContainer = Color(0xFF0B7A0B),
    background = Color(0xFFFFFFFF),
    onBackground = NowUI.Text,
    surface = Color(0xFFFFFFFF),
    onSurface = NowUI.Text,
    surfaceVariant = Color(0xFFF7F7F7),
    onSurfaceVariant = NowUI.Muted,
    surfaceTint = Color.White,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFCFCFC),
    surfaceContainer = Color(0xFFFFFFFF),
    surfaceContainerHigh = Color(0xFFF7F7F7),
    surfaceContainerHighest = Color(0xFFF2F2F4),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFEFEFEF),
    outline = NowUI.Input,
    outlineVariant = NowUI.Border,
    error = NowUI.Error,
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE3E3),
    onErrorContainer = Color(0xFFB71C1C)
)

/** Now UI 排版：标题 18（Navbar w400 / 分组标题 w600），正文 14，弱化字重。 */
private val AppTypography = Typography().run {
    copy(
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.sp, fontSize = 18.sp),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp, fontSize = 18.sp),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, fontSize = 15.sp),
        bodyLarge = bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
        bodyMedium = bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.Medium, letterSpacing = 0.sp)
    )
}

/**
 * 全局主题：Now UI Kit 风格纯浅色（白底 + 橙主色），不跟随系统深色模式。
 * 终端内容区配色独立（`TerminalSettings` 固定 Termius Dark），不受本主题影响。
 */
@Composable
fun AIEditorTheme(
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalAppSemanticColors provides LightSemanticColors) {
        MaterialTheme(
            colorScheme = LightColorScheme,
            typography = AppTypography,
            content = content
        )
    }
}
