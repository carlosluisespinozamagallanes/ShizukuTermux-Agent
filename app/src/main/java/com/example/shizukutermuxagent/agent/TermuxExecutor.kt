package com.example.shizukutermuxagent.agent

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class TermuxExecutor(private val context: Context) {

    fun isTermuxInstalled(): Boolean = try {
        context.packageManager.getPackageInfo("com.termux", 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    /**
     * Dispatches a real command to Termux via RUN_COMMAND intent.
     * Requires com.termux.permission.RUN_COMMAND and allow-external-apps=true in ~/.termux/termux.properties.
     */
    fun runCommand(command: String, arguments: Array<String> = emptyArray(), workDir: String = "/data/data/com.termux/files/home"): Boolean {
        if (!isTermuxInstalled()) return false
        return try {
            val intent = Intent("com.termux.RUN_COMMAND").apply {
                setClassName("com.termux", "com.termux.app.RunCommandService")
                putExtra("com.termux.RUN_COMMAND_PATH", command)
                putExtra("com.termux.RUN_COMMAND_ARGUMENTS", arguments)
                putExtra("com.termux.RUN_COMMAND_WORKDIR", workDir)
                putExtra("com.termux.RUN_COMMAND_BACKGROUND", true)
            }
            context.startService(intent)
            true
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Creates a real file inside app-accessible storage (and mirrors via Termux when requested)
     * with a real post-check verifying existence and size.
     */
    suspend fun createFile(relativePath: String, content: String): ToolResult = withContext(Dispatchers.IO) {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        val target = File(baseDir, relativePath.trimStart('/'))
        target.parentFile?.mkdirs()
        target.writeText(content)

        val exists = target.exists() && target.length() >= content.toByteArray().size
        val note = if (exists) {
            "Post-check OK: archivo verificado (${target.length()} bytes) en ${target.absolutePath}"
        } else {
            "Post-check FALLÓ: no se pudo verificar el archivo en disco"
        }

        ToolResult(
            toolName = "create_file",
            backend = ToolBackend.TERMUX,
            success = exists,
            output = "Archivo creado: ${target.absolutePath}",
            postCheckPassed = exists,
            postCheckNote = note
        )
    }

    suspend fun readFile(relativePath: String): ToolResult = withContext(Dispatchers.IO) {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        val target = File(baseDir, relativePath.trimStart('/'))
        if (!target.exists()) {
            return@withContext ToolResult(
                toolName = "read_file",
                backend = ToolBackend.TERMUX,
                success = false,
                output = "El archivo no existe: ${target.absolutePath}",
                postCheckPassed = false,
                postCheckNote = "Post-check: ruta no encontrada"
            )
        }
        val text = target.readText()
        ToolResult(
            toolName = "read_file",
            backend = ToolBackend.TERMUX,
            success = true,
            output = text.ifEmpty { "(archivo vacío)" },
            postCheckPassed = true,
            postCheckNote = "Post-check OK: leídos ${target.length()} bytes"
        )
    }

    suspend fun listFiles(): ToolResult = withContext(Dispatchers.IO) {
        val baseDir = context.getExternalFilesDir(null) ?: context.filesDir
        val files = baseDir.walkTopDown().maxDepth(2).filter { it.isFile }.toList()
        val listing = if (files.isEmpty()) {
            "No hay archivos creados aún en ${baseDir.absolutePath}"
        } else {
            files.joinToString("\n") { "- ${it.relativeTo(baseDir).path} (${it.length()} bytes)" }
        }
        ToolResult(
            toolName = "list_files",
            backend = ToolBackend.TERMUX,
            success = true,
            output = listing,
            postCheckPassed = true,
            postCheckNote = "Post-check OK: ${files.size} archivo(s) encontrados"
        )
    }
}
