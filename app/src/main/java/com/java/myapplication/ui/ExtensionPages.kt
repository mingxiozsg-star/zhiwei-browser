package com.java.myapplication.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.java.myapplication.Settings
import com.java.myapplication.mcp.McpClient
import com.java.myapplication.mcp.McpServer
import com.java.myapplication.mcp.McpStore
import com.java.myapplication.plugin.PluginStore
import com.java.myapplication.ui.miuix.MxCard
import com.java.myapplication.ui.miuix.MxGroup
import com.java.myapplication.ui.miuix.MxItem
import com.java.myapplication.ui.miuix.MxNote
import com.java.myapplication.ui.miuix.MxSection
import com.java.myapplication.ui.miuix.MxSwitch
import com.java.myapplication.userscript.ScriptLog
import com.java.myapplication.userscript.ScriptStore
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.MindMap
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 扩展管理页：用户脚本 / 插件 / MCP 三个二级页（Miuix 重写）。
 *
 * 业务逻辑一行未动：脚本安装解析、插件设置读写、MCP 服务端增删与连通性测试
 * 全部保持原样。仅把 Material3 的 Surface / AlertDialog / OutlinedButton /
 * OutlinedTextField / Switch 换成 Miuix 对应组件，去掉自绘缩放的冗余。
 */

// ================= 用户脚本 =================

@Composable
fun UserscriptsPage(onAskAi: () -> Unit = {}) {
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

    MxSection("AI 写脚本")
    MxGroup {
        MxItem(
            "告诉 AI 你要什么效果",
            summary = "它会自己写完并直接安装，例：屏蔽广告、自动展开评论",
            icon = MiuixIcons.Regular.MindMap,
            onClick = onAskAi
        )
    }
    MxSection("总开关")
    MxGroup {
        MxSwitch(
            "启用用户脚本（Tampermonkey 兼容）",
            checked = Settings.userscriptsEnabled
        ) { Settings.userscriptsEnabled = it }
    }

    val list = ScriptStore.all()
    if (list.isEmpty()) {
        MxNote("还没有用户脚本。点下方「安装 .user.js」从文件导入，也支持在网页里点开 *.user.js 链接直接安装。")
    } else {
        MxSection("已安装 ${list.size} 个")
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
                        fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
            )
        }
    }

    MxSection("操作")
    MxGroup {
        MxItem("安装 .user.js", "从本地文件导入脚本", onClick = { picker.launch(arrayOf("*/*")) })
        MxItem(
            "查看运行日志（${ScriptLog.entries.size}）",
            "脚本里的 console.log 与 GM_log 会记录在这里",
            onClick = { showLog = true }
        )
    }

    if (showLog) {
        val entries = ScriptLog.recent(null, 80).reversed()
        OverlayDialog(
            show = true,
            title = "用户脚本日志",
            onDismissRequest = { showLog = false }
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .height(360.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 4.dp)
            ) {
                if (entries.isEmpty()) {
                    Text(
                        "暂无日志。",
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                } else {
                    entries.forEach { e ->
                        Text(
                            "[${ScriptStore.byId(e.scriptId)?.name ?: e.scriptId}] ${e.message}",
                            fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(vertical = 3.dp)
                        )
                    }
                }
            }
            Row(
                Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MxDialogButton("清空", filled = false, modifier = Modifier.weight(1f)) {
                    ScriptLog.clear()
                }
                MxDialogButton("关闭", filled = true, modifier = Modifier.weight(1f)) {
                    showLog = false
                }
            }
        }
    }

    pending?.let { msg ->
        MxAlert(title = "提示", message = msg, onDismiss = { pending = null })
    }
}

// ================= 插件 =================

