package com.java.myapplication.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.java.myapplication.BrowserViewModel
import com.java.myapplication.DlStatus
import com.java.myapplication.DlTask
import com.java.myapplication.Downloader
import com.java.myapplication.UpdateChecker
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Close
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 更新中心：品牌 LOGO 动态背景 + 检查更新 + 应用内下载进度。
 *
 * - 使用内置流式下载引擎（Downloader）直接落地，进度实时显示，不再跳出应用；
 * - 若用户在设置中把下载引擎切成系统/第三方下载器，则只做投递并给出提示；
 * - 全屏形态（onBack != null）供「关于页下滑」与「软件更新」入口复用。
 */

/** 品牌 LOGO：靛蓝→青渐变圆牌 + 白色 Z；animated 时叠加旋转光环与呼吸缩放 */
@Composable
fun ZhiweiLogo(size: Dp, animated: Boolean = false, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "zhiweiLogo")
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(7000, easing = LinearEasing)),
        label = "rotation"
    )
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(tween(2000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        if (animated) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer {
                        scaleX = pulse; scaleY = pulse; rotationZ = rotation; alpha = 0.8f
                    }
                    .background(
                        Brush.sweepGradient(
                            listOf(
                                Color(0x006EE7F9), Color(0xFF6EE7F9), Color(0x006EE7F9),
                                Color(0xFFA5B4FC), Color(0x006EE7F9)
                            )
                        ),
                        CircleShape
                    )
            )
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { scaleX = pulse; scaleY = pulse }
                    .background(
                        Brush.radialGradient(listOf(Color(0x4DFFFFFF), Color(0x00FFFFFF))),
                        CircleShape
                    )
            )
        }
        Box(
            Modifier.fillMaxSize().clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFF4F46E5), Color(0xFF0EA5E9)))),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "Z",
                color = Color.White,
                fontSize = (size.value * 0.52f).sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** 动态渐变背景：底色缓慢流动 + 两团呼吸光斑（绘制在自身尺寸内，不额外占用内存） */
@Composable
fun AnimatedGradientBackdrop(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "backdrop")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "shift"
    )
    Box(
        modifier.drawBehind {
            drawRect(
                Brush.linearGradient(
                    listOf(Color(0xFF4338CA), Color(0xFF6D28D9), Color(0xFFBE185D)),
                    start = Offset(0f, 0f),
                    end = Offset(size.width * (0.85f + 0.3f * t), size.height)
                )
            )
            val r = size.minDimension * 0.85f
            val c1 = Offset(size.width * (0.18f + 0.6f * t), size.height * 0.16f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0x59F0ABFC), Color(0x00F0ABFC)), center = c1, radius = r),
                radius = r, center = c1
            )
            val c2 = Offset(size.width * (0.88f - 0.5f * t), size.height * 0.84f)
            drawCircle(
                Brush.radialGradient(listOf(Color(0x4D67E8F9), Color(0x0067E8F9)), center = c2, radius = r * 0.9f),
                radius = r * 0.9f, center = c2
            )
        }
    )
}

/** 检查更新：走多通道（直连 + 多个加速代理），任一通道可用即返回 */
private suspend fun fetchLatestRelease(): com.java.myapplication.ReleaseInfo =
    com.java.myapplication.UpdateChecker.latest()

