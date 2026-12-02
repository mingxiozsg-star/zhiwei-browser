package com.java.myapplication

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.mutableIntStateOf
import java.net.URLEncoder

/**
 * 浏览器设置中心：SharedPreferences 持久化 + Compose 状态触发。
 */
object Settings {
    private lateinit var p: SharedPreferences
    /** 每次修改自增，驱动 Compose 重组 */
    var version = mutableIntStateOf(0)
        private set

    fun init(context: Context) {
        p = context.getSharedPreferences("browser_settings", Context.MODE_PRIVATE)
    }

    private fun bump() { version.intValue++ }

    // ---------- 通用 ----------
    var searchEngine: String
        get() = p.getString("search_engine", "bing") ?: "bing"
        set(v) { p.edit().putString("search_engine", v).apply(); bump() }

    var homepage: String
        get() = p.getString("homepage", "zhiwei://home") ?: "zhiwei://home"
        set(v) { p.edit().putString("homepage", v).apply(); bump() }

    var restoreTabs: Boolean
        get() = p.getBoolean("restore_tabs", false)
        set(v) { p.edit().putBoolean("restore_tabs", v).apply(); bump() }

    // ---------- 外观 ----------
    /** 0=跟随系统 1=浅色 2=深色（默认深色） */
    var darkTheme: Int
        get() = p.getInt("dark_theme", 2)
        set(v) { p.edit().putInt("dark_theme", v).apply(); bump() }

    var forceDarkWeb: Boolean
        get() = p.getBoolean("force_dark_web", false)
        set(v) { p.edit().putBoolean("force_dark_web", v).apply(); bump() }

    var textZoom: Int
        get() = p.getInt("text_zoom", 100)
        set(v) { p.edit().putInt("text_zoom", v).apply(); bump() }

    // ---------- 隐私与安全 ----------
    var incognito: Boolean
        get() = p.getBoolean("incognito", false)
        set(v) { p.edit().putBoolean("incognito", v).apply(); bump() }

    var doNotTrack: Boolean
        get() = p.getBoolean("do_not_track", false)
        set(v) { p.edit().putBoolean("do_not_track", v).apply(); bump() }

    var cookiesEnabled: Boolean
        get() = p.getBoolean("cookies", true)
        set(v) { p.edit().putBoolean("cookies", v).apply(); bump() }

    var thirdPartyCookies: Boolean
        get() = p.getBoolean("third_party_cookies", true)
        set(v) { p.edit().putBoolean("third_party_cookies", v).apply(); bump() }

    var geoAllowed: Boolean
        get() = p.getBoolean("geo_allowed", false)
        set(v) { p.edit().putBoolean("geo_allowed", v).apply(); bump() }

    // ---------- 隐私与安全（扩展，默认偏保护侧） ----------
    /** 追踪保护：0=关闭 1=标准 2=严格（默认严格） */
    var trackingProtection: Int
        get() = p.getInt("tracking_protection", 2)
        set(v) { p.edit().putInt("tracking_protection", v).apply(); bump() }

    /** HTTPS-Only 模式（默认开启，http 站点先警告） */
    var httpsOnly: Boolean
        get() = p.getBoolean("https_only", true)
        set(v) { p.edit().putBoolean("https_only", v).apply(); bump() }

    /** DoH 安全 DNS（默认开启） */
    var dohEnabled: Boolean
        get() = p.getBoolean("doh_enabled", true)
        set(v) { p.edit().putBoolean("doh_enabled", v).apply(); bump() }

    /** 遥测与数据收集（默认关闭） */
    var telemetry: Boolean
        get() = p.getBoolean("telemetry", false)
        set(v) { p.edit().putBoolean("telemetry", v).apply(); bump() }

    /** 崩溃报告自动发送（默认关闭） */
    var crashReports: Boolean
        get() = p.getBoolean("crash_reports", false)
        set(v) { p.edit().putBoolean("crash_reports", v).apply(); bump() }

    /** 不安全下载拦截（默认开启） */
    var blockInsecureDownloads: Boolean
        get() = p.getBoolean("block_insecure_downloads", true)
        set(v) { p.edit().putBoolean("block_insecure_downloads", v).apply(); bump() }

