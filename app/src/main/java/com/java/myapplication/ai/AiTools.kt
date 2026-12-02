package com.java.myapplication.ai

import org.json.JSONArray
import org.json.JSONObject

/**
 * AI 可以调用的浏览器工具（OpenAI tools 格式）。
 * 定义与执行分离：这里只描述「有什么工具」，执行放在 BrowserViewModel.aiTool。
 */
object AiTools {

    const val WEB_READ = "web_read"
    const val WEB_LINKS = "web_links"
    const val WEB_FIND = "web_find"
    const val WEB_SEARCH = "web_search"
    const val WEB_OPEN = "web_open"
    const val WEB_CLICK = "web_click"
    const val WEB_TYPE = "web_type"
    const val WEB_SCROLL = "web_scroll"
    const val WEB_BACK = "web_back"
    const val DOWNLOAD = "download_file"
    const val TABS = "list_tabs"
    /** 网盘 / 付费墙相关 */
    const val NETDISK_RESOLVE = "netdisk_resolve"
    const val PAGE_DIRECT_LINKS = "page_direct_links"
    const val CLEAR_POPUPS = "clear_popups"
    /** 用户脚本 & 插件 & MCP 相关 */
    const val SCRIPT_RUN = "userscript_run"
    /** 主页自定义 */
    const val HOME_CONFIG = "home_config"
    const val HOME_SHORTCUTS = "home_shortcuts"
    /** 由 AI 自己编写并安装用户脚本 */
    const val SCRIPT_WRITE = "userscript_write"

    private fun prop(type: String, desc: String) = JSONObject().put("type", type).put("description", desc)

    private fun fn(name: String, desc: String, props: JSONObject, required: List<String>) = JSONObject()
        .put("type", "function")
        .put(
            "function", JSONObject()
                .put("name", name)
                .put("description", desc)
                .put(
                    "parameters", JSONObject()
                        .put("type", "object")
                        .put("properties", props)
                        .put("required", JSONArray(required))
                )
        )

