package com.java.myapplication.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.java.myapplication.BrowserViewModel
import com.java.myapplication.Settings
import com.java.myapplication.ai.AiClient
import com.java.myapplication.ai.Translator
import com.java.myapplication.ui.miuix.MxCard
import com.java.myapplication.ui.theme.GlassTone
import com.java.myapplication.ui.theme.LocalDarkTheme
import com.java.myapplication.ui.theme.glass
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRow
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Add
import top.yukonga.miuix.kmp.icon.extended.ChevronBackward
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.extended.Settings as SettingsGlyph
import top.yukonga.miuix.kmp.theme.MiuixTheme

private var chatMsgSeq = 0L
private fun nextChatId(): Long = ++chatMsgSeq
private data class ChatMsg(val role: String, val content: String, val id: Long = nextChatId())

@Composable
fun AiSheet(
    vm: BrowserViewModel,
    onDismiss: () -> Unit,
    onOpenSettings: () -> Unit,
    initialTab: Int = 0,
    prefill: String? = null,
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    val tabTitles = listOf("总结", "翻译", "Agent")

    // 全屏页面（不再是底部面板）：满屏不透明底 + 顶部 Agent 标题栏。
    // 之前是 560dp 高的玻璃面板，Agent 对话只有半屏可用，工具调用轨迹一长就顶到顶。
    Column(
        Modifier
            .fillMaxSize()
            .background(MiuixTheme.colorScheme.background)
            .imePadding()
    ) {
        // ---------- 顶部：只为 Agent ----------
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MiuixIcons.Regular.ChevronBackward,
                    contentDescription = "返回",
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "知微 Agent",
                    fontSize = MiuixTheme.textStyles.title3.fontSize,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Text(
                    "可直接操作浏览器与页面",
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            Box(
                Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenSettings),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MiuixIcons.Regular.SettingsGlyph,
                    contentDescription = "设置",
                    tint = MiuixTheme.colorScheme.onSurfaceVariantActions,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        TabRow(
            tabs = tabTitles,
            selectedTabIndex = selectedTab,
            onTabSelected = { selectedTab = it }
        )
        Spacer(Modifier.height(8.dp))
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when (selectedTab) {
                0 -> SummaryPane(vm, onOpenSettings)
                1 -> TranslatePane(vm)
                2 -> ChatPane(vm, onOpenSettings, prefill)
            }
        }
    }
}

