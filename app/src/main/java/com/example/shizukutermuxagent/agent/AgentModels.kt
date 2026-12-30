package com.example.shizukutermuxagent.agent

enum class ToolBackend {
    TERMUX,
    SHIZUKU,
    GMAIL,
    SYSTEM
}

enum class MessageRole {
    USER,
    AGENT,
    TOOL
}

data class ToolResult(
    val toolName: String,
    val backend: ToolBackend,
    val success: Boolean,
    val output: String,
    val postCheckPassed: Boolean,
    val postCheckNote: String
)

data class ChatMessage(
    val id: Long = System.nanoTime(),
    val role: MessageRole,
    val text: String,
    val toolResult: ToolResult? = null
)

data class EnvironmentStatus(
    val termuxInstalled: Boolean,
    val shizukuInstalled: Boolean,
    val gmailConfigured: Boolean
)
