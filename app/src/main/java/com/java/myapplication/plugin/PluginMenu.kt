package com.java.myapplication.plugin

import androidx.compose.runtime.mutableStateListOf
import android.webkit.WebView

/** 插件菜单命令：pluginId -> 命令名，供浏览器菜单展示与触发 */
object PluginMenu {
    val items = mutableStateListOf<Pair<String, String>>()

    fun add(pluginId: String, name: String) {
        if (pluginId.isBlank() || name.isBlank()) return
        if (items.contains(pluginId to name)) return
        items.add(pluginId to name)
    }

    fun remove(pluginId: String, name: String) {
        items.remove(pluginId to name)
    }

    fun forCurrent(): List<Pair<String, String>> = items.toList()

    fun clearPage() = items.clear()

    /** 触发页面里注册的回调 */
    fun run(wv: WebView, pluginId: String, name: String) {
        val js = "try{var m=window.__zw_pmenus&&window.__zw_pmenus[" + org.json.JSONObject.quote(pluginId) +
            "];if(m&&m[" + org.json.JSONObject.quote(name) + "])m[" + org.json.JSONObject.quote(name) + "]();}catch(e){}"
        runCatching { wv.evaluateJavascript(js, null) }
    }
}