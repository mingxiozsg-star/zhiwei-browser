package com.java.myapplication.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPress
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassStyles
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.foundation.interaction.MutableInteractionSource

/**
 * 液态玻璃材质（Liquid Glass）—— **直接用组件库官方的 miuix-glass**。
 *
 * 历史：这里曾经是一套自造的仿玻璃（多层半透明渐变 + 顶部高光 + 1dp 描边，
 * 共 149 行）。那套东西没有任何动效，也不会真正模糊背后的内容，
 * 只是个「看起来像玻璃的色块」。
 *
 * 现在全部改为官方 miuix-glass：
 *  - 背后内容由 [rememberLayerBackdrop] + [Modifier.layerBackdrop] 抓成快照，
 *    [Modifier.glassPanel] 对快照做**真实的模糊与折射**（走 AGSL 运行时着色器）；
 *  - 材质参数用官方 [GlassStyles]（Thin / Regular / Bold 对应不同厚度）；
 *  - 按键反馈用官方 [Modifier.glassPress]（按下去有回弹缩放）；
 *  - 设备不支持运行时着色器（Android < 13）时，glassPanel 自动走 fallback
 *    实心填充，不会崩。
 *
 * 保留 [GlassTone] 枚举只是为了不改调用方：它现在映射到官方 GlassStyles 的三档厚度。
 */

/** 玻璃强度档位（映射到官方 GlassStyles） */
enum class GlassTone {
    /** 最薄：输入框、搜索框 */
    Thin,

    /** 常规：卡片、列表分组 */
    Regular,

    /** 厚：弹层、浮起面板 */
    Thick,

    /** 覆盖层：浮在内容之上、需要强可读性 */
    Overlay,
}

/** 按档位和明暗选官方 GlassStyle */
private fun styleFor(tone: GlassTone, dark: Boolean) = when (tone) {
    GlassTone.Thin ->
        if (dark) GlassStyles.CommonSmallThin else GlassStyles.CommonSmallThin
    GlassTone.Regular ->
        if (dark) GlassStyles.CommonMediumRegularDark else GlassStyles.CommonMediumRegularLowLight
    GlassTone.Thick ->
        if (dark) GlassStyles.CommonMediumBoldDark else GlassStyles.CommonMediumBoldLight
    GlassTone.Overlay ->
        if (dark) GlassStyles.CommonMediumBoldDark else GlassStyles.CommonMediumBoldLight
}

/**
 * 给任意容器套上官方液态玻璃。
 *
 * [backdrop] 来自 [rememberGlassBackdrop]；传 null 时自动降级为玻璃面板的
 * fallback 填充（纯色 surfaceContainer），不会出现「透明到看不见」。
 */
@Composable
fun Modifier.glass(
    tone: GlassTone,
    dark: Boolean,
    shape: Shape = RoundedCornerShape(20.dp),
    backdrop: LayerBackdrop? = null,
): Modifier {
    val resolved = remember(shape) {
        // GlassShape 只有「四个 CornerSize」这一个构造函数，没有单 Dp 的重载，
        // 所以不能写 GlassShape(20.dp)，必须从 RoundedCornerShape 逐角搬。
        val r = shape as? RoundedCornerShape ?: RoundedCornerShape(20.dp)
        GlassShape(
            topStart = r.topStart,
            topEnd = r.topEnd,
            bottomEnd = r.bottomEnd,
            bottomStart = r.bottomStart,
            smoothing = 0.6f,
    )
    }

    // 调用方没传时用根容器注入的那一份；两者都空时才真正走 fallback 填充
    val resolvedBackdrop = backdrop ?: LocalGlassBackdrop.current
    return this.glassPanel(
        backdrop = resolvedBackdrop,
        shape = resolved,
        style = styleFor(tone, dark),
        fallback = Modifier.backgroundCompat(MiuixTheme.colorScheme.surfaceContainer),
        shading = true,
    )
}

/** 兜底填充：不依赖 backdrop 也能看见一块面板 */
private fun Modifier.backgroundCompat(color: androidx.compose.ui.graphics.Color): Modifier =
    this.background(color)

/**
 * 创建一个用于抓取「玻璃背后内容」的 backdrop。
 *
 * 用法是两步：
 * 1. 把 `Modifier.layerBackdrop(backdrop)` 挂在**内容容器**上（被玻璃盖住的那层）；
 * 2. 把 `backdrop` 传给玻璃面板。
 */
@Composable
fun rememberGlassBackdrop(): LayerBackdrop = rememberLayerBackdrop()

/**
 * 玻璃容器：官方材质 + 可选按压反馈。
 *
 * @param clickable 传非 null 时自动装官方 [Modifier.glassPress]，按下有回弹缩放。
 */
@Composable
fun GlassContainer(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    tone: GlassTone = GlassTone.Regular,
    dark: Boolean = LocalDarkTheme.current,
    backdrop: LayerBackdrop? = null,
    insideMargin: PaddingValues = PaddingValues(0.dp),
    clickable: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(cornerRadius)
    val source = interactionSource ?: remember { MutableInteractionSource() }

    var m = modifier.glass(tone = tone, dark = dark, shape = shape, backdrop = backdrop)
    if (clickable) {
        m = m.glassPress(source, enabled = true)
    }

    Column(
        modifier = m.padding(insideMargin),
        content = content,
    )
}