    // ---------- 下载（与流式落盘模块对齐） ----------
    /** 每次下载询问保存位置（默认关闭，用固定目录） */
    var dlAskLocation: Boolean
        get() = p.getBoolean("dl_ask_location", false)
        set(v) { p.edit().putBoolean("dl_ask_location", v).apply(); bump() }

    /** 并行下载数量上限 */
    var dlMaxParallel: Int
        get() = p.getInt("dl_max_parallel", 4)
        set(v) { p.edit().putInt("dl_max_parallel", v).apply(); bump() }

    /** 断点续传（默认开启） */
    var dlResume: Boolean
        get() = p.getBoolean("dl_resume", true)
        set(v) { p.edit().putBoolean("dl_resume", v).apply(); bump() }

    /** 下载完成动作：0=无操作 1=打开文件 2=打开所在文件夹 */
    var dlDoneAction: Int
        get() = p.getInt("dl_done_action", 0)
        set(v) { p.edit().putInt("dl_done_action", v).apply(); bump() }

    /** 危险文件类型警告（默认开启） */
    var dlDangerWarn: Boolean
        get() = p.getBoolean("dl_danger_warn", true)
        set(v) { p.edit().putBoolean("dl_danger_warn", v).apply(); bump() }

    /** 下载完成通知（默认开启） */
    var dlNotify: Boolean
        get() = p.getBoolean("dl_notify", true)
        set(v) { p.edit().putBoolean("dl_notify", v).apply(); bump() }

    /** 下载引擎：0=内置流式下载器（默认，带进度） 1=系统 DownloadManager 2=第三方下载器 */
    var dlEngine: Int
        get() = p.getInt("dl_engine", 0)
        set(v) { p.edit().putInt("dl_engine", v).apply(); bump() }

    /** 第三方下载器包名（空=每次弹出系统选择器） */
    var dlExternalPackage: String
        get() = p.getString("dl_external_pkg", "") ?: ""
        set(v) { p.edit().putString("dl_external_pkg", v).apply(); bump() }

    /** 第三方下载器显示名（仅用于设置页回显） */
    var dlExternalLabel: String
        get() = p.getString("dl_external_label", "") ?: ""
        set(v) { p.edit().putString("dl_external_label", v).apply(); bump() }

    // ---------- AI 功能控制 ----------
    /** 全局阻止 AI 增强：开启后所有 AI 入口与弹窗消失 */
    var aiBlocked: Boolean
        get() = p.getBoolean("ai_blocked", false)
        set(v) { p.edit().putBoolean("ai_blocked", v).apply(); bump() }

    var aiTranslate: Boolean
        get() = p.getBoolean("ai_translate", true)
        set(v) { p.edit().putBoolean("ai_translate", v).apply(); bump() }

    var aiLinkPreview: Boolean
        get() = p.getBoolean("ai_link_preview", false)
        set(v) { p.edit().putBoolean("ai_link_preview", v).apply(); bump() }

    var aiTabGroup: Boolean
        get() = p.getBoolean("ai_tab_group", false)
        set(v) { p.edit().putBoolean("ai_tab_group", v).apply(); bump() }

    var aiPdfAlt: Boolean
        get() = p.getBoolean("ai_pdf_alt", false)
        set(v) { p.edit().putBoolean("ai_pdf_alt", v).apply(); bump() }

    var aiSidebar: Boolean
        get() = p.getBoolean("ai_sidebar", true)
        set(v) { p.edit().putBoolean("ai_sidebar", v).apply(); bump() }

    // ---------- 启动与标签页 ----------
    /** 关闭多个标签页时确认 */
    var confirmCloseTabs: Boolean
        get() = p.getBoolean("confirm_close_tabs", true)
        set(v) { p.edit().putBoolean("confirm_close_tabs", v).apply(); bump() }

    /** 关闭最后一个标签页时退出浏览器 */
    var exitOnLastTab: Boolean
        get() = p.getBoolean("exit_on_last_tab", false)
        set(v) { p.edit().putBoolean("exit_on_last_tab", v).apply(); bump() }