/** 更新中心整页：LOGO 动态背景居中、版本号、底部跳转更新按钮 + 下载进度 */
@Composable
fun UpdateCenterPage(progress: Float, vm: BrowserViewModel, onBack: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val cur = com.java.myapplication.BuildConfig.VERSION_NAME

    var checking by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    var notes by remember { mutableStateOf<String?>(null) }
    var apkUrl by remember { mutableStateOf<String?>(null) }
    var mirrors by remember { mutableStateOf<List<String>>(emptyList()) }
    var channel by remember { mutableStateOf<String?>(null) }
    var tag by remember { mutableStateOf<String?>(null) }
    var taskId by remember { mutableStateOf<Long?>(null) }
    var dispatched by remember { mutableStateOf(false) }

    val task = taskId?.let { id -> Downloader.tasks.firstOrNull { it.id == id } }
    val external = com.java.myapplication.Settings.dlEngine != 0

    fun check() {
        if (checking) return
        checking = true; msg = null; notes = null; apkUrl = null; tag = null; dispatched = false; taskId = null
        scope.launch {
            runCatching { fetchLatestRelease() }
                .onSuccess { info ->
                    checking = false
                    tag = info.tag.ifBlank { null }
                    mirrors = info.apkMirrors
                    channel = info.source
                    notes = prettyNotes(info.note)
                    val latest = info.tag
                    if (latest.isNotBlank() && UpdateChecker.isNewer(latest, cur)) {
                        apkUrl = info.apkUrl
                        msg = if (info.apkUrl.isNullOrBlank()) "发现新版本 v$latest，但该版本没有安装包"
                        else "发现新版本 v$latest"
                    } else {
                        // 本地比线上还新（自己编译的版本）时不要提示「新版本」
                        apkUrl = null
                        msg = "已是最新版本（v$cur）"
                    }
                }
                .onFailure {
                    checking = false
                    msg = "检查失败：${it.message}"
                }
        }
    }

    if (onBack != null) BackHandler { onBack() }

    val p = progress.coerceIn(0f, 1f)
    val heroOffset = with(LocalDensity.current) {
        (LocalConfiguration.current.screenHeightDp * 0.2f).dp.toPx()
    }

    Box(
        Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }
    ) {
        // 背景：从信息栏位置向下展开，避免整块硬切
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                alpha = p
                scaleX = 0.88f + 0.12f * p
                scaleY = 0.5f + 0.5f * p
                transformOrigin = TransformOrigin(0.5f, 0f)
            }
        ) { AnimatedGradientBackdrop(Modifier.fillMaxSize()) }
        if (onBack != null) {
            // 关闭键：字形替代 Material Icon
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBack)
                    .graphicsLayer { alpha = ((p - 0.45f) / 0.55f).coerceIn(0f, 1f) },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = MiuixIcons.Regular.Close,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        Column(
            Modifier.fillMaxSize().padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))
            // LOGO 与版本：从信息栏 LOGO 的位置放大着落，形成同一条运动轨迹
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = p
                    val s = 1f + 0.55f * (1f - p)
                    scaleX = s; scaleY = s
                    translationY = -(1f - p) * heroOffset
                }
            ) {
                ZhiweiLogo(118.dp, animated = true)
                Spacer(Modifier.height(22.dp))
                Text(
                    "zhiwei browser",
                    fontSize = MiuixTheme.textStyles.title1.fontSize * 1.5f,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    "V$cur · ${com.java.myapplication.BuildConfig.BUILD_TIME}",
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    color = Color.White.copy(alpha = 0.85f)
                )
                tag?.let {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "最新版本：v$it" + (channel?.let { c -> "（通道 $c）" } ?: ""),
                        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                        color = Color.White
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
            msg?.let {
                Spacer(Modifier.height(14.dp))
                Text(
                    it,
                    fontSize = MiuixTheme.textStyles.body1.fontSize,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { alpha = p * p }
                )
            }
            notes?.let {
                Spacer(Modifier.height(10.dp))
                Text(
                    it,
                    fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                    maxLines = 8,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    modifier = Modifier.graphicsLayer { alpha = p * p }
                )
            }
            Spacer(Modifier.weight(1f))
            Column(
                Modifier.fillMaxWidth().graphicsLayer {
                    alpha = p
                    translationY = (1f - p) * 90.dp.toPx()
                },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                task?.let {
                    UpdateProgress(task)
                    Spacer(Modifier.height(14.dp))
                }
                if (task == null && dispatched) {
                    Text(
                        "已交给${if (external) "外部下载器" else "下载引擎"}下载，进度可在其应用中查看",
                        fontSize = MiuixTheme.textStyles.footnote1.fontSize,
                        color = Color.White.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(12.dp))
                }
                val label = when {
                    checking -> "检查中…"
                    task == null -> if (apkUrl != null) "下载新版本${tag?.let { " v$it" } ?: ""}" else "检查更新"
                    task.status == DlStatus.DONE -> "安装更新"
                    task.status == DlStatus.PAUSED -> "继续下载"
                    task.status == DlStatus.FAILED -> "重试下载"
                    task.status == DlStatus.CANCELED -> "重新下载"
                    else -> "暂停下载"
                }
                Surface(
                    onClick = {
                        when {
                            task == null -> {
                                val url = apkUrl
                                if (url == null) {
                                    check()
                                } else {
                                    val name = "zhiwei-browser-v${tag ?: cur}.apk"
                                    vm.startDownloadDirect(
                                        context, url, name, "application/vnd.android.package-archive",
                                        mirrors.ifEmpty { UpdateChecker.mirrorUrls(url) }
                                    )
                                    val t = Downloader.tasks.firstOrNull { task -> task.url == url }
                                    if (t != null) taskId = t.id else dispatched = true
                                }
                            }
                            task.status == DlStatus.DONE -> Downloader.installApk(context, task)
                            task.status == DlStatus.PAUSED -> Downloader.resume(context, task)
                            task.status == DlStatus.FAILED || task.status == DlStatus.CANCELED ->
                                Downloader.retry(context, task)
                            else -> Downloader.pause(task)
                        }
                    },
                    color = Color.White,
                    shape = RoundedCornerShape(28.dp),
                    modifier = Modifier.fillMaxWidth().height(54.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            label,
                            fontSize = MiuixTheme.textStyles.button.fontSize * 1.1f,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF4338CA)
                        )
                    }
                }
                Spacer(Modifier.height(34.dp))
            }
        }
    }
}

