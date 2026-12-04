package com.moejs.zephyr.feature.terminal.domain

import androidx.annotation.StringRes
import com.moejs.zephyr.R

enum class QuickCli(val executable: String, @StringRes val labelRes: Int) {
    Codex("codex", R.string.terminal_cli_codex),
    Claude("claude", R.string.terminal_cli_claude);

    // 先在当前 shell 中检查，保留用户 PATH、别名、函数与当前工作目录。
    fun launchCommand(): String =
        "if command -v $executable >/dev/null 2>&1; then $executable; " +
            "else export PATH=\"\$PATH:/usr/local/bin:\$HOME/.local/bin\"; " +
            "sh /root/.zephyr/launch-cli.sh $executable; fi"
}

enum class QuickCliLaunchResult { Sent, Busy, Failed }

/** /proc/<pid>/stat 中和 PTY 前台进程组有关的字段。comm 可包含空格和括号。 */
internal data class TerminalProcessStat(
    val name: String,
    val group: Int,
    val session: Int,
    val tty: Int,
    val foregroundGroup: Int
) {
    companion object {
        fun parse(raw: String): TerminalProcessStat? {
            val start = raw.indexOf('(')
            val end = raw.lastIndexOf(')')
            if (start < 0 || end <= start) return null
            val fields = raw.substring(end + 1).trim().split(Regex("\\s+"))
            if (fields.size < 6) return null
            return TerminalProcessStat(
                raw.substring(start + 1, end),
                fields[2].toIntOrNull() ?: return null,
                fields[3].toIntOrNull() ?: return null,
                fields[4].toIntOrNull() ?: return null,
                fields[5].toIntOrNull() ?: return null
            )
        }
    }

    fun hasForegroundShell(foreground: TerminalProcessStat): Boolean =
        tty != 0 && foregroundGroup > 0 &&
            foreground.group == foregroundGroup && foreground.foregroundGroup == foregroundGroup &&
            foreground.session == session && foreground.tty == tty &&
            foreground.name in setOf("sh", "ash", "dash", "bash", "zsh", "ksh")
}

/** 不在可见的输入行已有文本时自动提交；不能识别的自定义提示符保守地拒绝。 */
internal fun isIdleShellPrompt(beforeCursor: String, afterCursor: String): Boolean =
    afterCursor.isBlank() && beforeCursor.trimEnd().matches(
        // 默认的 #/$，以及常见 user@host:path$、~/path # 提示符。
        Regex("""^(?:[\w.-]+@[\w.-]+:[^\s]*|(?:~|/)[^\s]*\s*)?[#$]$""")
    )
