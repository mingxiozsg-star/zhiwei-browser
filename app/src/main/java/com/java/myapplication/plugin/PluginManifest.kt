package com.java.myapplication.plugin

import org.json.JSONObject

/**
 * 插件清单（manifest.json）。
 * 与用户脚本的区别：插件是「带清单、有设置项、可打包分发」的能力单元；
 * 用户脚本是「单个 .user.js 文件」。两者共用同一套注入管线。
 */
data class PluginManifest(
    val id: String,
    val name: String,
    val version: String = "1.0.0",
    val description: String = "",
    val author: String = "",
    val main: String = "main.js",
    val matches: List<String> = listOf("*://*/*"),
    val permissions: List<String> = emptyList(),
    val settings: List<PluginSetting> = emptyList()
) {
    companion object {
        fun fromJson(o: JSONObject): PluginManifest? {
            val id = o.optString("id")
            if (id.isBlank()) return null
            val m = o.optJSONArray("matches")
            val matches = if (m == null) listOf("*://*/*")
            else (0 until m.length()).mapNotNull { i -> m.optString(i).takeIf { s -> s.isNotBlank() } }
            val p = o.optJSONArray("permissions")
            val perms = if (p == null) emptyList()
            else (0 until p.length()).mapNotNull { i -> p.optString(i).takeIf { s -> s.isNotBlank() } }
            val s = o.optJSONArray("settings")
            val settings = if (s == null) emptyList() else (0 until s.length()).mapNotNull { i ->
                PluginSetting.fromJson(s.optJSONObject(i))
            }
            return PluginManifest(
                id = id,
                name = o.optString("name").ifBlank { id },
                version = o.optString("version", "1.0.0"),
                description = o.optString("description"),
                author = o.optString("author"),
                main = o.optString("main", "main.js"),
                matches = matches,
                permissions = perms,
                settings = settings
            )
        }
    }
}

/** 插件声明的一项设置 */
data class PluginSetting(
    val key: String,
    val label: String,
    /** bool / int / string */
    val type: String = "string",
    val default: Any? = null
) {
    companion object {
        fun fromJson(o: JSONObject?): PluginSetting? {
            if (o == null) return null
            val k = o.optString("key")
            if (k.isBlank()) return null
            return PluginSetting(
                key = k,
                label = o.optString("label").ifBlank { k },
                type = o.optString("type", "string"),
                default = if (o.has("default")) o.opt("default") else null
            )
        }
    }
}