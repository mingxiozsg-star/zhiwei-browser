package com.java.myapplication.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.dp

/**
 * 液态玻璃材质（Liquid Glass）。
 *
 * 为什么不直接用 miuix-blur：那个构件的 AndroidManifest 声明 minSdk=33，
 * 引入会把本项目最低支持从 24 强抬到 33，等于砍掉一大批设备。这里用
 * Compose 自带能力复刻同样的结构，不增加依赖、不抬 minSdk。
 *
 * 一层玻璃 = 三层叠加（从下往上）：
 *   1. 底色    半透明填充 + 顶部更亮的竖向渐变，决定"玻璃有多厚"
 *   2. 高光    顶部白色微渐变，模拟玻璃受光面，是"像玻璃"的关键
 *   3. 描边    1dp 半透明白边，勾出玻璃边缘
 *
 * 全项目所有面板 / 卡片 / 输入框都从这一层取材质，避免各页面各写一套
 * 半透明色值，那正是材质割裂的来源。
 */

/** 玻璃强度档位 */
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

/** 一套玻璃参数。所有字段已按明暗算好，渲染时直接用。 */
data class GlassSpec(
    /** 主填充色（已含 alpha） */
    val fill: Color,
    /** 顶部受光渐变起点色（已含 alpha） */
    val topFill: Color,
    /** 高光强度 */
    val highlight: Float,
    /** 描边色（已含 alpha） */
    val border: Color,
)

/**
 * 按档位生成玻璃参数。
 *
 * 暗色刻意不用纯黑：用带蓝调的深板岩半透明，让面板能透出背后的壁纸/内容。
 * 纯黑会把背景"吃掉"，就是「有些地方是纯黑色」的成因。
 */
fun glassSpec(tone: GlassTone, dark: Boolean): GlassSpec {
    // 暗色底：带蓝调的深板岩，不是纯黑
    val darkBase = Color(0xFF161A24)
    // 亮色底：白
    val lightBase = Color(0xFFFFFFFF)

    val fillAlpha: Float
    val topAlpha: Float
    val highlight: Float
    val borderAlpha: Float

    when (tone) {
        GlassTone.Thin -> {
            fillAlpha = if (dark) 0.18f else 0.34f
            topAlpha = if (dark) 0.28f else 0.56f
            highlight = 0.10f
            borderAlpha = if (dark) 0.10f else 0.24f
        }
        GlassTone.Regular -> {
            fillAlpha = if (dark) 0.28f else 0.48f
            topAlpha = if (dark) 0.40f else 0.70f
            highlight = 0.14f
            borderAlpha = if (dark) 0.14f else 0.32f
        }
        GlassTone.Thick -> {
            fillAlpha = if (dark) 0.40f else 0.64f
            topAlpha = if (dark) 0.54f else 0.82f
            highlight = 0.18f
            borderAlpha = if (dark) 0.18f else 0.40f
        }
        GlassTone.Overlay -> {
            fillAlpha = if (dark) 0.54f else 0.76f
            topAlpha = if (dark) 0.68f else 0.94f
            highlight = 0.20f
            borderAlpha = if (dark) 0.22f else 0.46f
        }
    }

    val base = if (dark) darkBase else lightBase
    return GlassSpec(
        fill = base.copy(alpha = fillAlpha),
        topFill = Color.White.copy(alpha = topAlpha),
        highlight = highlight,
        border = Color.White.copy(alpha = borderAlpha),
    )
}

/**
 * 给任意容器套上液态玻璃材质。
 *
 * 用法：`Modifier.glass(GlassTone.Regular, dark)`，内部已 clip，调用方不必再 clip。
 *
 * 关于模糊：这里**刻意不做 RenderEffect 真模糊**。
 *
 * 原因是 Compose 的 `graphicsLayer { renderEffect = blur }` 模糊的是
 * 「这个图层自身的渲染结果」，不是「图层背后的内容」。如果把它挂在卡片
 * Modifier 上，卡片里的所有文字会被一起模糊掉 —— 设置页几十行文字会全部发虚，
 * 这是个比材质不统一更严重的问题。
 *
 * 真正"透出背后并模糊"需要抓背景快照（Haze 那类方案，或 miuix-blur），
 * 而 miuix-blur 的 minSdk 是 33。所以这里走的是业界更常见的仿玻璃路线：
 * 多层半透明 + 顶部高光 + 1dp 描边。视觉上足够"玻璃"，且零性能开销、
 * 不影响任何文字清晰度。
 */
fun Modifier.glass(
    tone: GlassTone,
    dark: Boolean,
    shape: Shape = RoundedCornerShape(20.dp),
): Modifier {
    val spec = glassSpec(tone, dark)
    return this
        .clip(shape)
        .background(
            Brush.verticalGradient(
                0f to spec.topFill,
                0.42f to spec.fill,
                1f to spec.fill
            )
        )
        .background(
            Brush.verticalGradient(
                0f to Color.White.copy(alpha = spec.highlight),
                0.35f to Color.Transparent,
                1f to Color.Transparent
            )
        )
        .border(1.dp, spec.border, shape)
}

/** 玻璃容器：Modifier.glass + 内容 */
@Composable
fun GlassBox(
    tone: GlassTone,
    dark: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.glass(tone, dark, shape),
        content = { content() }
    )
}

/**
 * 页面级背景：避免"整片纯黑 / 整片死白"。
 *
 * 暗色＝深蓝黑 + 两枚极淡品牌色光斑（左上靛蓝、右下青绿）；
 * 亮色＝近白 + 同样光斑。玻璃面板盖上去才有东西可透。
 */
@Composable
fun AppBackdrop(dark: Boolean, modifier: Modifier = Modifier) {
    val base = if (dark) Color(0xFF0B0D12) else Color(0xFFF7F8FC)
    val glowA = if (dark) Indigo500.copy(alpha = 0.20f) else Indigo300.copy(alpha = 0.30f)
    val glowB = if (dark) Teal400.copy(alpha = 0.10f) else Teal400.copy(alpha = 0.16f)

    Box(modifier = modifier.fillMaxSize().background(base)) {
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(glowA, Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(0f, 0f),
                        radius = 1500f
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(glowB, Color.Transparent),
                        center = androidx.compose.ui.geometry.Offset(2200f, 3400f),
                        radius = 1700f
                    )
                )
        )
    }
}