package com.moejs.zephyr.feature.terminal.domain

/** Only supported Bourne-family shells receive our read-only visual configuration. */
internal fun interactiveShellCommand(shell: String, rcAvailable: Boolean): String {
    val quoted = "'" + shell.replace("'", "'\\''") + "'"
    val prefix = "cd ~/workspace 2>/dev/null; "
    if (!rcAvailable) return prefix + "export ENV=/etc/profile; exec $quoted"

    return prefix + when (shell.substringAfterLast('/')) {
        "bash" -> "export ZEPHYR_SHELL_FAMILY=bash; exec $quoted --rcfile /root/.zephyr/terminal.rc -i"
        "ash" -> "export ZEPHYR_SHELL_FAMILY=ash ENV=/root/.zephyr/terminal.rc; exec $quoted -i"
        "sh" -> "case \$(readlink $quoted 2>/dev/null) in *busybox*|*ash) ZEPHYR_SHELL_FAMILY=ash;; *) ZEPHYR_SHELL_FAMILY=sh;; esac; " +
            "export ZEPHYR_SHELL_FAMILY ENV=/root/.zephyr/terminal.rc; exec $quoted -i"
        "dash" -> "export ZEPHYR_SHELL_FAMILY=sh ENV=/root/.zephyr/terminal.rc; exec $quoted -i"
        else -> "export ENV=/etc/profile; exec $quoted"
    }
}
