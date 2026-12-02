package com.java.myapplication.ui.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.java.myapplication.ui.theme.GlassTone
import com.java.myapplication.ui.theme.LocalDarkTheme
import com.java.myapplication.ui.theme.glass
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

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
 * 2. **分组卡片改用液态玻璃**。原先 Card 用 surfaceContainer 实心色，
 *    暗色下就是一块纯黑；现在统一走 GlassTone.Regular。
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
 * 玻璃分组容器：一组设置项共用一张玻璃卡。
 *
 * 不用 Miuix Card（它的 squircleSurface 只支持实心色），改为自绘液态玻璃，
 * 让暗色下也能透出背景层次。
 *
 * 明暗从 LocalDarkTheme 自动读取 —— SettingsScreen 里有 31 处 `MxGroup { }`
 * 调用，逐个改签名不现实，也让调用方重新承担"必须记得传对"的责任。
 */
@Composable
fun MxGroup(
    content: @Composable () -> Unit,
) {
    val dark = LocalDarkTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .glass(GlassTone.Regular, dark)
    ) {
        content()
    }
}

/** 可点击的设置项：左标题 + 可选摘要，右侧箭头 / 自定义尾部 */
@Composable
fun MxItem(
    title: String,
    summary: String? = null,
    onClick: (() -> Unit)? = null,
    endContent: (@Composable () -> Unit)? = null,
) {
    BasicComponent(
        title = title,
        summary = summary,
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        endActions = when {
            endContent != null -> {
                { endContent() }
            }
            onClick != null -> {
                {
                    Text(
                        text = "›",
                        color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                        fontSize = MiuixTheme.textStyles.title3.fontSize,
                        modifier = Modifier.padding(start = 8.dp)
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
 * 液态玻璃卡片：**全项目所有卡片都该走这里，不要再直接用 Miuix `Card`**。
 *
 * 为什么必须替换：Miuix `Card` 内部是 `squircleSurface(color = colors.color)`，
 * 只能画实心色。默认色 `surfaceContainer` 在暗色下是 `Slate900`、亮色下是纯白，
 * 盖在玻璃背景上就是一块不透明的板子 —— 这就是「旧材质残留、割裂感」的来源。
 * 之前 12 个页面、20 处 `Card` 各写各的实心色，没有一处透出背景。
 *
 * 这里保留 `insideMargin` / `cornerRadius` 两个参数名，行为与原 `Card` 一致，
 * 调用点只需把 `Card(` 换成 `MxCard(`、删掉 `colors = ...` 即可。
 *
 * 明暗自动从 [LocalDarkTheme] 读取，调用方不必传。
 *
 * @param tone 玻璃厚度。普通内容卡用 Regular；浮在内容之上、需要强可读性的用 Thick。
 * @param tint 可选的品牌色倾向（如选中态）。传 null 走中性玻璃。
 */
@Composable
fun MxCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 16.dp,
    insideMargin: PaddingValues = PaddingValues(0.dp),
    tone: GlassTone = GlassTone.Regular,
    tint: Color? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val dark = LocalDarkTheme.current
    val shape = RoundedCornerShape(cornerRadius)
    Column(
        modifier = modifier
            .clip(shape)
            .glass(tone, dark, shape)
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
