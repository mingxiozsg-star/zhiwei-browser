package com.java.myapplication.ui.miuix

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * Miuix 版设置项组件集。
 *
 * 旧设置页每个条目都是手写的 Row + Surface + 自定义按压缩放，
 * 单文件 968 行。这里统一收口成几个原语，页面只写「数据 + 回调」。
 */

/** 分组小标题：Miuix 的 SmallTitle，灰色小字 + 统一内边距 */
@Composable
fun MxSection(title: String) {
    SmallTitle(text = title, modifier = Modifier.padding(top = 8.dp))
}

/** 白色圆角卡片容器，承载一组设置项 */
@Composable
fun MxGroup(content: @Composable () -> Unit) {
    // Card 的 content 本身就在 ColumnScope 里，直接放进内容即可
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        insideMargin = PaddingValues(0.dp)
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
    MxRow(
        title = title,
        summary = summary,
        onClick = onClick,
        endContent = endContent ?: {
            if (onClick != null) {
                Text(
                    text = "›",
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    fontSize = MiuixTheme.textStyles.title3.fontSize,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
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
    MxRow(
        title = title,
        summary = summary,
        onClick = { if (enabled) onChange(!checked) },
        enabled = enabled,
        endContent = {
            Switch(
                checked = checked,
                onCheckedChange = { onChange(it) },
                enabled = enabled
            )
        }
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

/** 内部通用行布局：所有设置项共用同一套内边距与对齐 */
@Composable
private fun MxRow(
    title: String,
    summary: String?,
    onClick: (() -> Unit)?,
    enabled: Boolean = true,
    endContent: @Composable () -> Unit,
) {
    // BasicComponent 的 endActions 本身就是 RowScope：标题列用 weight 撑开，
    // 尾部直接接在后面即可，不需要再套一层 Row。
    top.yukonga.miuix.kmp.basic.BasicComponent(
        title = null,
        modifier = Modifier.fillMaxWidth(),
        onClick = onClick,
        enabled = enabled,
        insideMargin = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
        endActions = {
            Column(Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = MiuixTheme.textStyles.headline1.fontSize,
                    fontWeight = FontWeight.Medium,
                    color = if (enabled) MiuixTheme.colorScheme.onSurface
                    else MiuixTheme.colorScheme.disabledOnSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (summary != null) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary,
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            endContent()
        }
    )
}