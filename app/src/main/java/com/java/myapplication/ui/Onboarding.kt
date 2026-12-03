package com.java.myapplication.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.java.myapplication.Settings
import com.java.myapplication.ui.miuix.MxCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Home
import top.yukonga.miuix.kmp.icon.extended.Lock
import top.yukonga.miuix.kmp.icon.extended.MindMap
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.theme.MiuixTheme

// 旧版这里是 Material 2 的 Indigo500 + Cyan500（#3F51B5 / #00BCD4），
// 那两个色和组件库的系统蓝完全不是一个体系，属于「旧残留」。
// 统一改成 Miuix 默认 primary 的同色阶。
private val BrandGradient = Brush.verticalGradient(
    listOf(Color(0xFF3482FF), Color(0xFF5D9BFF))
)

// ==================== 开屏动画 ====================
@Composable
fun SplashScreen(onDone: () -> Unit) {
    var stage by remember { mutableStateOf(0) }
    LaunchedEffect(Unit) {
        stage = 1
        delay(1400)
        onDone()
    }
    val logoScale by animateFloatAsState(
        targetValue = if (stage == 1) 1f else 0.3f,
        animationSpec = spring(dampingRatio = 0.55f), label = "logoScale"
    )
    val logoAlpha by animateFloatAsState(
        targetValue = if (stage == 1) 1f else 0f,
        animationSpec = tween(500), label = "logoAlpha"
    )
    Box(
        Modifier.fillMaxSize().background(BrandGradient),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(96.dp).scale(logoScale).alpha(logoAlpha)
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "知",
                    fontSize = MiuixTheme.textStyles.title1.fontSize * 2.2f,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(20.dp))
            AnimatedVisibility(
                visible = stage == 1,
                enter = fadeIn(tween(600, delayMillis = 300)) +
                        slideInVertically(tween(600, delayMillis = 300)) { it / 2 }
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "知微浏览器",
                        fontSize = MiuixTheme.textStyles.title1.fontSize * 1.35f,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "见微知著 · 简洁高效",
                        fontSize = MiuixTheme.textStyles.body2.fontSize,
                        color = Color.White.copy(alpha = 0.75f)
                    )
                }
            }
        }
    }
}

