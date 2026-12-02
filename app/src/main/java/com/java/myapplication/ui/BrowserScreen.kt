package com.java.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.java.myapplication.BrowserViewModel
import com.java.myapplication.Settings
import com.java.myapplication.Store
import com.java.myapplication.Tab
import com.java.myapplication.ui.miuix.MxCard
import com.java.myapplication.ui.theme.GlassTone
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.AddCircle
import top.yukonga.miuix.kmp.icon.extended.Answer
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Clear
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.icon.extended.CloudFill
import top.yukonga.miuix.kmp.icon.extended.Copy
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Favorites
import top.yukonga.miuix.kmp.icon.extended.FavoritesFill
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.MindMap
import top.yukonga.miuix.kmp.icon.extended.More
import top.yukonga.miuix.kmp.icon.extended.Phone
import top.yukonga.miuix.kmp.icon.extended.Recent
import top.yukonga.miuix.kmp.icon.extended.Refresh
import top.yukonga.miuix.kmp.icon.extended.Scan
import top.yukonga.miuix.kmp.icon.extended.ScreenMirroring
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings as SettingsGlyph
import top.yukonga.miuix.kmp.icon.extended.Share
import top.yukonga.miuix.kmp.icon.extended.Translate
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 浏览器主界面（Miuix 重写）。
 *
 * 交互与数据流完全保留：WebView 复用、标签切换、菜单动作分发都不变。
 * 视觉层替换点：
 * - Material3 Surface/IconButton/ModalBottomSheet → Miuix Card + 自绘点击区 + OverlayBottomSheet
 * - 地址栏 TextField → Miuix TextField
 * - 进度条保留 Material3（Miuix 无等价线性进度组件）
 */
