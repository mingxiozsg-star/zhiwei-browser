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
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.java.myapplication.ui.miuix.MxCard
import com.java.myapplication.ui.theme.GlassTone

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
            MxCard(
                modifier = Modifier.fillMaxWidth().padding(12.dp).a11yLive(),
                cornerRadius = 18.dp,
                insideMargin = PaddingValues(16.dp),
                glass = true,
                tone = GlassTone.Thick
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
 * 之前这里用的是平台 Material3 AlertDialog，理由是「焦点顺序交给系统最稳」。
 * 但它和全局液态玻璃材质割裂得很明显 —— 一个系统灰白弹窗突然跳出来。
 * 现在统一换成 Miuix OverlayDialog：它本身走 DialogLayout，焦点与返回键
 * 同样由系统对话框窗口处理，可访问性不退化，材质也与全站一致。
 * 播报仍由 PageCueHost 里的 A11y.announce 负责。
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
    OverlayDialog(
        show = true,
        title = title,
        summary = body,
        onDismissRequest = onDismiss
    ) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            MxDialogButton(confirm, filled = true, modifier = Modifier.fillMaxWidth()) { onConfirm() }
            Spacer(Modifier.height(8.dp))
            MxDialogButton("本网站不再提示", filled = false, modifier = Modifier.fillMaxWidth()) { onMute() }
            Spacer(Modifier.height(8.dp))
            MxDialogButton("先不用", filled = false, modifier = Modifier.fillMaxWidth()) { onDismiss() }
        }
    }
}