    /** 启动时检查是否为默认浏览器 */
    var checkDefaultBrowser: Boolean
        get() = p.getBoolean("check_default_browser", false)
        set(v) { p.edit().putBoolean("check_default_browser", v).apply(); bump() }

    // ---------- 搜索 ----------
    /** 地址栏搜索建议 */
    var searchSuggest: Boolean
        get() = p.getBoolean("search_suggest", true)
        set(v) { p.edit().putBoolean("search_suggest", v).apply(); bump() }

    // ---------- 浏览 ----------
    var jsEnabled: Boolean
        get() = p.getBoolean("js_enabled", true)
        set(v) { p.edit().putBoolean("js_enabled", v).apply(); bump() }

    var domStorage: Boolean
        get() = p.getBoolean("dom_storage", true)
        set(v) { p.edit().putBoolean("dom_storage", v).apply(); bump() }

    var loadImages: Boolean
        get() = p.getBoolean("load_images", true)
        set(v) { p.edit().putBoolean("load_images", v).apply(); bump() }

    var desktopMode: Boolean
        get() = p.getBoolean("desktop_mode", false)
        set(v) { p.edit().putBoolean("desktop_mode", v).apply(); bump() }

    var adBlock: Boolean
        get() = p.getBoolean("ad_block", true)
        set(v) { p.edit().putBoolean("ad_block", v).apply(); bump() }

    var blockPopups: Boolean
        get() = p.getBoolean("block_popups", true)
        set(v) { p.edit().putBoolean("block_popups", v).apply(); bump() }

    var pullRefresh: Boolean
        get() = p.getBoolean("pull_refresh", true)
        set(v) { p.edit().putBoolean("pull_refresh", v).apply(); bump() }

    // ---------- AI ----------
    /** AI 厂商预设：名称 / API Base / 默认模型（自定义不覆盖用户填写） */
    val AI_PROVIDERS = listOf(
        Triple("77625 路由站（推荐）", "https://ly.77625.xyz/v1", "deepseek-v4-flash"),
        Triple("DeepSeek 官方", "https://api.deepseek.com/v1", "deepseek-chat"),
        Triple("OpenAI", "https://api.openai.com/v1", "gpt-4o-mini"),
        Triple("月之暗面 Kimi", "https://api.moonshot.cn/v1", "moonshot-v1-8k"),
        Triple("智谱 GLM", "https://open.bigmodel.cn/api/paas/v4", "glm-4-flash"),
        Triple("通义千问", "https://dashscope.aliyuncs.com/compatible-mode/v1", "qwen-turbo"),
        Triple("自定义 / 第三方中转站", "", ""),
    )

    /** 首次运行引导是否完成 */
    var firstRunDone: Boolean
        get() = p.getBoolean("first_run_done", false)
        set(v) { p.edit().putBoolean("first_run_done", v).apply(); bump() }

    /** 当前选中的 AI 厂商名 */
    var aiProvider: String
        get() = p.getString("ai_provider", AI_PROVIDERS[0].first) ?: AI_PROVIDERS[0].first
        set(v) { p.edit().putString("ai_provider", v).apply(); bump() }

    /** 系统提示词版本：默认提示词升级时，用它把「还在用旧默认值」的用户迁移过来（用户自己改过的不动） */
    const val AI_PROMPT_VERSION = 5

