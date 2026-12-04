package com.java.myapplication

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.theme.MiuixTheme
import com.java.myapplication.ui.AiSheet
import com.java.myapplication.ui.BookmarksScreen
import com.java.myapplication.ui.BrowserScreen
import com.java.myapplication.ui.DownloadsScreen
import com.java.myapplication.ui.FileTarget
import com.java.myapplication.ui.FileViewerScreen
import com.java.myapplication.ui.HistoryScreen
import com.java.myapplication.ui.OnboardingScreen
import com.java.myapplication.ui.ScanResultDialog
import com.java.myapplication.ui.ScanScreen
import com.java.myapplication.ui.SettingsScreen
import com.java.myapplication.ui.openExternal
import com.java.myapplication.ui.SplashScreen
import com.java.myapplication.ui.theme.LocalGlassBackdrop
import com.java.myapplication.ui.theme.MyApplicationTheme
import com.java.myapplication.ui.theme.rememberGlassBackdrop
import androidx.compose.runtime.CompositionLocalProvider
import top.yukonga.miuix.kmp.blur.layerBackdrop

class MainActivity : ComponentActivity() {

    private lateinit var vm: BrowserViewModel
    private var screen by mutableStateOf("splash") // splash/onboarding/browser/settings/bookmarks/history
    private var navDir by androidx.compose.runtime.mutableIntStateOf(1) // 1=前进 -1=返回
    private var aiOpen by mutableStateOf(false)
    /** AI 面板打开时落到哪个页签（0 总结 / 1 翻译 / 2 对话）与预填问题 */
    private var aiTab by androidx.compose.runtime.mutableIntStateOf(0)
    private var aiPrefill by mutableStateOf<String?>(null)

    /** 内置查看器目标：非 null 时以覆盖层呈现，不打断浏览器状态 */
    private var viewerTarget by mutableStateOf<FileTarget?>(null)

    /** 扫一扫：相机页是否打开 / 扫到非网址内容的待确认结果 */
    private var scanOpen by mutableStateOf(false)
    private var scanPending by mutableStateOf<ScanHit?>(null)

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val cb = vm.fileChooserCallback
        vm.fileChooserCallback = null
        if (cb == null) return@registerForActivityResult
        val uris: Array<Uri>? = if (result.resultCode == RESULT_OK) {
            val data = result.data
            when {
                data?.clipData != null -> Array(data.clipData!!.itemCount) { data.clipData!!.getItemAt(it).uri }
                data?.data != null -> arrayOf(data.data!!)
                else -> null
            }
        } else null
        cb.onReceiveValue(uris)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        Settings.init(this)
        Store.init(this)
        vm = ViewModelProvider(this)[BrowserViewModel::class.java]

        // 用户脚本 / 插件 / MCP 三套扩展体系初始化
        com.java.myapplication.userscript.ScriptStore.init(this)
        com.java.myapplication.userscript.UserscriptEngine.warmUp(this)
        com.java.myapplication.plugin.PluginStore.init(this)
        com.java.myapplication.mcp.McpStore.init(this)

        // 用户脚本要开新标签页 / 加下载，接到浏览器现有能力上
        com.java.myapplication.userscript.ScriptCallback.onOpenTab = { url, active ->
            if (url.isNotBlank()) vm.addTab(this, url, background = !active)
        }
        com.java.myapplication.userscript.ScriptCallback.onDownload = { url, name ->
            if (url.isNotBlank()) vm.promptDownload(this, url, null, name.ifBlank { null }, null)
        }
        // 启动时后台连一次已启用的 MCP 服务端，把工具清单缓存起来
        if (com.java.myapplication.mcp.McpStore.enabled().isNotEmpty()) {
            lifecycleScope.launch {
                com.java.myapplication.mcp.McpStore.enabled().forEach { s ->
                    runCatching { com.java.myapplication.mcp.McpClient.refresh(s) }
                }
            }
        }

        // 网页文件上传：选择结果必须经 Activity 的 launcher 才能回传给 WebView
        vm.onLaunchFileChooser = { intent -> fileChooserLauncher.launch(intent) }

        // 恢复会话或新建
        if (vm.tabs.isEmpty()) {
            val external = intent?.let { extractUrl(it) }
            val restored = if (Settings.restoreTabs) Store.restoreSession() else emptyList()
            when {
                external != null -> vm.addTab(this, external)
                restored.isNotEmpty() -> restored.forEach { vm.addTab(this, it) }
                else -> vm.addTab(this)
            }
            vm.currentIndex = 0
        }

