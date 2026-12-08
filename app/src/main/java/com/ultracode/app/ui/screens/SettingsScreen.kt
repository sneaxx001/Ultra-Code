package com.ultracode.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.ultracode.app.BuildConfig
import com.ultracode.app.core.ErrorLog
import com.ultracode.app.core.Proot
import com.ultracode.app.core.Settings
import com.ultracode.app.core.Ubuntu
import com.ultracode.app.core.UbuntuStatus
import com.ultracode.app.ui.components.GhostButton
import com.ultracode.app.ui.components.GlassCard
import com.ultracode.app.ui.components.GradientButton
import com.ultracode.app.ui.components.KeyValueRow
import com.ultracode.app.ui.components.PulseDot
import com.ultracode.app.ui.components.ScreenHeader
import com.ultracode.app.ui.components.SectionLabel
import com.ultracode.app.ui.components.pressable
import com.ultracode.app.ui.theme.Ultra

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val ubuntu by Ubuntu.state.collectAsState()
    val settings by Settings.state.collectAsState()
    var prootProbe by remember { mutableIntStateOf(0) }
    val prootBinary = remember(prootProbe, ubuntu.status) { Proot.binary(context) }
    val busy = ubuntu.status == UbuntuStatus.DOWNLOADING || ubuntu.status == UbuntuStatus.EXTRACTING

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp)
    ) {
        ScreenHeader(
            title = "Ayarlar",
            subtitle = "Ubuntu mühiti, PRoot və görünüş",
            onBack = onBack
        )

        SectionLabel("Ubuntu (PRoot)")
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(Ultra.violet.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "U",
                        color = Ultra.violetSoft,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "Ubuntu 24.04 · arm64",
                        style = MaterialTheme.typography.titleMedium,
                        color = Ultra.text
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PulseDot(
                            when (ubuntu.status) {
                                UbuntuStatus.READY -> Ultra.green
                                UbuntuStatus.ERROR -> Ultra.red
                                UbuntuStatus.DOWNLOADING, UbuntuStatus.EXTRACTING -> Ultra.cyan
                                else -> Ultra.amber
                            }
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = ubuntu.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = Ultra.dim,
                            maxLines = 2
                        )
                    }
                }
            }

            if (busy) {
                Spacer(Modifier.height(12.dp))
                val progress by animateFloatAsState(ubuntu.progress, label = "rootfsProgress")
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(6.dp)),
                    color = Ultra.violet,
                    trackColor = Ultra.bg
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "${(progress * 100).toInt()}% · ${ubuntu.sizeMb} MB",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ultra.cyan
                )
            }

            if (ubuntu.error != null) {
                Spacer(Modifier.height(10.dp))
                Text(
                    text = ubuntu.error!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = Ultra.red
                )
            }

            Spacer(Modifier.height(14.dp))
            if (ubuntu.status == UbuntuStatus.READY) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GhostButton(
                        text = "Yenidən qur",
                        modifier = Modifier.weight(1f),
                        onClick = {
                            Ubuntu.install(context)
                        }
                    )
                    GhostButton(
                        text = "Sil",
                        modifier = Modifier.weight(1f),
                        tint = Ultra.red,
                        onClick = { Ubuntu.uninstall(context) }
                    )
                }
            } else if (busy) {
                GhostButton(
                    text = "Dayandır",
                    modifier = Modifier.fillMaxWidth(),
                    tint = Ultra.amber,
                    onClick = {
                        Ubuntu.cancel()
                        Ubuntu.refresh(context)
                    }
                )
            } else {
                GradientButton(
                    text = if (ubuntu.status == UbuntuStatus.ERROR) "Yenidən cəhd et" else "Ubuntu-nu yüklə və quraşdır",
                    loading = busy,
                    onClick = {
                        ErrorLog.i("SETTINGS", "Ubuntu quraşdırma istifadəçi tərəfindən başladıldı")
                        Ubuntu.install(context)
                    }
                )
            }

            Spacer(Modifier.height(12.dp))
            KeyValueRow("Rootfs yolu", ubuntu.rootfsPath.ifEmpty { "—" })
            KeyValueRow("Ölçü", "${ubuntu.sizeMb} MB")
            KeyValueRow("PRoot ikilisi", if (prootBinary != null) "tapıldı" else "tapılmadı",
                if (prootBinary != null) Ultra.green else Ultra.amber)
        }

        AnimatedVisibility(
            visible = prootBinary == null,
            enter = fadeIn() + expandVertically()
        ) {
            GlassCard(
                modifier = Modifier.padding(top = 10.dp),
                borderColor = Ultra.amber.copy(alpha = 0.45f)
            ) {
                Text(
                    "PRoot haqqında",
                    style = MaterialTheme.typography.titleMedium,
                    color = Ultra.amber
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Ubuntu fayl sistemi endirilə bilər, amma onu icra etmək üçün aarch64 PRoot ikilisi lazımdır. " +
                        "Onu app/assets/proot kimi əlavə edib yenidən build et, və ya " +
                        "Android/data/…/files/proot/proot yoluna qoy. Sonra bu düyməni bas.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Ultra.dim
                )
                Spacer(Modifier.height(10.dp))
                GhostButton(
                    text = "Yenidən yoxla",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { prootProbe++ }
                )
            }
        }

        SectionLabel("Görünüş və davranış")
        GlassCard {
            ToggleRow(
                title = "Animasiyalar",
                subtitle = "Keçidlər, nəbz effektləri və keçid animasiyaları",
                checked = settings.animations,
                onChange = { Settings.setAnimations(it) }
            )
            Spacer(Modifier.height(6.dp))
            ToggleRow(
                title = "Avtomatik sürüşdürmə",
                subtitle = "Terminal və çatda yeni sətrə avtomatik en",
                checked = settings.autoScroll,
                onChange = { Settings.setAutoScroll(it) }
            )
            Spacer(Modifier.height(10.dp))
            Text(
                "Terminal şrifti · ${settings.terminalFontSize.toInt()}sp",
                style = MaterialTheme.typography.bodyMedium,
                color = Ultra.text
            )
            Slider(
                value = settings.terminalFontSize,
                onValueChange = { Settings.setTerminalFontSize(it) },
                valueRange = 10f..20f,
                steps = 9,
                colors = SliderDefaults.colors(
                    thumbColor = Ultra.violetSoft,
                    activeTrackColor = Ultra.violet,
                    inactiveTrackColor = Ultra.bg
                )
            )
        }

        SectionLabel("Log və diaqnostika")
        GlassCard {
            Text(
                "Hər xəta avtomatik olaraq Error Log bölməsinə düşür. Jurnal faylı: files/logs/ultracode.log",
                style = MaterialTheme.typography.bodySmall,
                color = Ultra.dim
            )
            Spacer(Modifier.height(10.dp))
            GhostButton(
                text = "Bütün logu kopyala (${ErrorLog.fileSizeKb()} KB)",
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    val size = ErrorLog.copyAll(context)
                    ErrorLog.i("SETTINGS", "$size simvol clipboard-a kopyalandı")
                }
            )
        }

        SectionLabel("Haqqında")
        GlassCard {
            KeyValueRow("Tətbiq", "Ultra Code")
            KeyValueRow("Versiya", "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            KeyValueRow("Paket", BuildConfig.APPLICATION_ID)
            KeyValueRow("Mühit", "Kotlin + Jetpack Compose")
            Spacer(Modifier.height(6.dp))
            Text(
                "Ultra Code — Android üzərində PRoot ilə Linux və AI kodlaşdırma agentləri üçün bir pəncərə.",
                style = MaterialTheme.typography.bodySmall,
                color = Ultra.dim
            )
        }

        Spacer(Modifier.height(28.dp))
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .pressable { onChange(!checked) }
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = Ultra.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = Ultra.dim)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Ultra.violet,
                uncheckedThumbColor = Ultra.dim,
                uncheckedTrackColor = Ultra.bg,
                uncheckedBorderColor = Ultra.line
            )
        )
    }
}

@Composable
private fun DividerLine() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Ultra.line)
            .border(0.dp, Ultra.line)
    )
}
