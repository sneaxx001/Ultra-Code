package com.ultracode.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ultracode.app.core.ErrorLog
import com.ultracode.app.core.LogEntry
import com.ultracode.app.ui.components.EmptyState
import com.ultracode.app.ui.components.GhostButton
import com.ultracode.app.ui.components.GlassCard
import com.ultracode.app.ui.components.ScreenHeader
import com.ultracode.app.ui.components.pressable
import com.ultracode.app.ui.theme.Ultra

@Composable
fun ErrorLogScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val entries by ErrorLog.entries.collectAsState()
    var lastCopied by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 16.dp)
    ) {
        ScreenHeader(
            title = "Error Log",
            subtitle = "${entries.size} qeyd · ${ErrorLog.fileSizeKb()} KB",
            onBack = onBack,
            trailing = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostButton(
                        text = "Kopyala",
                        modifier = Modifier.padding(0.dp),
                        onClick = {
                            val size = ErrorLog.copyAll(context)
                            lastCopied = "$size simvol kopyalandı"
                        }
                    )
                }
            }
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = "Xətalar, xəbərdarlıqlar və sistem hadisələri avtomatik yazılır. " +
                    "Bütün logu kopyalayıb dəstək üçün göndərə bilərsən.",
                style = MaterialTheme.typography.bodySmall,
                color = Ultra.dim
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton(
                    text = "Hamısını kopyala",
                    modifier = Modifier.weight(1f),
                    tint = Ultra.cyan,
                    onClick = {
                        val size = ErrorLog.copyAll(context)
                        lastCopied = "$size simvol kopyalandı"
                    }
                )
                GhostButton(
                    text = "Paylaş",
                    modifier = Modifier.weight(1f),
                    onClick = { shareLog(context) }
                )
                GhostButton(
                    text = "Təmizlə",
                    modifier = Modifier.weight(1f),
                    tint = Ultra.red,
                    onClick = { ErrorLog.clear() }
                )
            }
            if (lastCopied != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = lastCopied ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ultra.green
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        if (entries.isEmpty()) {
            EmptyState(
                title = "Log boşdur",
                description = "Hələ heç bir xəta qeydə alınmayıb. Bu yaxşı xəbərdir.",
                icon = Icons.Filled.List
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(entries, key = { it.time + it.tag + it.message.take(24) + it.message.length }) { entry ->
                    LogCard(
                        entry = entry,
                        onCopy = {
                            val clipboard =
                                context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            clipboard.setPrimaryClip(
                                ClipData.newPlainText("Ultra Code log", entry.asLine())
                            )
                            lastCopied = "Bir qeyd kopyalandı"
                        }
                    )
                }
                item { Spacer(Modifier.height(24.dp)) }
            }
        }
    }
}

@Composable
private fun LogCard(entry: LogEntry, onCopy: () -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    val color = when (entry.level) {
        "ERROR" -> Ultra.red
        "WARN" -> Ultra.amber
        "INFO" -> Ultra.cyan
        else -> Ultra.dim
    }
    val bg = when (entry.level) {
        "ERROR" -> Ultra.red.copy(alpha = 0.07f)
        "WARN" -> Ultra.amber.copy(alpha = 0.06f)
        else -> Ultra.card
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bg)
            .border(1.dp, if (entry.level == "ERROR") Ultra.red.copy(alpha = 0.35f) else Ultra.line, RoundedCornerShape(16.dp))
            .pressable { onCopy() }
            .animateContentSize(animationSpec = spring())
            .padding(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(color.copy(alpha = 0.16f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Text(
                    entry.level,
                    style = MaterialTheme.typography.labelSmall,
                    color = color,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                entry.tag,
                style = MaterialTheme.typography.bodySmall,
                color = Ultra.violetSoft,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp
            )
            Spacer(Modifier.weight(1f))
            Text(
                entry.time.substringAfter(" "),
                style = MaterialTheme.typography.bodySmall,
                color = Ultra.dim,
                fontSize = 10.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = entry.message,
            style = MaterialTheme.typography.bodySmall,
            color = if (expanded) Ultra.text else Ultra.text.copy(alpha = 0.85f),
            fontFamily = if (entry.message.contains("\n")) FontFamily.Monospace else FontFamily.Default,
            maxLines = if (expanded) Int.MAX_VALUE else 5,
            modifier = Modifier.pressable { expanded = !expanded }
        )
        if (!expanded && entry.message.length > 160) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Genişləndirmək üçün toxun",
                style = MaterialTheme.typography.labelSmall,
                color = Ultra.dim,
                modifier = Modifier.pressable { expanded = true }
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            "kopyalamaq üçün karta toxun",
            style = MaterialTheme.typography.labelSmall,
            color = Color.Transparent,
            fontSize = 1.sp
        )
    }
}

private fun shareLog(context: Context) {
    runCatching {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Ultra Code — Error Log")
            putExtra(Intent.EXTRA_TEXT, ErrorLog.allAsText())
        }
        context.startActivity(Intent.createChooser(intent, "Logu paylaş"))
    }.onFailure {
        ErrorLog.e("LOG", "Paylaşma alınmadı: ${it.message}", it)
    }
}
