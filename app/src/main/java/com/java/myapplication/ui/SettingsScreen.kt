package com.java.myapplication.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.java.myapplication.BrowserViewModel
import com.java.myapplication.Downloader
import com.java.myapplication.Settings
import com.java.myapplication.Store
import com.java.myapplication.ui.miuix.MxCard
import com.java.myapplication.ui.miuix.MxDivider
import com.java.myapplication.ui.miuix.MxGroup
import com.java.myapplication.ui.miuix.MxItem
import com.java.myapplication.ui.miuix.MxNote
import com.java.myapplication.ui.miuix.MxSection
import com.java.myapplication.ui.miuix.MxSwitch
import com.java.myapplication.ui.theme.GlassTone
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ChevronForward
import top.yukonga.miuix.kmp.icon.extended.Community
import top.yukonga.miuix.kmp.icon.extended.Download
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Info
import top.yukonga.miuix.kmp.icon.extended.Layers
import top.yukonga.miuix.kmp.icon.extended.Link
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.MindMap
import top.yukonga.miuix.kmp.icon.extended.Notes
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Search
import top.yukonga.miuix.kmp.icon.extended.Settings as SettingsGlyph
import top.yukonga.miuix.kmp.icon.extended.Show
import top.yukonga.miuix.kmp.icon.extended.Theme
import top.yukonga.miuix.kmp.icon.extended.Translate
import top.yukonga.miuix.kmp.icon.extended.Tune
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 设置页（Miuix 重写）。
 *
 * 与旧版的差别：
 * - 骨架换成 Miuix Scaffold + TopAppBar；列表项统一走 MxItem / MxSwitch，
 *   不再手搓 Row / Surface / graphicsLayer 按压缩放；
 * - 导航保留「栈 + 方向感知转场」和每页独立 ScrollState —— 那是交互，不是样式；
 * - 弹窗从 Material3 AlertDialog 换成 Miuix OverlayDialog，视觉统一。
 */
