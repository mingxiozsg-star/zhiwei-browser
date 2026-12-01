package com.java.myapplication.mcp

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.atomic.AtomicLong

/**
 * 极简 MCP 客户端（Streamable HTTP 传输，JSON-RPC 2.0）。
 *
 * 只实现 AI 侧真正需要的三件事：
 * - initialize 握手（拿 serverInfo 与 capabilities）
 * - tools/list 拉工具清单
 * - tools/call 执行工具
 *
 * 没有实现 SSE 流式（服务端若坚持 SSE 会退化为同步 JSON 响应，绝大多数实现都可以）。
 */
object McpClient {

    private val seq = AtomicLong(0)
    /** serverId -> 会话 ID（服务端在 initialize 响应头里返回 Mcp-Session-Id 时必须回带） */
    private val sessions = HashMap<String, String>()

    class McpException(msg: String) : Exception(msg)

    private fun nextId(): Long = seq.incrementAndGet()

    /** 发一条 JSON-RPC 请求，返回 result 对象 */
    private fun rpc(
        server: McpServer,
        method: String,
        params: JSONObject?,
        notify: Boolean = false
    ): JSONObject {
        val body = JSONObject()
            .put("jsonrpc", "2.0")
            .put("method", method)
        if (!notify) body.put("id", nextId())
        if (params != null) body.put("params", params)

        val conn = (URL(server.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json, text/event-stream")
            server.headers.forEach { (k, v) -> runCatching { setRequestProperty(k, v) } }
            sessions[server.id]?.let { runCatching { setRequestProperty("Mcp-Session-Id", it) } }
        }
        conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }

        val code = conn.responseCode
        val sid = conn.getHeaderField("Mcp-Session-Id")
        if (!sid.isNullOrBlank()) sessions[server.id] = sid

        val stream = if (code in 200..299) conn.inputStream else conn.errorStream
        val text = stream?.let { BufferedReader(InputStreamReader(it)).use { r -> r.readText() } } ?: ""
        if (code !in 200..299) throw McpException("HTTP $code：${text.take(300)}")
        if (text.isBlank()) return JSONObject()

        // SSE 响应（text/event-stream）里要挑出 data: 那一行
        val json = if (text.trimStart().startsWith("event:") || text.contains("\ndata:")) {
            text.lineSequence()
                .filter { it.startsWith("data:") }
                .map { it.removePrefix("data:").trim() }
                .firstOrNull { it.startsWith("{") } ?: ""
        } else text.trim()

        if (json.isBlank()) {
            // 通知类请求没有响应体是正常的
            if (notify) return JSONObject()
            throw McpException("服务端返回空响应")
        }
        val obj = runCatching { JSONObject(json) }.getOrElse { throw McpException("返回不是合法 JSON：${json.take(200)}") }
        obj.optJSONObject("error")?.let {
            throw McpException(it.optString("message").ifBlank { "服务端错误 ${it.optInt("code")}" })
        }
        return obj.optJSONObject("result") ?: JSONObject()
    }

    /** 握手 + 拉工具清单。返回可直接喂给模型的工具列表。 */
    suspend fun connect(server: McpServer): Pair<String, List<McpTool>> = withContext(Dispatchers.IO) {
        sessions.remove(server.id)
        val initParams = JSONObject()
            .put("protocolVersion", "2024-11-05")
            .put(
                "capabilities", JSONObject()
                    .put("roots", JSONObject().put("listChanged", false))
            )
            .put(
                "clientInfo", JSONObject()
                    .put("name", "zhiwei-browser")
                    .put("version", "1.9.0")
            )
        val init = rpc(server, "initialize", initParams)
        val info = init.optJSONObject("serverInfo")
        val title = info?.optString("name").orEmpty().ifBlank { server.name }

        // 按规范发一条 initialized 通知，部分服务端不发会拒绝后续请求
        runCatching { rpc(server, "notifications/initialized", null, notify = true) }

        val list = rpc(server, "tools/list", JSONObject())
        val arr = list.optJSONArray("tools") ?: JSONArray()
        val tools = ArrayList<McpTool>()
        for (i in 0 until arr.length()) {
            val t = arr.optJSONObject(i) ?: continue
            val n = t.optString("name")
            if (n.isBlank()) continue
            tools.add(
                McpTool(
                    serverId = server.id,
                    name = n,
                    description = t.optString("description"),
                    inputSchema = t.optJSONObject("inputSchema") ?: JSONObject()
                        .put("type", "object").put("properties", JSONObject()),
                    serverName = title
                )
            )
        }
        title to tools
    }

    /** 调用工具，返回纯文本结果 */
    suspend fun callTool(server: McpServer, toolName: String, args: JSONObject): String =
        withContext(Dispatchers.IO) {
            val params = JSONObject()
                .put("name", toolName)
                .put("arguments", args)
            val r = rpc(server, "tools/call", params)
            val sb = StringBuilder()
            val content = r.optJSONArray("content")
            if (content != null) {
                for (i in 0 until content.length()) {
                    val c = content.optJSONObject(i) ?: continue
                    when (c.optString("type")) {
                        "text" -> sb.append(c.optString("text"))
                        "image" -> sb.append("[图片 ").append(c.optString("mimeType", "image")).append("]")
                        "resource" -> sb.append(c.optJSONObject("resource")?.optString("text").orEmpty())
                        else -> c.optString("text").takeIf { it.isNotBlank() }?.let { sb.append(it) }
                    }
                    if (i < content.length() - 1) sb.append("\n")
                }
            }
            if (sb.isBlank()) sb.append(r.optString("structuredContent").takeIf { it.isNotBlank() } ?: "（无返回内容）")
            if (r.optBoolean("isError", false)) "工具报错：$sb" else sb.toString()
        }

    /** 连接并缓存工具，供设置页「测试连接」调用 */
    suspend fun refresh(server: McpServer): String = withContext(Dispatchers.IO) {
        try {
            val (title, tools) = connect(server)
            McpStore.cacheTools(server.id, tools)
            McpStore.setStatus(server.id, null)
            McpStore.upsert(server.copy(serverName = title))
            "已连接：$title，共 ${tools.size} 个工具"
        } catch (e: Exception) {
            McpStore.setStatus(server.id, e.message ?: "连接失败")
            McpStore.clearTools(server.id)
            throw McpException(e.message ?: "连接失败")
        }
    }
}