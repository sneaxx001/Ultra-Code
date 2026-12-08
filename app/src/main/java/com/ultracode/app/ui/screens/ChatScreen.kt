package com.ultracode.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultracode.app.core.Agent
import com.ultracode.app.core.AgentManager
import com.ultracode.app.core.AgentStatus
import com.ultracode.app.core.Agents
import com.ultracode.app.core.Ubuntu
import com.ultracode.app.core.UbuntuStatus
import com.ultracode.app.ui.components.pressable
import com.ultracode.app.ui.theme.Ultra
import kotlinx.coroutines.delay

private data class ChatMessage(val text: String, val fromUser: Boolean, val time: String)

@Composable
fun ChatScreen(agentId: String, onBack: () -> Unit, onOpenTerminal: () -> Unit) {
    val context = LocalContext.current
    val agent = Agents.byId(agentId)
    val accent = Color(agent.accent)
    val ubuntu by Ubuntu.state.collectAsState()
    val agentState = AgentManager.states.collectAsState().value[agent.id]

    var launching by remember(agent.id) { mutableStateOf(true) }
    var input by remember { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }
    val messages = remember(agent.id) {
        mutableStateListOf(
            ChatMessage(
                "Salam! Mən ${agent.name}. Ubuntu daxilində kodlaşdırma agentiyəm. " +
                    "Nə üzərində işləyirik?",
                false,
                now()
            )
        )
    }
    val listState = rememberLazyListState()

    LaunchedEffect(agent.id) {
        launching = true
        delay(1750)
        launching = false
    }

    LaunchedEffect(messages.size, typing) {
        if (messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(messages.lastIndex) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            DesktopWindowChrome(
                agent = agent,
                subtitle = when {
                    agentState?.status == AgentStatus.READY -> "Ubuntu · hazır"
                    ubuntu.status == UbuntuStatus.READY -> "Ubuntu hazır · agent quraşdırılmayıb"
                    else -> "Ubuntu gözləyir"
                },
                onBack = onBack
            )

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(messages) { index, message ->
                    MessageBubble(message = message, accent = accent, index = index)
                }
                if (typing) {
                    item { TypingBubble(accent) }
                }
            }

            if (ubuntu.status != UbuntuStatus.READY || agentState?.status != AgentStatus.READY) {
                GlassHint(agent = agent, onOpenTerminal = onOpenTerminal)
                Spacer(Modifier.height(8.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp)),
                    placeholder = { Text("${agent.name}-a yaz…", color = Ultra.dim) },
                    singleLine = false,
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    textStyle = MaterialTheme.typography.bodyMedium,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Text,
                        imeAction = ImeAction.Send
                    ),
                    keyboardActions = KeyboardActions(onSend = {
                        send(
                            input = input,
                            agent = agent,
                            messages = messages,
                            onClear = { input = "" },
                            onTyping = { typing = it }
                        )
                    }),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accent.copy(alpha = 0.6f),
                        unfocusedBorderColor = Ultra.line,
                        focusedContainerColor = Ultra.card,
                        unfocusedContainerColor = Ultra.card,
                        cursorColor = accent,
                        focusedTextColor = Ultra.text,
                        unfocusedTextColor = Ultra.text
                    )
                )
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(Ultra.gradient)
                        .pressable {
                            send(
                                input = input,
                                agent = agent,
                                messages = messages,
                                onClear = { input = "" },
                                onTyping = { typing = it }
                            )
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Filled.Send,
                        contentDescription = "Göndər",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // "Desktop app opening" animation
        AnimatedVisibility(
            visible = launching,
            enter = fadeIn(tween(150)),
            exit = fadeOut(tween(260))
        ) {
            LaunchOverlay(agent = agent, accent = accent)
        }
    }
}

@Composable
private fun LaunchOverlay(agent: Agent, accent: Color) {
    val progress = remember { Animatable(0f) }
    LaunchedEffect(agent.id) {
        progress.animateTo(1f, animationSpec = tween(1500, easing = LinearEasing))
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xF2070A12)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .graphicsLayer {
                    scaleX = 0.86f + 0.14f * progress.value
                    scaleY = 0.86f + 0.14f * progress.value
                    alpha = 0.4f + 0.6f * progress.value
                }
                .clip(RoundedCornerShape(22.dp))
                .background(Ultra.cardGradient)
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(22.dp))
                .padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Circle(Ultra.red)
                Spacer(Modifier.width(6.dp))
                Circle(Ultra.amber)
                Spacer(Modifier.width(6.dp))
                Circle(Ultra.green)
                Spacer(Modifier.weight(1f))
                Text(
                    "${agent.name}.desktop",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ultra.dim,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(Modifier.height(26.dp))
            Box(
                Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(accent.copy(alpha = 0.18f))
                    .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(18.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    agent.name.first().toString(),
                    color = accent,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                "${agent.name} açılır…",
                style = MaterialTheme.typography.titleMedium,
                color = Ultra.text
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Ubuntu · Desktop App · PRoot",
                style = MaterialTheme.typography.bodySmall,
                color = Ultra.dim
            )
            Spacer(Modifier.height(18.dp))
            LinearProgressIndicator(
                progress = { progress.value },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = accent,
                trackColor = Ultra.bg
            )
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(12.dp),
                    strokeWidth = 1.5.dp,
                    color = accent
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "pəncərə kompozisiyası hazırlanır",
                    style = MaterialTheme.typography.labelSmall,
                    color = Ultra.dim
                )
            }
        }
    }
}