@Composable
fun BrowserScreen(
    vm: BrowserViewModel,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenDownloads: () -> Unit,
    onAskAi: (String) -> Unit,
    onScan: () -> Unit,
) {
    val context = LocalContext.current
    val tab = vm.current
    var menuOpen by remember { mutableStateOf(false) }
    var findBar by remember { mutableStateOf(false) }
    var findQuery by remember { mutableStateOf("") }

    val settingsVersion = Settings.version.intValue
    LaunchedEffect(settingsVersion) { vm.refreshAllSettings() }

    val isHomeTab = tab?.isHome != false
    val wallpaper = if (isHomeTab) rememberHomeWallpaper() else null
    val homeVideo = if (isHomeTab) Settings.homeBgVideo else ""
    val hasBg = wallpaper != null || homeVideo.isNotBlank()

    // 根部：背景全屏铺满（含底栏区域）；视频优先，其次图片
    Box(Modifier.fillMaxSize()) {
        if (homeVideo.isNotBlank()) {
            VideoBackground(homeVideo)
        } else if (wallpaper != null) {
            androidx.compose.foundation.Image(
                bitmap = wallpaper,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = androidx.compose.ui.layout.ContentScale.Crop
            )
        }

        Column(
            Modifier.fillMaxSize()
                .background(if (hasBg) Color.Transparent else MiuixTheme.colorScheme.background)
                .navigationBarsPadding()
        ) {

            // ---------- 加载进度 ----------
            if (tab?.isLoading == true && !tab.isHome) {
                top.yukonga.miuix.kmp.basic.LinearProgressIndicator(
                    progress = tab.progress / 100f,
                    modifier = Modifier.fillMaxWidth().height(2.dp)
                )
            } else {
                Spacer(Modifier.height(2.dp))
            }

            // ---------- 页内查找 ----------
            if (findBar) {
                FindBar(
                    query = findQuery,
                    onQueryChange = { q ->
                        findQuery = q
                        tab?.webView?.findAllAsync(q)
                    },
                    onPrev = { tab?.webView?.findNext(false) },
                    onNext = { tab?.webView?.findNext(true) },
                    onClose = { findBar = false; tab?.webView?.clearMatches() }
                )
            }

            // ---------- 顶部地址栏（浏览态）----------
            // 地址从底栏移到顶部：底栏留给工具按钮，地址在手指够不到的上方也更符合"查看"而非"操作"。
            if (!isHomeTab && tab != null) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AddressPill(
                        tab = tab,
                        modifier = Modifier.weight(1f),
                        onNavigate = { input -> vm.homeNavigate(tab, input) }
                    )
                }
            }
            // ---------- 内容区 ----------
            Box(Modifier.weight(1f).fillMaxWidth()) {
                if (tab == null) {
                    EmptyHome { vm.addTab(context) }
                } else if (tab.isHome) {
                    HomePage(
                        wallpaper = wallpaper,
                        hasVideoBg = homeVideo.isNotBlank(),
                        onSearch = { q -> vm.homeNavigate(tab, q) },
                        onOpenUrl = { url -> vm.homeNavigate(tab, url) },
                        onScan = onScan
                    )
                } else {
                    key(tab.id) {
                        WebContent(tab, vm)
                    }
                    if (tab.loadError) {
                        ErrorPage(onRetry = { tab.webView?.reload() })
                    }
                }
            }

            // ---------- 标签条（仅多标签时显示） ----------
            if (vm.tabs.size > 1) {
                TabStrip(vm)
            }

            // ---------- 底部工具栏 ----------
            val barTint = if (hasBg) Color.White else MiuixTheme.colorScheme.onSurface
            if (hasBg) {
                // 主页有壁纸：工具栏透明浮在背景上
                BottomBarContent(
                    tab = tab,
                    vm = vm,
                    barTint = barTint,
                    onMenu = { menuOpen = true },
                    onOpenAi = onOpenAi
                )
            } else {
                MxCard(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 0.dp,
                    insideMargin = PaddingValues(0.dp),
                    glass = true,
                    tone = GlassTone.Thick
                ) {
                    BottomBarContent(
                        tab = tab,
                        vm = vm,
                        barTint = barTint,
                        onMenu = { menuOpen = true },
                        onOpenAi = onOpenAi
                    )
                }
            }
        }

        // ---------- 菜单面板 ----------
        if (menuOpen) {
            MenuSheet(
                tab = tab,
                onDismiss = { menuOpen = false },
                onRunCommand = { ownerId, cmd, isPlugin ->
                    menuOpen = false
                    val wv = tab?.webView
                    if (wv != null) {
                        if (isPlugin) com.java.myapplication.plugin.PluginMenu.run(wv, ownerId, cmd)
                        else tab.scriptEngine?.runMenu(wv, ownerId, cmd)
                    }
                },
                onAction = { action ->
                    menuOpen = false
                    handleMenuAction(
                        action, vm, tab, context,
                        onOpenSettings, onOpenBookmarks, onOpenHistory, onOpenAi,
                        onOpenDownloads, onAskAi, onScan
                    ) { findBar = true }
                }
            )
        }
    }
}

/** 底部工具栏内容：主页 5 键 / 浏览 4 键（后退 + 前进 + AI + 菜单） */
@Composable
private fun BottomBarContent(
    tab: Tab?,
    vm: BrowserViewModel,
    barTint: Color,
    onMenu: () -> Unit,
    onOpenAi: () -> Unit
) {
    if (tab?.isHome != false) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            BarGlyph(MiuixIcons.Regular.ChevronBackward, enabled = tab?.canGoBack == true, tint = barTint) {
                tab?.webView?.goBack()
            }
            BarGlyph(MiuixIcons.Regular.ChevronForward, enabled = tab?.canGoForward == true, tint = barTint) {
                tab?.webView?.goForward()
            }
            BarGlyph(MiuixIcons.Regular.Home, enabled = true, tint = barTint) {
                tab?.let { vm.goHome(it) }
            }
            BarGlyph(MiuixIcons.Regular.More, enabled = true, tint = barTint, onClick = onMenu)
            // 刷新换成了 AI：主页上刷新本来就没意义（本来就是主页），AI 才是这里要的入口。
            // 刷新挪到九宫格菜单里，功能不丢。
            BarGlyph(MiuixIcons.Regular.MindMap, enabled = true, tint = barTint, onClick = onOpenAi)
        }
    } else {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BarGlyph(MiuixIcons.Regular.ChevronBackward, enabled = tab.canGoBack, tint = MiuixTheme.colorScheme.onSurface) {
                tab.webView?.goBack()
            }
            BarGlyph(MiuixIcons.Regular.ChevronForward, enabled = tab.canGoForward, tint = MiuixTheme.colorScheme.onSurface) {
                tab.webView?.goForward()
            }
            // 地址栏已经上移到顶部，这里居中留白，工具栏保持在底部更好按
            Spacer(Modifier.weight(1f))
            BarGlyph(MiuixIcons.Regular.MindMap, enabled = true, tint = MiuixTheme.colorScheme.onSurface, onClick = onOpenAi)
            BarGlyph(MiuixIcons.Regular.More, enabled = true, tint = MiuixTheme.colorScheme.onSurface, onClick = onMenu)
        }
    }
}

