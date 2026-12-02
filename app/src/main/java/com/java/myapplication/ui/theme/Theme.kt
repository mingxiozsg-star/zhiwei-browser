package com.java.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

private val DarkColorScheme = darkColorScheme(
    primary = Indigo300,
    onPrimary = Slate950,
    primaryContainer = Indigo700,
    onPrimaryContainer = Indigo100,
    secondary = Teal400,
    onSecondary = Slate950,
    secondaryContainer = Slate800,
    onSecondaryContainer = Teal400,
    tertiary = Pink400,
    background = Slate950,
    onBackground = Slate100,
    surface = Slate900,
    onSurface = Slate100,
    surfaceVariant = Slate800,
    onSurfaceVariant = Slate200,
    outline = Slate700
)

private val LightColorScheme = lightColorScheme(
    primary = Indigo500,
    onPrimary = Slate50,
    primaryContainer = Indigo100,
    onPrimaryContainer = Indigo700,
    secondary = Teal400,
    secondaryContainer = Slate100,
    onSecondaryContainer = Slate800,
    tertiary = Pink400,
    background = Slate50,
    onBackground = Slate900,
    surface = Slate50,
    onSurface = Slate900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    outline = Slate200
)

/**
 * 全局明暗信号。
 *
 * 玻璃材质需要知道"当前是不是暗色"才能给出正确的透明度 —— 亮色玻璃盖在
 * 深色壁纸上是雾，暗色玻璃盖在白底上是脏灰。之前每个页面各自传 dark 参数，
 * 漏传的地方就退回亮色，于是同一屏里出现两种材质。
 *
 * 这里用 CompositionLocal 统一注入，组件内部直接取，不再依赖调用方传参。
 * 默认 false（亮色）：万一有组件在 Theme 之外渲染，也不会崩。
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = {
            // 内层再包一层 Miuix 主题：两套设计系统的 CompositionLocal 互不干扰，
            // 这样迁移中的界面可以混用 Material3 与 Miuix 组件而不串色。
            CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
                ZhiweiMiuixTheme(darkTheme = darkTheme, content = content)
            }
        }
    )
}