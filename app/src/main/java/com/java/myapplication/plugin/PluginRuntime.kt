package com.java.myapplication.plugin

import android.webkit.WebView
import com.java.myapplication.userscript.ScriptMatcher
import com.java.myapplication.userscript.Userscript
import org.json.JSONArray
import org.json.JSONObject

/**
 * 插件运行时：把插件主脚本包一层 API（window.__zw_plugin），再注入页面。
 *
 * 页面里可用的 API：
 * - zw.setting(key, def)          读设置（同步，值已在注入前内联）
 * - zw.style(css)                 插样式
 * - zw.menu(label, fn)            注册菜单命令（出现在浏览器菜单 → 插件命令）
 * - zw.toast(text)                轻提示
 * - zw.log(text)                  写日志
 * - zw.storage.get/set/remove     插件私有存储
 * - zw.onUrlChange(fn)            SPA 路由变化回调
 * - zw.page                        只读：{ url, title, host }
 */
class PluginRuntime(
    private val webView: WebView,
    private val plugin: Plugin,
    private val settingsJson: JSONObject
) {
    /** 组装插件包装脚本 */
    private fun wrap(): String {
        val pid = JSONObject.quote(plugin.id)
        val pname = JSONObject.quote(plugin.name)
        val settings = settingsJson.toString()
        val api = """
(function(){
  if (window.__zw_plugins && window.__zw_plugins[$pid]) return;
  window.__zw_plugins = window.__zw_plugins || {};
  window.__zw_plugins[$pid] = true;
  window.__zw_pmenus = window.__zw_pmenus || {};
  var menus = window.__zw_pmenus[$pid] = window.__zw_pmenus[$pid] || {};
  var host = window.__zw_host;
  var PID = $pid;
  var PNAME = $pname;
  var CFG = $settings;
  function callHost(a, o){ try{ return host && host.call ? host.call(a, JSON.stringify(o||{})) : ''; }catch(e){ return ''; } }
  function head(){ return document.head || document.documentElement; }
  var zw = {
    id: PID,
    name: PNAME,
    setting: function(k, d){ return Object.prototype.hasOwnProperty.call(CFG, k) ? CFG[k] : d; },
    style: function(css){
      if (!css) return null;
      var s = document.createElement('style');
      s.type = 'text/css'; s.textContent = css;
      (head() || document.documentElement).appendChild(s);
      return s;
    },
    menu: function(label, fn){
      if (!label || typeof fn !== 'function') return label;
      menus[label] = fn;
      callHost('pluginMenuAdd', { pluginId: PID, name: String(label) });
      return label;
    },
    toast: function(t){ callHost('pluginToast', { pluginId: PID, text: String(t == null ? '' : t) }); },
    log: function(){
      var parts = Array.prototype.slice.call(arguments).map(function(x){
        try { return typeof x === 'object' ? JSON.stringify(x) : String(x); } catch(e){ return String(x); }
      });
      callHost('log', { scriptId: PID, message: '[plugin] ' + parts.join(' ') });
    },
    storage: {
      get: function(k, d){
        try { var r = callHost('getValue', { scriptId: PID, name: String(k), defaultValue: d }); var p = JSON.parse(r); return (p && p.value !== undefined && p.value !== null) ? p.value : d; }
        catch(e){ return d; }
      },
      set: function(k, v){ callHost('setValue', { scriptId: PID, name: String(k), value: v }); },
      remove: function(k){ callHost('deleteValue', { scriptId: PID, name: String(k) }); }
    },
    onUrlChange: function(fn){
      if (typeof fn !== 'function') return;
      var last = location.href;
      setInterval(function(){
        if (location.href !== last) { last = location.href; try { fn(location.href); } catch(e){} }
      }, 700);
    }
  };
  Object.defineProperty(zw, 'page', {
    get: function(){ return { url: location.href, title: document.title, host: location.host }; }
  });
  window.__zw_plugin = zw;
  try {
""".trimIndent()

        val tail = """
  } catch (e) { try { console.error('[ZWPlugin] $pname', e); } catch (x) {} }
})();
""".trimIndent()

        return api + "\n" + plugin.code + "\n" + tail
    }

    fun inject() {
        val js = wrap()
        webView.post { runCatching { webView.evaluateJavascript(js, null) } }
    }

    companion object {
        /** 插件清单用的 matches 转成 Userscript 匹配器可吃的结构 */
        fun matchesPage(plugin: Plugin, url: String): Boolean {
            if (!plugin.enabled) return false
            if (!url.startsWith("http://") && !url.startsWith("https://")) return false
            val probe = Userscript(
                id = plugin.id,
                name = plugin.name,
                matches = plugin.manifest.matches,
                includes = emptyList(),
                excludes = emptyList()
            )
            return ScriptMatcher.appliesTo(probe.copy(enabled = true), url)
        }

        /** 注入当前页所有匹配插件 */
        fun injectAll(wv: WebView, pageUrl: String) {
            if (!com.java.myapplication.Settings.pluginsEnabled) return
            if (!urlOk(pageUrl)) return
            PluginMenu.clearPage()
            PluginStore.enabled().forEach { p ->
                if (!matchesPage(p, pageUrl)) return@forEach
                val settings = PluginStore.settingValues(p.id)
                // 未显式设置过的项用清单里的 default 填充
                p.manifest.settings.forEach { s ->
                    if (!settings.has(s.key) && s.default != null) settings.put(s.key, s.default)
                }
                PluginRuntime(wv, p, settings).inject()
            }
        }

        private fun urlOk(url: String) = url.startsWith("http://") || url.startsWith("https://")

        /** 触发插件菜单命令 */
        fun runMenu(wv: WebView, pluginId: String, name: String) {
            PluginMenu.run(wv, pluginId, name)
        }
    }
}