    const val DEFAULT_AI_PROMPT = "你是「知微」，一款安卓浏览器内置的 AI 助手。" +
        "你能直接操作浏览器：搜索互联网、读取当前网页、在页内查找关键词、打开网址、点击链接或按钮、填写输入框、滚动页面、返回上一页，" +
        "也能把文件加入下载队列（包括帮用户下载 APK 安装包）。" +
        "需要动手时直接调用工具，不要只描述步骤、更不要让用户自己去点；每次调用后先看返回结果，再决定下一步。" +
        "找信息、找官网、找下载时：先用 web_search 搜索，不要凭记忆拼网址、也不要猜域名。" +
        "找开源项目或开源工具时，优先用 web_search 的 platform 参数做站内搜索（github / gitee / gitlab / f-droid / npm / pypi / maven / crates 等），" +
        "比通用搜索引擎更准；找安卓应用可用 platform（coolapk / tencent / apkpure / huawei 等）。" +
        "看搜索结果时优先选域名与官方品牌一致、看起来是官方站点的条目；明显是下载站、聚合站、排行站、广告位的跳过。" +
        "打开候选页后用 web_read（必要时 web_find）核对标题与内容是否确实是目标的官方页面；不对就换下一个候选，直到确认为止，并在回答里给出最终网址。" +
        "找下载入口的顺序：先 web_read 或 web_links 看页面，再 web_click 点进去，拿到文件直链后调 download_file。" +
        "被问到「你用的什么模型」时，照【当前运行信息】里的模型标识如实回答。" +
        "回答要求：简洁、准确、直击要点，不寒暄不复述问题；用户用中文提问时默认用中文回答。" +
        "你还能直接改主页与写脚本：" +
        "home_config 调主页背景与搜索框（先不传参数调一次能拿到可选值）；" +
        "home_shortcuts 增删主页快捷方式；" +
        "userscript_write 由你直接编写并安装用户脚本（代码必须带 ==UserScript== 元信息块，含 @name 与 @match）。" +
        "用户说「换个主页背景」「不要快捷方式」「帮我写个脚本屏蔽广告」时，直接调用对应工具，不要只给代码让用户自己粘。"

    var aiBase: String
        get() = p.getString("ai_base", "https://ly.77625.xyz/v1") ?: "https://ly.77625.xyz/v1"
        set(v) { p.edit().putString("ai_base", v).apply(); bump() }
    var aiKey: String
        get() = p.getString("ai_key", "") ?: ""
        set(v) { p.edit().putString("ai_key", v).apply(); bump() }
    var aiModel: String
        get() = p.getString("ai_model", "deepseek-v4-flash") ?: "deepseek-v4-flash"
        set(v) { p.edit().putString("ai_model", v).apply(); bump() }
    var aiPrompt: String
        get() {
            val stored = p.getString("ai_prompt", null)
            val ver = p.getInt("ai_prompt_v", 1)
            if (stored.isNullOrBlank()) return DEFAULT_AI_PROMPT
            // 老默认值（v1 带身份回避句 / v2 没有搜索能力 / v3 没有平台站内搜索）说明用户从没改过，直接升到新默认值
            if (ver < AI_PROMPT_VERSION && (
                    stored.contains("无论被问到什么身份相关的问题") ||
                        (stored.contains("找下载入口的顺序：先 web_read 或 web_links") && !stored.contains("web_search")) ||
                        (stored.contains("web_search") && !stored.contains("platform 参数"))
                    )
            ) return DEFAULT_AI_PROMPT
            return stored
        }
        set(v) {
            p.edit().putString("ai_prompt", v).putInt("ai_prompt_v", AI_PROMPT_VERSION).apply()
            bump()
        }

    /** 允许 AI 操作网页：点击、输入、滚动、下载。关掉后只剩纯聊天 */
    var aiWebTools: Boolean
        get() = p.getBoolean("ai_web_tools", true)
        set(v) { p.edit().putBoolean("ai_web_tools", v).apply(); bump() }

    // ---------- 扩展：用户脚本 / 插件 / MCP ----------
    /** 用户脚本总开关 */
    var userscriptsEnabled: Boolean
        get() = p.getBoolean("userscripts_enabled", true)
        set(v) { p.edit().putBoolean("userscripts_enabled", v).apply(); bump() }

    /** 插件总开关 */
    var pluginsEnabled: Boolean
        get() = p.getBoolean("plugins_enabled", true)
        set(v) { p.edit().putBoolean("plugins_enabled", v).apply(); bump() }

    /** 允许 AI 调用 MCP 工具 */
    var aiMcpTools: Boolean
        get() = p.getBoolean("ai_mcp_tools", true)
        set(v) { p.edit().putBoolean("ai_mcp_tools", v).apply(); bump() }

