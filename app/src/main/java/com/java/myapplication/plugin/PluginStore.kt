package com.java.myapplication.plugin

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray
import org.json.JSONObject

/** 已装载的插件：清单 + 主脚本源码 + 启用状态 */
data class Plugin(
    val manifest: PluginManifest,
    val code: String,
    val enabled: Boolean = true,
    /** 内置（来自 assets）还是用户安装（来自文件） */
    val builtin: Boolean = false
) {
    val id: String get() = manifest.id
    val name: String get() = manifest.name
}

/**
 * 插件仓库：内置插件从 assets/plugins 扫描，用户插件存在 SharedPreferences。
 * 插件设置项按 pluginId 隔离持久化。
 */
object PluginStore {
    private lateinit var app: Context
    private val plugins = mutableStateListOf<Plugin>()
    var version = mutableIntStateOf(0)
        private set

    private val prefs get() = app.getSharedPreferences("plugins", Context.MODE_PRIVATE)
    private fun setPrefs(pid: String) = app.getSharedPreferences("plugin_cfg_$pid", Context.MODE_PRIVATE)

    fun init(context: Context) {
        app = context.applicationContext
        if (plugins.isNotEmpty()) return
        loadBuiltin()
        loadUser()
        version.intValue++
    }

    /** 扫描 assets/plugins/<dir>/manifest.json */
    private fun loadBuiltin() {
        val dirs = runCatching { app.assets.list("plugins")?.toList().orEmpty() }.getOrDefault(emptyList())
        dirs.forEach { dir ->
            val manifestText = runCatching {
                app.assets.open("plugins/$dir/manifest.json").bufferedReader().use { it.readText() }
            }.getOrNull() ?: return@forEach
            val m = runCatching { PluginManifest.fromJson(JSONObject(manifestText)) }.getOrNull() ?: return@forEach
            val code = runCatching {
                app.assets.open("plugins/$dir/${m.main}").bufferedReader().use { it.readText() }
            }.getOrDefault("")
            if (code.isBlank()) return@forEach
            val disabled = prefs.getStringSet("disabled", emptySet()).orEmpty().contains(m.id)
            plugins.add(Plugin(m, code, enabled = !disabled, builtin = true))
        }
    }

    private fun loadUser() {
        val raw = prefs.getString("user_list", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val pid = o.optString("id")
                val code = prefs.getString("user_code_$pid", "") ?: ""
                if (pid.isBlank() || code.isBlank()) continue
                val m = PluginManifest.fromJson(o.optJSONObject("manifest") ?: JSONObject()) ?: continue
                val disabled = prefs.getStringSet("disabled", emptySet()).orEmpty().contains(m.id)
                plugins.add(Plugin(m, code, enabled = !disabled, builtin = false))
            }
        }
    }

    private fun persistUser() {
        val arr = JSONArray()
        plugins.filter { !it.builtin }.forEach { p ->
            arr.put(JSONObject().put("id", p.id).put("manifest", manifestJson(p.manifest)))
            prefs.edit().putString("user_code_${p.id}", p.code).apply()
        }
        prefs.edit().putString("user_list", arr.toString()).apply()
        version.intValue++
    }

    private fun manifestJson(m: PluginManifest): JSONObject = JSONObject()
        .put("id", m.id).put("name", m.name).put("version", m.version)
        .put("description", m.description).put("author", m.author).put("main", m.main)
        .put("matches", JSONArray(m.matches))
        .put("permissions", JSONArray(m.permissions))
        .put("settings", JSONArray().also { arr ->
            m.settings.forEach { s ->
                arr.put(JSONObject().put("key", s.key).put("label", s.label).put("type", s.type)
                    .put("default", s.default))
            }
        })

    fun all(): List<Plugin> = plugins.toList()
    fun enabled(): List<Plugin> = plugins.filter { it.enabled }
    fun byId(id: String): Plugin? = plugins.firstOrNull { it.id == id }

    fun setEnabled(id: String, on: Boolean) {
        val idx = plugins.indexOfFirst { it.id == id }
        if (idx < 0) return
        plugins[idx] = plugins[idx].copy(enabled = on)
        val set = prefs.getStringSet("disabled", emptySet()).orEmpty().toMutableSet()
        if (on) set.remove(id) else set.add(id)
        prefs.edit().putStringSet("disabled", set).apply()
        version.intValue++
    }

    /** 安装用户插件：manifest + 主脚本 */
    fun install(manifestJson: String, code: String): Plugin? {
        val m = runCatching { PluginManifest.fromJson(JSONObject(manifestJson)) }.getOrNull() ?: return null
        if (code.isBlank()) return null
        val p = Plugin(m, code, enabled = true, builtin = false)
        val idx = plugins.indexOfFirst { it.id == m.id }
        if (idx >= 0) plugins[idx] = p else plugins.add(p)
        persistUser()
        return p
    }

    fun remove(id: String) {
        val idx = plugins.indexOfFirst { it.id == id && !it.builtin }
        if (idx < 0) return
        plugins.removeAt(idx)
        prefs.edit().remove("user_code_$id").apply()
        setPrefs(id).edit().clear().apply()
        persistUser()
    }

    // ---------- 插件设置 ----------
    fun setting(pid: String, key: String, def: Any?): Any? {
        val p = setPrefs(pid)
        if (!p.contains("k_$key")) return def
        return when (val v = p.all["k_$key"]) {
            is Boolean -> v
            is Int -> v
            is Long -> v
            is Float -> v
            is String -> v
            else -> def
        }
    }

    fun setSetting(pid: String, key: String, value: Any?) {
        val e = setPrefs(pid).edit()
        when (value) {
            is Boolean -> e.putBoolean("k_$key", value)
            is Int -> e.putInt("k_$key", value)
            is Long -> e.putLong("k_$key", value)
            is Float -> e.putFloat("k_$key", value)
            null -> e.remove("k_$key")
            else -> e.putString("k_$key", value.toString())
        }
        e.apply()
        version.intValue++
    }

    fun settingValues(pid: String): JSONObject {
        val o = JSONObject()
        setPrefs(pid).all.forEach { (k, v) -> if (k.startsWith("k_")) o.put(k.substring(2), v) }
        return o
    }
}