package com.java.myapplication.ui

import android.app.WallpaperManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.java.myapplication.R
import com.java.myapplication.Settings
import com.java.myapplication.Shortcut
import com.java.myapplication.Store
import com.java.myapplication.ui.miuix.MxCard
import com.java.myapplication.ui.theme.GlassTone
import com.java.myapplication.ui.theme.LocalDarkTheme
import com.java.myapplication.ui.theme.glass
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** 主页背景预设（渐变） */
/** 主页背景预设（渐变）。索引 0 是默认：亮色浅灰 / 深色深灰 */
val homeBgPresets = listOf(
    listOf(Color(0xFFF2F2F7), Color(0xFFE5E5EA)),           // 默认（浅灰，跟随深色模式自动变深灰）
    listOf(Color(0xFF1C1C1E), Color(0xFF2C2C2E)),           // 深灰（暗色系列默认）
    listOf(Color(0xFFFFF1EB), Color(0xFFACE0F9)),           // 蜜桃汽水
    listOf(Color(0xFFE0EAFC), Color(0xFFCFDEF3)),           // 浅蓝
    listOf(Color(0xFFFCE4EC), Color(0xFFF8BBD0)),           // 樱花
    listOf(Color(0xFFE8F5E9), Color(0xFFC8E6C9)),           // 抹茶
    listOf(Color(0xFF232526), Color(0xFF414345)),           // 暗夜
    listOf(Color(0xFF0F2027), Color(0xFF2C5364)),           // 深海
    listOf(Color(0xFF41295A), Color(0xFF2F0743)),           // 星云紫
)

/** 快捷方式图标底色轮换 */
private val shortcutColors = listOf(
    Color(0xFF6750A4), Color(0xFF006A6A), Color(0xFF9A4522),
    Color(0xFF0061A4), Color(0xFF984061), Color(0xFF48680D),
    Color(0xFF7D5260), Color(0xFF343E6B),
)

/**
 * 主页壁纸：系统桌面壁纸优先（开关开启时），其次自定义图，都无则 null（用渐变）。
 * 在 BrowserScreen 根部调用，铺满全屏（含底栏）。
 */
@Composable
fun rememberHomeWallpaper(): ImageBitmap? {
    val context = LocalContext.current
    Settings.version.intValue
    val useSys = Settings.homeUseSystemWallpaper
    val uri = Settings.homeBgImage
    val wp by produceState<ImageBitmap?>(null, useSys, uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (useSys) {
                    val d = WallpaperManager.getInstance(context).drawable ?: return@runCatching null
                    val w = d.intrinsicWidth.coerceAtLeast(1)
                    val h = d.intrinsicHeight.coerceAtLeast(1)
                    val bmp = android.graphics.Bitmap.createBitmap(
                        w, h, android.graphics.Bitmap.Config.ARGB_8888
                    )
                    d.setBounds(0, 0, w, h)
                    d.draw(android.graphics.Canvas(bmp))
                    bmp.asImageBitmap()
                } else if (uri.isNotBlank()) {
                    context.contentResolver.openInputStream(Uri.parse(uri))?.use { ins ->
                        BitmapFactory.decodeStream(ins)?.asImageBitmap()
                    }
                } else null
            }.getOrNull()
        }
    }
    return wp
}

/**
 * 视频背景：静音循环播放用户导入的视频，铺满全屏。
 * 页面离开时自动停止释放，避免后台耗电。
 */
@Composable
fun VideoBackground(uriString: String) {
    AndroidView(
        factory = { ctx ->
            android.widget.VideoView(ctx).apply {
                setVideoURI(Uri.parse(uriString))
                setOnPreparedListener { mp ->
                    mp.isLooping = true
                    mp.setVolume(0f, 0f)
                    start()
                }
                setOnErrorListener { _, _, _ -> true }
            }
        },
        modifier = Modifier.fillMaxSize(),
        onRelease = { runCatching { it.stopPlayback() } }
    )
}