        // 全屏视频
        vm.onFullscreenChange = fullscreen@{ enter ->
            if (enter) {
                val v = vm.fullscreenView ?: return@fullscreen
                window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                window.decorView.systemUiVisibility = (
                        android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                                or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                        )
                (window.decorView as ViewGroup).addView(
                    v,
                    ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                )
            } else {
                window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_VISIBLE
            }
        }

        setContent {
            val dark = when (Settings.darkTheme) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }
            MyApplicationTheme(darkTheme = dark) {
                // Miuix 弹层内部用 NavigationBackHandler，它会 checkNotNull 这个 owner。
                // activity ≥1.12 已经把它挂到 decorView 上（通过 ViewTree），这里再做一层显式兜底：
                // 不管依赖怎么解析，弹层都不会因为拿不到 owner 而抛 IllegalStateException。
                androidx.compose.runtime.CompositionLocalProvider(
                    androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
                        .provides(this@MainActivity)
                ) {
                    // 根容器必须有背景：之前只有 fillMaxSize，没有背景时窗口默认底色
                    // 是纯黑，任何没有自绘背景的页面（设置、下载、扩展页…）都会整片发黑。
                    // 这里只铺 Miuix 官方背景色，不加任何自造的光斑/渐变 ——
                    // 之前铺品牌色光斑会让底色透进每一页，观感上就是"哪儿都有它"。
                    // 官方 miuix-glass 的 backdrop：挂在根容器上，供所有玻璃面板取用。
                    val glassBackdrop = rememberGlassBackdrop()
                    CompositionLocalProvider(LocalGlassBackdrop provides glassBackdrop) {
                    Box(Modifier.fillMaxSize().background(MiuixTheme.colorScheme.background).layerBackdrop(glassBackdrop)) {
                        Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        val dir = navDir
                        // 明确的横向滑入 + 轻微视差滑出；不用缩放，避免叠加动画造成的抖动
                        (fadeIn(tween(300, delayMillis = 50)) +
                            slideInHorizontally(tween(340, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { w -> dir * w })
                            .togetherWith(
                                fadeOut(tween(200)) +
                                    slideOutHorizontally(tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { w -> -dir * w / 4 }
                            )
                    },
                    label = "screenSwitch"
                ) { scr ->
                // 子页面（设置/书签/历史）系统返回键 → 带动画回主页
                if (scr == "settings" || scr == "bookmarks" || scr == "history" || scr == "downloads") {
                    BackHandler { navDir = -1; screen = "browser" }
                }
                when (scr) {
                    "splash" -> SplashScreen {
                        screen = if (Settings.firstRunDone) "browser" else "onboarding"
                    }
                    "onboarding" -> OnboardingScreen {
                        Settings.firstRunDone = true
                        navDir = 1
                        screen = "browser"
                    }
                    "settings" -> SettingsScreen(
                        vm = vm,
                        onBack = { navDir = -1; screen = "browser" },
                        // 从设置里叫起 Agent：关掉设置页、回到浏览器并打开 AI 面板
                        onAskAi = { navDir = -1; screen = "browser"; aiTab = 2; aiPrefill = null; aiOpen = true }
                    )
                    "bookmarks" -> BookmarksScreen(
                        onBack = { navDir = -1; screen = "browser" },
                        onOpen = { url -> vm.openUrl(this@MainActivity, url); navDir = -1; screen = "browser" }
                    )
                    "history" -> HistoryScreen(
                        onBack = { navDir = -1; screen = "browser" },
                        onOpen = { url -> vm.openUrl(this@MainActivity, url); navDir = -1; screen = "browser" }
                    )
                    "downloads" -> DownloadsScreen(
                        onBack = { navDir = -1; screen = "browser" },
                        onOpenFile = { viewerTarget = it }
                    )
                    else -> {
                        // 主浏览器页：直接铺满，不再套 Material3 Scaffold（其 padding 原本就被丢弃）
                        BrowserScreen(
                            vm = vm,
                            onOpenSettings = { navDir = 1; screen = "settings" },
                            onOpenBookmarks = { navDir = 1; screen = "bookmarks" },
                            onOpenHistory = { navDir = 1; screen = "history" },
                            onOpenAi = { aiTab = 0; aiPrefill = null; aiOpen = true },
                            onOpenDownloads = { navDir = 1; screen = "downloads" },
                            onAskAi = { q -> aiTab = 2; aiPrefill = q; aiOpen = true },
                            onScan = { scanOpen = true },
                        )
                        if (aiOpen) {
                            AiSheet(
                                vm = vm,
                                initialTab = aiTab,
                                prefill = aiPrefill,
                                onDismiss = { aiOpen = false; aiPrefill = null },
                                onOpenSettings = { aiOpen = false; navDir = 1; screen = "settings" }
                            )
                        }
                        // 网页提示（英文页翻译 / 长文总结）：读屏开启时自动改用系统确认框
                        vm.pageCue?.let { cue ->
                            val sr = com.java.myapplication.ui.A11y.screenReaderOn(this@MainActivity)
                            com.java.myapplication.ui.PageCueHost(
                                cue = cue,
                                screenReader = sr,
                                onConfirm = { vm.acceptCue(cue) { aiTab = 0; aiPrefill = null; aiOpen = true } },
                                onMute = { vm.muteCue(cue) },
                                onDismiss = { vm.dismissCue() }
                            )
                        }
                        var lastBackAt by remember { mutableStateOf(0L) }
                        BackHandler {
                            val tab = vm.current
                            when {
                                vm.fullscreenView != null ->
                                    vm.current?.webView?.webChromeClient?.onHideCustomView()
                                // 内置主页没有「上一页」这个概念，直接走退出确认
                                tab == null || tab.isHome -> {
                                    tab?.webView?.clearHistory()
                                    val now = System.currentTimeMillis()
                                    if (now - lastBackAt < 2000) finish()
                                    else {
                                        lastBackAt = now
                                        android.widget.Toast.makeText(
                                            this@MainActivity, "再按一次退出", android.widget.Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                else -> vm.current?.let { backFromPage(vm, it) }
                            }
                        }
                    }
                }
                }
                // 内置查看器：覆盖层呈现，返回后浏览器状态原样保留
                viewerTarget?.let { t ->
                    FileViewerScreen(t) { viewerTarget = null }
                }
                // 扫一扫：相机取景覆盖层（识别成功即跳转或弹结果）
                if (scanOpen) {
                    BackHandler { scanOpen = false }
                    ScanScreen(
                        onHit = { hit ->
                            scanOpen = false
                            handleScan(hit)
                        },
                        onClose = { scanOpen = false }
                    )
                }
                scanPending?.let { hit ->
                    ScanResultDialog(
                        hit = hit,
                        onOpen = {
                            openExternal(this@MainActivity, hit)
                            scanPending = null
                        },
                        onSearch = {
                            vm.openUrl(this@MainActivity, Settings.searchUrl(hit.text))
                            scanPending = null
                        },
                        onDismiss = { scanPending = null }
                    )
                }
                // ---------- Miuix 弹层宿主（必须存在，否则所有 Overlay 弹层都是"点了没反应"） ----------
                // Miuix 的 OverlayDialog / OverlayBottomSheet 只把状态注册进 LocalDialogStates，
                // 真正负责绘制的只有 MiuixPopupHost —— 而它平时是由 Miuix Scaffold 内置提供的。
                // 本项目根节点是裸 Box 而非 Miuix Scaffold，缺了这一层就会出现
                // "menuOpen 明明变成 true，屏幕却什么都没弹出"的现象。
                top.yukonga.miuix.kmp.utils.MiuixPopupUtils.MiuixPopupHost()
                        }
                    }
                    }
                }
            }
        }
    }

    /** 扫码命中：记入历史；网址直接进浏览器，其余走结果弹窗 */
    private fun handleScan(hit: ScanHit) {
        Store.addScan(hit.text, hit.format, hit.kind.name)
        if (hit.kind == ScanKind.URL) {
            vm.openUrl(this, Scan.asUrl(hit.text))
        } else {
            scanPending = hit
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        extractUrl(intent)?.let { vm.addTab(this, it) }
    }

    /** 从 VIEW / SEND Intent 中提取要打开的 URL */
    private fun extractUrl(intent: Intent): String? {
        intent.dataString?.takeIf { it.startsWith("http") }?.let { return it }
        if (intent.action == Intent.ACTION_SEND) {
            val text = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return null
            // 分享文本中可能夹杂描述，提取第一个 http(s) 链接
            val m = Regex("https?://\\S+").find(text) ?: return null
            return m.value
        }
        return null
    }

    override fun onPause() {
        super.onPause()
        Store.saveSession(vm.tabs.map { it.url })
    }

    override fun onDestroy() {
        if (isFinishing) {
            vm.tabs.forEach { tab ->
                tab.webView?.let { w ->
                    (w.parent as? ViewGroup)?.removeView(w)
                    w.destroy()
                }
            }
        }
        super.onDestroy()
    }
}

/**
 * 浏览页的系统返回键：
 * 站内还有历史就后退，否则回内置主页（主页是应用自己的界面，不是网页）。
 */
private fun backFromPage(vm: BrowserViewModel, tab: Tab) {
    if (tab.webView?.canGoBack() == true) tab.webView?.goBack() else vm.goHome(tab)
}