package com.ultracode.app.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultracode.app.core.Agents
import com.ultracode.app.core.Proot
import com.ultracode.app.core.Settings
import com.ultracode.app.core.Ubuntu
import com.ultracode.app.core.UbuntuStatus
import com.ultracode.app.ui.components.GlassCard
import com.ultracode.app.ui.components.PulseDot
import com.ultracode.app.ui.components.SectionLabel
import com.ultracode.app.ui.components.StatusChip
import com.ultracode.app.ui.components.pressable
import com.ultracode.app.ui.theme.Ultra
import java.util.Locale

@Composable
fun HomeScreen(
    onOpenAgents: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
    onOpenTerminal: () -> Unit
) {
    val context = LocalContext.current
    val ubuntu by Ubuntu.state.collectAsState()
    val settings by Settings.state.collectAsState()
    val prootReady = Proot.binary(context) != null
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val statusText = when (ubuntu.status) {
        UbuntuStatus.READY -> "HAZIR"
        UbuntuStatus.DOWNLOADING -> "${(ubuntu.progress * 100).toInt()}%"
        UbuntuStatus.EXTRACTING -> "${(ubuntu.progress * 100).toInt()}%"
        UbuntuStatus.ERROR -> "XƏTA"
        UbuntuStatus.NOT_INSTALLED -> "YOX"
    }
    val statusColor = when (ubuntu.status) {
        UbuntuStatus.READY -> Ultra.green
        UbuntuStatus.DOWNLOADING, UbuntuStatus.EXTRACTING -> Ultra.cyan
        UbuntuStatus.ERROR -> Ultra.red
        UbuntuStatus.NOT_INSTALLED -> Ultra.dim
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(0.dp)
    ) {
        item {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(320)) + slideInVertically(tween(420)) { it / 6 }
            ) {
                Column {
                    Spacer(Modifier.height(14.dp))
                    HeroHeader(ubuntuReady = ubuntu.status == UbuntuStatus.READY)
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatusChip("Ubuntu", statusText, statusColor, Modifier.weight(1f))
                        StatusChip(
                            "PRoot",
                            if (prootReady) "HAZIR" else "YOX",
                            if (prootReady) Ultra.green else Ultra.amber,
                            Modifier.weight(1f)
                        )
                        StatusChip(
                            "Disk",
                            "${ubuntu.sizeMb} MB",
                            Ultra.violetSoft,
                            Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item { SectionLabel("Sürətli keçidlər") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction(
                        title = "Ubuntu",
                        subtitle = if (ubuntu.status == UbuntuStatus.READY) "Sistem hazır" else "Quraşdır",
                        icon = Icons.Filled.Settings,
                        accent = Ultra.violet,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenSettings
                    )
                    QuickAction(
                        title = "Terminal",
                        subtitle = "root@localhost",
                        icon = Icons.Filled.PlayArrow,
                        accent = Ultra.cyan,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenTerminal
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    QuickAction(
                        title = "Agentlər",
                        subtitle = "${Agents.list.size} agent",
                        icon = Icons.Filled.Build,
                        accent = Ultra.green,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenAgents
                    )
                    QuickAction(
                        title = "Error Log",
                        subtitle = "Xəta jurnalı",
                        icon = Icons.Filled.List,
                        accent = Ultra.amber,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenLogs
                    )
                }
            }
        }

        item { SectionLabel("Sistem") }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "Ultra Code 1.0",
                            style = MaterialTheme.typography.titleMedium,
                            color = Ultra.text
                        )
                        Text(
                            "Android ${Build.VERSION.RELEASE} · ${Build.SUPPORTED_ABIS.firstOrNull() ?: "?"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Ultra.dim
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = ubuntu.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (ubuntu.status == UbuntuStatus.ERROR) Ultra.red else Ultra.dim
                        )
                    }
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Ultra.gradientSoft),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            ">_",
                            color = Ultra.text,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Animasiyalar: ${if (settings.animations) "aktiv" else "söndürülüb"} · " +
                        "Agent: ${Agents.byId(settings.activeAgentId).name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ultra.dim
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun HeroHeader(ubuntuReady: Boolean) {
    val transition = rememberInfiniteTransition(label = "hero")
    val glow by transition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = androidx.compose.animation.core.FastOutSlowInEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
        ),
        label = "glow"
    )

    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(58.dp)
                .graphicsLayer {
                    scaleX = glow
                    scaleY = glow
                }
                .clip(RoundedCornerShape(18.dp))
                .background(Ultra.gradient)
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(18.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text(
                ">_",
                color = Color.White,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Ultra Code",
                style = MaterialTheme.typography.displaySmall,
                color = Ultra.text
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                PulseDot(if (ubuntuReady) Ultra.green else Ultra.amber)
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (ubuntuReady) "Ubuntu sandbox onlayn" else "Linux mühiti gözləyir",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ultra.dim
                )
            }
        }
    }
}

@Composable
private fun QuickAction(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    GlassCard(modifier = modifier.pressable(onClick = onClick)) {
        Box(
            Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ultra.text)
        Text(
            subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = Ultra.dim,
            maxLines = 1
        )
    }
}

@Composable
private fun unusedLocale() {
    // keep Locale import meaningful for future formatting
    val tag = remember { Locale.getDefault().toLanguageTag() }
    Text(text = tag, color = Color.Transparent, fontSize = 1.sp)
}
