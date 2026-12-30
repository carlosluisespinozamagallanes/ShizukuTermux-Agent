package com.example.shizukutermuxagent.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.shizukutermuxagent.agent.ChatMessage
import com.example.shizukutermuxagent.agent.EnvironmentStatus
import com.example.shizukutermuxagent.agent.MessageRole
import com.example.shizukutermuxagent.agent.ToolRouter
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(router: ToolRouter) {
    val scope = rememberCoroutineScope()
    var input by remember { mutableStateOf("") }
    var showTokenDialog by remember { mutableStateOf(false) }
    var tokenDraft by remember { mutableStateOf(router.gmail.accessToken) }
    var status by remember { mutableStateOf(router.getStatus()) }
    var messages by remember {
        mutableStateOf(
            listOf(
                ChatMessage(
                    role = MessageRole.AGENT,
                    text = "Listo para ejecutar acciones reales con Shizuku, Termux y Gmail API. Todo comando incluye verificación post-check."
                )
            )
        )
    }

    fun send(text: String) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        messages = messages + ChatMessage(role = MessageRole.USER, text = clean)
        input = ""
        scope.launch {
            val result = router.handlePrompt(clean)
            status = router.getStatus()
            messages = messages + ChatMessage(
                role = MessageRole.TOOL,
                text = result.output,
                toolResult = result
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("ShizukuTermux Agent", fontWeight = FontWeight.SemiBold)
                },
                actions = {
                    IconButton(onClick = { showTokenDialog = true }) {
                        Icon(Icons.Default.Settings, contentDescription = "Configurar Gmail OAuth")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            StatusBar(status)

            QuickActionsRow { cmd -> send(cmd) }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                items(messages, key = { it.id }) { msg ->
                    MessageBubble(msg)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Ej: crear archivo test.txt: hola") },
                    singleLine = true
                )
                Spacer(Modifier.width(8.dp))
                FilledIconButton(onClick = { send(input) }) {
                    Icon(Icons.Default.Send, contentDescription = "Enviar")
                }
            }
        }
    }

    if (showTokenDialog) {
        AlertDialog(
            onDismissRequest = { showTokenDialog = false },
            title = { Text("Gmail OAuth Token") },
            text = {
                OutlinedTextField(
                    value = tokenDraft,
                    onValueChange = { tokenDraft = it },
                    label = { Text("Bearer Access Token") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    router.gmail.accessToken = tokenDraft.trim()
                    status = router.getStatus()
                    showTokenDialog = false
                }) {
                    Text("Guardar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showTokenDialog = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun StatusBar(status: EnvironmentStatus) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatusPill("Termux", status.termuxInstalled)
        StatusPill("Shizuku", status.shizukuInstalled)
        StatusPill("Gmail", status.gmailConfigured)
    }
}

@Composable
private fun StatusPill(label: String, active: Boolean) {
    val color = if (active) Color(0xFF10B981) else Color(0xFF6B7280)
    Surface(
        color = color.copy(alpha = 0.18f),
        shape = RoundedCornerShape(16.dp)
    ) {
        Text(
            text = "$label: ${if (active) "OK" else "Pendiente"}",
            color = color,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun QuickActionsRow(onClick: (String) -> Unit) {
    val actions = listOf(
        "Estado" to "estado",
        "Crear archivo" to "crear archivo nota.txt: Hola desde mi agente Android",
        "Listar archivos" to "listar archivos",
        "Ver Gmail" to "ver mi gmail",
        "Shell uname" to "sh uname -a"
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        actions.forEach { (label, cmd) ->
            AssistChip(
                onClick = { onClick(cmd) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
private fun MessageBubble(msg: ChatMessage) {
    val isUser = msg.role == MessageRole.USER
    val bgColor = when (msg.role) {
        MessageRole.USER -> MaterialTheme.colorScheme.primary
        MessageRole.AGENT -> MaterialTheme.colorScheme.surface
        MessageRole.TOOL -> Color(0xFF1E2433)
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Surface(
            color = bgColor,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.widthIn(max = 320.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                msg.toolResult?.let { tr ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        val iconColor = if (tr.postCheckPassed) Color(0xFF10B981) else Color(0xFFF59E0B)
                        Icon(
                            imageVector = if (tr.postCheckPassed) Icons.Default.CheckCircle else Icons.Default.Error,
                            contentDescription = null,
                            tint = iconColor,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "${tr.backend.name} · ${tr.toolName}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = iconColor
                        )
                    }
                }
                Text(text = msg.text, color = Color.White, fontSize = 14.sp)
                msg.toolResult?.let { tr ->
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = tr.postCheckNote,
                        fontSize = 11.sp,
                        color = Color(0xFF9CA3AF)
                    )
                }
            }
        }
    }
}
