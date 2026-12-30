package com.example.shizukutermuxagent.agent

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

class GmailBridge {

    @Volatile
    var accessToken: String = ""

    fun isConfigured(): Boolean = accessToken.isNotBlank()

    /**
     * Fetches the latest message IDs from the real Gmail REST API.
     * Never returns fake/mock emails: if no OAuth token is configured, it reports it honestly.
     */
    suspend fun fetchRecentEmails(maxResults: Int = 5): ToolResult = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext ToolResult(
                toolName = "read_gmail",
                backend = ToolBackend.GMAIL,
                success = false,
                output = "Gmail aún no está autenticado. Configura un OAuth Access Token de Gmail API en la pantalla de ajustes para leer tus correos reales.",
                postCheckPassed = false,
                postCheckNote = "Post-check: sin token OAuth configurado (no se devuelven datos simulados)"
            )
        }

        try {
            val url = URL("https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=$maxResults")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                setRequestProperty("Authorization", "Bearer $accessToken")
                connectTimeout = 8000
                readTimeout = 8000
            }
            val code = conn.responseCode
            val body = (if (code in 200..299) conn.inputStream else conn.errorStream)
                ?.bufferedReader()?.use { it.readText() } ?: ""

            val ok = code in 200..299
            ToolResult(
                toolName = "read_gmail",
                backend = ToolBackend.GMAIL,
                success = ok,
                output = if (ok) body.take(1200) else "HTTP $code: $body",
                postCheckPassed = ok,
                postCheckNote = "Post-check: Gmail API respondió HTTP $code"
            )
        } catch (e: Exception) {
            ToolResult(
                toolName = "read_gmail",
                backend = ToolBackend.GMAIL,
                success = false,
                output = "Error conectando con Gmail API: ${e.message}",
                postCheckPassed = false,
                postCheckNote = "Post-check FALLÓ: error de red"
            )
        }
    }
}