// ==================== 厂商选择（设置页与引导页共用） ====================
@Composable
fun AiProviderPicker() {
    var expanded by remember { mutableStateOf(false) }
    Settings.version.intValue // 订阅设置变更

    Box {
        // 触发卡片：整块可点，点击后弹出 Miuix 列表浮层
        MxCard(
            modifier = Modifier.fillMaxWidth(),
            cornerRadius = 12.dp,
            insideMargin = PaddingValues(0.dp),
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable { expanded = true }
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "AI 厂商",
                        fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                    )
                    Text(
                        Settings.aiProvider,
                        fontSize = MiuixTheme.textStyles.body1.fontSize,
                        color = MiuixTheme.colorScheme.onSurface
                    )
                }
                Text(
                    "▾",
                    fontSize = MiuixTheme.textStyles.title3.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantActions
                )
            }
        }

        // Miuix 没有 Material3 的上下文 DropdownMenu；
        // 且 ListPopup 依赖锚点定位，弹层改由根宿主渲染后锚点会失真，故用居中的 OverlayDialog
        OverlayDialog(
            show = expanded,
            title = "选择 AI 厂商",
            enableWindowDim = false,
            onDismissRequest = { expanded = false }
        ) {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                Settings.AI_PROVIDERS.forEach { p ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                expanded = false
                                Settings.aiProvider = p.first
                                if (p.second.isNotEmpty()) {
                                    Settings.aiBase = p.second
                                    Settings.aiModel = p.third
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            p.first,
                            fontSize = MiuixTheme.textStyles.body1.fontSize,
                            fontWeight = if (Settings.aiProvider == p.first) FontWeight.Medium
                            else FontWeight.Normal,
                            color = if (Settings.aiProvider == p.first) MiuixTheme.colorScheme.primary
                            else MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

// ==================== 首次使用引导页 ====================
@Composable
fun OnboardingScreen(onDone: () -> Unit) {
    val pagerState = rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(
        listOf(
            MiuixTheme.colorScheme.background,
            MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.4f)
        )
    ))) {
        Column(Modifier.fillMaxSize()) {
            // 跳过
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                if (pagerState.currentPage < 2) {
                    TextButton(text = "跳过", onClick = onDone)
                }
            }
            HorizontalPager(state = pagerState, modifier = Modifier.weight(1f)) { page ->
                when (page) {
                    0 -> OnboardPage(
                        icon = MiuixIcons.Regular.Home, title = "欢迎使用知微浏览器",
                        lines = listOf("简洁高效的浏览体验", "无广告打扰，轻量流畅", "自定义主页与壁纸")
                    )
                    1 -> OnboardPage(
                        icon = MiuixIcons.Regular.MindMap, title = "内置 AI 助手",
                        lines = listOf("网页一键总结", "整页翻译，翻页持续生效", "随时与 AI 对话")
                    )
                    else -> OnboardAiPage(onDone)
                }
            }
            // 指示点 + 按钮
            Row(
                Modifier.fillMaxWidth().padding(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center) {
                    repeat(3) { i ->
                        val active = pagerState.currentPage == i
                        val w by animateFloatAsState(if (active) 22f else 8f, tween(250), label = "dot")
                        Box(
                            Modifier.padding(4.dp).height(8.dp).width(w.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MiuixTheme.colorScheme.primary
                                    else MiuixTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                                )
                        )
                    }
                }
                if (pagerState.currentPage < 2) {
                    Button(
                        onClick = {
                            scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                        }
                    ) {
                        Text("下一步", fontSize = MiuixTheme.textStyles.button.fontSize)
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardPage(icon: ImageVector, title: String, lines: List<String>) {
    var show by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { show = true }

    // 呼吸浮动动画
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "pulse")
    val pulse by transition.animateFloat(
        initialValue = 1f, targetValue = 1.08f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1400, easing = FastOutSlowInEasing),
            androidx.compose.animation.core.RepeatMode.Reverse
        ), label = "pulseScale"
    )

    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(visible = show, enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 }) {
            Box(
                Modifier.size(120.dp).scale(pulse)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(
                        MiuixTheme.colorScheme.primary.copy(alpha = 0.25f),
                        MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.2f)
                    ))),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    Modifier.size(96.dp).clip(CircleShape)
                        .background(Brush.linearGradient(listOf(
                            MiuixTheme.colorScheme.primary,
                            MiuixTheme.colorScheme.primaryVariant
                        ))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MiuixTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(56.dp)
                    )
                }
            }
        }
        Spacer(Modifier.height(28.dp))
        AnimatedVisibility(visible = show, enter = fadeIn(tween(500, 150)) + slideInVertically(tween(500, 150)) { it / 3 }) {
            Text(
                title,
                fontSize = MiuixTheme.textStyles.title1.fontSize * 1.25f,
                fontWeight = FontWeight.SemiBold,
                color = MiuixTheme.colorScheme.onBackground
            )
        }
        Spacer(Modifier.height(24.dp))
        lines.forEachIndexed { i, line ->
            AnimatedVisibility(
                visible = show,
                enter = fadeIn(tween(450, 250 + i * 120)) + slideInVertically(tween(450, 250 + i * 120)) { it / 3 }
            ) {
                MxCard(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    cornerRadius = 14.dp,
                    insideMargin = PaddingValues(0.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Icon(MiuixIcons.Regular.Ok, null, tint = MiuixTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(12.dp))
                        Text(
                            line,
                            fontSize = MiuixTheme.textStyles.body1.fontSize,
                            color = MiuixTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardAiPage(onDone: () -> Unit) {
    var show by remember { mutableStateOf(false) }
    var key by remember { mutableStateOf(Settings.aiKey) }
    LaunchedEffect(Unit) { show = true }
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        AnimatedVisibility(visible = show, enter = fadeIn(tween(500)) + slideInVertically(tween(500)) { it / 3 }) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = MiuixIcons.Regular.Lock,
                    contentDescription = null,
                    tint = MiuixTheme.colorScheme.primary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "配置 AI 服务",
                    fontSize = MiuixTheme.textStyles.title1.fontSize * 1.15f,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onBackground
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "选择厂商自动填入 API 地址与模型，Key 需自行填写；也可使用第三方中转站",
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary
                )
            }
        }
        Spacer(Modifier.height(20.dp))
        AnimatedVisibility(visible = show, enter = fadeIn(tween(500, 200))) {
            Column {
                AiProviderPicker()
                Spacer(Modifier.height(12.dp))
                TextField(
                    value = key,
                    onValueChange = { key = it; Settings.aiKey = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = "API Key",
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation()
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onDone,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("开始使用", fontSize = MiuixTheme.textStyles.button.fontSize)
                }
            }
        }
    }
}