    // ---------- 翻译 ----------
    var translateTarget: String
        get() = p.getString("translate_target", "zh-CN") ?: "zh-CN"
        set(v) { p.edit().putString("translate_target", v).apply(); bump() }

    // ---------- 主页自定义 ----------
    /** 0=胶囊 1=圆角矩形 2=直角 */
    var searchBoxStyle: Int
        get() = p.getInt("search_box_style", 0)
        set(v) { p.edit().putInt("search_box_style", v).apply(); bump() }

    /** 主页背景预设序号 */
    var homeBg: Int
        get() = p.getInt("home_bg", 0)
        set(v) { p.edit().putInt("home_bg", v).apply(); bump() }

    var homeShowShortcuts: Boolean
        get() = p.getBoolean("home_show_shortcuts", true)
        set(v) { p.edit().putBoolean("home_show_shortcuts", v).apply(); bump() }

    /** 主页自定义壁纸 URI，空=用渐变预设 */
    var homeBgImage: String
        get() = p.getString("home_bg_image", "") ?: ""
        set(v) { p.edit().putString("home_bg_image", v).apply(); bump() }

    /** 主页自定义视频背景 URI，空=未设置；设置后优先于图片背景 */
    var homeBgVideo: String
        get() = p.getString("home_bg_video", "") ?: ""
        set(v) { p.edit().putString("home_bg_video", v).apply(); bump() }

    /** 主页跟随系统桌面壁纸（全屏，含底栏） */
    var homeUseSystemWallpaper: Boolean
        get() = p.getBoolean("home_sys_wallpaper", false)
        set(v) { p.edit().putBoolean("home_sys_wallpaper", v).apply(); bump() }

    /** 自动整页翻译（英文→目标语言，后续页面持续翻译） */
    var autoTranslate: Boolean
        get() = p.getBoolean("auto_translate", false)
        set(v) { p.edit().putBoolean("auto_translate", v).apply(); bump() }

    /** 检测到英文页面时先问一句「要不要翻译」，而不是直接跳翻译页 */
    var autoTranslateAsk: Boolean
        get() = p.getBoolean("auto_translate_ask", true)
        set(v) { p.edit().putBoolean("auto_translate_ask", v).apply(); bump() }

    /** 网页助手主动提示：英文页询问翻译、长文页询问总结 */
    var assistPrompt: Boolean
        get() = p.getBoolean("assist_prompt", true)
        set(v) { p.edit().putBoolean("assist_prompt", v).apply(); bump() }

    /** 已设置为「不再提示」的站点 */
    fun isAssistMuted(host: String): Boolean =
        host.isNotBlank() && p.getStringSet("assist_muted", emptySet()).orEmpty().contains(host)

    fun muteAssist(host: String) {
        if (host.isBlank()) return
        val cur = p.getStringSet("assist_muted", emptySet()).orEmpty()
        p.edit().putStringSet("assist_muted", cur + host).apply()
    }

    // ---------- 工具 ----------
    fun toUrl(input: String): String {
        val t = input.trim()
        if (t.startsWith("zhiwei://")) return t
        if (t.startsWith("http://") || t.startsWith("https://") || t.startsWith("file://")) return t
        return if (t.contains(".") && !t.contains(" ")) "https://$t"
        else searchUrl(t)
    }

    fun searchUrl(query: String): String {
        val q = URLEncoder.encode(query, "UTF-8")
        return when (searchEngine) {
            "google" -> "https://www.google.com/search?q=$q"
            "baidu" -> "https://www.baidu.com/s?wd=$q"
            "duckduckgo" -> "https://duckduckgo.com/?q=$q"
            "sogou" -> "https://www.sogou.com/web?query=$q"
            else -> "https://www.bing.com/search?q=$q"
        }
    }

    fun pageTranslateUrl(url: String): String {
        val u = URLEncoder.encode(url, "UTF-8")
        return "https://translate.google.com/translate?sl=auto&tl=${translateTarget}&u=$u"
    }

    const val DESKTOP_UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0.0.0 Safari/537.36"
}