/**
 * 内置新标签页（Miuix 重写）。
 *
 * 结构保持：顶部日期 → 搜索胶囊（图标 / 输入 / 扫一扫 / 搜索）→ 搜索建议
 * → 快捷方式面板。视觉层全部换成 Miuix 组件与令牌，去掉了 Material3 的
 * TextField 内边距与自绘描边叠加。
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomePage(
    wallpaper: ImageBitmap?,
    hasVideoBg: Boolean = false,
    onSearch: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onScan: () -> Unit = {},
) {
    Settings.version.intValue // 订阅设置变更
    var query by remember { mutableStateOf("") }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<Shortcut?>(null) }

    // 跟随系统深色模式：深色下无论选的是哪个预设，默认都走深灰，不再强行用亮色渐变
    val systemDark = LocalDarkTheme.current
    val picked = homeBgPresets.getOrElse(Settings.homeBg) { homeBgPresets[0] }
    val bg = when {
        // 有壁纸：背景由壁纸提供，渐变不参与
        wallpaper != null || hasVideoBg -> picked
        // 深色模式：默认用深灰（预设索引 1）
        systemDark -> homeBgPresets[1]
        else -> picked
    }
    val hasWallpaper = wallpaper != null || hasVideoBg
    val dark = hasWallpaper || systemDark || bg.first().luminance() < 0.4f
    val onBg = if (dark) Color(0xFFF2F2F7) else Color(0xFF1C1B21)

    val boxShape = when (Settings.searchBoxStyle) {
        1 -> RoundedCornerShape(16.dp)
        2 -> RoundedCornerShape(4.dp)
        else -> CircleShape
    }

    // 建议来源：书签 + 历史，不打断输入
    val suggestions = remember(query, Store.bookmarks.size, Store.history.size) {
        if (query.isBlank()) emptyList()
        else {
            val q = query.lowercase()
            (Store.bookmarks.map { it.title to it.url } + Store.history.map { it.title to it.url })
                .filter { it.first.lowercase().contains(q) || it.second.lowercase().contains(q) }
                .distinctBy { it.second }
                .take(6)
        }
    }

    Box(Modifier.fillMaxSize()) {
        // 背景层：壁纸由 BrowserScreen 根部全屏绘制，这里只在无壁纸时画渐变
        if (!hasWallpaper) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(bg)))
        }

        LazyColumn(
            Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ---------- 顶部日期 ----------
            item {
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    val now = remember { Date() }
                    val day = remember { SimpleDateFormat("M月d日", Locale.CHINA).format(now) }
                    val week = remember {
                        arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")[
                            java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) - 1]
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            day,
                            fontSize = MiuixTheme.textStyles.title3.fontSize,
                            color = onBg
                        )
                        Text(
                            week,
                            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                            color = onBg.copy(alpha = 0.7f)
                        )
                    }
                }
                Spacer(Modifier.height(110.dp))
            }

            // ---------- 搜索胶囊 ----------
            item {
                // 液态玻璃：整条胶囊用一层玻璃材质，内部的 TextField 必须
                // 透明化，否则 Miuix TextField 自带的 surface 会在玻璃上再糊
                // 一块实心色 —— 那正是「搜索框纯黑 / 平白无故大一圈」的来源。
                val shape = if (boxShape == CircleShape) CircleShape else RoundedCornerShape(18.dp)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .glass(GlassTone.Thick, dark, shape)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        imageVector = MiuixIcons.Regular.Search,
                        contentDescription = null,
                        tint = onBg.copy(alpha = 0.8f),
                        modifier = Modifier.size(20.dp)
                    )
                    Box(Modifier.weight(1f)) {
                        TextField(
                            value = query,
                            onValueChange = { query = it },
                            label = "搜索或输入网址",
                            useLabelAsPlaceholder = true,
                            singleLine = true,
                            // 关键三点，缺一个就会「纯黑 / 大一圈」：
                            // 1) backgroundColor 透明 —— 否则自带 surface 在玻璃上糊一块实心色
                            // 2) insideMargin 收紧 —— 默认内边距是给独立输入框设计的，套在胶囊里会撑高
                            // 3) cornerRadius 0 —— 外层胶囊已经有圆角，内层再圆会形成双边框
                            colors = top.yukonga.miuix.kmp.basic.TextFieldDefaults.textFieldColors(
                                backgroundColor = Color.Transparent,
                                labelColor = onBg.copy(alpha = 0.75f),
                                borderColor = Color.Transparent
                            ),
                            insideMargin = androidx.compose.ui.unit.DpSize(6.dp, 6.dp),
                            cornerRadius = 0.dp,
                            textStyle = MiuixTheme.textStyles.body1,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(
                                onSearch = { if (query.isNotBlank()) onSearch(query) }
                            )
                        )
                    }
                    // 扫一扫
                    Box(
                        Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onScan),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.foundation.Image(
                            painter = painterResource(R.drawable.ic_scan),
                            contentDescription = "扫一扫",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    // 分隔线 + 搜索
                    Box(
                        Modifier.width(1.dp).height(20.dp)
                            .background(onBg.copy(alpha = 0.22f))
                    )
                    Text(
                        "搜索",
                        fontSize = MiuixTheme.textStyles.body1.fontSize,
                        color = onBg,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { if (query.isNotBlank()) onSearch(query) }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            // ---------- 搜索建议 ----------
            if (suggestions.isNotEmpty()) {
                item { Spacer(Modifier.height(8.dp)) }
                items(suggestions) { item ->
                    val (title, url) = item
                    MxCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable { onOpenUrl(url) },
                        cornerRadius = 14.dp,
                        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Text(
                            title,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = MiuixTheme.textStyles.body1.fontSize,
                            color = onBg
                        )
                        Text(
                            url,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                            color = onBg.copy(alpha = 0.6f)
                        )
                    }
                }
            }

            // ---------- 快捷方式（原生卡片，不再铺玻璃） ----------
            if (Settings.homeShowShortcuts) {
                item { Spacer(Modifier.height(34.dp)) }
                val shortcuts = Store.shortcuts.toList()
                val rows = (shortcuts + null).chunked(4) // 末尾 null = 添加按钮
                item {
                    MxCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerRadius = 26.dp,
                        insideMargin = PaddingValues(vertical = 18.dp, horizontal = 6.dp)
                    ) {
                        rows.forEach { row ->
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                row.forEach { sc ->
                                    if (sc == null) {
                                        ShortcutTile(
                                            "添加", "+", Color.Gray, dark, onBg,
                                            onClick = { showAddDialog = true }
                                        )
                                    } else {
                                        val idx = shortcuts.indexOf(sc)
                                        ShortcutTile(
                                            sc.name, sc.name.take(1),
                                            shortcutColors[idx % shortcutColors.size],
                                            dark, onBg,
                                            onClick = { onOpenUrl(sc.url) },
                                            onLongClick = { deleteTarget = sc }
                                        )
                                    }
                                }
                                repeat(4 - row.size) { Spacer(Modifier.width(64.dp)) }
                            }
                            Spacer(Modifier.height(16.dp))
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(130.dp)) }
        }
    }

    // ---------- 添加快捷方式 ----------
    if (showAddDialog) {
        AddShortcutSheet(onDismiss = { showAddDialog = false })
    }

    // ---------- 删除确认 ----------
    deleteTarget?.let { sc ->
        MxConfirmDialogSimple(
            title = "删除快捷方式",
            message = "删除「${sc.name}」？",
            confirmText = "删除",
            onConfirm = { Store.removeShortcut(sc); deleteTarget = null },
            onDismiss = { deleteTarget = null }
        )
    }
}

/** 主页快捷方式格子 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutTile(
    name: String,
    badge: String,
    color: Color,
    dark: Boolean,
    onBg: Color,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
    ) {
        Box(
            Modifier.size(52.dp).clip(CircleShape)
                .background(if (dark) Color.White.copy(alpha = 0.18f) else color),
            contentAlignment = Alignment.Center
        ) {
            Text(
                badge,
                color = Color.White,
                fontSize = MiuixTheme.textStyles.title3.fontSize
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            name,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = MiuixTheme.textStyles.footnote2.fontSize,
            color = onBg.copy(alpha = 0.85f)
        )
    }
}

/** 添加快捷方式弹窗 */
@Composable
private fun AddShortcutSheet(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    OverlayDialog(show = true, title = "添加快捷方式", onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 4.dp)) {
            TextField(
                value = name,
                onValueChange = { name = it },
                label = "名称",
                useLabelAsPlaceholder = true
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = url,
                onValueChange = { url = it },
                label = "网址",
                useLabelAsPlaceholder = true
            )
            Spacer(Modifier.height(18.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MxDialogButton("取消", filled = false, modifier = Modifier.weight(1f)) { onDismiss() }
                MxDialogButton(
                    "添加",
                    filled = true,
                    modifier = Modifier.weight(1f),
                    enabled = name.isNotBlank() && url.isNotBlank()
                ) {
                    var u = url.trim()
                    if (u.isNotEmpty() && !u.startsWith("http")) u = "https://$u"
                    if (name.isNotBlank() && u.isNotBlank()) {
                        Store.addShortcut(name.trim(), u)
                        onDismiss()
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** 简易确认弹窗（主页内用，避免与设置页私有组件冲突） */
@Composable
private fun MxConfirmDialogSimple(
    title: String,
    message: String,
    confirmText: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    OverlayDialog(
        show = true,
        title = title,
        summary = message,
        onDismissRequest = onDismiss
    ) {
        Row(
            Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MxDialogButton("取消", filled = false, modifier = Modifier.weight(1f)) { onDismiss() }
            MxDialogButton(confirmText, filled = true, modifier = Modifier.weight(1f)) {
                onConfirm()
            }
        }
    }
}

/** 简易亮度，用于判断渐变背景该配深色还是浅色文字 */
private fun Color.luminance(): Float {
    return 0.2126f * red + 0.7152f * green + 0.0722f * blue
}