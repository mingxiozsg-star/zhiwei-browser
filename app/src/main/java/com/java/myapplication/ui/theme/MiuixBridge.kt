package com.java.myapplication.ui.theme

import androidx.compose.runtime.Composable
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme

/**
 * Miuix 主题（MIUI / HyperOS 视觉）。
 *
 * 配色策略：**一律使用组件库自带的默认色板**，不再用自定义品牌色覆写。
 *
 * 为什么改：之前这里把 Miuix 的每一个色槽都替换成了品牌靛蓝 / 青绿 / 樱粉，
 * 结果是「同一屏里两种色系打架」—— Miuix 组件显示靛蓝，Material3 组件显示
 * 另一套，弹窗、滑块、开关各自不同色。用户看到的就是「以前的残留色彩」。
 *
 * 现在两个设计系统都回到中性色 + 系统蓝（primary = #3482FF），
 * 深色模式是中性灰（surface #1F1F1F 一带），不再偏蓝紫。
 */
@Composable
fun ZhiweiMiuixTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    MiuixTheme(
        colors = if (darkTheme) darkColorScheme() else lightColorScheme(),
        content = content
    )
}
