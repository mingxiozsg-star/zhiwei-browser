package com.java.myapplication.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.java.myapplication.DlStatus
import com.java.myapplication.DlTask
import com.java.myapplication.DownloadItem
import com.java.myapplication.Downloader
import com.java.myapplication.Settings
import com.java.myapplication.Store
import com.java.myapplication.UpdateChecker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.java.myapplication.ui.miuix.MxCard
import com.java.myapplication.ui.theme.GlassTone

fun humanSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    val units = arrayOf("B", "KB", "MB", "GB")
    var v = bytes.toDouble(); var i = 0
    while (v >= 1024 && i < units.size - 1) { v /= 1024; i++ }
    return String.format(Locale.US, "%.1f %s", v, units[i])
}

private fun copyToClipboard(context: Context, text: String, tip: String) {
    runCatching {
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("text", text))
        Toast.makeText(context, tip, Toast.LENGTH_SHORT).show()
    }
}

/** 内置查看：有落点就直接交给内置查看器，没有则提示重新下载 */
private fun openInternal(
    context: Context,
    uri: String?,
    path: String?,
    name: String,
    mime: String?,
    onOpenFile: (FileTarget) -> Unit
) {
    val target = uri?.takeIf { it.isNotBlank() }
        ?: path?.takeIf { it.isNotBlank() }?.let { Downloader.uriOf(context, null, it)?.toString() }
    if (target == null) {
        Toast.makeText(context, "文件已被移动或删除，请重新下载", Toast.LENGTH_SHORT).show()
        return
    }
    // 落点已在下载完成时回填进下载记录
    onOpenFile(FileTarget(target, name, mime))
}

/**
 * 下载中心。
 *
 * 交互说明：长按/更多按钮弹出的是 Miuix 底部动作面板而不是 DropdownMenu ——
 * 一是 Miuix 的 Dropdown 是表单内联下拉（DropdownItem 列表），语义上不是上下文菜单；
 * 二是底部面板更贴近 MIUI/HyperOS 的手势习惯，单手可达。
 */
