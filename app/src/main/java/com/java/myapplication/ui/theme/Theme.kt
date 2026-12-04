package com.java.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import top.yukonga.miuix.kmp.blur.LayerBackdrop

/**
 * Material3 色板 —— 与 Miuix 默认色板对齐（系统蓝 + 中性灰）。
 *
 * 只覆写实际用到的槽位，其余走 Material3 默认值，避免再引入第三套颜色。
 * 深色模式使用中性灰（#1A1A1A / #242424），不是以前的偏蓝板岩色。
 */
private val DarkColorScheme = darkColorScheme(
    primary = BrandBlueDark,
    onPrimary = Neutral1000,
    primaryContainer = BrandBlue,
    onPrimaryContainer = Neutral0,
    secondary = Neutral400,
    onSecondary = Neutral1000,
    background = DarkBg,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkContainer,
    onSurfaceVariant = DarkOnSurfaceDim,
    outline = DarkDivider,
    error = BrandRed
)

private val LightColorScheme = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Neutral0,
    primaryContainer = BrandBlueContainer,
    onPrimaryContainer = BrandBlue,
    secondary = Neutral600,
    onSecondary = Neutral0,
    background = Neutral0,
    onBackground = Neutral1000,
    surface = Neutral0,
    onSurface = Neutral1000,
    surfaceVariant = Neutral50,
    onSurfaceVariant = Neutral700,
    outline = Neutral300,
    error = BrandRed
)

/**
 * 全局明暗信号。
 *
 * 玻璃材质需要知道"当前是不是暗色"才能给出正确的透明度 —— 亮色玻璃盖在
 * 深色壁纸上是雾，暗色玻璃盖在白底上是脏灰。之前每个页面各自传 dark 参数，
 * 漏传的地方就退回亮色，于是同一屏里出现两种材质。
 *
 * 这里用 CompositionLocal 统一注入，组件内部直接取，不再依赖调用方传参。
 * 默认跟随系统。
 */
val LocalDarkTheme = staticCompositionLocalOf { false }

/**
 * 全局玻璃 backdrop。
 *
 * 官方 miuix-glass 的机制是：先把「玻璃背后那层内容」用 Modifier.layerBackdrop
 * 抓成一张快照，再让 Modifier.glassPanel 对快照做模糊与折射。如果不挂
 * layerBackdrop，backdrop 就永远是 null，所有玻璃都会静默走 fallback，
 * 退化成一块不透明的 surfaceContainer —— 看起来就像「没有玻璃」。
 *
 * 所以在根容器统一创建一次，向下传给每个玻璃面板。
 */
val LocalGlassBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography,
        content = {
            // 内层再包一层 Miuix 主题：两套设计系统的 CompositionLocal 互不干扰。
            // 两层现在使用同一套中性色，混用组件也不会串色。
            CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
                ZhiweiMiuixTheme(darkTheme = darkTheme, content = content)
            }
        }
    )
}
