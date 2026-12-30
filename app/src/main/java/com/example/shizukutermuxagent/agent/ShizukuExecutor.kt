package com.example.shizukutermuxagent.agent

import android.content.Context
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedReader
import java.io.InputStreamReader

class ShizukuExecutor(private val context: Context) {

    fun isShizukuInstalled(): Boolean = try {
        context.packageManager.getPackageInfo("moe.shizuku.privileged.api", 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /**
     * Executes a safe shell command via `sh -c` (or `rish -c` when Shizuku rish is present on PATH).
     * Verifies exit code and returns real stdout/stderr.
     */
    suspend fun runShell(command: String): ToolResult = withContext(Dispatchers.IO) {
        try {
            val useRish = try {
                Runtime.getRuntime().exec(arrayOf("sh", "-c", "command -v rish")).waitFor() == 0
            } catch (_: Exception) {
                false
            }

            val execCmd = if (useRish) {
                arrayOf("rish", "-c", command)
            } else {
                arrayOf("sh", "-c", command)
            }

            val process = ProcessBuilder(*execCmd)
                .redirectErrorStream(true)
                .start()

            val output = BufferedReader(InputStreamReader(process.inputStream)).use { it.readText() }.trim()
            val exitCode = process.waitFor()
            val mode = if (useRish) "Shizuku (rish)" else "Shell local (sin rish)"

            ToolResult(
                toolName = "run_shell",
                backend = ToolBackend.SHIZUKU,
                success = exitCode == 0,
                output = if (output.isNotEmpty()) output else "(sin salida)",
                postCheckPassed = exitCode == 0,
                postCheckNote = "Post-check: $mode | exitCode=$exitCode"
            )
        } catch (e: Exception) {
            ToolResult(
                toolName = "run_shell",
                backend = ToolBackend.SHIZUKU,
                success = false,
                output = "Error ejecutando comando: ${e.message}",
                postCheckPassed = false,
                postCheckNote = "Post-check FALLÓ: excepción en ejecución"
            )
        }
    }
}