/** 工具栏图标位：统一 52dp 触达区 + 居中字形 */
@Composable
private fun BarGlyph(
    icon: ImageVector,
    enabled: Boolean,
    tint: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .size(52.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (enabled) tint else tint.copy(alpha = 0.3f),
            modifier = Modifier.size(24.dp)
        )
    }
}

// ================= 菜单面板 =================

private enum class MenuAction {
    HOME, NEW_TAB, BOOKMARK, BOOKMARKS, HISTORY, ADD_SHORTCUT,
    FIND, TRANSLATE, DESKTOP, SHARE, COPY_LINK, AI, ASK_SELECTION, SCAN, SETTINGS, DOWNLOADS,
    /** 刷新：底栏让位给 AI 后，刷新从这里进 */
    RELOAD,
    /** 网盘直链：清遮挡 + 挖直链，结果交给 AI 面板继续处理 */
    NETDISK
}

/** 底部弹出菜单：时间日期头 + 图标宫格 + 扩展命令 */
@Composable
private fun MenuSheet(
    tab: Tab?,
    onDismiss: () -> Unit,
    onRunCommand: (ownerId: String, cmd: String, isPlugin: Boolean) -> Unit,
    onAction: (MenuAction) -> Unit
) {
    OverlayBottomSheet(show = true, onDismissRequest = onDismiss) {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            // 头部：时间 + 日期
            val now = remember { java.util.Date() }
            val time = remember {
                java.text.SimpleDateFormat("HH:mm", java.util.Locale.CHINA).format(now)
            }
            val day = remember {
                java.text.SimpleDateFormat("M月d日", java.util.Locale.CHINA).format(now)
            }
            val week = remember {
                arrayOf("周日", "周一", "周二", "周三", "周四", "周五", "周六")[
                    java.util.Calendar.getInstance().get(java.util.Calendar.DAY_OF_WEEK) - 1]
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    time,
                    fontSize = MiuixTheme.textStyles.title1.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Text(
                        day,
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                    Text(
                        week,
                        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            // 宫格项
            val items = buildList {
                add(Triple(MiuixIcons.Regular.Home, "回主页", MenuAction.HOME))
                add(Triple(MiuixIcons.Regular.Add, "新建标签", MenuAction.NEW_TAB))
                add(Triple(MiuixIcons.Regular.Favorites, "书签", MenuAction.BOOKMARKS))
                add(Triple(MiuixIcons.Regular.Recent, "历史记录", MenuAction.HISTORY))
                add(Triple(MiuixIcons.Regular.Download, "下载", MenuAction.DOWNLOADS))
                add(Triple(MiuixIcons.Regular.SettingsGlyph, "设置", MenuAction.SETTINGS))
                add(Triple(MiuixIcons.Regular.Scan, "扫一扫", MenuAction.SCAN))
                add(Triple(MiuixIcons.Regular.Refresh, "刷新本页", MenuAction.RELOAD))
                if (tab != null && !tab.isHome) {
                    add(Triple(
                        if (Store.isBookmarked(tab.url)) MiuixIcons.Regular.FavoritesFill else MiuixIcons.Regular.Favorites,
                        if (Store.isBookmarked(tab.url)) "取消收藏" else "收藏本页",
                        MenuAction.BOOKMARK
                    ))
                    add(Triple(MiuixIcons.Regular.Share, "分享", MenuAction.SHARE))
                    add(Triple(MiuixIcons.Regular.Copy, "复制链接", MenuAction.COPY_LINK))
                    add(Triple(MiuixIcons.Regular.Search, "页内查找", MenuAction.FIND))
                    add(Triple(MiuixIcons.Regular.Translate, "翻译本页", MenuAction.TRANSLATE))
                    add(Triple(MiuixIcons.Regular.Answer, "选中问 AI", MenuAction.ASK_SELECTION))
                    add(Triple(
                        if (Settings.desktopMode) MiuixIcons.Regular.Phone else MiuixIcons.Regular.ScreenMirroring,
                        if (Settings.desktopMode) "手机模式" else "桌面模式",
                        MenuAction.DESKTOP
                    ))
                    add(Triple(MiuixIcons.Regular.AddCircle, "加到主页", MenuAction.ADD_SHORTCUT))
                    add(Triple(MiuixIcons.Regular.CloudFill, "网盘直链", MenuAction.NETDISK))
                }
                if (!Settings.aiBlocked) add(Triple(MiuixIcons.Regular.MindMap, "AI 助手", MenuAction.AI))
            }

            items.chunked(5).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                    row.forEach { (icon, label, action) ->
                        MenuCell(icon, label) { onAction(action) }
                    }
                    repeat(5 - row.size) { Spacer(Modifier.width(64.dp)) }
                }
                Spacer(Modifier.height(10.dp))
            }

            // ---------- 脚本 / 插件命令 ----------
            val scriptCmds = com.java.myapplication.userscript.ScriptMenu.items.toList()
            val pluginCmds = com.java.myapplication.plugin.PluginMenu.items.toList()
            if (scriptCmds.isNotEmpty() || pluginCmds.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "扩展命令",
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp)
                )
                Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                    scriptCmds.forEach { (sid, cmd) ->
                        ExtCommandRow("脚本 · " + cmd) { onRunCommand(sid, cmd, false) }
                    }
                    pluginCmds.forEach { (pid, cmd) ->
                        ExtCommandRow("插件 · " + cmd) { onRunCommand(pid, cmd, true) }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

/** 宫格单元：圆形底 + 字形 + 标签 */
@Composable
private fun MenuCell(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape)
                .background(MiuixTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            label,
            fontSize = MiuixTheme.textStyles.footnote2.fontSize,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1
        )
    }
}

@Composable
private fun ExtCommandRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            fontSize = MiuixTheme.textStyles.body2.fontSize,
            color = MiuixTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun handleMenuAction(
    action: MenuAction,
    vm: BrowserViewModel,
    tab: Tab?,
    context: android.content.Context,
    onOpenSettings: () -> Unit,
    onOpenBookmarks: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenDownloads: () -> Unit,
    onAskAi: (String) -> Unit,
    onScan: () -> Unit,
    onFind: () -> Unit,
) {
    when (action) {
        MenuAction.HOME -> tab?.let { vm.goHome(it) }
        MenuAction.RELOAD -> tab?.webView?.reload()
        MenuAction.NEW_TAB -> vm.addTab(context)
        MenuAction.BOOKMARK -> tab?.let { Store.toggleBookmark(it.title, it.url) }
        MenuAction.BOOKMARKS -> onOpenBookmarks()
        MenuAction.HISTORY -> onOpenHistory()
        MenuAction.DOWNLOADS -> onOpenDownloads()
        MenuAction.ADD_SHORTCUT -> tab?.let { if (it.url.isNotBlank()) Store.addShortcut(it.title, it.url) }
        MenuAction.FIND -> onFind()
        MenuAction.TRANSLATE -> tab?.let { t ->
            if (t.url.startsWith("http")) t.webView?.loadUrl(Settings.pageTranslateUrl(t.url))
            else android.widget.Toast.makeText(
                context, "当前页面不支持翻译", android.widget.Toast.LENGTH_SHORT
            ).show()
        }
        MenuAction.DESKTOP -> {
            Settings.desktopMode = !Settings.desktopMode
            vm.refreshAllSettings()
            tab?.webView?.reload()
        }
        MenuAction.SHARE -> tab?.let {
            val i = android.content.Intent(android.content.Intent.ACTION_SEND)
            i.type = "text/plain"
            i.putExtra(android.content.Intent.EXTRA_TEXT, "${it.title}\n${it.url}")
            context.startActivity(android.content.Intent.createChooser(i, "分享"))
        }
        MenuAction.COPY_LINK -> tab?.let {
            val cm = context.getSystemService(
                android.content.Context.CLIPBOARD_SERVICE
            ) as android.content.ClipboardManager
            cm.setPrimaryClip(android.content.ClipData.newPlainText("url", it.url))
            android.widget.Toast.makeText(context, "链接已复制", android.widget.Toast.LENGTH_SHORT).show()
        }
        MenuAction.AI -> onOpenAi()
        MenuAction.ASK_SELECTION -> tab?.let { t ->
            vm.selectedText(t) { sel ->
                if (sel.isBlank()) {
                    android.widget.Toast.makeText(
                        context, "先长按选中一段文字", android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    onAskAi("这是什么？\n\n【选中的文字】\n" + sel.take(1500))
                }
            }
        }
        MenuAction.SETTINGS -> onOpenSettings()
        MenuAction.SCAN -> onScan()
        // 网盘直链：把任务交给 AI 面板，由模型按 clear_popups → 点下载 → netdisk_resolve 的顺序执行。
        // 这样用户点一次就能拿到直链，也能看到 AI 每一步在干什么。
        MenuAction.NETDISK -> tab?.let { t ->
            val name = com.java.myapplication.ai.NetdiskResolver.labelOf(t.url)
            val head = if (name.isNotBlank()) "【$name】" else ""
            onAskAi(
                "${head}我想直接从这一页下载文件，跳过要求开会员 / 充值的弹窗。\n" +
                    "请按这个顺序做：\n" +
                    "1) clear_popups 清掉遮挡的弹窗与遮罩\n" +
                    "2) 如果需要点「下载 / 保存」才出现地址，用 web_links 找到按钮再 web_click\n" +
                    "3) netdisk_resolve 挖出候选直链，挑最像真文件的那条\n" +
                    "4) 用 download_file 直接开始下载\n" +
                    "如果确实需要会员权限拿不到，直接告诉我限制在哪，不要编造地址。"
            )
        }
    }
}

// ================= 底部地址胶囊 =================

@Composable
private fun AddressPill(tab: Tab, modifier: Modifier, onNavigate: (String) -> Unit) {
    var editing by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(tab.id, tab.url, tab.searchQuery) {
        if (!editing) text = if (tab.searchQuery.isNotEmpty()) tab.searchQuery else tab.url
    }

    MxCard(
        modifier = modifier.padding(horizontal = 4.dp),
        cornerRadius = 22.dp,
        insideMargin = PaddingValues(horizontal = 2.dp, vertical = 0.dp),
        glass = true,
        tone = GlassTone.Thick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Spacer(Modifier.width(12.dp))
            Icon(
                imageVector = if (tab.url.startsWith("https://")) MiuixIcons.Regular.Lock
                else MiuixIcons.Regular.Search,
                contentDescription = null,
                tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.size(16.dp)
            )
            Box(Modifier.weight(1f)) {
                TextField(
                    value = text,
                    onValueChange = { text = it },
                    label = "搜索或输入网址",
                    useLabelAsPlaceholder = true,
                    singleLine = true,
                    modifier = Modifier.onFocusChanged { f ->
                        editing = f.isFocused
                        if (f.isFocused) {
                            text = if (tab.searchQuery.isNotEmpty()) tab.searchQuery else tab.url
                        }
                    },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                    keyboardActions = KeyboardActions(
                        onGo = {
                            onNavigate(text)
                            keyboard?.hide()
                        }
                    )
                )
            }
            // 尾部动作：编辑中清空 / 加载中停止 / 其余刷新
            val tailIcon = when {
                editing && text.isNotEmpty() -> MiuixIcons.Regular.Clear
                tab.isLoading -> MiuixIcons.Regular.Close
                else -> MiuixIcons.Regular.Refresh
            }
            val tailAction: () -> Unit = when {
                editing && text.isNotEmpty() -> ({ text = "" })
                tab.isLoading -> ({ tab.webView?.stopLoading() })
                else -> ({ tab.webView?.reload() })
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = tailAction),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tailIcon,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

// ================= 其余组件 =================

@Composable
private fun FindBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    MxCard(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
        glass = true,
        tone = GlassTone.Regular
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                TextField(
                    value = query,
                    onValueChange = onQueryChange,
                    label = "在页面中查找",
                    useLabelAsPlaceholder = true,
                    singleLine = true
                )
            }
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onPrev),
                contentAlignment = Alignment.Center
            ) { Icon(MiuixIcons.Regular.ChevronBackward, null, tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp)) }
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onNext),
                contentAlignment = Alignment.Center
            ) { Icon(MiuixIcons.Regular.ChevronForward, null, tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp)) }
            Box(
                Modifier.size(40.dp).clip(CircleShape).clickable(onClick = onClose),
                contentAlignment = Alignment.Center
            ) { Icon(MiuixIcons.Regular.Close, null, tint = MiuixTheme.colorScheme.onSurface, modifier = Modifier.size(18.dp)) }
        }
    }
}