@Composable
fun SettingsScreen(
    vm: BrowserViewModel,
    onBack: () -> Unit,
    onAskAi: () -> Unit = {}
) {
    var stack by remember { mutableStateOf(listOf("root")) }
    var pageDir by remember { mutableIntStateOf(1) }
    val page = stack.last()
    val scrollStates = remember { mutableMapOf<String, ScrollState>() }

    fun push(p: String) { pageDir = 1; stack = stack + p }
    fun pop(): Boolean {
        if (stack.size <= 1) return false
        pageDir = -1
        stack = stack.dropLast(1)
        return true
    }

    var showUpdate by remember { mutableStateOf(false) }
    var updateProgress by remember { mutableFloatStateOf(0f) }
    Settings.version.intValue // 订阅设置变更

    val updateScope = rememberCoroutineScope()
    fun animateUpdateTo(target: Float, onEnd: (() -> Unit)? = null) {
        updateScope.launch {
            animate(updateProgress, target, animationSpec = tween(360, easing = FastOutSlowInEasing)) { v, _ ->
                updateProgress = v
            }
            onEnd?.invoke()
        }
    }

    BackHandler { if (!pop()) onBack() }

    val title = when (page) {
        "startup" -> "启动与标签页"
        "appearance" -> "外观"
        "search" -> "搜索引擎"
        "privacy" -> "隐私与安全"
        "ai" -> "AI 功能控制"
        "downloads" -> "下载"
        "language" -> "语言与输入"
        "accessibility" -> "无障碍"
        "system" -> "系统与性能"
        "opensource" -> "开源特有项"
        "developer" -> "开发者功能"
        "shortcuts" -> "主页快捷方式"
        "userscripts" -> "用户脚本"
        "plugins" -> "插件"
        "mcp" -> "MCP 服务端"
        "about" -> "重置与关于"
        else -> "设置"
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = MiuixTheme.colorScheme.background,
            topBar = {
                TopAppBar(
                    title = title,
                    largeTitle = if (page == "root") "zhiwei browser" else title,
                    subtitle = if (page == "root") "设置" else "",
                    navigationIcon = {
                        Box(
                            Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { if (!pop()) onBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "‹",
                                fontSize = MiuixTheme.textStyles.title2.fontSize,
                                color = MiuixTheme.colorScheme.onSurface
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Column(Modifier.fillMaxSize().padding(padding)) {
                AnimatedContent(
                    targetState = page,
                    transitionSpec = {
                        (fadeIn(tween(240)) +
                            slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { w -> pageDir * w / 3 })
                            .togetherWith(
                                fadeOut(tween(180)) +
                                    slideOutHorizontally(tween(240, easing = FastOutSlowInEasing)) { w ->
                                        -pageDir * w / 3
                                    }
                            )
                    },
                    label = "settingsPage"
                ) { target ->
                    val ss = scrollStates.getOrPut(target) { ScrollState(0) }
                    Column(Modifier.fillMaxSize().verticalScroll(ss)) {
                        when (target) {
                            "root" -> SettingsRoot { push(it) }
                            "startup" -> StartupPage()
                            "appearance" -> AppearancePage(onManageShortcuts = { push("shortcuts") }, onAskAiHome = onAskAi)
                            "search" -> SearchPage()
                            "privacy" -> PrivacyPage(vm)
                            "ai" -> AiControlPage()
                            "downloads" -> DownloadsPage()
                            "language" -> LanguagePage()
                            "accessibility" -> AccessibilityPage()
                            "system" -> SystemPage()
                            "opensource" -> OpenSourcePage()
                            "developer" -> DeveloperPage()
                            "shortcuts" -> ShortcutsPage()
                            "userscripts" -> UserscriptsPage(onAskAi = onAskAi)
                            "plugins" -> PluginsPage()
                            "mcp" -> McpPage()
                            "about" -> AboutPage(
                                vm = vm,
                                progress = updateProgress,
                                onPull = { d -> updateProgress = (updateProgress + d).coerceIn(0f, 1f) },
                                onSettle = {
                                    if (updateProgress >= 0.42f) {
                                        showUpdate = true
                                        animateUpdateTo(1f)
                                    } else {
                                        animateUpdateTo(0f) { showUpdate = false }
                                    }
                                },
                                onOpen = {
                                    showUpdate = true
                                    animateUpdateTo(1f)
                                }
                            )
                        }
                        Spacer(Modifier.height(48.dp))
                    }
                }
            }
        }

        if (updateProgress > 0.001f || showUpdate) {
            UpdateCenterPage(
                progress = updateProgress,
                vm = vm,
                onBack = { animateUpdateTo(0f) { showUpdate = false } }
            )
        }
    }
}

// ================= 分组首页 =================

@Composable
private fun SettingsRoot(onOpen: (String) -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        MxSection("基本")
        MxGroup {
            EntryItem(MiuixIcons.Regular.Home, "启动与标签页", "启动行为 / 恢复会话 / 默认浏览器") { onOpen("startup") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Theme, "外观", "主题 / 搜索框 / 主页背景") { onOpen("appearance") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Search, "搜索引擎", "默认引擎 / 搜索建议") { onOpen("search") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Download, "下载", "保存位置 / 续传 / 完成动作") { onOpen("downloads") }
        }
        MxSection("安全")
        MxGroup {
            EntryItem(MiuixIcons.Regular.Lock, "隐私与安全", "追踪保护 / HTTPS-Only / DoH") { onOpen("privacy") }
        }
        MxSection("智能")
        MxGroup {
            EntryItem(MiuixIcons.Regular.MindMap, "AI 功能控制", "总开关 / 提供商 / 子功能") { onOpen("ai") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Translate, "语言与输入", "翻译 / 目标语言") { onOpen("language") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Show, "无障碍", "文字缩放 / 强制深色") { onOpen("accessibility") }
        }
        MxSection("扩展")
        MxGroup {
            EntryItem(MiuixIcons.Regular.Notes, "用户脚本", "Tampermonkey 兼容 / GM_* API") { onOpen("userscripts") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Layers, "插件", "清单化能力单元 / 专属设置") { onOpen("plugins") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Link, "MCP 服务端", "外部工具接入内置 AI") { onOpen("mcp") }
        }
        MxSection("高级")
        MxGroup {
            EntryItem(MiuixIcons.Regular.SettingsGlyph, "系统与性能", "JavaScript / 桌面模式 / 缓存") { onOpen("system") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Community, "开源特有项", "广告拦截 / 同步 / 许可证") { onOpen("opensource") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Tune, "开发者功能", "实验性功能（含风险标注）") { onOpen("developer") }
            MxDivider()
            EntryItem(MiuixIcons.Regular.Info, "重置与关于", "版本 / 更新 / 重置") { onOpen("about") }
        }
    }
}

/** 设置入口项：图标交给 BasicComponent 的 startAction，不再把 emoji 拼进标题 */
@Composable
private fun EntryItem(
    icon: ImageVector,
    title: String,
    summary: String,
    onClick: () -> Unit
) {
    MxItem(title = title, summary = summary, icon = icon, onClick = onClick)
}

// ================= 二级页面 =================

@Composable
private fun StartupPage() {
    Settings.version.intValue
    MxGroup {
        MxSwitch("启动时恢复上次标签", checked = Settings.restoreTabs) { Settings.restoreTabs = it }
        MxSwitch("关闭多个标签页时确认", checked = Settings.confirmCloseTabs) {
            Settings.confirmCloseTabs = it
        }
        MxSwitch("关闭最后一个标签页时退出", checked = Settings.exitOnLastTab) {
            Settings.exitOnLastTab = it
        }
        MxSwitch("启动时检查默认浏览器", checked = Settings.checkDefaultBrowser) {
            Settings.checkDefaultBrowser = it
        }
    }
    MxTextField("自定义主页（留空=内置主页）", Settings.homepage) { Settings.homepage = it }

    val context = LocalContext.current
    val defaultRoleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { }
    MxGroup {
        MxItem("设为默认浏览器", "让其他应用的链接默认用知微浏览器打开") {
            try {
                if (android.os.Build.VERSION.SDK_INT >= 29) {
                    val rm = context.getSystemService(android.app.role.RoleManager::class.java)
                    if (rm != null && rm.isRoleAvailable(android.app.role.RoleManager.ROLE_BROWSER)) {
                        defaultRoleLauncher.launch(
                            rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_BROWSER)
                        )
                        return@MxItem
                    }
                }
                context.startActivity(
                    android.content.Intent(android.provider.Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                )
            } catch (e: Exception) {
                android.widget.Toast.makeText(
                    context, "无法打开系统设置：${e.message}", android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
}

@Composable
private fun SearchPage() {
    Settings.version.intValue
    MxGroup {
        MxChoice(
            "默认搜索引擎", Settings.searchEngine,
            listOf(
                "bing" to "必应", "baidu" to "百度", "google" to "Google",
                "duckduckgo" to "DuckDuckGo", "sogou" to "搜狗"
            )
        ) { Settings.searchEngine = it }
        MxSwitch("地址栏搜索建议", checked = Settings.searchSuggest) { Settings.searchSuggest = it }
    }
}

@Composable
private fun AppearancePage(onManageShortcuts: () -> Unit, onAskAiHome: () -> Unit = {}) {
    Settings.version.intValue
    MxGroup {
        MxChoice(
            "深色主题", Settings.darkTheme.toString(),
            listOf("0" to "跟随系统", "1" to "浅色", "2" to "深色")
        ) { Settings.darkTheme = it.toInt() }
        MxSwitch("网页强制深色", checked = Settings.forceDarkWeb) { Settings.forceDarkWeb = it }
    }
    MxSlider("网页文字缩放", Settings.textZoom, 50, 200, "%d%%") { Settings.textZoom = it }

    MxSection("搜索框样式")
    MxGroup {
        MxChoice(
            "样式", Settings.searchBoxStyle.toString(),
            listOf("0" to "胶囊", "1" to "圆角矩形", "2" to "直角")
        ) { Settings.searchBoxStyle = it.toInt() }
    }

    MxSection("主页背景")
    LazyRow(Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) {
        itemsIndexed(homeBgPresets) { i, colors ->
            val selected = Settings.homeBg == i
            Box(
                Modifier
                    .padding(end = 10.dp)
                    .size(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Brush.verticalGradient(colors))
                    .border(
                        width = if (selected) 3.dp else 0.dp,
                        color = if (selected) MiuixTheme.colorScheme.primary else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    )
                    .clickable { Settings.homeBg = i }
            )
        }
    }

    val context = LocalContext.current
    val wallpaperPerm = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { Settings.version.intValue }

    fun requestWallpaperPerm() {
        val perm = if (android.os.Build.VERSION.SDK_INT >= 33)
            android.Manifest.permission.READ_MEDIA_IMAGES
        else android.Manifest.permission.READ_EXTERNAL_STORAGE
        wallpaperPerm.launch(perm)
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            Settings.homeBgImage = uri.toString()
        }
    }
    val videoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            Settings.homeBgVideo = uri.toString()
        }
    }

    MxGroup {
        MxSwitch("主页显示快捷方式", checked = Settings.homeShowShortcuts) {
            Settings.homeShowShortcuts = it
        }
        MxSwitch(
            "跟随系统桌面壁纸",
            "全屏铺满，含底部菜单栏",
            checked = Settings.homeUseSystemWallpaper
        ) { on ->
            Settings.homeUseSystemWallpaper = on
            if (on) requestWallpaperPerm()
        }
        MxItem(
            "自定义视频背景",
            if (Settings.homeBgVideo.isBlank()) "未设置（导入后循环静音播放）" else "已设置，点按更换",
            onClick = { videoPicker.launch("video/*") },
            endContent = {
                if (Settings.homeBgVideo.isNotBlank()) {
                    TrailingAction("清除") { Settings.homeBgVideo = "" }
                }
                ChevronGlyph()
            }
        )
        MxItem(
            "自定义壁纸",
            if (Settings.homeBgImage.isBlank()) "未设置（使用上方渐变色卡）" else "已设置，点按更换",
            onClick = { wallpaperPicker.launch("image/*") },
            endContent = {
                if (Settings.homeBgImage.isNotBlank()) {
                    TrailingAction("清除") { Settings.homeBgImage = "" }
                }
                ChevronGlyph()
            }
        )
        MxItem("管理主页快捷方式", onClick = onManageShortcuts)
        MxItem(
            "用 AI 定制主页",
            "直接告诉 Agent 你要什么样的主页，它会自己改",
            icon = MiuixIcons.Regular.MindMap,
            onClick = onAskAiHome
        )
    }
}

/** 尾部「清除」文字按钮 */
@Composable
private fun TrailingAction(text: String, onClick: () -> Unit) {
    Text(
        text,
        color = MiuixTheme.colorScheme.primary,
        fontSize = MiuixTheme.textStyles.body2.fontSize,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    )
}

/** 尾部箭头：Miuix 官方 ChevronForward，替掉手绘全角 › */
@Composable
private fun ChevronGlyph() {
    Icon(
        imageVector = MiuixIcons.Regular.ChevronForward,
        contentDescription = null,
        tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
        modifier = Modifier.size(18.dp)
    )
}

@Composable
private fun ShortcutsPage() {
    var showAdd by remember { mutableStateOf(false) }
    MxGroup {
        Store.shortcuts.forEach { sc ->
            MxItem(
                title = sc.name,
                summary = sc.url,
                endContent = { TrailingAction("删除") { Store.removeShortcut(sc) } }
            )
        }
        MxItem("添加快捷方式", onClick = { showAdd = true })
    }
    if (showAdd) AddShortcutDialog(onDismiss = { showAdd = false })
}

@Composable
private fun AddShortcutDialog(onDismiss: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    OverlayDialog(show = true, title = "添加快捷方式", onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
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

@Composable
private fun PrivacyPage(vm: BrowserViewModel) {
    Settings.version.intValue
    val context = LocalContext.current

    MxSection("追踪与网络保护")
    MxGroup {
        MxChoice(
            "追踪保护等级", Settings.trackingProtection.toString(),
            listOf("0" to "关闭", "1" to "标准", "2" to "严格（默认）")
        ) { Settings.trackingProtection = it.toInt() }
        MxSwitch("HTTPS-Only 模式（http 先警告）", checked = Settings.httpsOnly) {
            Settings.httpsOnly = it
        }
        MxSwitch("DoH 安全 DNS", checked = Settings.dohEnabled) { Settings.dohEnabled = it }
        MxSwitch("发送“请勿追踪”请求", checked = Settings.doNotTrack) { Settings.doNotTrack = it }
        MxSwitch("不安全下载拦截", checked = Settings.blockInsecureDownloads) {
            Settings.blockInsecureDownloads = it
        }
    }

    MxSection("Cookie 与站点")
    MxGroup {
        MxSwitch("无痕模式（不记录历史）", checked = Settings.incognito) { Settings.incognito = it }
        MxSwitch("接受 Cookie", checked = Settings.cookiesEnabled) { Settings.cookiesEnabled = it }
        MxSwitch("允许第三方 Cookie", checked = Settings.thirdPartyCookies) {
            Settings.thirdPartyCookies = it
        }
        MxSwitch("允许网站获取位置", checked = Settings.geoAllowed) { Settings.geoAllowed = it }
    }

    MxSection("数据收集（默认关闭）")
    MxGroup {
        MxSwitch("遥测和数据收集", checked = Settings.telemetry) { Settings.telemetry = it }
        MxDivider()
        MxSwitch("崩溃报告自动发送", checked = Settings.crashReports) { Settings.crashReports = it }
    }

    MxSection("数据清理")
    var showClear by remember { mutableStateOf(false) }
    MxGroup {
        MxItem("清除浏览数据", "缓存 / Cookie / 历史记录", onClick = { showClear = true })
    }
    if (showClear) {
        MxConfirmDialog(
            title = "清除浏览数据",
            message = "将清空所有缓存、Cookie 和历史记录，确定？",
            confirmText = "清除",
            onConfirm = { vm.clearAllData(context); showClear = false },
            onDismiss = { showClear = false }
        )
    }
}

@Composable
private fun SystemPage() {
    Settings.version.intValue
    MxSection("网页引擎")
    MxGroup {
        MxSwitch("启用 JavaScript", checked = Settings.jsEnabled) { Settings.jsEnabled = it }
        MxDivider()
        MxSwitch("DOM 存储", checked = Settings.domStorage) { Settings.domStorage = it }
        MxDivider()
        MxSwitch("加载图片", checked = Settings.loadImages) { Settings.loadImages = it }
        MxDivider()
        MxSwitch("桌面模式（电脑版 UA）", checked = Settings.desktopMode) { Settings.desktopMode = it }
        MxDivider()
        MxSwitch("下拉刷新", checked = Settings.pullRefresh) { Settings.pullRefresh = it }
    }
}

@Composable
private fun OpenSourcePage() {
    Settings.version.intValue
    MxSection("内置拦截")
    MxGroup {
        MxSwitch("广告拦截", checked = Settings.adBlock) { Settings.adBlock = it }
        MxDivider()
        MxSwitch("拦截弹窗", checked = Settings.blockPopups) { Settings.blockPopups = it }
    }
    MxNote("提示：若你通过其他方式（如私人 DNS）已做拦截，可关闭内置拦截避免重复过滤。")

    MxSection("同步")
    MxNote("当前版本不含云同步；书签/历史仅保存在本机。后续版本将支持本地加密备份与自建同步，不绑定单一厂商。")

    MxSection("开源")
    val context = LocalContext.current
    MxGroup {
        MxItem("开源许可证", "MIT License / 第三方组件") {
            runCatching {
                context.startActivity(
                    android.content.Intent(
                        android.content.Intent.ACTION_VIEW,
                        android.net.Uri.parse("https://github.com/mingxiozsg-star/zhiwei-browser")
                    )
                )
            }
        }
    }
}

@Composable
private fun DeveloperPage() {
    Settings.version.intValue
    MxNote("以下均为实验性功能：不稳定，可能随时移除。", MiuixTheme.colorScheme.error)
    MxGroup {
        MxSwitch("网页强制深色（实验性·可能破版）", checked = Settings.forceDarkWeb) {
            Settings.forceDarkWeb = it
        }
    }
}

@Composable
private fun DownloadsPage() {
    val context = LocalContext.current
    Settings.version.intValue
    MxSection("下载器")
    MxGroup {
        MxChoice(
            "下载引擎", Settings.dlEngine.toString(),
            listOf(
                "0" to "内置下载器（流式·带进度）",
                "1" to "系统下载器",
                "2" to "第三方下载器"
            )
        ) { Settings.dlEngine = it.toInt() }

        if (Settings.dlEngine == 2) {
            val downloaders = remember { Downloader.installedDownloaders(context) }
            if (downloaders.isNotEmpty()) {
                MxChoice(
                    "选择下载器", Settings.dlExternalPackage,
                    downloaders.map { it.second to it.first }
                ) { pkg ->
                    Settings.dlExternalPackage = pkg
                    Settings.dlExternalLabel =
                        downloaders.firstOrNull { it.second == pkg }?.first ?: pkg
                }
            }
        }
    }

    if (Settings.dlEngine == 2) {
        val downloaders = remember { Downloader.installedDownloaders(context) }
        if (downloaders.isEmpty()) {
            MxNote("未检测到已安装的第三方下载器（ADM / 1DM / IDM 等），可在下方手动填写包名。")
        }
        MxTextField("下载器包名（手动指定）", Settings.dlExternalPackage) {
            Settings.dlExternalPackage = it
        }
    }

    MxNote(
        when (Settings.dlEngine) {
            1 -> "下载交给系统下载器，进度与通知由系统管理。"
            2 -> "下载交给所选第三方下载器（标准 ACTION_VIEW 投递，不绑定实现）；未安装时自动退回系统选择器。"
            else -> "内置流式下载引擎：边收边写盘、支持断点续传与实时进度，可在浏览器的下载页查看与暂停。"
        }
    )

    MxSection("存储与行为")
    MxNote("下载文件统一保存到：内部存储/下载/知微浏览器/")
    MxGroup {
        MxSwitch("每次下载询问保存位置", checked = Settings.dlAskLocation) {
            Settings.dlAskLocation = it
        }
        MxChoice(
            "并行下载数量上限", Settings.dlMaxParallel.toString(),
            listOf("1" to "1", "2" to "2", "4" to "4（默认）", "8" to "8")
        ) { Settings.dlMaxParallel = it.toInt() }
        MxSwitch("断点续传", checked = Settings.dlResume) { Settings.dlResume = it }
        MxChoice(
            "下载完成时动作", Settings.dlDoneAction.toString(),
            listOf("0" to "无操作（默认）", "1" to "打开文件", "2" to "打开所在文件夹")
        ) { Settings.dlDoneAction = it.toInt() }
        MxSwitch("危险文件类型警告", checked = Settings.dlDangerWarn) { Settings.dlDangerWarn = it }
        MxSwitch("下载完成通知", checked = Settings.dlNotify) { Settings.dlNotify = it }
    }
}

@Composable
private fun AccessibilityPage() {
    Settings.version.intValue
    MxSlider("网页文字缩放", Settings.textZoom, 50, 200, "%d%%") { Settings.textZoom = it }
    MxGroup {
        MxSwitch("网页强制深色", checked = Settings.forceDarkWeb) { Settings.forceDarkWeb = it }
    }
}

@Composable
private fun LanguagePage() {
    Settings.version.intValue
    MxGroup {
        MxChoice(
            "翻译目标语言", Settings.translateTarget,
            listOf(
                "zh-CN" to "简体中文", "zh-TW" to "繁體中文", "en" to "English",
                "ja" to "日本語", "ko" to "한국어", "fr" to "Français",
                "de" to "Deutsch", "ru" to "Русский", "es" to "Español"
            )
        ) { Settings.translateTarget = it }
        MxSwitch("自动翻译英文页面", checked = Settings.autoTranslate) { Settings.autoTranslate = it }
        MxSwitch("翻译前先询问（推荐）", checked = Settings.autoTranslateAsk) {
            Settings.autoTranslateAsk = it
        }
        MxSwitch("网页助手主动提示（英文页 / 长文页）", checked = Settings.assistPrompt) {
            Settings.assistPrompt = it
        }
    }
}

@Composable
private fun AiControlPage() {
    Settings.version.intValue
    MxSection("总开关")
    MxGroup {
        MxSwitch("阻止 AI 增强（关闭所有 AI 入口与提示）", checked = Settings.aiBlocked) {
            Settings.aiBlocked = it
        }
    }

    if (!Settings.aiBlocked) {
        MxSection("子功能")
        MxGroup {
            MxSwitch("侧边栏 AI 助手", checked = Settings.aiSidebar) { Settings.aiSidebar = it }
            MxSwitch("网页翻译（AI 驱动）", checked = Settings.aiTranslate) { Settings.aiTranslate = it }
            MxSwitch("链接预览摘要", checked = Settings.aiLinkPreview) { Settings.aiLinkPreview = it }
            MxSwitch("标签页分组建议", checked = Settings.aiTabGroup) { Settings.aiTabGroup = it }
            MxSwitch("PDF 图像替代文本", checked = Settings.aiPdfAlt) { Settings.aiPdfAlt = it }
            MxSwitch(
                "允许 AI 操作网页（搜索 / 点击 / 输入 / 滚动 / 下载应用）",
                checked = Settings.aiWebTools
            ) { Settings.aiWebTools = it }
        }
        MxNote("AI 不绑定单一提供商，下方可自由切换或自建中转。处理页面内容时，数据将发送至所选提供商。")

        MxSection("提供商配置")
        Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            AiProviderPicker()
        }
        MxTextField("API Base", Settings.aiBase) {
            Settings.aiBase = it; Settings.aiProvider = "自定义 / 第三方中转站"
        }
        MxTextField("API Key", Settings.aiKey, secret = true) { Settings.aiKey = it }
        MxTextField("模型", Settings.aiModel) {
            Settings.aiModel = it; Settings.aiProvider = "自定义 / 第三方中转站"
        }
        MxTextField("系统提示词", Settings.aiPrompt, singleLine = false) { Settings.aiPrompt = it }
    } else {
        MxNote("已阻止全部 AI 增强：AI 菜单入口、总结/翻译面板与相关提示均不再出现。")
    }
}

@Composable
private fun AboutPage(
    vm: BrowserViewModel,
    progress: Float,
    onPull: (Float) -> Unit,
    onSettle: () -> Unit,
    onOpen: () -> Unit
) {
    val context = LocalContext.current
    val webviewVer = remember {
        runCatching {
            val pi = context.packageManager.getPackageInfo("com.google.android.webview", 0)
            "${pi.packageName}\n${pi.versionName}"
        }.getOrDefault("未知")
    }
    val resolution = remember {
        val m = context.resources.displayMetrics
        "${m.widthPixels} * ${m.heightPixels}"
    }
    val locale = remember { java.util.Locale.getDefault().toString().replace("_", ",") }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(24.dp))
        AboutUpdateHero(
            progress = progress,
            onPull = onPull,
            onSettle = onSettle,
            onOpen = onOpen
        )
        Spacer(Modifier.height(28.dp))

        MxSection("软件与版本信息")
        MxGroup {
            MxInfoRow("软件名称", "Zhiwei Browser")
            MxInfoRow(
                "软件版本",
                "${com.java.myapplication.BuildConfig.VERSION_NAME}（${com.java.myapplication.BuildConfig.VERSION_CODE}）"
            )
            MxInfoRow("软件版本标识", com.java.myapplication.BuildConfig.BUILD_TYPE)
            MxInfoRow("编译日期", com.java.myapplication.BuildConfig.BUILD_TIME)
            MxInfoRow(
                "增强特性",
                "Zhiwei AI 智能助手\nWebView 多标签内核\n广告拦截规则引擎\n整页自动翻译\n磨砂质感主页\n方向感知转场动画"
            )
        }

        MxSection("设备与系统信息")
        MxGroup {
            MxInfoRow("系统版本", "Android ${android.os.Build.VERSION.RELEASE}")
            MxInfoRow("语言与地区", locale)
            MxInfoRow("设备", "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")
            MxInfoRow("屏幕分辨率", resolution)
            MxInfoRow("WebKit", webviewVer)
        }

        MxSection("软件产品法律信息")
        MxGroup {
            MxItem("许可与服务协议（MIT）") {
                runCatching {
                    context.startActivity(
                        android.content.Intent(
                            android.content.Intent.ACTION_VIEW,
                            android.net.Uri.parse(
                                "https://github.com/mingxiozsg-star/zhiwei-browser/blob/main/LICENSE"
                            )
                        )
                    )
                }
            }
        }

        MxSection("开发与版权信息")
        MxGroup {
            MxInfoRow("开发者", "始源创想科技IT")
            MxInfoRow("版权所有", "© 2026 始源创想科技IT")
        }

        Spacer(Modifier.height(40.dp))
        Text(
            "始源创想科技IT 出品",
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = MiuixTheme.textStyles.body2.fontSize
        )
        Spacer(Modifier.height(32.dp))
    }
}

/** 只读信息行 */
@Composable
private fun MxInfoRow(label: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        Text(
            label,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            fontSize = MiuixTheme.textStyles.body2.fontSize
        )
        Spacer(Modifier.width(24.dp))
        Text(
            value,
            modifier = Modifier.weight(1f),
            fontSize = MiuixTheme.textStyles.body2.fontSize,
            color = MiuixTheme.colorScheme.onSurface
        )
    }
}

// ================= 通用输入组件 =================

/** 文本输入项：上方小标签 + Miuix TextField，每次输入即写回 */
@Composable
private fun MxTextField(
    title: String,
    value: String,
    secret: Boolean = false,
    singleLine: Boolean = true,
    onChange: (String) -> Unit
) {
    var text by remember(value) { mutableStateOf(value) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text(
            title,
            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(start = 8.dp, bottom = 6.dp)
        )
        TextField(
            value = text,
            onValueChange = { text = it; onChange(it) },
            label = title,
            useLabelAsPlaceholder = true,
            singleLine = singleLine,
            visualTransformation = if (secret) PasswordVisualTransformation()
            else VisualTransformation.None
        )
    }
}

/** 选择项：点击弹出 Miuix 弹窗列表，选中即写回 */
@Composable
private fun MxChoice(
    title: String,
    current: String,
    options: List<Pair<String, String>>,
    onChange: (String) -> Unit
) {
    var open by remember { mutableStateOf(false) }
    val label = options.firstOrNull { it.first == current }?.second ?: current
    MxItem(
        title = title,
        onClick = { open = true },
        endContent = {
            Text(
                label,
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                modifier = Modifier.padding(end = 6.dp)
            )
            ChevronGlyph()
        }
    )
    if (open) {
        OverlayDialog(show = true, title = title, onDismissRequest = { open = false }) {
            Column(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) {
                options.forEach { (v, l) ->
                    val selected = v == current
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onChange(v); open = false }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            l,
                            modifier = Modifier.weight(1f),
                            color = if (selected) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.onSurface,
                            fontSize = MiuixTheme.textStyles.body1.fontSize
                        )
                        if (selected) {
                            Icon(
                                imageVector = MiuixIcons.Regular.Ok,
                                contentDescription = null,
                                tint = MiuixTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

/** 滑块项：拖动结束才写回设置，避免每帧落盘 */
@Composable
private fun MxSlider(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    format: String,
    onChange: (Int) -> Unit
) {
    var v by remember(value) { mutableStateOf(value.toFloat()) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                title,
                modifier = Modifier.weight(1f),
                fontSize = MiuixTheme.textStyles.body1.fontSize,
                color = MiuixTheme.colorScheme.onSurface
            )
            Text(
                format.format(v.toInt()),
                fontSize = MiuixTheme.textStyles.body2.fontSize,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary
            )
        }
        top.yukonga.miuix.kmp.basic.Slider(
            value = v,
            onValueChange = { v = it },
            onValueChangeFinished = { onChange(v.toInt()) },
            valueRange = min.toFloat()..max.toFloat(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/** 弹窗按钮：Miuix 无统一按钮托盘，这里包一层胶囊卡片 */
@Composable
internal fun MxDialogButton(
    text: String,
    filled: Boolean,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    MxCard(
        modifier = modifier
            .height(44.dp)
            .clickable(enabled = enabled, onClick = onClick),
        insideMargin = PaddingValues(0.dp),
        cornerRadius = 22.dp,
        glass = true,
        tone = if (filled) GlassTone.Thick else GlassTone.Regular,
        tint = if (filled && enabled) MiuixTheme.colorScheme.primary else null
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text,
                color = when {
                    !enabled -> MiuixTheme.colorScheme.disabledOnSurface
                    filled -> MiuixTheme.colorScheme.onPrimary
                    else -> MiuixTheme.colorScheme.onSurface
                },
                fontSize = MiuixTheme.textStyles.button.fontSize
            )
        }
    }
}

/** 通用确认弹窗 */
@Composable
private fun MxConfirmDialog(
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
            MxDialogButton(confirmText, filled = true, modifier = Modifier.weight(1f)) { onConfirm() }
        }
    }
}