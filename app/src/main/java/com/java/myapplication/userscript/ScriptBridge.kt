package com.java.myapplication.userscript

import android.annotation.SuppressLint
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.widget.Toast
import com.java.myapplication.plugin.PluginMenu
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicInteger

/**
 * 注入到网页的 JS 宿主对象（window.__zw_host）。
 *
 * 所有 GM_* 调用都走 [call]：页面传 action + JSON 参数，这里返回 JSON 文本。
 * 返回结构统一是 `{"value": ...}`，与 zw_gm_shim.js 的 _val() 约定一致。
 *
 * 注意：@JavascriptInterface 方法运行在 WebView 的 JavaBridge 线程，不能直接碰 UI，
 * 需要 UI 的操作都通过 [onUi] 回调交给外部 post 到主线程。
 */
class ScriptBridge(
    private val context: Context,
    private val webView: WebView?,
    /** 当前页面 URL，用于 isInstalled 与日志归属 */
    private val pageUrl: () -> String,
    /** 需要主线程执行的动作（在页面里点菜单、开新标签、下载、通知、Toast） */
    private val onUi: (Runnable) -> Unit,
    /** 当前页面待注入脚本（按 runAt 分组），由引擎填充 */
    private val pendingScripts: () -> Map<String, List<Userscript>>
) {
    companion object {
        const val NAME = "__zw_host"

        /** 每个页面实例的 XHR 请求表：id -> 连接 */
        private val requests = ConcurrentHashMap<String, HttpURLConnection>()
        private val reqSeq = AtomicInteger(0)
        private val pool = Executors.newFixedThreadPool(4)

        fun nextReqId(): String = "zwreq" + reqSeq.incrementAndGet()
    }

    private fun ok(v: Any?): String = JSONObject().put("value", v ?: JSONObject.NULL).toString()
    private fun empty(): String = ""

    private fun parse(text: String?): JSONObject =
        runCatching { JSONObject(text ?: "{}") }.getOrDefault(JSONObject())

    /** 统一的动作入口 */
    @JavascriptInterface
    fun call(action: String?, argsJson: String?): String {
        if (action.isNullOrBlank()) return empty()
        val a = parse(argsJson)
        val sid = a.optString("scriptId")
        return try {
            when (action) {
                // ---- 注入调度 ----
                "inject" -> {
                    val phase = a.optString("runAt").ifBlank { Userscript.RUN_END }
                    val list = pendingScripts()[phase].orEmpty()
                    val wv = webView ?: return ok(false)
                    // @require 依赖先补齐（有依赖才走线程池，否则直接在主线程序列里注入）
                    val needFetch = list.any { s -> s.requires.any { RequiresCache.cached(it) == null } }
                    if (!needFetch) {
                        onUi(Runnable { list.forEach { injectScript(wv, it) } })
                    } else {
                        pool.execute {
                            list.forEach { s ->
                                s.requires.forEach { u ->
                                    if (RequiresCache.cached(u) == null && RequiresCache.fetch(u) == null) {
                                        ScriptLog.add(s.id, "@require 下载失败：$u")
                                    }
                                }
                            }
                            onUi(Runnable { list.forEach { injectScript(wv, it) } })
                        }
                    }
                    ok(list.size)
                }
                "isInstalled" -> {
                    val n = a.optString("name")
                    val ns = a.optString("namespace")
                    ok(ScriptStore.byName(n, ns) != null)
                }
                // ---- 存储 ----
                "setValue" -> {
                    val key = a.optString("name")
                    val old = ScriptStore.getValue(sid, key, null)
                    val nv = a.opt("value")
                    ScriptStore.setValue(sid, key, nv)
                    // 把变更回灌给页面里的 GM_addValueChangeListener（remote=false）
                    notifyValueChange(sid, key, old, nv)
                    empty()
                }
                "getValue" -> ok(
                    ScriptStore.getValue(sid, a.optString("name"), a.opt("defaultValue"))
                )
                "deleteValue" -> {
                    ScriptStore.deleteValue(sid, a.optString("name"))
                    empty()
                }
                "listValues" -> {
                    val arr = JSONArray()
                    ScriptStore.listValues(sid).forEach { arr.put(it) }
                    arr.toString()
                }
                // ---- 菜单 ----
                "menuAdd" -> {
                    ScriptMenu.add(sid, a.optString("name"))
                    empty()
                }
                "menuRemove" -> {
                    ScriptMenu.remove(sid, a.optString("name"))
                    empty()
                }
                // ---- 插件 ----
                "pluginMenuAdd" -> {
                    val pid = a.optString("pluginId")
                    PluginMenu.add(pid, a.optString("name"))
                    empty()
                }
                "pluginMenuRemove" -> {
                    PluginMenu.remove(a.optString("pluginId"), a.optString("name"))
                    empty()
                }
                "pluginToast" -> {
                    val text = a.optString("text")
                    onUi(Runnable { Toast.makeText(context, text, Toast.LENGTH_SHORT).show() })
                    empty()
                }
                // ---- 系统 ----
                "log" -> {
                    ScriptLog.add(sid, a.optString("message"))
                    empty()
                }
                "setClipboard" -> {
                    val text = a.optString("data")
                    onUi(Runnable {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cm.setPrimaryClip(ClipData.newPlainText("userscript", text))
                    })
                    empty()
                }
                "notification" -> {
                    val title = a.optString("title")
                    val text = a.optString("text")
                    onUi(Runnable { ScriptNotify.show(context, title, text) })
                    empty()
                }
                "openInTab" -> {
                    val url = a.optString("url")
                    val active = a.optBoolean("active", true)
                    onUi(Runnable { ScriptCallback.onOpenTab?.invoke(url, active) })
                    empty()
                }
                "download" -> {
                    val url = a.optString("url")
                    val name = a.optString("name")
                    onUi(Runnable { ScriptCallback.onDownload?.invoke(url, name) })
                    empty()
                }
                "addStyle", "addElement" -> empty() // 由 shim 在页面内直接完成
                "getResourceText" -> {
                    val n = a.optString("resource")
                    ok(resourceText(n))
                }
                "getResourceURL" -> {
                    val n = a.optString("resource")
                    ok(resource(n))
                }
                // ---- 网络 ----
                "xmlhttpRequest" -> {
                    startRequest(a)
                    empty()
                }
                "abortRequest" -> {
                    requests.remove(a.optString("id"))?.disconnect()
                    empty()
                }
                else -> empty()
            }
        } catch (e: Exception) {
            runCatching { ScriptLog.add(sid, "host error: ${e.message}") }
            empty()
        }
    }

    /**
     * 找到声明了该 @resource 的脚本，返回资源地址。
     * 优先当前页匹配到的脚本，避免不同脚本同名资源互串。
     */
    private fun resource(name: String): String? {
        if (name.isBlank()) return null
        val candidates = pendingScripts().values.flatten().ifEmpty { ScriptStore.all() }
        val loc = candidates.firstNotNullOfOrNull { it.resources[name] }
            ?: ScriptStore.all().firstNotNullOfOrNull { it.resources[name] }
        return loc
    }

    /** GM_getResourceText：http(s) 资源下载为文本，data: 直接解码 */
    private fun resourceText(name: String): String? {
        val loc = resource(name) ?: return null
        return try {
            if (loc.startsWith("data:")) {
                val comma = loc.indexOf(',')
                if (comma < 0) return null
                val meta = loc.substring(5, comma)
                val payload = loc.substring(comma + 1)
                if (meta.contains("base64")) {
                    String(Base64.decode(payload, Base64.DEFAULT), Charsets.UTF_8)
                } else {
                    java.net.URLDecoder.decode(payload, "UTF-8")
                }
            } else {
                val c = (URL(loc).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 10000
                    readTimeout = 15000
                }
                try {
                    c.inputStream.use { it.readBytes().toString(Charsets.UTF_8) }
                } finally {
                    runCatching { c.disconnect() }
                }
            }
        } catch (e: Exception) {
            runCatching { ScriptLog.add("", "getResourceText 失败（$name）：${e.message}") }
            null
        }
    }

    /** 把 GM 值变更推回页面里的 __zw_vc[scriptId] 回调 */
    private fun notifyValueChange(sid: String, key: String, oldV: Any?, newV: Any?) {
        if (sid.isBlank()) return
        val wv = webView ?: return
        val js = "try{var f=window.__zw_vc&&window.__zw_vc[" + jsStr(sid) + "];f&&f(" +
            jsStr(key) + "," + jsonLiteral(oldV) + "," + jsonLiteral(newV) + ",false);}catch(e){}"
        onUi(Runnable { runCatching { wv.evaluateJavascript(js, null) } })
    }

    /** Kotlin 值 -> JS 字面量（Android 的 org.json 没有公开 valueToString） */
    private fun jsonLiteral(v: Any?): String = when (v) {
        null -> "null"
        is String -> JSONObject.quote(v)
        is Boolean, is Int, is Long, is Double, is Float -> v.toString()
        is Number -> v.toString()
        else -> runCatching { JSONObject.wrap(v)?.toString() ?: "null" }.getOrDefault("null")
    }

    /** 组装最终注入代码：GM shim + 用户脚本 */
    private fun injectScript(wv: WebView, script: Userscript) {
        val grants = JSONArray().also { arr -> script.grants.forEach { arr.put(it) } }
        val meta = JSONObject()
            .put("script", script.infoJson())
            .put("scriptMetaStr", "")
            .put("scriptHandler", "知微浏览器")
            .put("version", "1.9.0")
            .put("injectInto", "page")
            .put("platform", "Android")

        val shim = Assets.read("userscripts/zw_gm_shim.js")
            .replace("__ZW_SCRIPT_ID__", jsStr(script.id))
            .replace("__ZW_SCRIPT_NAME__", jsStr(script.name))
            .replace("__ZW_GRANTS__", grants.toString())
            .replace("__ZW_META__", meta.toString())

        val wrapped = buildString {
            append(shim)
            append("\n")
            // @require：先执行依赖（Tampermonkey 语义也是依赖先于主脚本）
            script.requires.forEach { u ->
                val dep = RequiresCache.cached(u)
                if (dep.isNullOrBlank()) return@forEach
                append(";(function(){\n")
                append("try{\n")
                append(dep)
                append("\n}catch(e){try{console.error('[ZWRequire] ")
                    .append(u.replace("'", ""))
                    .append("', e);}catch(_){}}\n")
                append("})();\n")
            }
            append(";(function(){\n")
            append("try{\n")
            append(script.code)
            append("\n}catch(e){try{console.error('[ZWUserscript] "+script.name.replace("'", "")+"', e);}catch(_){}}\n")
            append("})();\n")
        }
        wv.post { runCatching { wv.evaluateJavascript(wrapped, null) } }
    }

    /** Kotlin 字符串 -> JS 字符串字面量 */
    private fun jsStr(s: String): String = JSONObject.quote(s)

    // ---------------- 网络 ----------------

    private fun startRequest(a: JSONObject) {
        val id = a.optString("id")
        if (id.isBlank()) return
        val url = a.optString("url")
        val method = a.optString("method", "GET").ifBlank { "GET" }.uppercase()
        val headers = a.optJSONObject("headers")
        val body = a.optString("data").takeIf { a.has("data") && !a.isNull("data") }
        val timeout = a.optInt("timeout", 15000).coerceIn(1000, 120000)
        val binary = a.optString("responseType") in listOf("blob", "arraybuffer", "stream")

        pool.execute {
            var opened: HttpURLConnection? = null
            try {
                dispatch(id, "onloadstart", JSONObject().put("readyState", 1).put("status", 0))
                val c = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = method
                    connectTimeout = timeout
                    readTimeout = timeout
                    instanceFollowRedirects = true
                    headers?.keys()?.forEach { k ->
                        runCatching { setRequestProperty(k, headers.optString(k)) }
                    }
                    setRequestProperty("User-Agent", a.optString("userAgent").ifBlank {
                        "Mozilla/5.0 (Linux; Android 13) AppleWebKit/537.36 Chrome/124.0.0.0 Safari/537.36"
                    })
                    if (body != null && method != "GET" && method != "HEAD") {
                        doOutput = true
                        outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                    }
                }
                opened = c
                requests[id] = c
                val code = c.responseCode
                dispatch(id, "onreadystatechange", JSONObject().put("readyState", 2).put("status", code))

                val stream = if (code in 200..299) c.inputStream else c.errorStream
                val bytes = stream?.use { input ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (true) {
                        val n = input.read(buf)
                        if (n <= 0) break
                        out.write(buf, 0, n)
                        total += n
                        if (total > 8 * 1024 * 1024) break
                        dispatch(
                            id, "onprogress",
                            JSONObject().put("readyState", 3).put("loaded", total).put("total", c.contentLengthLong)
                        )
                    }
                    out.toByteArray()
                } ?: ByteArray(0)

                val headerObj = JSONObject()
                c.headerFields.orEmpty().forEach { (k, v) ->
                    if (k != null && v != null && v.isNotEmpty()) headerObj.put(k, v.joinToString(", "))
                }
                val result = JSONObject()
                    .put("readyState", 4)
                    .put("status", code)
                    .put("statusText", c.responseMessage ?: "")
                    .put("finalUrl", c.url?.toString() ?: url)
                    .put("responseHeaders", headerObj.keys().asSequence().joinToString("\r\n") { "$it: ${headerObj.optString(it)}" })
                    .put("responseType", a.optString("responseType").ifBlank { "text" })
                if (binary) {
                    val mime = c.contentType?.substringBefore(';') ?: "application/octet-stream"
                    result.put("responseDataUrl", "data:$mime;base64," + Base64.encodeToString(bytes, Base64.NO_WRAP))
                    result.put("responseText", "")
                } else {
                    result.put("responseText", String(bytes, Charsets.UTF_8))
                }
                dispatch(id, "onload", result)
            } catch (e: Exception) {
                dispatch(
                    id, "onerror",
                    JSONObject().put("readyState", 4).put("status", 0).put("error", e.message ?: "network error")
                )
            } finally {
                requests.remove(id)
                runCatching { opened?.disconnect() }
            }
        }
    }

    /** 回调页面里的 __zw_dispatch_http_cb(callbackName, payload, last) */
    private fun dispatch(reqId: String, callback: String, payload: JSONObject) {
        val wv = webView ?: return
        val key = reqId + "_" + callback
        val last = callback == "onload" || callback == "onerror" || callback == "onabort" || callback == "ontimeout"
        val js = "try{if(window.__zw_dispatch_http_cb){window.__zw_dispatch_http_cb(" +
            JSONObject.quote(key) + "," + payload.toString() + "," + last + ");}}catch(e){}"
        wv.post { runCatching { wv.evaluateJavascript(js, null) } }
    }

    // ---------------- 调试辅助 ----------------

    @SuppressLint("JavascriptInterface")
    fun attach(wv: WebView) {
        runCatching { wv.addJavascriptInterface(this, NAME) }
    }

    fun pageHost(): String = runCatching { URL(pageUrl()).host }.getOrDefault("")
}