/**
 * WebView 宿主。
 *
 * 只在创建宿主时把复用的 WebView 从旧父容器摘下（否则挂载会 "already has a parent"），
 * 展示期间始终保持挂载，避免重组时反复摘离导致的网页白屏。
 */
@Composable
private fun WebContent(tab: Tab, vm: BrowserViewModel) {
    AndroidView(
        factory = { ctx ->
            val w = vm.ensureWebView(ctx, tab)
            (w.parent as? android.view.ViewGroup)?.removeView(w)
            w.layoutParams = android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.MATCH_PARENT
            )
            w
        },
        modifier = Modifier.fillMaxSize()
    )
}

@Composable
private fun TabStrip(vm: BrowserViewModel) {
    val context = LocalContext.current
    LazyRow(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        itemsIndexed(vm.tabs, key = { _, t -> t.id }) { index, t ->
            val selected = index == vm.currentIndex
            MxCard(
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clickable { vm.currentIndex = index },
                cornerRadius = 16.dp,
                insideMargin = PaddingValues(start = 12.dp, end = 2.dp, top = 4.dp, bottom = 4.dp),
                glass = true,
                tone = if (selected) GlassTone.Thick else GlassTone.Thin,
                tint = if (selected) MiuixTheme.colorScheme.primary else null
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (t.isHome) "主页" else t.title,
                        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                        color = if (selected) MiuixTheme.colorScheme.onPrimaryContainer
                        else MiuixTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(96.dp)
                    )
                    Box(
                        Modifier.size(24.dp).clip(CircleShape)
                            .clickable { vm.closeTab(index) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(MiuixIcons.Regular.Close, null, tint = MiuixTheme.colorScheme.onSurfaceVariantSummary, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
        item {
            Box(
                Modifier.size(32.dp).clip(CircleShape)
                    .clickable { vm.addTab(context) },
                contentAlignment = Alignment.Center
            ) {
                Icon(MiuixIcons.Regular.Add, null, tint = MiuixTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun EmptyHome(onNewTab: () -> Unit) {
    Column(
        Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            "没有打开的标签",
            fontSize = MiuixTheme.textStyles.title3.fontSize,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "新建标签",
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            color = MiuixTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = onNewTab)
        )
    }
}

@Composable
private fun ErrorPage(onRetry: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = MiuixIcons.Regular.Info,
            contentDescription = null,
            tint = MiuixTheme.colorScheme.error,
            modifier = Modifier.size(40.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "页面加载失败",
            fontSize = MiuixTheme.textStyles.title3.fontSize,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "点按重试",
            fontSize = MiuixTheme.textStyles.body1.fontSize,
            color = MiuixTheme.colorScheme.primary,
            modifier = Modifier.clickable(onClick = onRetry)
        )
    }
}