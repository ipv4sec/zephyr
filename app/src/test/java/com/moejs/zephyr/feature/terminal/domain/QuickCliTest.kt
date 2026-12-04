package com.moejs.zephyr.feature.terminal.domain

import org.junit.Assert.*
import org.junit.Test

class QuickCliTest {
    @Test
    fun recognizesForegroundShellInSamePtySession() {
        val proot = TerminalProcessStat.parse("10 (lib proot) S 1 10 10 34816 11 0")!!
        val shell = TerminalProcessStat.parse("11 (sh) S 10 11 10 34816 11 0")!!
        assertTrue(proot.hasForegroundShell(shell))
        assertFalse(proot.hasForegroundShell(shell.copy(name = "codex")))
        assertFalse(proot.hasForegroundShell(shell.copy(session = 20)))
        assertFalse(proot.hasForegroundShell(shell.copy(group = 20)))
        assertFalse(proot.copy(foregroundGroup = -1).hasForegroundShell(shell))
    }

    @Test
    fun parsesCommWithParenthesesAndRejectsMalformedStat() {
        val stat = TerminalProcessStat.parse("10 (weird ) name) S 1 10 10 34816 11 0")!!
        assertEquals("weird ) name", stat.name)
        assertEquals(11, stat.foregroundGroup)
        assertNull(TerminalProcessStat.parse("10 (sh) S"))
    }

    @Test
    fun idlePromptRejectsPendingInputOrContinuation() {
        assertTrue(isIdleShellPrompt("# ", ""))
        assertTrue(isIdleShellPrompt("root@localhost:~/workspace# ", ""))
        assertTrue(isIdleShellPrompt("~/workspace # ", ""))
        assertTrue(isIdleShellPrompt("$ ", "  "))
        assertFalse(isIdleShellPrompt("# echo test", ""))
        assertFalse(isIdleShellPrompt("# echo #", ""))
        assertFalse(isIdleShellPrompt("# ", "echo test"))
        assertFalse(isIdleShellPrompt("> ", ""))
    }

    @Test
    fun commandsCheckBeforeRunningInstaller() {
        QuickCli.entries.forEach { cli ->
            val command = cli.launchCommand()
            assertTrue(command.startsWith("if command -v ${cli.executable}"))
            assertTrue(command.contains("then ${cli.executable};"))
            assertTrue(command.contains("sh /root/.zephyr/launch-cli.sh ${cli.executable}; fi"))
        }
    }
}
