package com.java.myapplication.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * Miuix 主题（MIUI / HyperOS 视觉）。
 *
 * 为什么单独一层：Material3 和 Miuix 各自用独立的 CompositionLocal 提供颜色/字体，
 * 互不干扰。所以可以嵌套成 `MaterialTheme { MiuixTheme { ... } }`，
 * 同一个界面里两边取色都能拿到值 —— 迁移可以逐屏进行，不必一次性推平。
 *
 * 配色沿用知微品牌：靛蓝主色 × 青绿辅色 × 樱粉强调。
 */

/** 亮色：白底、浅灰容器、靛蓝主色，贴近 HyperOS 的清爽感 */
private fun zhiweiLightColors() = lightColorScheme(
    primary = Indigo500,
    onPrimary = Color.White,
    primaryVariant = Indigo600,
    onPrimaryVariant = Indigo100,

    disabledPrimary = Indigo100,
    disabledOnPrimary = Indigo50,
    disabledPrimaryButton = Indigo100,
    disabledOnPrimaryButton = Color.White,
    disabledPrimarySlider = Indigo100,

    primaryContainer = Indigo600,
    onPrimaryContainer = Color.White,

    secondary = Slate100,
    onSecondary = Slate900,
    secondaryVariant = Slate50,
    onSecondaryVariant = Slate700,
    disabledSecondary = Slate100,
    disabledOnSecondary = Slate200,
    disabledSecondaryVariant = Slate50,
    disabledOnSecondaryVariant = Slate200,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate700,
    secondaryContainerVariant = Slate50,
    onSecondaryContainerVariant = Slate700,

    tertiaryContainer = Indigo50,
    onTertiaryContainer = Indigo600,
    tertiaryContainerVariant = Indigo50,

    background = Slate50,
    onBackground = Slate900,
    onBackgroundVariant = Slate700,
    surface = Slate50,
    onSurface = Slate900,
    surfaceVariant = Color.White,
    onSurfaceSecondary = Slate700,
    onSurfaceVariantSummary = Slate700,
    onSurfaceVariantActions = Slate700,
    disabledOnSurface = Slate200,

    surfaceContainer = Color.White,
    onSurfaceContainer = Slate900,
    onSurfaceContainerVariant = Slate700,
    surfaceContainerHigh = Slate100,
    onSurfaceContainerHigh = Slate700,
    surfaceContainerHighest = Slate100,
    onSurfaceContainerHighest = Slate900,

    outline = Slate200,
    dividerLine = Slate200,
    windowDimming = Color.Black.copy(alpha = 0.3f),

    sliderKeyPoint = Indigo300,
    sliderKeyPointForeground = Teal400,
    sliderBackground = Slate100
)

/** 暗色：深板岩底 + 亮靛蓝，避免纯黑刺眼 */
private fun zhiweiDarkColors() = darkColorScheme(
    primary = Indigo300,
    onPrimary = Slate950,
    primaryVariant = Indigo500,
    onPrimaryVariant = Indigo100,

    disabledPrimary = Slate700,
    disabledOnPrimary = Slate700,
    disabledPrimaryButton = Slate700,
    disabledOnPrimaryButton = Slate700,
    disabledPrimarySlider = Slate700,

    primaryContainer = Indigo700,
    onPrimaryContainer = Indigo100,

    secondary = Slate800,
    onSecondary = Slate100,
    secondaryVariant = Slate700,
    onSecondaryVariant = Slate100,
    disabledSecondary = Slate800,
    disabledOnSecondary = Slate700,
    disabledSecondaryVariant = Slate700,
    disabledOnSecondaryVariant = Slate700,
    secondaryContainer = Slate800,
    onSecondaryContainer = Slate200,
    secondaryContainerVariant = Slate700,
    onSecondaryContainerVariant = Slate200,

    tertiaryContainer = Slate800,
    onTertiaryContainer = Teal400,
    tertiaryContainerVariant = Slate800,

    background = Slate950,
    onBackground = Slate100,
    onBackgroundVariant = Slate200,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate900,
    onSurfaceSecondary = Slate200,
    onSurfaceVariantSummary = Slate200,
    onSurfaceVariantActions = Slate200,
    disabledOnSurface = Slate700,

    surfaceContainer = Slate900,
    onSurfaceContainer = Slate100,
    onSurfaceContainerVariant = Slate200,
    surfaceContainerHigh = Slate800,
    onSurfaceContainerHigh = Slate200,
    surfaceContainerHighest = Slate800,
    onSurfaceContainerHighest = Slate100,

    outline = Slate700,
    dividerLine = Slate800,
    windowDimming = Color.Black.copy(alpha = 0.6f),

    sliderKeyPoint = Indigo700,
    sliderKeyPointForeground = Teal400,
    sliderBackground = Slate800
)

/**
 * 知微 Miuix 主题。包在 MaterialTheme 内层使用，
 * 让 Miuix 组件（Card / BasicComponent / Switch / TopAppBar…）拿到品牌配色。
 */
@Composable
fun ZhiweiMiuixTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MiuixTheme(
        colors = if (darkTheme) zhiweiDarkColors() else zhiweiLightColors(),
        content = content
    )
}
