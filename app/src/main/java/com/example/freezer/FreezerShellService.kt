package com.example.freezer

import java.io.BufferedReader
import java.io.InputStreamReader
import kotlin.system.exitProcess

/**
 * Runs inside the privileged Shizuku (shell/root) process.
 * Strictly validates package names and uses argument arrays (no shell interpolation).
 */
class FreezerShellService : IFreezerShellService.Stub() {

    override fun destroy() {
        exitProcess(0)
    }

    override fun setPackageEnabled(packageName: String?, enabled: Boolean): Int {
        val pkg = packageName?.trim().orEmpty()
        if (!PACKAGE_REGEX.matches(pkg)) return -1
        return try {
            val cmd = if (enabled) {
                arrayOf("pm", "enable", "--user", "0", pkg)
            } else {
                arrayOf("pm", "disable-user", "--user", "0", pkg)
            }
            val process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
            process.inputStream.bufferedReader().use { it.readText() }
            val code = process.waitFor()
            if (code == 0) 0 else code
        } catch (_: Throwable) {
            -1
        }
    }

    override fun getPackageState(packageName: String?): Int {
        val pkg = packageName?.trim().orEmpty()
        if (!PACKAGE_REGEX.matches(pkg)) return -1
        return try {
            val target = "package:$pkg"
            if (hasExactLine(arrayOf("pm", "list", "packages", "-d", pkg), target)) {
                return STATE_FROZEN
            }
            if (hasExactLine(arrayOf("pm", "list", "packages", "-e", pkg), target)) {
                return STATE_ACTIVE
            }
            STATE_NOT_INSTALLED
        } catch (_: Throwable) {
            -1
        }
    }

    private fun hasExactLine(cmd: Array<String>, target: String): Boolean {
        val process = ProcessBuilder(*cmd).redirectErrorStream(true).start()
        val matched = BufferedReader(InputStreamReader(process.inputStream)).useLines { lines ->
            lines.any { it.trim() == target }
        }
        process.waitFor()
        return matched
    }

    companion object {
        const val STATE_NOT_INSTALLED = 0
        const val STATE_ACTIVE = 1
        const val STATE_FROZEN = 2
        private val PACKAGE_REGEX = Regex("^[a-zA-Z][a-zA-Z0-9_]*(\\.[a-zA-Z0-9_]+)+$")
    }
}
