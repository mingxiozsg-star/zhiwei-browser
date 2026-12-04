package com.java.myapplication.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.java.myapplication.ui.theme.GlassTone
import com.java.myapplication.ui.theme.LocalGlassBackdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import com.java.myapplication.ui.theme.LocalDarkTheme
import com.java.myapplication.ui.theme.glass
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType

/**
 * Miuix 版设置项组件集（液态玻璃版）。
 *
 * 与旧版的关键差别：
 *
 * 1. **不再把标题塞进 endActions**。旧实现传 `title = null`，把标题和摘要
 *    整个放进尾部 Row，于是 BasicComponent 认为"左边没有内容"，标题列用
 *    weight(1f) 撑开后，文字全挤在右侧、左侧空出一大片 —— 这就是
 *    「左边空着一大片，右边那一堆字挤成一块」的直接原因。
 *    现在标题走 BasicComponent 原生的 title/summary 参数，布局由组件自己排。
 *
 * 2. **分组卡片走 Miuix 原生 Card**。不再自绘玻璃 —— 设置页有 31 处分组，
 *    每处都涂玻璃会让整页反光，玻璃只保留给真正的浮层。
 */

/** 分组小标题 */
@Composable
fun MxSection(title: String) {
    SmallTitle(
        text = title,
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp)
    )
}

/**
 * 设置分组容器：一组设置项共用一张 Miuix 原生 Card。
 *
 * 这里**不开玻璃**。设置页有 31 处 `MxGroup { }`，若每处都自绘玻璃，整页都在
 * 反光，观感就是"玻璃到处乱窜"。内容区交给 Miuix 原生材质即可。
 *
 * 紧凑性靠两点（对齐参考应用）：
 * 1. `insideMargin = PaddingValues(0.dp)` —— 卡片自己不加内边距，行高由
 *    BasicComponent 的 InsideMargin(16dp) 单独控制，不会卡片 + 行双重内缩；
 * 2. 行间夹一条 HorizontalDivider —— 有分隔线时各行会贴得更紧，视觉是一张
 *    列表而不是一堆独立小块。
 */
@Composable
fun MxGroup(
    content: @Composable ColumnScope.() -> Unit,
) {
    // 分组容器本身不可点，按压反馈交给内部的行（MxItem → BasicComponent 自带）。
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(0.dp),
    ) {
        content()
    }
}

/** 分组内的行间分隔线：左侧留出图标位置，与 Miuix 列表一致 */
@Composable
fun MxDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp, end = 16.dp),
        thickness = 0.5.dp,
        color = MiuixTheme.colorScheme.dividerLine
    )
}

/** 可点击的设置项：左标题 + 可选摘要，右侧箭头 / 自定义尾部 */
@Composable
fun MxItem(
    title: String,
    summary: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    endContent: (@Composable () -> Unit)? = null,
) {
    BasicComponent(
        title = title,
        summary = summary,
        modifier = Modifier.fillMaxWidth(),
        // 必须把 onClick 透传给 BasicComponent，否则整行不可点。
        // 之前这里漏了这一个参数，导致设置页所有 MxItem 全部点不动 ——
        // BasicComponent 只有在 onClick != null 时才装 clickable，
        // 尾部那个箭头只是装饰，不会让行变成可点。
        onClick = onClick,
        // 图标走 BasicComponent 原生 startAction：由组件自己留位、对齐、跟 title
        // 基线，不再把 emoji 拼进 title 字符串（那是"左边空一大片"的老毛病）。
        startAction = icon?.let {
            {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.padding(end = 12.dp).size(22.dp)
                )
            }
        },
        endActions = when {
            endContent != null -> {
                { endContent() }
            }
            onClick != null -> {
                {
                    // 箭头用 Miuix 官方 ChevronForward，替掉原来的全角 ›
                    Icon(
                        imageVector = MiuixIcons.Regular.ChevronForward,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        modifier = Modifier.padding(start = 6.dp).size(18.dp)
                    )
                }
            }
            else -> null
        }
    )
}

/** 开关项：标题 + 可选摘要，右侧 Miuix Switch */
@Composable
fun MxSwitch(
    title: String,
    summary: String? = null,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit,
) {
    BasicComponent(
        title = title,
        summary = summary,
        modifier = Modifier.fillMaxWidth(),
        onClick = { if (enabled) onChange(!checked) },
        enabled = enabled,
        endActions = {
            Switch(
                checked = checked,
                onCheckedChange = { onChange(it) },
                enabled = enabled
            )
        }
    )
}

/** 纯展示项：左标题 + 右侧任意内容（不设 onClick，避免误触） */
@Composable
fun MxRowWithEnd(
    title: String,
    summary: String? = null,
    enabled: Boolean = true,
    endContent: @Composable () -> Unit,
) {
    BasicComponent(
        title = title,
        summary = summary,
        modifier = Modifier.fillMaxWidth(),
        enabled = enabled,
        endActions = { endContent() }
    )
}

/** 底部行内说明文本 */
@Composable
fun MxNote(text: String, color: Color = MiuixTheme.colorScheme.onSurfaceVariantSummary) {
    Text(
        text = text,
        color = color,
        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 6.dp)
    )
}

/** 卡片内部的一行说明（用于玻璃分组内） */
@Composable
fun MxCardNote(text: String) {
    Text(
        text = text,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
    )
}

/**
 * 卡片：**默认走 Miuix 原生材质**，只有真正的浮层才开玻璃。
 *
 * 早先的版本把所有卡片都涂成了玻璃，结果玻璃满屏乱窜、列表和设置页全在反光，
 * 这是错的。参考应用的做法是：内容区一律用 Miuix 原生 Card（surfaceContainer
 * 实心），玻璃只给「浮在内容之上」的元素用 —— 底栏、地址栏、底部面板、对话框。
 *
 * 所以这里的 [glass] 默认 false：
 *   - 列表项 / 设置分组 / 书签 / 下载项  → 保持默认（原生材质，不透明、稳）
 *   - 悬浮条 / 弹层 / 搜索框            → 显式 `glass = true`
 *
 * @param glass 是否使用液态玻璃。默认 false，不要随手打开。
 * @param tone 玻璃厚度，仅 [glass] 为 true 时生效。
 * @param tint 可选的品牌色倾向（选中态等），仅 [glass] 为 true 时生效。
 */
@Composable
fun MxCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    insideMargin: PaddingValues = PaddingValues(0.dp),
    glass: Boolean = false,
    tone: GlassTone = GlassTone.Regular,
    tint: Color? = null,
    backdrop: LayerBackdrop? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!glass) {
        // 原生卡片：材质交给 Miuix，与系统观感一致
        Card(
            modifier = modifier,
            cornerRadius = cornerRadius,
            insideMargin = insideMargin,
            content = content
        )
        return
    }

    val dark = LocalDarkTheme.current
    // 没显式传 backdrop 时，用根容器注入的那一份（CompositionLocal 只能在函数体内读）
    val resolvedBackdrop = backdrop ?: LocalGlassBackdrop.current
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .glass(tone, dark, shape, resolvedBackdrop)
            .then(
                if (tint != null) {
                    // 品牌色倾向叠在玻璃之上，仍保持半透明
                    Modifier.background(tint.copy(alpha = if (dark) 0.22f else 0.14f))
                } else {
                    Modifier
                }
            )
            .padding(insideMargin),
        content = content
    )
}