@Composable
private fun SummaryPane(vm: BrowserViewModel, onOpenSettings: () -> Unit) {
    var loading by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()

    Column {
        Text(
            "总结当前网页",
            fontSize = MiuixTheme.textStyles.subtitle.fontSize,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        if (Settings.aiKey.isBlank()) {
            Text("未配置 AI Key", color = MiuixTheme.colorScheme.error)
            TextButton(text = "前往设置", onClick = onOpenSettings)
        } else {
            Button(
                onClick = {
                    val tab = vm.current ?: return@Button
                    loading = true; result = ""
                    vm.extractPageText(tab) { text ->
                        scope.launch {
                            result = try {
                                if (text.length < 50) "页面正文太短，无法总结"
                                else AiClient.summarize(text, tab.title, tab.url)
                            } catch (e: Exception) { "出错：${e.message}" }
                            loading = false
                        }
                    }
                },
                enabled = !loading
            ) {
                Text(
                    if (loading) "总结中…" else "开始总结",
                    fontSize = MiuixTheme.textStyles.button.fontSize
                )
            }
        }
        if (loading) {
            Spacer(Modifier.height(8.dp))
            CircularProgressIndicator()
        }
        if (result.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
                Text(
                    result,
                    modifier = Modifier.a11yLive(),
                    fontSize = MiuixTheme.textStyles.body1.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun TranslatePane(vm: BrowserViewModel) {
    var input by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column {
        Text(
            "文本翻译 → ${Settings.translateTarget}",
            fontSize = MiuixTheme.textStyles.subtitle.fontSize,
            fontWeight = FontWeight.Medium,
            color = MiuixTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))

        // ---------- 整页翻译 ----------
        Row(verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = {
                    val tab = vm.current ?: return@Button
                    if (tab.url.startsWith("http")) tab.webView?.loadUrl(Settings.pageTranslateUrl(tab.url))
                },
                enabled = vm.current?.url?.startsWith("http") == true
            ) {
                Text("整页翻译当前网页", fontSize = MiuixTheme.textStyles.button.fontSize)
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "自动翻译",
                    fontSize = MiuixTheme.textStyles.body2.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
                Text(
                    "开启后每个英文网页自动翻译，翻页持续生效",
                    fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
            Switch(
                checked = Settings.autoTranslate,
                onCheckedChange = {
                    Settings.autoTranslate = it
                    if (it) {
                        val tab = vm.current
                        if (tab != null && tab.url.startsWith("http") && !tab.url.contains("translate.google")) {
                            tab.webView?.loadUrl(Settings.pageTranslateUrl(tab.url))
                        }
                    }
                }
            )
        }
        Spacer(Modifier.height(14.dp))

        TextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.fillMaxWidth().height(110.dp),
            label = "输入或粘贴要翻译的文本",
            useLabelAsPlaceholder = true,
            maxLines = 4
        )
        Spacer(Modifier.height(8.dp))
        Row {
            Button(
                onClick = {
                    loading = true; result = ""
                    scope.launch {
                        result = try { Translator.translate(input) } catch (e: Exception) { "出错：${e.message}" }
                        loading = false
                    }
                },
                enabled = !loading && input.isNotBlank()
            ) { Text(if (loading) "翻译中…" else "翻译", fontSize = MiuixTheme.textStyles.button.fontSize) }
            Spacer(Modifier.width(8.dp))
            TextButton(
                text = "提取本页正文翻译",
                onClick = {
                    val tab = vm.current ?: return@TextButton
                    loading = true; result = ""
                    vm.extractPageText(tab) { text ->
                        scope.launch {
                            result = try { Translator.translate(text.take(6000)) } catch (e: Exception) { "出错：${e.message}" }
                            loading = false
                        }
                    }
                },
                enabled = !loading
            )
        }
        if (result.isNotEmpty()) {
            Spacer(Modifier.height(12.dp))
            Column(Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState())) {
                Text(
                    result,
                    modifier = Modifier.a11yLive(),
                    fontSize = MiuixTheme.textStyles.body1.fontSize,
                    color = MiuixTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private data class Attachment(val name: String, val mime: String, val text: String?, val imageBytes: ByteArray?)

@Composable
private fun ChatPane(vm: BrowserViewModel, onOpenSettings: () -> Unit, prefill: String? = null) {
    var messages by remember { mutableStateOf(listOf<ChatMsg>()) }
    var input by remember { mutableStateOf(prefill.orEmpty()) }
    var loading by remember { mutableStateOf(false) }
    var usePage by remember { mutableStateOf(true) }
    var attachment by remember { mutableStateOf<Attachment?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val context = androidx.compose.ui.platform.LocalContext.current

    val pickFile = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val cr = context.contentResolver
                val mime = cr.getType(uri) ?: "application/octet-stream"
                val name = run {
                    var n = "附件"
                    cr.query(uri, null, null, null, null)?.use { c ->
                        val i = c.getColumnIndex(android.provider.OpenableColumns.DISPLAY_NAME)
                        if (c.moveToFirst() && i >= 0) n = c.getString(i) ?: n
                    }
                    n
                }
                attachment = when {
                    mime.startsWith("image/") -> {
                        // 压缩到最长边 1024，JPEG 80，控制请求体大小
                        val raw = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                        val bmp = android.graphics.BitmapFactory.decodeByteArray(raw, 0, raw.size)
                        if (bmp == null) null else {
                            val scale = minOf(1f, 1024f / maxOf(bmp.width, bmp.height))
                            val scaled = if (scale < 1f) android.graphics.Bitmap.createScaledBitmap(
                                bmp, (bmp.width * scale).toInt(), (bmp.height * scale).toInt(), true) else bmp
                            val baos = java.io.ByteArrayOutputStream()
                            scaled.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, baos)
                            Attachment(name, "image/jpeg", null, baos.toByteArray())
                        }
                    }
                    else -> {
                        val bytes = cr.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching
                        // 判断是否为文本：UTF-8 解码后无可疑控制字符则视为文本
                        val asText = runCatching { String(bytes, Charsets.UTF_8) }.getOrNull()
                        val isText = asText != null && bytes.size <= 2_000_000 &&
                            asText.count { it.code < 9 || (it.code in 14..31) } < asText.length / 100 + 4
                        if (isText) {
                            Attachment(name, mime, asText.take(6000), null)
                        } else {
                            // 二进制/其他类型：保存到浏览器专属附件目录
                            val dir = java.io.File(context.getExternalFilesDir(null), "attachments").apply { mkdirs() }
                            val out = java.io.File(dir, "${System.currentTimeMillis()}_$name")
                            out.writeBytes(bytes)
                            Attachment(name, mime, "（二进制文件已保存到本地：${out.absolutePath}）", null)
                        }
                    }
                }
            }
        }
    }

    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "AI 对话",
                fontSize = MiuixTheme.textStyles.subtitle.fontSize,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "模型：${Settings.aiModel.ifBlank { "未配置" }}",
                fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                maxLines = 1
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            // 高频切换项改用可点胶囊，避免 TextButton 的固定高度把行拉高
            ChatToggle(text = if (usePage) "携带当前页面上下文" else "不携带页面上下文", active = usePage) {
                usePage = !usePage
            }
            Spacer(Modifier.width(6.dp))
            ChatToggle(text = if (Settings.aiWebTools) "可操作网页" else "仅聊天", active = Settings.aiWebTools) {
                Settings.aiWebTools = !Settings.aiWebTools
            }
        }
        // 常用问法：一键填入，「这是什么 / 这篇讲什么」不用手打
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())) {
            listOf(
                "这是什么？",
                "这篇页面在讲什么？",
                "总结一下要点",
                "把这段翻译成中文"
            ).forEach { q ->
                ChatToggle(text = q) { input = q }
                Spacer(Modifier.width(6.dp))
            }
        }
        if (Settings.aiKey.isBlank()) {
            Text("未配置 AI Key", color = MiuixTheme.colorScheme.error)
            TextButton(text = "前往设置", onClick = onOpenSettings)
            return@Column
        }
        LazyColumn(
            state = listState,
            // 高度自适应面板剩余空间：键盘弹出时自动收窄，不会把面板撑高
            modifier = Modifier.fillMaxWidth().weight(1f, fill = false).heightIn(min = 120.dp, max = 300.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(messages, key = { it.id }) { m ->
                if (m.role == "step") {
                    // 工具执行痕迹：让用户看得见 AI 正在动网页
                    Text(
                        m.content,
                        fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                        color = MiuixTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                } else {
                    val isUser = m.role == "user"
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        MxCard(
                            modifier = Modifier.widthIn(max = 300.dp),
                            cornerRadius = 12.dp,
                            glass = true,
                            tone = if (isUser) GlassTone.Thick else GlassTone.Regular,
                            tint = if (isUser) MiuixTheme.colorScheme.primary else null
                        ) {
                            Text(
                                m.content,
                                modifier = Modifier.padding(10.dp),
                                fontSize = MiuixTheme.textStyles.body2.fontSize,
                                color = if (isUser) MiuixTheme.colorScheme.onPrimaryContainer
                                else MiuixTheme.colorScheme.onSurfaceContainerHigh
                            )
                        }
                    }
                }
            }
            if (loading) {
                item {
                    Text(
                        "思考中…",
                        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                        color = MiuixTheme.colorScheme.primary
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))

        // ---------- 待发送附件提示 ----------
        attachment?.let { att ->
            MxCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 10.dp,
                insideMargin = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                glass = true,
                tone = GlassTone.Thin
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        att.name +
                            (att.text?.let { "（${it.length}字）" } ?: ""),
                        fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                        color = MiuixTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1
                    )
                    TextButton(text = "移除", onClick = { attachment = null })
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // ---------- 输入行：附件 + 输入框 + 发送（高度固定，键盘不会拉伸输入框） ----------
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            // 附件按钮：圆形可点区
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                    .clickable { pickFile.launch("*/*") },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MiuixIcons.Regular.Add,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            // BasicTextField + 装饰盒：绕开 OutlinedTextField 280dp 最小宽度导致的横向溢出
            Box(
                Modifier
                    .weight(1f)
                    .height(76.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MiuixTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                if (input.isEmpty()) {
                    Text(
                        "问点什么…",
                        fontSize = MiuixTheme.textStyles.body1.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                }
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    // 高度固定（竖框）：文字多了在框内滚动，不会被键盘或内容撑高
                    modifier = Modifier.fillMaxSize(),
                    textStyle = MiuixTheme.textStyles.body1.copy(
                        color = MiuixTheme.colorScheme.onSurface
                    ),
                    maxLines = 3,
                    enabled = !loading
                )
            }
            Spacer(Modifier.width(6.dp))
            Button(
                onClick = {
                    val q = input.trim()
                    val att = attachment
                    if (q.isEmpty() && att == null) return@Button
                    input = ""
                    attachment = null
                    val shown = q + (att?.let { "\n[附件：${it.name}]" } ?: "")
                    messages = messages + ChatMsg("user", shown)
                    loading = true
                    scope.launch {
                        val answer = try {
                            if (att?.imageBytes != null) {
                                AiClient.chatWithImage(q, att.imageBytes, att.mime)
                            } else {
                                val qFull = if (att?.text != null)
                                    "【附件 ${att.name} 内容】\n${att.text}\n\n【问题】\n$q" else q
                                val tab = vm.current
                                var asked = qFull
                                if (usePage && tab != null && att == null) {
                                    var pageText = ""
                                    var done = false
                                    vm.extractPageText(tab) { t -> pageText = t; done = true }
                                    var wait = 0
                                    while (!done && wait < 50) { kotlinx.coroutines.delay(100); wait++ }
                                    if (pageText.length > 100) {
                                        asked = "【当前网页《${tab.title}》内容】\n${pageText.take(4000)}\n\n【问题】\n$qFull"
                                    }
                                }
                                // 历史对话（跳过工具痕迹）一起带上，保持多轮连贯
                                val history = messages
                                    .filter { it.role == "user" || it.role == "assistant" }
                                    .takeLast(8)
                                    .map { AiClient.Msg(it.role, it.content) }
                                val req = listOf(AiClient.Msg("system", Settings.aiPrompt)) +
                                    history + AiClient.Msg("user", asked)
                                AiClient.chatAgent(
                                    messages = req,
                                    enableTools = Settings.aiWebTools,
                                    onStep = { step ->
                                        messages = messages + ChatMsg("step", step.summary)
                                        listState.animateScrollToItem(messages.size - 1)
                                    },
                                    executor = { name, args -> vm.aiTool(name, args) }
                                ).text
                            }
                        } catch (e: Exception) { "出错：${e.message}" }
                        messages = messages + ChatMsg("assistant", answer)
                        loading = false
                        listState.animateScrollToItem(messages.size - 1)
                    }
                },
                enabled = !loading,
                modifier = Modifier.height(52.dp)
            ) { Text("发送", fontSize = MiuixTheme.textStyles.button.fontSize) }
        }
    }
}

/** 小号可点胶囊：用于对话面板里的开关项与常用问法，避免按钮把行高撑大 */
@Composable
private fun ChatToggle(text: String, active: Boolean = false, onClick: () -> Unit) {
    MxCard(
        modifier = Modifier.height(34.dp),
        cornerRadius = 17.dp,
        insideMargin = PaddingValues(horizontal = 12.dp),
        glass = true,
        tone = GlassTone.Thin
    ) {
        Row(
            Modifier.fillMaxSize().clickable(onClick = onClick),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (active) {
                Icon(
                    imageVector = MiuixIcons.Regular.Ok,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.padding(end = 4.dp).size(14.dp)
                )
            }
            Text(
                text,
                fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                color = MiuixTheme.colorScheme.primary,
                maxLines = 1
            )
        }
    }
}