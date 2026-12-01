package com.java.myapplication.mcp

import org.json.JSONObject

/**
 * 一个 MCP 服务端（Streamable HTTP 传输）。
 * [url] 是服务端 JSON-RPC 端点，例如 https://example.com/mcp
 */
data class McpServer(
    val id: String,
    val name: String,
    val url: String,
    val headers: Map<String, String> = emptyMap(),
    val enabled: Boolean = true,
    val serverName: String = "",
    val serverVersion: String = ""
) {
    fun toJson(): JSONObject {
        val h = JSONObject()
        headers.forEach { (k, v) -> h.put(k, v) }
        return JSONObject()
            .put("id", id).put("name", name).put("url", url)
            .put("headers", h).put("enabled", enabled)
            .put("serverName", serverName).put("serverVersion", serverVersion)
    }

    companion object {
        fun fromJson(o: JSONObject): McpServer {
            val h = LinkedHashMap<String, String>()
            o.optJSONObject("headers")?.let { obj -> obj.keys().forEach { k -> h[k] = obj.optString(k) } }
            return McpServer(
                id = o.optString("id"),
                name = o.optString("name"),
                url = o.optString("url"),
                headers = h,
                enabled = o.optBoolean("enabled", true),
                serverName = o.optString("serverName"),
                serverVersion = o.optString("serverVersion")
            )
        }
    }
}

/** MCP 工具描述 */
data class McpTool(
    val serverId: String,
    val name: String,
    val description: String,
    /** 入参 JSON Schema 原文 */
    val inputSchema: JSONObject,
    val serverName: String = ""
) {
    /**
     * 暴露给模型的函数名：mcp__<server>__<tool>，避免与内置工具撞名。
     * OpenAI 规定函数名 ≤ 64 字符且只允许 [a-zA-Z0-9_-]，超长时截断并追加哈希保证唯一，
     * 反查由 [McpStore.resolveFunction] 承担。
     */
    val functionName: String
        get() {
            val raw = "mcp__" + serverId + "__" + name
            val clean = raw.map { c ->
                if (c.isLetterOrDigit() && c.code < 128 || c == '_' || c == '-') c else '_'
            }.joinToString("")
            if (clean.length <= 64) return clean
            val tag = Integer.toHexString(clean.hashCode())
            return clean.take(64 - tag.length - 1) + "_" + tag
        }
}