@Composable
fun DownloadsScreen(onBack: () -> Unit, onOpenFile: (FileTarget) -> Unit = {}) {
    BackHandler { onBack() }
    val context = LocalContext.current
    val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    val active = Downloader.tasks.filter { !it.finished && it.status != DlStatus.CANCELED }
    val finished = Downloader.tasks.filter { it.finished }

    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = "下载",
                subtitle = "",
                navigationIcon = { GlyphBackTopBar(onBack) },
                actions = {
                    if (finished.isNotEmpty()) {
                        Text(
                            "清理已完成",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = { Downloader.clearFinished() },
                                    onLongClick = { Downloader.clearFinished() }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    } else if (Store.downloads.isNotEmpty()) {
                        Text(
                            "清空记录",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .combinedClickable(
                                    onClick = { Store.clearDownloads() },
                                    onLongClick = { Store.clearDownloads() }
                                )
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(
                when (Settings.dlEngine) {
                    1 -> "下载引擎：系统下载器"
                    2 -> "下载引擎：${Settings.dlExternalLabel.ifBlank { "第三方下载器" }}"
                    else -> "下载引擎：内置（保存到 内部存储/下载/知微浏览器/）"
                },
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )

            LazyColumn(Modifier.weight(1f)) {
                if (active.isNotEmpty()) {
                    item { DlSectionTitle("进行中（${active.size}）") }
                    items(active, key = { "a${it.id}" }) { task ->
                        TaskRow(task, context, onOpenFile)
                        Spacer(Modifier.height(10.dp))
                    }
                }
                if (finished.isNotEmpty()) {
                    item { DlSectionTitle("本次已完成") }
                    items(finished, key = { "f${it.id}" }) { task ->
                        TaskRow(task, context, onOpenFile)
                        Spacer(Modifier.height(10.dp))
                    }
                }
                item { DlSectionTitle("下载记录（点击查看 / 长按操作）") }
                if (Store.downloads.isEmpty() && active.isEmpty() && finished.isEmpty()) {
                    item {
                        Text(
                            "暂无下载记录",
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
                items(Store.downloads, key = { "d${it.time}" }) { d ->
                    RecordRow(d, context, fmt, onOpenFile)
                }
                item { Spacer(Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun DlSectionTitle(text: String) {
    Text(
        text,
        style = MiuixTheme.textStyles.footnote2,
        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        modifier = Modifier.padding(start = 16.dp, top = 12.dp, bottom = 6.dp)
    )
}

/** 任务行：点击查看/安装，长按出快捷面板 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskRow(task: DlTask, context: Context, onOpenFile: (FileTarget) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    when {
                        task.running || task.status == DlStatus.PAUSED -> menu = true
                        task.isApk -> Downloader.installApk(context, task)
                        else -> openInternal(
                            context, task.finalUri, task.finalPath,
                            task.displayName, task.mime, onOpenFile
                        )
                    }
                },
                onLongClick = { menu = true }
            )
    ) {
        DownloadTaskCard(task, context)
    }
    if (menu) {
        TaskSheet(task, context, onOpenFile) { menu = false }
    }
}

@Composable
private fun TaskSheet(
    task: DlTask,
    context: Context,
    onOpenFile: (FileTarget) -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayBottomSheet(show = true, onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            Text(
                task.displayName,
                style = MiuixTheme.textStyles.title3,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            )
            val busy = task.running || task.status == DlStatus.PAUSED
            if (busy) {
                SheetAction("复制下载链接") {
                    onDismiss()
                    copyToClipboard(context, task.resolvedUrl ?: task.url, "链接已复制")
                }
                SheetAction(if (task.status == DlStatus.PAUSED) "继续下载" else "暂停下载") {
                    onDismiss()
                    if (task.status == DlStatus.PAUSED) Downloader.resume(context, task)
                    else Downloader.pause(task)
                }
                SheetAction("取消", danger = true) {
                    onDismiss()
                    Downloader.cancel(task)
                }
            } else {
                if (task.isApk) {
                    SheetAction("安装") {
                        onDismiss()
                        Downloader.installApk(context, task)
                    }
                } else {
                    SheetAction("打开") {
                        onDismiss()
                        openInternal(
                            context, task.finalUri, task.finalPath,
                            task.displayName, task.mime, onOpenFile
                        )
                    }
                }
                SheetAction("复制下载链接") {
                    onDismiss()
                    copyToClipboard(context, task.resolvedUrl ?: task.url, "链接已复制")
                }
                SheetAction("重新下载") {
                    onDismiss()
                    Downloader.enqueue(
                        context, task.url, task.displayName, mime = task.mime,
                        mirrors = UpdateChecker.mirrorUrls(task.url)
                    )
                }
                SheetAction("使用其他应用打开") {
                    onDismiss()
                    if (!Downloader.openExternal(
                            context, task.finalUri, task.finalPath,
                            task.displayName, task.mime
                        )
                    ) {
                        Toast.makeText(context, "没有可打开该文件的应用", Toast.LENGTH_SHORT).show()
                    }
                }
                SheetAction("删除文件", danger = true) {
                    onDismiss()
                    Downloader.deleteFile(context, task)
                    Downloader.remove(task)
                    Toast.makeText(context, "已删除", Toast.LENGTH_SHORT).show()
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** 历史记录行：点击查看/安装，长按出快捷面板 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecordRow(
    d: DownloadItem,
    context: Context,
    fmt: SimpleDateFormat,
    onOpenFile: (FileTarget) -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    Row(
        Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {
                    val u = d.uri
                    if (d.name.endsWith(".apk", true) && !u.isNullOrBlank()) {
                        Downloader.installApkByUri(context, u, d.name)
                    } else {
                        openInternal(context, d.uri, d.path, d.name, d.mime, onOpenFile)
                    }
                },
                onLongClick = { menu = true }
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                d.name,
                style = MiuixTheme.textStyles.body1,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                fmt.format(Date(d.time)) + "  ·  " + d.url,
                style = MiuixTheme.textStyles.footnote2,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "⋯",
            style = MiuixTheme.textStyles.title2,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(10.dp))
                .combinedClickable(
                    onClick = { menu = true },
                    onLongClick = { menu = true }
                )
        )
    }
    if (menu) {
        OverlayBottomSheet(show = true, onDismissRequest = { menu = false }) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                Text(
                    d.name,
                    style = MiuixTheme.textStyles.title3,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
                SheetAction("复制下载链接") {
                    menu = false
                    copyToClipboard(context, d.url, "链接已复制")
                }
                SheetAction("重新下载") {
                    menu = false
                    Downloader.enqueue(
                        context, d.url, d.name, mime = d.mime,
                        mirrors = UpdateChecker.mirrorUrls(d.url)
                    )
                }
                SheetAction("使用其他应用打开") {
                    menu = false
                    if (!Downloader.openExternal(context, d.uri, d.path, d.name, d.mime)) {
                        Toast.makeText(context, "没有可打开该文件的应用", Toast.LENGTH_SHORT).show()
                    }
                }
                SheetAction("删除", danger = true) {
                    menu = false
                    Downloader.deleteFile(context, d.uri, d.path)
                    Store.removeDownload(d)
                    Toast.makeText(context, "已删除", Toast.LENGTH_SHORT).show()
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

/** 底部面板里的一行动作 */
@Composable
private fun SheetAction(text: String, danger: Boolean = false, onClick: () -> Unit) {
    MxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .clip(RoundedCornerShape(14.dp))
            .combinedClickable(onClick = onClick, onLongClick = onClick),
        cornerRadius = 14.dp,
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        tone = GlassTone.Regular
    ) {
        Text(
            text,
            style = MiuixTheme.textStyles.body1,
            color = if (danger) MiuixTheme.colorScheme.error
            else MiuixTheme.colorScheme.onSurface
        )
    }
}

/** 顶栏返回箭头（返回键沿用字形，不依赖图标资源） */
@Composable
internal fun GlyphBackTopBar(onBack: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(onClick = onBack, onLongClick = onBack)
            .a11yLabel("返回"),
        contentAlignment = Alignment.Center
    ) { Text("‹", style = MiuixTheme.textStyles.title1) }
}

/** 任务卡片：进度条 + 速度 + 线路 + 暂停/继续/重试/安装 */
@Composable
fun DownloadTaskCard(task: DlTask, context: android.content.Context, compact: Boolean = false) {
    val animated by animateFloatAsState(
        targetValue = task.progress,
        animationSpec = tween(220),
        label = "dlProgress"
    )
    MxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (compact) 0.dp else 14.dp),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        tone = GlassTone.Regular
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    task.displayName,
                    style = MiuixTheme.textStyles.body1,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val statusText = when (task.status) {
                    DlStatus.DONE -> "已完成"
                    DlStatus.FAILED -> "失败：${task.message ?: "未知错误"}"
                    DlStatus.PAUSED -> "已暂停"
                    DlStatus.CANCELED -> "已取消"
                    DlStatus.PENDING -> "连接中…"
                    else -> buildString {
                        append("${humanSize(task.done)} / ${humanSize(task.total)}  ·  ${humanSize(task.speed)}/s")
                        if (task.lineCount > 1 && task.lineIndex > 0) {
                            append("  ·  线路${task.lineIndex}/${task.lineCount}")
                            if (task.lineName.isNotBlank()) append("（${task.lineName}）")
                        }
                    }
                }
                Text(
                    statusText,
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            when {
                task.running -> MiniAction("暂停") { Downloader.pause(task) }
                task.status == DlStatus.PAUSED ->
                    MiniAction("继续") { Downloader.resume(context, task) }
                task.status == DlStatus.FAILED ->
                    MiniAction("重试") { Downloader.retry(context, task) }
                task.finished -> {
                    if (task.isApk) MiniAction("安装") { Downloader.installApk(context, task) }
                    MiniAction("移除") { Downloader.remove(task) }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (task.total > 0) {
            top.yukonga.miuix.kmp.basic.LinearProgressIndicator(
                progress = animated,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
                    .progressIndicatorColors(
                        foregroundColor = MiuixTheme.colorScheme.primary,
                        backgroundColor = MiuixTheme.colorScheme.disabledSecondaryVariant
                    )
            )
            Spacer(Modifier.height(4.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Text(
                    "${(animated * 100).toInt()}%",
                    style = MiuixTheme.textStyles.footnote2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        } else {
            top.yukonga.miuix.kmp.basic.LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                colors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
                    .progressIndicatorColors(
                        foregroundColor = MiuixTheme.colorScheme.primary,
                        backgroundColor = MiuixTheme.colorScheme.disabledSecondaryVariant
                    )
            )
        }
    }
}

/** 卡片内的迷你动作按钮 */
@Composable
private fun MiniAction(text: String, onClick: () -> Unit) {
    Text(
        text,
        style = MiuixTheme.textStyles.body2,
        color = MiuixTheme.colorScheme.primary,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(onClick = onClick, onLongClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}