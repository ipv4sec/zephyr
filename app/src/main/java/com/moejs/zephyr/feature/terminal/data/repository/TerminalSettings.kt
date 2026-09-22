package com.moejs.zephyr.feature.terminal.data.repository

import com.moejs.zephyr.feature.terminal.domain.font.TerminalFontManager
import com.moejs.zephyr.feature.terminal.domain.model.TerminalThemePreset

/** 终端渲染配置（配色/字号/光标/字体）：设置项已随轻量化退役，仅保留模型承载固定默认值。 */
data class TerminalSettings(
    val themeId: String = TerminalThemePreset.NOW_LIGHT.id,
    val fontSizeSp: Int = 12,
    val cursorStyle: Int = 0, // 0=Block, 1=Underline, 2=Bar
    /** 字体标识：空=系统等宽，TerminalFontManager.BUILTIN_PATH=内置 JetBrains Mono NL，其余为导入字体的绝对路径。 */
    val fontPath: String = TerminalFontManager.BUILTIN_PATH
) {
    val theme: TerminalThemePreset
        get() = TerminalThemePreset.findById(themeId)
}
