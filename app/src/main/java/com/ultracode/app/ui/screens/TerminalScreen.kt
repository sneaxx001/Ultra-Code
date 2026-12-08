package com.ultracode.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultracode.app.core.Settings
import com.ultracode.app.core.ShellSession
import com.ultracode.app.core.Ubuntu
import com.ultracode.app.core.UbuntuStatus
import com.ultracode.app.ui.components.GhostButton
import com.ultracode.app.ui.components.ScreenHeader
import com.ultracode.app.ui.components.pressable
import com.ultracode.app.ui.theme.Ultra

@Composable
fun TerminalScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val settings by Settings.state.collectAsState()
    val ubuntu by Ubuntu.state.collectAsState()
    val session = remember { ShellSession(context) }
    val lines by session.lines.collectAsState()
    val running by session.running.collectAsState()
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    LaunchedEffect(Unit) {
        if (ubuntu.status == UbuntuStatus.READY) session.start()
        else session.append("Ubuntu hazır deyil. Ayarlar → Ubuntu bölməsindən yükləyin.")
    }

    LaunchedEffect(lines.size) {
        if (settings.autoScroll && lines.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(lines.lastIndex) }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 14.dp, vertical = 4.dp)
    ) {
        ScreenHeader(
            title = "Terminal",
            subtitle = if (running) "root@localhost · sessiya aktiv" else "PRoot · Ubuntu",
            onBack = onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton(
                        text = if (running) "Yenidən" else "Başlat",
                        onClick = {
                            if (running) session.stop()
                            session.start()
                        }
                    )
                }
            }
        )

        // Shortcut chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("ls -la", "pwd", "apt update", "uname -a", "df -h").forEach { cmd ->
                Box(
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Ultra.card)
                        .border(1.dp, Ultra.line, RoundedCornerShape(10.dp))
                        .pressable { session.send(cmd) }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Text(
                        cmd,
                        style = MaterialTheme.typography.bodySmall,
                        color = Ultra.cyan,
                        fontFamily = FontFamily.Monospace
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF05070D))
                .border(1.dp, Ultra.line, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Ultra.card)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(8.dp).clip(RoundedCornerShape(4.dp)).background(Ultra.green))
                Spacer(Modifier.width(6.dp))
                Text(
                    "bash — ubuntu@ultracode",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ultra.dim,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .pressable { session.clear() }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text("təmizlə", style = MaterialTheme.typography.labelSmall, color = Ultra.dim)
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(lines) { _, line ->
                    Text(
                        text = line,
                        color = when {
                            line.startsWith("root@localhost:~#") -> Ultra.green
                            line.startsWith("Xəta") || line.contains("error", true) -> Ultra.red
                            else -> Ultra.text.copy(alpha = 0.92f)
                        },
                        fontFamily = FontFamily.Monospace,
                        fontSize = settings.terminalFontSize.sp,
                        lineHeight = (settings.terminalFontSize + 4).sp
                    )
                }
                item { Spacer(Modifier.height(6.dp)) }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "❯",
                color = Ultra.green,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
            Spacer(Modifier.width(8.dp))
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(14.dp)),
                placeholder = {
                    Text(
                        "komanda yaz…",
                        color = Ultra.dim,
                        fontFamily = FontFamily.Monospace
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(onSend = {
                    val cmd = input
                    if (cmd.isNotBlank()) {
                        session.send(cmd)
                        input = ""
                    }
                }),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Ultra.violet.copy(alpha = 0.5f),
                    unfocusedBorderColor = Ultra.line,
                    focusedContainerColor = Color(0xFF05070D),
                    unfocusedContainerColor = Color(0xFF05070D),
                    cursorColor = Ultra.green,
                    focusedTextColor = Ultra.text,
                    unfocusedTextColor = Ultra.text
                )
            )
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Ultra.gradient)
                    .pressable {
                        val cmd = input
                        if (cmd.isNotBlank()) {
                            session.send(cmd)
                            input = ""
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (input.isBlank()) Icons.Filled.PlayArrow else Icons.Filled.Send,
                    contentDescription = "İcra et",
                    tint = Color.White,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}