    /** 全部工具定义；模型每轮最多只能看到这些 */
    fun specs(): JSONArray = JSONArray()
        .put(
            fn(
                WEB_READ, "读取当前网页的标题、网址和正文纯文本。想了解页面上写了什么就先调它。",
                JSONObject(), emptyList()
            )
        )
        .put(
            fn(
                WEB_LINKS, "列出当前网页可点击的链接与按钮（带序号、可见文字、网址）。找下载入口或需要点进去的条目时用它。",
                JSONObject().put("limit", prop("integer", "最多返回条数，默认 40")), emptyList()
            )
        )
        .put(
            fn(
                WEB_SEARCH, "用搜索引擎或指定平台检索互联网，返回若干条结果的标题、网址与摘要。找官网、找资料、找下载时先用它——" +
                    "不要凭记忆猜网址。找开源项目 / 开源工具就用 platform 指定平台（如 github、gitee、f-droid），" +
                    "找安卓应用可用平台（coolapk、tencent、apkpure）。拿到结果后打开候选页核对，确认是官方页面再回答。",
                JSONObject()
                    .put("query", prop("string", "搜索关键词，越具体越好"))
                    .put("platform", prop("string", "可选：站内搜索平台。github / gitee / gitlab / sourceforge / fdroid / " +
                        "npm / pypi / maven / crates / huggingface / coolapk / tencent / wandoujia / huawei / apkpure。" +
                        "留空则用通用搜索引擎"))
                    .put("engine", prop("string", "可选：bing / baidu / sogou / 360 / google / duckduckgo，默认用浏览器的搜索引擎")),
                listOf("query")
            )
        )
        .put(
            fn(
                WEB_FIND, "在当前网页里查找关键词，返回出现位置的上下文片段。用来核对「这一页是不是我要找的那个」。",
                JSONObject()
                    .put("keyword", prop("string", "要查找的关键词"))
                    .put("limit", prop("integer", "最多返回几处，默认 5")),
                listOf("keyword")
            )
        )
        .put(
            fn(
                WEB_OPEN, "在浏览器里打开一个网址。",
                JSONObject()
                    .put("url", prop("string", "完整网址，必须带 http:// 或 https://"))
                    .put("new_tab", prop("boolean", "是否新开标签页，默认 false")),
                listOf("url")
            )
        )
        .put(
            fn(
                WEB_CLICK, "点击网页上的元素。target 可以是元素的可见文字（如「下载」），也可以是 CSS 选择器（以 # . [ 开头），" +
                    "还可以是数字序号（配合 web_links 返回的序号，点第几个）。",
                JSONObject().put("target", prop("string", "元素可见文字 / CSS 选择器 / 序号")),
                listOf("target")
            )
        )
        .put(
            fn(
                WEB_TYPE, "往网页的输入框里填写内容（例如搜索框）。",
                JSONObject()
                    .put("text", prop("string", "要填入的内容"))
                    .put("target", prop("string", "输入框的占位文字 / name / id / CSS 选择器；留空则用页面上第一个可见输入框"))
                    .put("submit", prop("boolean", "填完是否回车提交，默认 false")),
                listOf("text")
            )
        )
        .put(
            fn(
                WEB_SCROLL, "滚动当前网页，用于把下面的内容或按钮带进视野。",
                JSONObject()
                    .put("direction", prop("string", "down 或 up，默认 down"))
                    .put("amount", prop("integer", "滚动像素，留空则滚一屏")),
                emptyList()
            )
        )
        .put(fn(WEB_BACK, "返回上一个页面。", JSONObject(), emptyList()))
        .put(
            fn(
                DOWNLOAD, "把文件加入浏览器下载队列（自动挂上加速线路）。下载 APK 安装包也用这个。url 必须是文件直链。",
                JSONObject()
                    .put("url", prop("string", "文件直链"))
                    .put("name", prop("string", "保存的文件名，可留空")),
                listOf("url")
            )
        )
        .put(fn(TABS, "列出浏览器当前打开的所有标签页。", JSONObject(), emptyList()))
        .put(
            fn(
                NETDISK_RESOLVE,
                "在网盘页面上把「下载 / 保存到网盘」这类入口的真实直链挖出来，绕过 VIP 弹窗与付费墙。" +
                    "它会扫描页内所有链接、data-* 属性、隐藏表单与 JS 变量里的候选地址，" +
                    "并对候选做 HEAD 探测，挑出真正能下载的那一条。用户说「跳过网盘付费窗口 / 直接给我直链」时用它。" +
                    "拿到直链后再调 download_file 下载。",
                JSONObject()
                    .put("keyword", prop("string", "可选：只想找包含该关键词的链接，如 下载 / 原画 / 蓝光"))
                    .put("probe", prop("boolean", "是否对候选地址做 HEAD 探测筛掉死链，默认 true"))
                    .put("limit", prop("integer", "最多返回几条候选，默认 15")),
                emptyList()
            )
        )
        .put(
            fn(
                PAGE_DIRECT_LINKS,
                "列出当前页面上所有「看起来能直接下载文件」的地址（按扩展名 / 响应特征判断），不做探测，" +
                    "返回得比 netdisk_resolve 更快。适合普通下载站找真实文件地址。",
                JSONObject()
                    .put("limit", prop("integer", "最多返回几条，默认 30"))
                    .put("include_blob", prop("boolean", "是否包含 blob: 与 data: 地址，默认 false")),
                emptyList()
            )
        )
        .put(
            fn(
                CLEAR_POPUPS,
                "清掉当前页面遮挡内容的弹窗、遮罩、付费引导、登录墙与悬浮广告（按常见类名与层级特征识别）。" +
                    "用户抱怨「关不掉的充值窗口 / 遮罩层挡住内容」时先用它，再配合 netdisk_resolve 取直链。",
                JSONObject()
                    .put("aggressive", prop("boolean", "激进模式：连固定定位的浮层一起清，默认 false")),
                emptyList()
            )
        )
        .put(
            fn(
                SCRIPT_RUN, "运行当前网页上可用的用户脚本或插件命令（菜单里能看到的那些）。" +
                    "不确定有什么可跑时，先不带参数调一次，会列出当前页面可用的脚本与插件。",
                JSONObject()
                    .put("name", prop("string", "脚本 / 插件名称，或菜单命令名。留空则列出当前页面可用的项")),
                emptyList()
            )
        )
        .put(
            fn(
                HOME_CONFIG,
                "配置浏览器主页外观：背景预设、搜索框形状、是否显示快捷方式。用户说「换个主页背景 / 不要快捷方式」时用它。" +
                    "不传任何参数时返回当前配置与可选值。",
                JSONObject()
                    .put("bg_index", prop("integer", "背景预设索引，0 起；可先不传参数查看列表"))
                    .put("search_style", prop("integer", "搜索框形状：0 胶囊 / 1 圆角 / 2 矩形"))
                    .put("show_shortcuts", prop("boolean", "是否在主页显示快捷方式宫格")),
                emptyList()
            )
        )
        .put(
            fn(
                HOME_SHORTCUTS,
                "管理主页快捷方式（宫格图标）：列出、添加、删除。" +
                    "用户说「把某某网站放到主页」或「删一下这个快捷方式」时用它。",
                JSONObject()
                    .put("action", prop("string", "list / add / remove，默认 list"))
                    .put("name", prop("string", "add 时的名称，remove 时用来匹配名称"))
                    .put("url", prop("string", "add 时的网址")),
                emptyList()
            )
        )
        .put(
            fn(
                SCRIPT_WRITE,
                "由你（AI）直接编写一段用户脚本并安装到浏览器里。用户说「帮我写个脚本屏蔽广告 / 自动展开评论」时用它。" +
                    "代码必须包含 Tampermonkey 格式的 ==UserScript== 元信息块（至少 @name 与 @match）。" +
                    "安装后需要用户刷新页面才生效。",
                JSONObject()
                    .put("code", prop("string", "完整脚本源码，含 ==UserScript== 元信息块"))
                    .put("name", prop("string", "可选：回退名称（元信息里没写 @name 时用）"))
                    .put("run_now", prop("boolean", "是否立即当前页面重载使其生效，默认 false")),
                listOf("code")
            )
        )
        .also { arr -> appendMcpTools(arr) }

