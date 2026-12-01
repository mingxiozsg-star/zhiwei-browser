package com.java.myapplication.userscript

import android.annotation.SuppressLint
import android.content.Context
import android.webkit.WebView

/**
 * 用户脚本引擎。
 *
 * 时序（关键）：
 * 1. `onPageStarted` → 立刻注入 zw_tampermonkey.js 与 zw_bootstrap.js（此时页面还没解析，属 document-start）
 * 2. 页面里的 bootstrap 在 head 就绪 / DOMContentLoaded / load 三个时机回调 `__zw_host.call('inject')`
 * 3. 宿主按 runAt 过滤脚本，把「shim + 用户代码」注入当前文档
 *
 * 每个 Tab 一个引擎实例，因为注入列表随 URL 变化。
 */
class UserscriptEngine(
    private val context: Context,
    private val url: () -> String
) {
    /** 本页要注入的脚本，按 runAt 分组 */
    @Volatile
    private var grouped: Map<String, List<Userscript>> = emptyMap()

    /** 本页匹配到的全部脚本（供菜单/角标统计） */
    @Volatile
    var matched: List<Userscript> = emptyList()
        private set

    var bridge: ScriptBridge? = null
        private set

    /** 给当前 WebView 挂上 JS 宿主。每个 WebView 只需调用一次。 */
    @SuppressLint("AddJavascriptInterface")
    fun attach(wv: WebView) {
        if (bridge != null) return
        val b = ScriptBridge(
            context = context,
            webView = wv,
            pageUrl = url,
            onUi = { r -> wv.post(r) },
            pendingScripts = { grouped }
        )
        b.attach(wv)
        bridge = b
    }

    /**
     * 导航开始：重新计算匹配脚本，并把生命周期钩子送进页面。
     * 必须在 `onPageStarted` 里调用，越早越好（能赶上 document-start）。
     */
    fun onPageStart(wv: WebView, pageUrl: String) {
        ScriptMenu.clearPage()
        val all = ScriptStore.enabled().filter { ScriptMatcher.appliesTo(it, pageUrl) }
        matched = all
        grouped = all.groupBy { it.runAt }
        if (all.isEmpty()) return
        // 先注入生命周期调度器与 Tampermonkey 伪装，它们会回头向宿主索要真正的脚本
        val boot = Assets.read("userscripts/zw_bootstrap.js")
        val facade = Assets.read("userscripts/zw_tampermonkey.js")
        if (boot.isNotBlank()) runCatching { wv.evaluateJavascript(boot, null) }
        if (facade.isNotBlank()) runCatching { wv.evaluateJavascript(facade, null) }
    }

    /** 页面加载结束：document-idle 由页面自身的 load 事件回调驱动，这里只做收尾 */
    fun onPageFinish(wv: WebView, pageUrl: String) {
        // 若页面 load 事件在 bootstrap 挂载前就已触发（极快的页面），补一次 idle 注入
        val idle = grouped[Userscript.RUN_IDLE].orEmpty()
        if (idle.isEmpty()) return
        val b = bridge ?: return
        runCatching { b.call("inject", org.json.JSONObject().put("runAt", Userscript.RUN_IDLE).toString()) }
    }

    /** 触发某条脚本的菜单命令 */
    fun runMenu(wv: WebView, scriptId: String, name: String) {
        val js = "try{var m=window.__zw_menus&&window.__zw_menus[" + org.json.JSONObject.quote(scriptId) +
            "];if(m&&m[" + org.json.JSONObject.quote(name) + "])m[" + org.json.JSONObject.quote(name) + "]();}catch(e){}"
        runCatching { wv.evaluateJavascript(js, null) }
    }

    companion object {
        /** 注入前的准备：把 assets 读进内存缓存 */
        fun warmUp(context: Context) {
            Assets.init(context)
            Assets.read("userscripts/zw_bootstrap.js")
            Assets.read("userscripts/zw_tampermonkey.js")
            Assets.read("userscripts/zw_gm_shim.js")
        }
    }
}