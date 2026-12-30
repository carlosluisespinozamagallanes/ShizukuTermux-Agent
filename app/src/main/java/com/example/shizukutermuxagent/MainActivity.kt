package com.example.shizukutermuxagent

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.example.shizukutermuxagent.agent.ToolRouter
import com.example.shizukutermuxagent.ui.AgentScreen
import com.example.shizukutermuxagent.ui.AgentTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val router = ToolRouter(applicationContext)
        setContent {
            AgentTheme {
                AgentScreen(router)
            }
        }
    }
}
