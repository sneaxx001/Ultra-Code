package com.ultracode.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultracode.app.core.Agent
import com.ultracode.app.core.AgentManager
import com.ultracode.app.core.AgentState
import com.ultracode.app.core.AgentStatus
import com.ultracode.app.core.Agents
import com.ultracode.app.core.Settings
import com.ultracode.app.core.Ubuntu
import com.ultracode.app.core.UbuntuStatus
import com.ultracode.app.ui.components.GhostButton
import com.ultracode.app.ui.components.GlassCard
import com.ultracode.app.ui.components.GradientButton
import com.ultracode.app.ui.components.ScreenHeader
import com.ultracode.app.ui.theme.Ultra

@Composable
fun AgentsScreen(onOpenChat: (String) -> Unit) {
    val context = LocalContext.current
    val ubuntu by Ubuntu.state.collectAsState()
    val states by AgentManager.states.collectAsState()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            ScreenHeader(
                title = "AI Coding Agents",
                subtitle = "Ubuntu daxilində quraşdır, desktop kimi aç"
            )
        }

        if (ubuntu.status != UbuntuStatus.READY) {
            item {
                GlassCard(borderColor = Ultra.amber.copy(alpha = 0.4f)) {
                    Text(
                        "Ubuntu hələ hazır deyil",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ultra.amber
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Agentlər Ubuntu (PRoot) daxilində quraşdırılır. Ayarlar bölməsindən Ubuntu-nu yüklə.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Ultra.dim
                    )
                }
            }
        }

        items(Agents.list, key = { it.id }) { agent ->
            AgentCard(
                agent = agent,
                state = states[agent.id] ?: AgentState(),
                onInstall = { AgentManager.install(context, agent) },
                onOpen = {
                    Settings.setActiveAgent(agent.id)
                    onOpenChat(agent.id)
                }
            )
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AgentCard(
    agent: Agent,
    state: AgentState,
    onInstall: () -> Unit,
    onOpen: () -> Unit
) {
    val accent = Color(agent.accent)
    val statusColor = when (state.status) {
        AgentStatus.READY -> Ultra.green
        AgentStatus.RUNNING -> Ultra.cyan
        AgentStatus.FAILED -> Ultra.red
        AgentStatus.NOT_INSTALLED -> Ultra.dim
    }
    val statusLabel = when (state.status) {
        AgentStatus.READY -> "HAZIR"
        AgentStatus.RUNNING -> "QURAŞDIRILIR"
        AgentStatus.FAILED -> "XƏTA"
        AgentStatus.NOT_INSTALLED -> "QURAŞDIRILMAYIB"
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = spring())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(accent.copy(alpha = 0.15f))
                    .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    agent.name.first().toString(),
                    color = accent,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(agent.name, style = MaterialTheme.typography.titleMedium, color = Ultra.text)
                Text(agent.tagline, style = MaterialTheme.typography.bodySmall, color = Ultra.dim)
            }
            Box(
                Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(statusColor.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    statusLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(10.dp))
        Text(
            agent.description,
            style = MaterialTheme.typography.bodySmall,
            color = Ultra.dim
        )

        if (state.status == AgentStatus.RUNNING || state.progress > 0f) {
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { state.progress.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = Ultra.bg
            )
        }

        val lastLine = state.log.lastOrNull()
        if (lastLine != null) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = lastLine,
                style = MaterialTheme.typography.bodySmall,
                color = if (state.status == AgentStatus.FAILED) Ultra.red else Ultra.dim,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.5.sp,
                maxLines = 3
            )
        }

        AnimatedVisibility(visible = state.error != null, enter = fadeIn() + expandVertically()) {
            Text(
                text = state.error ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = Ultra.red,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GhostButton(
                text = if (state.status == AgentStatus.RUNNING) "Quraşdırılır…" else "Quraşdır",
                modifier = Modifier.weight(1f),
                enabled = state.status != AgentStatus.RUNNING,
                tint = if (state.status == AgentStatus.READY) Ultra.green else Ultra.text,
                onClick = onInstall
            )
            GradientButton(
                text = "Aç",
                modifier = Modifier.weight(1f),
                icon = null,
                onClick = onOpen
            )
        }
    }
}
