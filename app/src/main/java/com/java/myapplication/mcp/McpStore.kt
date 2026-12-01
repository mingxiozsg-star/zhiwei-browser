package com.java.myapplication.mcp

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import org.json.JSONArray

/** MCP 服务端仓库 + 工具缓存 */
object McpStore {
    private lateinit var app: Context
    private val servers = mutableStateListOf<McpServer>()
    var version = mutableIntStateOf(0)
        private set

    private val toolCache = LinkedHashMap<String, List<McpTool>>()
    val status = mutableStateListOf<Pair<String, String>>()

    private val prefs get() = app.getSharedPreferences("mcp", Context.MODE_PRIVATE)

    fun init(context: Context) {
        app = context.applicationContext
        if (servers.isNotEmpty()) return
        val raw = prefs.getString("servers", null) ?: return
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                arr.optJSONObject(i)?.let { servers.add(McpServer.fromJson(it)) }
            }
        }
    }

    private fun persist() {
        val arr = JSONArray()
        servers.forEach { arr.put(it.toJson()) }
        prefs.edit().putString("servers", arr.toString()).apply()
        version.intValue++
    }

    fun all(): List<McpServer> = servers.toList()
    fun enabled(): List<McpServer> = servers.filter { it.enabled && it.url.isNotBlank() }
    fun byId(id: String): McpServer? = servers.firstOrNull { it.id == id }

    fun upsert(server: McpServer) {
        val idx = servers.indexOfFirst { it.id == server.id }
        if (idx >= 0) servers[idx] = server else servers.add(server)
        persist()
    }

    fun setEnabled(id: String, on: Boolean) {
        val idx = servers.indexOfFirst { it.id == id }
        if (idx < 0) return
        servers[idx] = servers[idx].copy(enabled = on)
        persist()
    }

    fun remove(id: String) {
        val idx = servers.indexOfFirst { it.id == id }
        if (idx < 0) return
        servers.removeAt(idx)
        toolCache.remove(id)
        status.removeAll { it.first == id }
        persist()
    }

    fun newId(): String = "s" + System.currentTimeMillis().toString(36)

    fun cacheTools(serverId: String, tools: List<McpTool>) {
        toolCache[serverId] = tools
        version.intValue++
    }

    fun cachedTools(serverId: String): List<McpTool> = toolCache[serverId].orEmpty()

    fun allTools(): List<McpTool> {
        // AI 侧关掉 MCP 能力时不向模型暴露任何工具（不影响设置页展示）
        if (!com.java.myapplication.Settings.aiMcpTools) return emptyList()
        return enabled().flatMap { s -> cachedTools(s.id).map { it.copy(serverName = s.name) } }
    }

    fun clearTools(serverId: String) {
        toolCache.remove(serverId)
        version.intValue++
    }

    fun setStatus(serverId: String, msg: String?) {
        status.removeAll { it.first == serverId }
        if (msg != null) status.add(serverId to msg)
    }

    fun statusOf(serverId: String): String? = status.firstOrNull { it.first == serverId }?.second

    /**
     * 按模型回传的函数名反查 (服务端, 工具)。
     * 函数名可能被 [McpTool.functionName] 截断过，所以先用精确名匹配，再退化为前缀匹配。
     */
    fun resolveFunction(functionName: String): Pair<McpServer, McpTool>? {
        val serversById = servers.associateBy { it.id }
        // 1) 精确匹配
        serversById.values.forEach { s ->
            cachedTools(s.id).firstOrNull { it.functionName == functionName }?.let { return s to it }
        }
        // 2) 截断后匹配：把 functionName 的哈希尾巴去掉再比前缀
        val body = functionName.substringBeforeLast('_')
        serversById.values.forEach { s ->
            cachedTools(s.id).firstOrNull { t ->
                val fn = t.functionName
                fn.length >= body.length && fn.startsWith(body)
            }?.let { return s to it }
        }
        return null
    }
}