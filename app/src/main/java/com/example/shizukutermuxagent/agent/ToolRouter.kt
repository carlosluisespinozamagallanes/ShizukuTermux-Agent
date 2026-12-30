package com.example.shizukutermuxagent.agent

import android.content.Context
import android.os.Build

class ToolRouter(context: Context) {

    val termux = TermuxExecutor(context)
    val shizuku = ShizukuExecutor(context)
    val gmail = GmailBridge()

    fun getStatus(): EnvironmentStatus = EnvironmentStatus(
        termuxInstalled = termux.isTermuxInstalled(),
        shizukuInstalled = shizuku.isShizukuInstalled(),
        gmailConfigured = gmail.isConfigured()
    )

    suspend fun handlePrompt(rawInput: String): ToolResult {
        val text = rawInput.trim()
        val lower = text.lowercase()

        return when {
            lower.startsWith("crear archivo ") || lower.startsWith("create file ") -> {
                val payload = text.substringAfter("archivo ", text.substringAfter("file "))
                val parts = payload.split(":", limit = 2)
                val fileName = parts[0].trim().ifEmpty { "nota.txt" }
                val content = parts.getOrNull(1)?.trim() ?: "Creado por ShizukuTermux Agent"
                termux.createFile(fileName, content)
            }

            lower.startsWith("leer archivo ") || lower.startsWith("read file ") -> {
                val fileName = text.substringAfter("archivo ", text.substringAfter("file ")).trim()
                termux.readFile(fileName)
            }

            lower.contains("listar archivos") || lower.contains("list files") -> {
                termux.listFiles()
            }

            lower.contains("gmail") || lower.contains("correo") -> {
                gmail.fetchRecentEmails()
            }

            lower.startsWith("sh ") || lower.startsWith("shell ") -> {
                val cmd = text.substringAfter(" ").trim()
                shizuku.runShell(cmd)
            }

            else -> {
                val info = "Dispositivo: ${Build.MANUFACTURER} ${Build.MODEL} (Android ${Build.VERSION.RELEASE})\n" +
                    "Termux instalado: ${termux.isTermuxInstalled()}\n" +
                    "Shizuku instalado: ${shizuku.isShizukuInstalled()}\n" +
                    "Gmail OAuth listo: ${gmail.isConfigured()}\n\n" +
                    "Comandos reales disponibles:\n" +
                    "• crear archivo nota.txt: hola mundo\n" +
                    "• leer archivo nota.txt\n" +
                    "• listar archivos\n" +
                    "• ver mi gmail\n" +
                    "• sh ls -la"
                ToolResult(
                    toolName = "system_info",
                    backend = ToolBackend.SYSTEM,
                    success = true,
                    output = info,
                    postCheckPassed = true,
                    postCheckNote = "Post-check OK: estado del entorno consultado"
                )
            }
        }
    }
}