@Composable
fun PluginsPage() {
    Settings.version.intValue
    PluginStore.version.intValue

    MxSection("总开关")
    MxGroup {
        MxSwitch("启用插件", checked = Settings.pluginsEnabled) { Settings.pluginsEnabled = it }
    }

    val list = PluginStore.all()
    val builtin = list.filter { it.builtin }
    val user = list.filter { !it.builtin }

    if (builtin.isNotEmpty()) {
        MxSection("内置 ${builtin.size} 个")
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
                            PluginSettingRow(
                                p.id, s.key, s.label, s.type,
                                PluginStore.setting(p.id, s.key, s.default) ?: s.default
                            )
                        }
                    }
                }
            )
        }
    }

    if (user.isEmpty()) {
        MxNote("没有第三方插件。插件是带 manifest.json 的目录包，可声明匹配站点、权限与设置项。")
    } else {
        MxSection("已安装 ${user.size} 个")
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
                            PluginSettingRow(
                                p.id, s.key, s.label, s.type,
                                PluginStore.setting(p.id, s.key, s.default) ?: s.default
                            )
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
                Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label,
                    Modifier.weight(1f),
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Switch(
                    checked = v,
                    onCheckedChange = { PluginStore.setSetting(pid, key, it) }
                )
            }
        }
        "int", "number" -> {
            var text by remember(value) { mutableStateOf(value?.toString() ?: "") }
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label,
                    Modifier.weight(1f),
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Box(Modifier.width(120.dp)) {
                    TextField(
                        value = text,
                        onValueChange = {
                            text = it.filter { c -> c.isDigit() || c == '-' }
                            text.toIntOrNull()?.let { n -> PluginStore.setSetting(pid, key, n) }
                        },
                        singleLine = true
                    )
                }
            }
        }
        else -> {
            var text by remember(value) { mutableStateOf(value?.toString() ?: "") }
            Row(
                Modifier.fillMaxWidth().padding(start = 4.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    label,
                    Modifier.weight(1f),
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Box(Modifier.width(150.dp)) {
                    TextField(
                        value = text,
                        onValueChange = { text = it; PluginStore.setSetting(pid, key, it) },
                        singleLine = true
                    )
                }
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

    MxSection("总开关")
    MxGroup {
        MxSwitch("允许 AI 调用 MCP 工具", checked = Settings.aiMcpTools) {
            Settings.aiMcpTools = it
        }
    }
    MxNote("MCP（Model Context Protocol）让知微连接外部工具服务端，把对方的工具直接接入内置 AI。传输方式为 Streamable HTTP。")

    val list = McpStore.all()
    if (list.isEmpty()) {
        MxNote("还没有服务端。点下方「添加服务端」，填入形如 https://example.com/mcp 的 JSON-RPC 端点。")
    } else {
        MxSection("服务端 ${list.size} 个")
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
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MxSmallButton("编辑") { editing = s }
                        MxSmallButton("测试连接") {
                            message = "连接中…"
                            scope.launch {
                                message = runCatching { McpClient.refresh(s) }
                                    .getOrElse { e -> "连接失败：${e.message}" }
                            }
                        }
                    }
                    if (tools.isNotEmpty()) {
                        Text(
                            tools.joinToString("、") { it.name }.take(300),
                            fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            )
        }
    }

    MxSection("操作")
    MxGroup {
        MxItem("添加服务端", "手动填写 JSON-RPC 端点与请求头", onClick = { creating = true })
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
        MxAlert(title = "MCP", message = msg, onDismiss = { message = null })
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

    OverlayDialog(
        show = true,
        title = if (init == null) "添加 MCP 服务端" else "编辑服务端",
        onDismissRequest = onDismiss
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 4.dp)
        ) {
            TextField(
                value = name,
                onValueChange = { name = it },
                label = "名称",
                useLabelAsPlaceholder = true
            )
            Spacer(Modifier.height(10.dp))
            TextField(
                value = url,
                onValueChange = { url = it },
                label = "端点 URL",
                useLabelAsPlaceholder = true,
                singleLine = true
            )
            Spacer(Modifier.height(10.dp))
            Box(Modifier.height(130.dp)) {
                TextField(
                    value = headers,
                    onValueChange = { headers = it },
                    label = "请求头（每行 Key: Value）",
                    useLabelAsPlaceholder = true
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "启用",
                    Modifier.weight(1f),
                    fontSize = MiuixTheme.textStyles.body1.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Switch(checked = enabled, onCheckedChange = { enabled = it })
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                MxDialogButton("取消", filled = false, modifier = Modifier.weight(1f)) { onDismiss() }
                MxDialogButton(
                    "保存",
                    filled = true,
                    modifier = Modifier.weight(1f),
                    enabled = url.isNotBlank()
                ) {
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
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

// ================= 通用组件 =================

/**
 * 扩展条目卡片：标题 + 摘要 + 右侧开关与删除，底部可挂额外内容。
 * 用 Miuix Card 承载，圆角与配色跟设置页其余卡片一致。
 */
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
    MxCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        insideMargin = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = MiuixTheme.textStyles.headline1.fontSize,
                    color = MiuixTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        subtitle,
                        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        maxLines = 4,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Switch(checked = enabled, onCheckedChange = onToggle)
            if (deletable && onDelete != null) {
                Spacer(Modifier.width(10.dp))
                Text(
                    "删除",
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    color = MiuixTheme.colorScheme.error,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onDelete)
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
        if (extra != null) {
            Spacer(Modifier.height(8.dp))
            extra()
        }
    }
}

/** 小号胶囊按钮：用于卡片内的次要操作 */
@Composable
private fun MxSmallButton(text: String, onClick: () -> Unit) {
    MxCard(
        modifier = Modifier
            .height(34.dp)
            .clickable(onClick = onClick),
        insideMargin = PaddingValues(0.dp),
    ) {
        Box(
            Modifier.fillMaxWidth().height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                color = MiuixTheme.colorScheme.onSurface
            )
        }
    }
}

/** 单按钮提示弹窗 */
@Composable
private fun MxAlert(title: String, message: String, onDismiss: () -> Unit) {
    OverlayDialog(
        show = true,
        title = title,
        summary = message,
        onDismissRequest = onDismiss
    ) {
        Box(Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            MxDialogButton("好", filled = true, modifier = Modifier.fillMaxWidth()) { onDismiss() }
        }
    }
}