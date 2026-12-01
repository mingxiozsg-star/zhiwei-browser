package com.java.myapplication.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.java.myapplication.Settings
import com.java.myapplication.mcp.McpClient
import com.java.myapplication.mcp.McpServer
import com.java.myapplication.mcp.McpStore
import com.java.myapplication.plugin.PluginStore
import com.java.myapplication.userscript.ScriptLog
import com.java.myapplication.userscript.ScriptStore
import kotlinx.coroutines.launch

/**
 * 扩展管理页：用户脚本 / 插件 / MCP 三个二级页。
 * 统一形态：顶部总开关 + 列表卡片（开关 + 元信息 + 删除），底部「安装」。
 * 不做花哨交互，重点是信息密度与可操作性。
 */

// ================= 用户脚本 =================

@Composable
fun UserscriptsPage() {
    val context = LocalContext.current
    Settings.version.intValue
    ScriptStore.version.intValue
    var pending by remember { mutableStateOf<String?>(null) }
    var showLog by remember { mutableStateOf(false) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val text = runCatching {
            context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()
        if (text.isNullOrBlank()) {
            pending = "读取失败：文件为空或不可访问"
            return@rememberLauncherForActivityResult
        }
        val name = runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && c.moveToFirst()) c.getString(i) else null
            }
        }.getOrNull()
        val s = ScriptStore.install(text, name?.substringBeforeLast('.') ?: "未命名脚本")
        pending = if (s == null) "安装失败：缺少 ==UserScript== 元数据块" else "已安装：${s.name}"
    }

    SectionTitle("总开关")
    SwitchSetting(
        "启用用户脚本（Tampermonkey 兼容）",
        Settings.userscriptsEnabled
    ) { Settings.userscriptsEnabled = it }

    val list = ScriptStore.all()
    if (list.isEmpty()) {
        Text(
            "还没有用户脚本。点击下方「安装 .user.js」从文件导入，\n也支持在网页里点开 *.user.js 链接直接安装。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    } else {
        SectionTitle("已安装 ${list.size} 个")
        list.forEach { s ->
            ExtensionCard(
                title = s.name + if (s.version.isNotBlank()) "  v${s.version}" else "",
                subtitle = buildString {
                    if (s.description.isNotBlank()) appendLine(s.description)
                    append(s.matchHint)
                    if (s.author.isNotBlank()) append("　by ${s.author}")
                },
                enabled = s.enabled,
                onToggle = { ScriptStore.setEnabled(s.id, it) },
                onDelete = { ScriptStore.remove(s.id) },
                deletable = true,
                extra = {
                    Text(
                        "GM 存储 ${ScriptStore.storeSize(s.id)} 项 · ${s.runAt.replace("document-", "")}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            )
        }
    }

    SectionTitle("操作")
    Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }) { Text("安装 .user.js") }
    }
    Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        OutlinedButton(onClick = { showLog = true }) { Text("查看运行日志（${ScriptLog.entries.size}）") }
    }

    if (showLog) {
        val entries = ScriptLog.recent(null, 80).reversed()
        AlertDialog(
            onDismissRequest = { showLog = false },
            title = { Text("用户脚本日志") },
            text = {
                Column(
                    Modifier.fillMaxWidth().height(340.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    if (entries.isEmpty()) {
                        Text("暂无日志。脚本里的 console.log 与 GM_log 会出现在这里。",
                            style = MaterialTheme.typography.bodySmall)
                    } else {
                        entries.forEach { e ->
                            Text(
                                "[${ScriptStore.byId(e.scriptId)?.name ?: e.scriptId}] ${e.message}",
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                modifier = Modifier.padding(vertical = 3.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { ScriptLog.clear() }) { Text("清空") }
            },
            dismissButton = {
                TextButton(onClick = { showLog = false }) { Text("关闭") }
            }
        )
    }

    pending?.let { msg ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("提示") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { pending = null }) { Text("好") } }
        )
    }
}

// ================= 插件 =================

@Composable
fun PluginsPage() {
    Settings.version.intValue
    PluginStore.version.intValue

    SectionTitle("总开关")
    SwitchSetting("启用插件", Settings.pluginsEnabled) { Settings.pluginsEnabled = it }

    val list = PluginStore.all()
    val builtin = list.filter { it.builtin }
    val user = list.filter { !it.builtin }

    if (builtin.isNotEmpty()) {
        SectionTitle("内置 ${builtin.size} 个")
        builtin.forEach { p ->
            ExtensionCard(
                title = p.name + "  v${p.manifest.version}",
                subtitle = p.manifest.description.ifBlank { p.manifest.matches.joinToString(", ") },
                enabled = p.enabled,
                onToggle = { PluginStore.setEnabled(p.id, it) },
                onDelete = null,
                deletable = false,
                extra = {
                    if (p.manifest.settings.isEmpty()) return@ExtensionCard
                    Column(Modifier.fillMaxWidth()) {
                        p.manifest.settings.forEach { s ->
                            PluginSettingRow(p.id, s.key, s.label, s.type,
                                PluginStore.setting(p.id, s.key, s.default) ?: s.default)
                        }
                    }
                }
            )
        }
    }

    if (user.isEmpty()) {
        Text(
            "没有第三方插件。插件是带 manifest.json 的目录包，可声明匹配站点、权限与设置项。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    } else {
        SectionTitle("已安装 ${user.size} 个")
        user.forEach { p ->
            ExtensionCard(
                title = p.name + "  v${p.manifest.version}",
                subtitle = p.manifest.description.ifBlank { p.manifest.matches.joinToString(", ") },
                enabled = p.enabled,
                onToggle = { PluginStore.setEnabled(p.id, it) },
                onDelete = { PluginStore.remove(p.id) },
                deletable = true,
                extra = {
                    if (p.manifest.settings.isEmpty()) return@ExtensionCard
                    Column(Modifier.fillMaxWidth()) {
                        p.manifest.settings.forEach { s ->
                            PluginSettingRow(p.id, s.key, s.label, s.type,
                                PluginStore.setting(p.id, s.key, s.default) ?: s.default)
                        }
                    }
                }
            )
        }
    }
}

/** 插件声明的一项设置：按类型渲染为开关 / 数字 / 文本 */
@Composable
private fun PluginSettingRow(pid: String, key: String, label: String, type: String, value: Any?) {
    when (type.lowercase()) {
        "bool", "boolean" -> {
            val v = value as? Boolean ?: (value?.toString()?.toBooleanStrictOrNull() ?: false)
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                Switch(checked = v, onCheckedChange = { PluginStore.setSetting(pid, key, it) })
            }
        }
        "int", "number" -> {
            var text by remember(value) { mutableStateOf(value?.toString() ?: "") }
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.filter { c -> c.isDigit() || c == '-' }
                        text.toIntOrNull()?.let { n -> PluginStore.setSetting(pid, key, n) }
                    },
                    modifier = Modifier.width(110.dp),
                    singleLine = true
                )
            }
        }
        else -> {
            var text by remember(value) { mutableStateOf(value?.toString() ?: "") }
            Row(
                Modifier.fillMaxWidth().padding(start = 8.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it; PluginStore.setSetting(pid, key, it) },
                    modifier = Modifier.width(140.dp),
                    singleLine = true
                )
            }
        }
    }
}

