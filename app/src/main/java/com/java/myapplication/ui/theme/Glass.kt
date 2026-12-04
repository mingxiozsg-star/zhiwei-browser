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
 *  - [Modifier.glassPanel] 会对传入的 backdrop 快照做真实的模糊与折射（AGSL 着色器）。
 *    **但本项目不自行挂 backdrop**：官方要求快照必须排除玻璃宿主自身
 *    （"the backdrop must exclude the sheet host and its scrim"），而在根容器
 *    统一挂会让玻璃被录进自己的快照，形成采样自身 → 渲染递归。
 *    因此调用方不传时 backdrop 为 null，稳定走下面的 fallback 实心填充；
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
 * [backdrop] 由调用方决定；不传时保持 null，glassPanel 内部走 fallback 填充
 * （纯色 surfaceContainer），不会出现「透明到看不见」。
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

    // 不接管 backdrop：把它挂在根容器上会让玻璃自己也被录进快照，
    // 形成 backdrop 采样自身 → 渲染线程无限递归（v2.4.0 启动崩溃原因）。
    // 因此这里原样透传，调用方不传时恒为 null，glassPanel 内部走 fallback。
    return this.glassPanel(
        backdrop = backdrop,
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