    /** 把已连接的 MCP 工具追加进来；没连接就什么也不加 */
    private fun appendMcpTools(arr: JSONArray) {
        val tools = runCatching { com.java.myapplication.mcp.McpStore.allTools() }.getOrDefault(emptyList())
        tools.forEach { t ->
            val desc = (if (t.description.isBlank()) t.name else t.description) +
                (if (t.serverName.isNotBlank()) "（来源：${t.serverName}）" else "")
            arr.put(
                JSONObject().put("type", "function").put(
                    "function", JSONObject()
                        .put("name", t.functionName)
                        .put("description", desc.take(900))
                        .put("parameters", t.inputSchema)
                )
            )
        }
    }

    /** 给界面看的一句话摘要：「AI 正在做什么」 */
    fun summaryOf(name: String, args: JSONObject): String = when (name) {
        WEB_READ -> "读取网页内容"
        WEB_LINKS -> "查看页面链接"
        WEB_FIND -> "页内查找「" + args.optString("keyword").take(20) + "」"
        WEB_SEARCH -> "搜索「" + args.optString("query").take(30) + "」" +
            args.optString("platform").takeIf { it.isNotBlank() }?.let { "（$it）" }.orEmpty()
        WEB_OPEN -> "打开 " + args.optString("url").take(60)
        WEB_CLICK -> "点击「" + args.optString("target").take(24) + "」"
        WEB_TYPE -> "填写「" + args.optString("text").take(20) + "」"
        WEB_SCROLL -> "滚动页面"
        WEB_BACK -> "返回上一页"
        DOWNLOAD -> "下载 " + args.optString("name").ifBlank { args.optString("url") }.take(40)
        TABS -> "查看标签页"
        NETDISK_RESOLVE -> "解析网盘直链"
        PAGE_DIRECT_LINKS -> "列出直链"
        CLEAR_POPUPS -> "清理弹窗遮罩"
        SCRIPT_RUN -> if (args.optString("name").isBlank()) "查看可用脚本" else "运行「" + args.optString("name").take(24) + "」"
        HOME_CONFIG -> "调整主页外观"
        HOME_SHORTCUTS -> when (args.optString("action", "list")) {
            "add" -> "添加快捷方式「" + args.optString("name").take(20) + "」"
            "remove" -> "删除快捷方式「" + args.optString("name").take(20) + "」"
            else -> "查看快捷方式"
        }
        SCRIPT_WRITE -> "编写并安装用户脚本"
        else -> if (name.startsWith("mcp__")) "调用 " + name.removePrefix("mcp__").replace("__", " / ") else name
    }
}
