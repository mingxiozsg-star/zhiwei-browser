package com.java.myapplication.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import com.java.myapplication.BrowserViewModel.PageCue
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 网页提示层：命中「英文页面 / 长文页面」时弹出的确认卡片。
 *
 * 读屏开启时改走系统 AlertDialog —— 焦点、朗读、按钮顺序交给平台接管，
 * 不会像自绘卡片那样让 TalkBack 焦点停滞在背景页面上。
 */
@Composable
fun PageCueHost(
    cue: PageCue,
    screenReader: Boolean,
    onConfirm: () -> Unit,
    onMute: () -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    // 读屏用户：弹出时主动播报一次，防止焦点落在别处听不到
    LaunchedEffect(cue) {
        if (screenReader) A11y.announce(view, "${cue.title}，${cue.body} 确认：${cue.confirm}")
    }

    if (screenReader) {
        A11yDialog(
            title = cue.title,
            body = cue.body,
            confirm = cue.confirm,
            onConfirm = onConfirm,
            onMute = onMute,
            onDismiss = onDismiss
        )
    } else {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(12.dp).a11yLive(),
                cornerRadius = 18.dp,
                insideMargin = PaddingValues(16.dp),
                colors = CardDefaults.defaultColors(
                    color = MiuixTheme.colorScheme.surfaceContainer
                )
            ) {
                Text(cue.title, style = MiuixTheme.textStyles.title3)
                Spacer(Modifier.height(6.dp))
                Text(
                    cue.body,
                    style = MiuixTheme.textStyles.footnote1,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MxDialogButton(cue.confirm, filled = true) { onConfirm() }
                    Spacer(Modifier.width(8.dp))
                    MxDialogButton("本网站不再提示", filled = false) { onMute() }
                    Spacer(Modifier.weight(1f))
                    MxDialogButton("先不用", filled = false) { onDismiss() }
                }
            }
        }
    }
}

/**
 * 读屏分支的确认框。
 *
 * 这里刻意保留平台 AlertDialog 而不是 Miuix 自绘弹窗：读屏场景的关键不是视觉，
 * 而是焦点顺序、播报时机和系统手势返回，这些交给平台最稳。
 */
@Composable
private fun A11yDialog(
    title: String,
    body: String,
    confirm: String,
    onConfirm: () -> Unit,
    onMute: () -> Unit,
    onDismiss: () -> Unit,
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { androidx.compose.material3.Text(title) },
        text = { androidx.compose.material3.Text(body) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm) {
                androidx.compose.material3.Text(confirm)
            }
        },
        dismissButton = {
            Column {
                androidx.compose.material3.TextButton(onClick = onMute) {
                    androidx.compose.material3.Text("本网站不再提示")
                }
                androidx.compose.material3.TextButton(onClick = onDismiss) {
                    androidx.compose.material3.Text("先不用")
                }
            }
        }
    )
}