// ================= MCP =================

@Composable
fun McpPage() {
    val scope = rememberCoroutineScope()
    Settings.version.intValue
    McpStore.version.intValue
    var editing by remember { mutableStateOf<McpServer?>(null) }
    var creating by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    SectionTitle("总开关")
    SwitchSetting("允许 AI 调用 MCP 工具", Settings.aiMcpTools) { Settings.aiMcpTools = it }
    Text(
        "MCP（Model Context Protocol）让知微连接外部工具服务端，\n把对方的工具直接接入内置 AI。传输方式为 Streamable HTTP。",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
    )

    val list = McpStore.all()
    if (list.isEmpty()) {
        Text(
            "还没有服务端。点下方「添加服务端」，填入形如 https://example.com/mcp 的 JSON-RPC 端点。",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
    } else {
        SectionTitle("服务端 ${list.size} 个")
        list.forEach { s ->
            val st = McpStore.statusOf(s.id)
            val tools = McpStore.cachedTools(s.id)
            ExtensionCard(
                title = s.name.ifBlank { s.url },
                subtitle = buildString {
                    appendLine(s.url)
                    if (s.serverName.isNotBlank()) append("服务端 ${s.serverName}")
                    if (tools.isNotEmpty()) append(" · ${tools.size} 个工具")
                    if (!st.isNullOrBlank()) append("\n$st")
                },
                enabled = s.enabled,
                onToggle = { McpStore.setEnabled(s.id, it) },
                onDelete = { McpStore.remove(s.id) },
                deletable = true,
                extra = {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { editing = s }) { Text("编辑") }
                        OutlinedButton(onClick = {
                            message = "连接中…"
                            scope.launch {
                                message = runCatching { McpClient.refresh(s) }
                                    .getOrElse { e -> "连接失败：${e.message}" }
                            }
                        }) { Text("测试连接") }
                    }
                    if (tools.isNotEmpty()) {
                        Text(
                            tools.joinToString("、") { it.name }.take(300),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    }

    SectionTitle("操作")
    Box(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
        OutlinedButton(onClick = { creating = true }) { Text("添加服务端") }
    }

    if (creating || editing != null) {
        val base = editing
        McpEditor(
            init = base,
            onDismiss = { creating = false; editing = null },
            onSave = { srv ->
                McpStore.upsert(srv)
                creating = false
                editing = null
                message = "已保存：${srv.name.ifBlank { srv.url }}"
                if (srv.enabled) scope.launch {
                    message = runCatching { McpClient.refresh(srv) }
                        .getOrElse { e -> "已保存，但连接失败：${e.message}" }
                }
            }
        )
    }

    message?.let { msg ->
        AlertDialog(
            onDismissRequest = { message = null },
            title = { Text("MCP") },
            text = {
                Column(Modifier.fillMaxWidth()
                    .verticalScroll(rememberScrollState())) {
                    Text(msg, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = { TextButton(onClick = { message = null }) { Text("好") } }
        )
    }
}

/** 服务端编辑弹窗：名称 / URL / 自定义请求头（每行 Key: Value） */
@Composable
private fun McpEditor(init: McpServer?, onDismiss: () -> Unit, onSave: (McpServer) -> Unit) {
    var name by remember { mutableStateOf(init?.name ?: "") }
    var url by remember { mutableStateOf(init?.url ?: "") }
    var headers by remember {
        mutableStateOf(init?.headers?.entries?.joinToString("\n") { "${it.key}: ${it.value}" } ?: "")
    }
    var enabled by remember { mutableStateOf(init?.enabled ?: true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (init == null) "添加 MCP 服务端" else "编辑服务端") },
        text = {
            Column(Modifier.fillMaxWidth()
                .verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = name, onValueChange = { name = it },
                    label = { Text("名称") }, modifier = Modifier.fillMaxWidth(), singleLine = true
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = url, onValueChange = { url = it },
                    label = { Text("端点 URL") }, modifier = Modifier.fillMaxWidth(), singleLine = true,
                    placeholder = { Text("https://example.com/mcp") }
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = headers, onValueChange = { headers = it },
                    label = { Text("请求头（每行 Key: Value）") },
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    placeholder = { Text("Authorization: Bearer xxx") }
                )
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("启用", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = url.isNotBlank(),
                onClick = {
                    val h = LinkedHashMap<String, String>()
                    headers.lineSequence().forEach { line ->
                        val i = line.indexOf(':')
                        if (i > 0) {
                            val k = line.substring(0, i).trim()
                            val v = line.substring(i + 1).trim()
                            if (k.isNotBlank() && v.isNotBlank()) h[k] = v
                        }
                    }
                    onSave(
                        McpServer(
                            id = init?.id ?: McpStore.newId(),
                            name = name.ifBlank { url },
                            url = url.trim(),
                            headers = h,
                            enabled = enabled,
                            serverName = init?.serverName ?: "",
                            serverVersion = init?.serverVersion ?: ""
                        )
                    )
                }
            ) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}

// ================= 通用卡片 =================

@Composable
private fun ExtensionCard(
    title: String,
    subtitle: String,
    enabled: Boolean,
    onToggle: (Boolean) -> Unit,
    onDelete: (() -> Unit)?,
    deletable: Boolean,
    extra: @Composable (() -> Unit)? = null
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.bodyLarge,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 4,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Switch(checked = enabled, onCheckedChange = onToggle)
                if (deletable && onDelete != null) {
                    IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                        Icon(
                            Icons.Default.Delete, "删除",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
            if (extra != null) {
                Spacer(Modifier.height(6.dp))
                extra()
            }
        }
    }
}
