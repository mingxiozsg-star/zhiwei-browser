package com.java.myapplication.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.java.myapplication.Store
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 书签 / 历史记录（Miuix 重写）。
 *
 * 原来各自套一套 Material3 Scaffold + TopAppBar + HorizontalDivider，
 * 这里统一成 Miuix Scaffold + 卡片列表，删除入口收敛为尾部文字。
 */

/** 顶部返回按钮（Miuix 版） */
@Composable
private fun BackGlyph(onBack: () -> Unit) {
    Box(
        Modifier
            .padding(start = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onBack)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            "‹",
            fontSize = MiuixTheme.textStyles.title2.fontSize,
            color = MiuixTheme.colorScheme.onSurface
        )
    }
}

/** 空状态提示 */
@Composable
private fun EmptyHint(text: String) {
    Column(Modifier.fillMaxSize().padding(32.dp)) {
        Text(
            text,
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
    }
}

/** 一条记录行：标题 + URL + 尾部动作 */
@Composable
private fun LibraryRow(
    title: String,
    url: String,
    onClick: () -> Unit,
    tail: (@Composable () -> Unit)? = null
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 3.dp)
            .clickable(onClick = onClick),
        cornerRadius = 14.dp,
        insideMargin = androidx.compose.foundation.layout.PaddingValues(
            horizontal = 16.dp, vertical = 12.dp
        ),
        colors = CardDefaults.defaultColors(
            color = MiuixTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = MiuixTheme.textStyles.body1.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Text(
                    url,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            if (tail != null) {
                Spacer(Modifier.width(8.dp))
                tail()
            }
        }
    }
}

/** 尾部删除文字按钮 */
@Composable
private fun DeleteGlyph(onClick: () -> Unit) {
    Text(
        "删除",
        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
        color = MiuixTheme.colorScheme.error,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    )
}

@Composable
fun BookmarksScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = "书签",
                navigationIcon = { BackGlyph(onBack) }
            )
        }
    ) { padding ->
        if (Store.bookmarks.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyHint("暂无书签")
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                item { Spacer(Modifier.height(4.dp)) }
                items(Store.bookmarks.toList()) { b ->
                    LibraryRow(
                        title = b.title,
                        url = b.url,
                        onClick = { onOpen(b.url) },
                        tail = { DeleteGlyph { Store.removeBookmark(b) } }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
fun HistoryScreen(onBack: () -> Unit, onOpen: (String) -> Unit) {
    val fmt = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    Scaffold(
        containerColor = MiuixTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = "历史记录",
                navigationIcon = { BackGlyph(onBack) },
                actions = {
                    Text(
                        "清空",
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { Store.clearHistory() }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            )
        }
    ) { padding ->
        if (Store.history.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyHint("暂无历史记录")
            }
        } else {
            LazyColumn(Modifier.fillMaxSize().padding(padding)) {
                item { Spacer(Modifier.height(4.dp)) }
                items(Store.history.toList()) { h ->
                    LibraryRow(
                        title = h.title,
                        url = h.url,
                        onClick = { onOpen(h.url) },
                        tail = {
                            Text(
                                fmt.format(Date(h.time)),
                                fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                            )
                        }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}