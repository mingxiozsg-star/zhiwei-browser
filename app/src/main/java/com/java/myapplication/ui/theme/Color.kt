package com.java.myapplication.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * 中性色板 —— 对齐 Miuix 组件库的默认取值。
 *
 * 曾经这里是品牌色（靛蓝 Indigo / 青绿 Teal / 樱粉 Pink / 板岩 Slate），
 * 那套颜色和 Miuix 自带的色板是两套体系，混用后同一个界面里会出现
 * 两种蓝、两种灰，观感就是「有以前的残留色彩」。
 *
 * 现在统一为：系统蓝 primary (#3482FF) + 中性灰阶，
 * 数值取自 Miuix 的 lightColorScheme / darkColorScheme，保证两边一致。
 */

// 系统蓝（Miuix 默认 primary）
val BrandBlue = Color(0xFF3482FF)
val BrandBlueDark = Color(0xFF5D9BFF)
val BrandBlueLight = Color(0xFFAECDFF)
val BrandBlueContainer = Color(0xFFEAF2FF)

// 错误色（Miuix 默认 error）
val BrandRed = Color(0xFFE94634)

// 亮色中性阶
val Neutral0 = Color(0xFFFFFFFF)
val Neutral50 = Color(0xFFF7F7F7)
val Neutral100 = Color(0xFFF0F0F0)
val Neutral200 = Color(0xFFE8E8E8)
val Neutral300 = Color(0xFFD9D9D9)
val Neutral400 = Color(0xFFB2B2B2)
val Neutral600 = Color(0xFF707070)
val Neutral700 = Color(0xFF303030)
val Neutral900 = Color(0xFF1A1A1A)
val Neutral1000 = Color(0xFF000000)

// 暗色中性阶（Miuix darkColorScheme 一带的灰，不偏蓝）
val DarkBg = Color(0xFF1A1A1A)
val DarkSurface = Color(0xFF242424)
val DarkContainer = Color(0xFF2E2E2E)
val DarkDivider = Color(0xFF3A3A3A)
val DarkOnSurface = Color(0xFFEDEDED)
val DarkOnSurfaceDim = Color(0xFFB0B0B0)
