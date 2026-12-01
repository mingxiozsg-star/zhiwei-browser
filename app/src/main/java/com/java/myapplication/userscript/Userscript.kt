package com.java.myapplication.userscript

import org.json.JSONArray
import org.json.JSONObject

/**
 * 一条用户脚本：元数据 + 源码。
 * 元数据从 `// ==UserScript== ... // ==/UserScript==` 块解析，字段名对齐 Tampermonkey。
 */
data class Userscript(
    val id: String,
    val name: String,
    val namespace: String = "",
    val version: String = "",
    val description: String = "",
    val author: String = "",
    val icon: String = "",
    /** document-start / document-end / document-idle */
    val runAt: String = RUN_END,
    val matches: List<String> = emptyList(),
    val includes: List<String> = emptyList(),
    val excludes: List<String> = emptyList(),
    val grants: List<String> = emptyList(),
    val requires: List<String> = emptyList(),
    val resources: Map<String, String> = emptyMap(),
    val code: String = "",
    val enabled: Boolean = true,
    val installedAt: Long = System.currentTimeMillis()
) {
    /** 展示用：@match 的第一条，没有就用 @include */
    val matchHint: String get() = matches.firstOrNull() ?: includes.firstOrNull() ?: "未限定"

    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("name", name)
        .put("namespace", namespace)
        .put("version", version)
        .put("description", description)
        .put("author", author)
        .put("icon", icon)
        .put("runAt", runAt)
        .put("matches", JSONArray(matches))
        .put("includes", JSONArray(includes))
        .put("excludes", JSONArray(excludes))
        .put("grants", JSONArray(grants))
        .put("requires", JSONArray(requires))
        .put("resources", jsonMap(resources))
        .put("enabled", enabled)
        .put("installedAt", installedAt)

    /** 交给页面的 GM_info.script 结构 */
    fun infoJson(): JSONObject = JSONObject()
        .put("name", name)
        .put("namespace", namespace)
        .put("version", version)
        .put("description", description)
        .put("author", author)
        .put("icon", icon)
        .put("runAt", runAt)
        .put("matches", JSONArray(matches))
        .put("includes", JSONArray(includes))
        .put("excludes", JSONArray(excludes))
        .put("grant", JSONArray(grants))
        .put("require", JSONArray(requires))
        .put("resources", jsonMap(resources))

    private fun jsonMap(m: Map<String, String>): JSONObject {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        return o
    }

    companion object {
        const val RUN_START = "document-start"
        const val RUN_END = "document-end"
        const val RUN_IDLE = "document-idle"

        private fun strList(o: JSONObject, key: String): List<String> {
            val a = o.optJSONArray(key) ?: return emptyList()
            return (0 until a.length()).mapNotNull { a.optString(it).takeIf { s -> s.isNotBlank() } }
        }

        private fun strMap(o: JSONObject): Map<String, String> {
            val m = o.optJSONObject("resources") ?: return emptyMap()
            val out = LinkedHashMap<String, String>()
            m.keys().forEach { k -> out[k] = m.optString(k) }
            return out
        }

        fun fromJson(o: JSONObject): Userscript = Userscript(
            id = o.optString("id"),
            name = o.optString("name"),
            namespace = o.optString("namespace"),
            version = o.optString("version"),
            description = o.optString("description"),
            author = o.optString("author"),
            icon = o.optString("icon"),
            runAt = o.optString("runAt").ifBlank { RUN_END },
            matches = strList(o, "matches"),
            includes = strList(o, "includes"),
            excludes = strList(o, "excludes"),
            grants = strList(o, "grants"),
            requires = strList(o, "requires"),
            resources = strMap(o),
            enabled = o.optBoolean("enabled", true),
            installedAt = o.optLong("installedAt", System.currentTimeMillis())
        )

        private fun normRunAt(v: String): String {
            val s = v.trim().lowercase()
            return when {
                s.startsWith("document-start") || s == "start" -> RUN_START
                s.startsWith("document-idle") || s == "idle" || s == "end" -> RUN_IDLE
                s.startsWith("document-end") || s == "default" -> RUN_END
                s.isBlank() -> RUN_END
                else -> RUN_END
            }
        }

        /**
         * 解析脚本源码。返回 null 表示没找到 UserScript 头，不能当用户脚本站装。
         * [fallbackName] 用于文件名为空的情况。
         */
        fun parse(code: String, id: String, fallbackName: String = "未命名脚本"): Userscript? {
            val start = code.indexOf("==UserScript==")
            if (start < 0) return null
            val headStart = code.lastIndexOf("//", start).let { if (it < 0) start else it }
            val endMark = code.indexOf("==/UserScript==", start)
            val headEnd = if (endMark < 0) minOf(code.length, headStart + 8000) else endMark
            val head = code.substring(headStart, headEnd)

            var name = ""
            var namespace = ""
            var version = ""
            var description = ""
            var author = ""
            var icon = ""
            var runAt = RUN_END
            val matches = mutableListOf<String>()
            val includes = mutableListOf<String>()
            val excludes = mutableListOf<String>()
            val grants = mutableListOf<String>()
            val requires = mutableListOf<String>()
            val resources = LinkedHashMap<String, String>()

            head.lineSequence().forEach { raw ->
                val line = raw.trim().removePrefix("//").trim().removePrefix("*").trim()
                if (!line.startsWith("@")) return@forEach
                val sp = line.indexOfFirst { it == ' ' || it == '\t' }
                if (sp <= 1) return@forEach
                val key = line.substring(1, sp).trim().lowercase()
                val value = line.substring(sp).trim()
                if (value.isEmpty()) return@forEach
                when (key) {
                    "name", "name:zh-cn", "name:zh" -> if (name.isBlank()) name = value
                    "namespace" -> if (namespace.isBlank()) namespace = value
                    "version" -> if (version.isBlank()) version = value
                    "description", "description:zh-cn", "description:zh" -> if (description.isBlank()) description = value
                    "author" -> if (author.isBlank()) author = value
                    "icon", "icon64" -> if (icon.isBlank()) icon = value
                    "run-at" -> runAt = normRunAt(value)
                    "match" -> matches.add(value)
                    "include" -> includes.add(value)
                    "exclude" -> excludes.add(value)
                    "grant" -> grants.add(value)
                    "require" -> requires.add(value)
                    "resource" -> {
                        // @resource  name  url
                        val idx = value.indexOfFirst { it == ' ' || it == '\t' }
                        if (idx > 0) {
                            resources[value.substring(0, idx).trim()] = value.substring(idx).trim()
                        }
                    }
                }
            }

            // @grant none 的语义是「不要任何 GM API」，保留 none 传给运行时，让它按白名单逐项拒绝；
            // 完全不写 @grant 的脚本则保持宽松（不限制），兼容大部分老脚本。
            val finalGrants = grants.distinct()

            return Userscript(
                id = id,
                name = name.ifBlank { fallbackName },
                namespace = namespace,
                version = version,
                description = description,
                author = author,
                icon = icon,
                runAt = runAt,
                matches = matches.distinct(),
                includes = includes.distinct(),
                excludes = excludes.distinct(),
                grants = finalGrants,
                requires = requires.distinct(),
                resources = resources,
                code = code
            )
        }
    }
}