@Composable
private fun Circle(color: Color) {
    Box(
        Modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(color)
    )
}

@Composable
private fun DesktopWindowChrome(agent: Agent, subtitle: String, onBack: () -> Unit) {
    val accent = Color(agent.accent)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Ultra.card)
            .border(1.dp, Ultra.line, RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = 0.18f))
                .pressable(onClick = onBack),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "‹",
                color = accent,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(agent.name, style = MaterialTheme.typography.titleMedium, color = Ultra.text)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = Ultra.dim,
                maxLines = 1
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Circle(Ultra.red)
            Spacer(Modifier.width(5.dp))
            Circle(Ultra.amber)
            Spacer(Modifier.width(5.dp))
            Circle(Ultra.green)
        }
    }
}

@Composable
private fun MessageBubble(message: ChatMessage, accent: Color, index: Int) {
    val visible = remember { mutableStateOf(false) }
    LaunchedEffect(index) {
        delay(20)
        visible.value = true
    }
    AnimatedVisibility(
        visible = visible.value,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = spring())
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (message.fromUser) Arrangement.End else Arrangement.Start
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .clip(
                        RoundedCornerShape(
                            topStart = 18.dp,
                            topEnd = 18.dp,
                            bottomStart = if (message.fromUser) 18.dp else 6.dp,
                            bottomEnd = if (message.fromUser) 6.dp else 18.dp
                        )
                    )
                    .background(if (message.fromUser) accent.copy(alpha = 0.22f) else Ultra.card)
                    .border(
                        1.dp,
                        if (message.fromUser) accent.copy(alpha = 0.45f) else Ultra.line,
                        RoundedCornerShape(18.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp)
            ) {
                Text(
                    text = message.text,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Ultra.text
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = message.time,
                    style = MaterialTheme.typography.labelSmall,
                    color = Ultra.dim
                )
            }
        }
    }
}

@Composable
private fun TypingBubble(accent: Color) {
    val transition = rememberInfiniteTransition(label = "typing")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 2f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "phase"
    )
    Row(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(Ultra.card)
                .border(1.dp, Ultra.line, RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { i ->
                val active = phase.toInt() == i
                Box(
                    Modifier
                        .size(if (active) 7.dp else 5.dp)
                        .clip(CircleShape)
                        .background(if (active) accent else Ultra.dim)
                )
                if (i < 2) Spacer(Modifier.width(5.dp))
            }
        }
    }
}

@Composable
private fun GlassHint(agent: Agent, onOpenTerminal: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Ultra.amber.copy(alpha = 0.08f))
            .border(1.dp, Ultra.amber.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${agent.name} tam rejimdə işləməsi üçün Ayarlar → Ubuntu quraşdır, sonra Agentlər bölməsindən yüklə.",
            style = MaterialTheme.typography.bodySmall,
            color = Ultra.amber,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Ultra.amber.copy(alpha = 0.16f))
                .pressable(onClick = onOpenTerminal)
                .padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Filled.PlayArrow,
                    contentDescription = null,
                    tint = Ultra.amber,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Terminal", style = MaterialTheme.typography.labelSmall, color = Ultra.amber)
            }
        }
    }
}

private fun send(
    input: String,
    agent: Agent,
    messages: MutableList<ChatMessage>,
    onClear: () -> Unit,
    onTyping: (Boolean) -> Unit
) {
    val text = input.trim()
    if (text.isEmpty()) return
    messages.add(ChatMessage(text, true, now()))
    onClear()
    onTyping(true)
    // Reply is produced locally because the agent binary runs in the interactive Terminal.
    android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
        messages.add(ChatMessage(replyFor(text, agent), false, now()))
        onTyping(false)
    }, 1100)
}

private fun replyFor(text: String, agent: Agent): String {
    val t = text.lowercase()
    return when {
        t.contains("ubuntu") || t.contains("quraşdır") ->
            "Ubuntu rootfs Ayarlar → Ubuntu bölməsindən yüklənir. Hazır olduqda Terminalda `apt update` ilə başlaya bilərsən."

        t.contains("terminal") || t.contains("komanda") ->
            "Terminal bölməsini aç — PRoot sessiyası root@localhost kimi işləyir. `ls /`, `apt update`, `python3 --version` yoxlaya bilərsən."

        t.contains("xəta") || t.contains("error") ->
            "Xətanı Error Log bölməsində görəcəksən; 'Hamısını kopyala' ilə tam stack trace-i götürə bilərsən."

        t.contains("kod") || t.contains("layihə") ->
            "Layihəni /root/code altında saxlamağı məsləhət görürəm. `mkdir -p /root/code && cd /root/code` ilə başla, sonra ${agent.launchCommand} işə sal."

        t.contains("salam") || t.contains("hello") ->
            "Salam! ${agent.name} hazırdır. Ubuntu quraşdırılıbsa, agenti quraşdırıb terminaldan aça bilərsən."

        else ->
            "${agent.name} bu mesajı qeydə aldı. Real icra üçün agenti quraşdırıb Terminalda `${agent.launchCommand}` işə sal; " +
                "çatdakı cavablar hazırda lokal bələdçi rejimindədir."
    }
}

private fun now(): String {
    val fmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    return fmt.format(java.util.Date())
}
