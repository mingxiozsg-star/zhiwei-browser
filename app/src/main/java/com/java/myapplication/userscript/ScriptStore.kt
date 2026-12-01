package com.java.myapplication.userscript

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

/**
 * 用户脚本仓库：脚本本体、启用状态、GM 存储区、菜单命令全部落在 SharedPreferences。
 * 不引入数据库，避免额外依赖与迁移成本。
 */
object ScriptStore {
    private lateinit var app: Context
    private val scripts = mutableStateListOf<Userscript>()
    /** 每次变更自增，驱动 Compose 重组 */
    var version = mutableIntStateOf(0)
        private set

    private val prefs get() = app.getSharedPreferences("userscripts", Context.MODE_PRIVATE)
    private fun storePrefs(sid: String) =
        app.getSharedPreferences("userscript_store_$sid", Context.MODE_PRIVATE)

    fun init(context: Context) {
        app = context.applicationContext
        if (scripts.isNotEmpty()) return
        load()
    }

    private fun load() {
        scripts.clear()
        val raw = prefs.getString("list", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val meta = Userscript.fromJson(o)
                val code = prefs.getString("code_${meta.id}", "") ?: ""
                if (meta.id.isBlank() || code.isBlank()) continue
                scripts.add(meta.copy(code = code))
            }
        }
    }

    private fun persist() {
        val arr = JSONArray()
        scripts.forEach { arr.put(it.toJson()) }
        val e = prefs.edit().putString("list", arr.toString())
        scripts.forEach { e.putString("code_${it.id}", it.code) }
        e.apply()
        version.intValue++
    }

    fun all(): List<Userscript> = scripts.toList()

    fun enabled(): List<Userscript> = scripts.filter { it.enabled }

    fun byId(id: String): Userscript? = scripts.firstOrNull { it.id == id }

    fun byName(name: String, namespace: String = ""): Userscript? = scripts.firstOrNull {
        it.name.equals(name, ignoreCase = true) && (namespace.isBlank() || it.namespace == namespace)
    }

    /** 安装或覆盖同名脚本。返回落地的脚本。 */
    fun install(code: String, fallbackName: String = "未命名脚本"): Userscript? {
        val id = "zw_" + Integer.toHexString(code.hashCode()) + "_" + (code.length and 0xffff)
        val parsed = Userscript.parse(code, id, fallbackName) ?: return null
        // 同名同命名空间视为升级，沿用原 id 以保住 GM 存储区
        val old = scripts.firstOrNull { it.name == parsed.name && it.namespace == parsed.namespace }
        val final = if (old != null) parsed.copy(id = old.id, installedAt = old.installedAt) else parsed
        val idx = scripts.indexOfFirst { it.id == final.id }
        if (idx >= 0) scripts[idx] = final else scripts.add(final)
        persist()
        return final
    }

    fun setEnabled(id: String, on: Boolean) {
        val idx = scripts.indexOfFirst { it.id == id }
        if (idx < 0) return
        scripts[idx] = scripts[idx].copy(enabled = on)
        persist()
    }

    fun remove(id: String) {
        val idx = scripts.indexOfFirst { it.id == id }
        if (idx < 0) return
        scripts.removeAt(idx)
        prefs.edit().remove("code_$id").apply()
        app.getSharedPreferences("userscript_store_$id", Context.MODE_PRIVATE).edit().clear().apply()
        persist()
    }

    fun updateCode(id: String, code: String) {
        val idx = scripts.indexOfFirst { it.id == id }
        if (idx < 0) return
        val parsed = Userscript.parse(code, id, scripts[idx].name) ?: return
        scripts[idx] = parsed.copy(enabled = scripts[idx].enabled, installedAt = scripts[idx].installedAt)
        persist()
    }

    // ---------- GM 存储区（按脚本隔离） ----------
    // JSONObject.wrap 对顶层 null/MAP 不可靠，这里手工包一层，保证任意值都能往返
    private fun encode(v: Any?): String {
        val o = JSONObject()
        when (v) {
            null -> o.put("v", JSONObject.NULL)
            is Boolean, is Int, is Long, is Double, is String ->
                o.put("v", v)
            is Float -> o.put("v", v.toDouble())
            is Map<*, *> -> o.put("v", JSONObject.wrap(v) ?: JSONObject())
            is Collection<*> -> o.put("v", JSONArray(v.toList()))
            else -> o.put("v", v.toString())
        }
        return o.toString()
    }

    private fun decode(s: String?): Any? {
        if (s == null) return null
        return runCatching { JSONObject(s).opt("v") }.getOrNull()
    }

    fun setValue(sid: String, key: String, value: Any?) {
        storePrefs(sid).edit().putString("k_$key", encode(value)).apply()
    }

    fun getValue(sid: String, key: String, def: Any? = null): Any? {
        val s = storePrefs(sid).getString("k_$key", null) ?: return def
        return decode(s) ?: def
    }

    fun deleteValue(sid: String, key: String) {
        storePrefs(sid).edit().remove("k_$key").apply()
    }

    fun listValues(sid: String): List<String> =
        storePrefs(sid).all.keys.filter { it.startsWith("k_") }.map { it.substring(2) }

    fun clearStore(sid: String) {
        storePrefs(sid).edit().clear().apply()
    }

    fun storeSize(sid: String): Int = storePrefs(sid).all.size
}