/** 内嵌下载进度条（更新页专用，白字适配深色渐变背景） */
@Composable
private fun UpdateProgress(task: DlTask) {
    val animated by animateFloatAsState(
        targetValue = task.progress,
        animationSpec = tween(220),
        label = "updateProgress"
    )
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            task.displayName,
            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            color = Color.White.copy(alpha = 0.9f),
            maxLines = 1
        )
        Spacer(Modifier.height(8.dp))
        val barColors = top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults.progressIndicatorColors(
            foregroundColor = Color.White,
            backgroundColor = Color.White.copy(alpha = 0.25f)
        )
        if (task.total > 0) {
            LinearProgressIndicator(
                progress = animated,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                colors = barColors,
                height = 8.dp
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(4.dp)),
                colors = barColors,
                height = 8.dp
            )
        }
        Spacer(Modifier.height(8.dp))
        val text = when {
            task.status == DlStatus.DONE -> "下载完成 ${humanSize(task.done)}，可安装更新"
            task.status == DlStatus.PAUSED -> "已暂停 ${(task.progress * 100).toInt()}%"
            task.status == DlStatus.FAILED -> "下载失败：${task.message ?: "网络错误"}"
            task.status == DlStatus.CANCELED -> "已取消"
            else -> buildString {
                append("${(task.progress * 100).toInt()}% · ${humanSize(task.done)}")
                if (task.total > 0) append(" / ${humanSize(task.total)}")
                if (task.speed > 0) append(" · ${humanSize(task.speed)}/s")
            }
        }
        Text(
            text,
            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            color = Color.White.copy(alpha = 0.92f),
            textAlign = TextAlign.Center
        )
    }
}

/**
 * 关于页顶部的「LOGO + 版本」板块：向下拖动即全屏展开更新中心。
 * 只消费向下的手势，向上滑动仍交给外层列表滚动，不抢滚动事件。
 */
@Composable
fun AboutUpdateHero(
    progress: Float,
    onPull: (Float) -> Unit,
    onSettle: () -> Unit,
    onOpen: () -> Unit
) {
    val threshold = with(LocalDensity.current) { 120.dp.toPx() }
    val p = progress.coerceIn(0f, 1f)

    Column(
        Modifier.fillMaxWidth()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var owned = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val dy = change.position.y - change.previousPosition.y
                        if (dy > 0f) {
                            owned = true
                            change.consume()
                            onPull(dy / threshold)
                        } else if (!owned) {
                            break   // 向上滑：交给外层列表滚动
                        } else {
                            onPull(dy / threshold)   // 回拉：进度同步回收
                        }
                    }
                    if (owned) onSettle()
                }
            }
            .graphicsLayer {
                translationY = p * 170.dp.toPx()
                alpha = (1f - p * 1.35f).coerceIn(0f, 1f)
                val s = 1f - 0.07f * p
                scaleX = s
                scaleY = s
            },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ZhiweiLogo(96.dp, animated = true)
        Spacer(Modifier.height(14.dp))
        Text(
            "zhiwei browser",
            fontSize = MiuixTheme.textStyles.title1.fontSize * 1.2f,
            fontWeight = FontWeight.SemiBold,
            color = MiuixTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "V${com.java.myapplication.BuildConfig.VERSION_NAME}",
            fontSize = MiuixTheme.textStyles.footnote1.fontSize,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary
        )
        Spacer(Modifier.height(16.dp))
        Surface(
            onClick = onOpen,
            color = MiuixTheme.colorScheme.primary,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier.width(180.dp).height(48.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    "检查更新",
                    fontSize = MiuixTheme.textStyles.button.fontSize,
                    fontWeight = FontWeight.Medium,
                    color = MiuixTheme.colorScheme.onPrimary
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "⌄",
                fontSize = MiuixTheme.textStyles.title3.fontSize,
                color = MiuixTheme.colorScheme.primary
            )
            Spacer(Modifier.width(4.dp))
            Text(
                "下拉进入更新中心",
                fontSize = MiuixTheme.textStyles.footnote2.fontSize,
                color = MiuixTheme.colorScheme.primary
            )
        }
    }
}

/** Release 说明转成可直接显示的一小段文字：去掉 markdown 记号并限长 */
private fun prettyNotes(md: String?): String? {
    val raw = md?.takeIf { it.isNotBlank() } ?: return null
    return raw.lines()
        .map { it.trim().trimStart('#', '-', '*', ' ').trim() }
        .filter { it.isNotEmpty() }
        .take(8)
        .joinToString("\n")
        .take(300)
        .ifBlank { null }
}