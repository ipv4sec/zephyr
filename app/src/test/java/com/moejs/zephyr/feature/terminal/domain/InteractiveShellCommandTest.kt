package com.moejs.zephyr.feature.terminal.domain

import org.junit.Assert.*
import org.junit.Test

class InteractiveShellCommandTest {
    @Test
    fun bashUsesItsRcFile() {
        val command = interactiveShellCommand("/bin/bash", true)
        assertTrue(command.contains("ZEPHYR_SHELL_FAMILY=bash"))
        assertTrue(command.endsWith("exec '/bin/bash' --rcfile /root/.zephyr/terminal.rc -i"))
    }

    @Test
    fun shDetectsBusyboxAndUsesEnv() {
        val command = interactiveShellCommand("/bin/sh", true)
        assertTrue(command.contains("readlink '/bin/sh'"))
        assertTrue(command.contains("ENV=/root/.zephyr/terminal.rc"))
        assertTrue(command.endsWith("exec '/bin/sh' -i"))
        assertTrue(interactiveShellCommand("/bin/ash", true).contains("ZEPHYR_SHELL_FAMILY=ash"))
        assertTrue(interactiveShellCommand("/bin/dash", true).contains("ZEPHYR_SHELL_FAMILY=sh"))
    }

    @Test
    fun customShellAndMissingRcKeepNormalShellStartup() {
        assertEquals("cd ~/workspace 2>/dev/null; export ENV=/etc/profile; exec '/bin/zsh'",
            interactiveShellCommand("/bin/zsh", true))
        assertEquals("cd ~/workspace 2>/dev/null; export ENV=/etc/profile; exec '/bin/sh'",
            interactiveShellCommand("/bin/sh", false))
    }

    @Test
    fun startupNeverInvokesProvisioning() {
        listOf("/bin/bash", "/bin/sh", "/bin/ash", "/bin/dash", "/bin/zsh").forEach {
            assertFalse(interactiveShellCommand(it, true).contains("provision.sh"))
        }
    }
}
