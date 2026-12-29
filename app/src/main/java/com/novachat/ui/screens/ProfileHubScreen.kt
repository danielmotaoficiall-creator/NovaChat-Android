package com.novachat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.SlowMotionVideo
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.data.NovaSeedRepository
import com.novachat.model.NovaThemeMode
import com.novachat.model.UserPresence
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.theme.NovaTheme

@Composable
fun ProfileHubScreen(
    uiState: NovaUiState,
    onOpenQr: () -> Unit,
    onCyclePresence: () -> Unit,
    onCopyPhone: () -> Unit,
    onSelectTheme: (NovaThemeMode) -> Unit,
    onToggleReducedMotion: () -> Unit,
    onSettingTap: (String) -> Unit
) {
    val colors = NovaTheme.colors
    val presenceColor = when (uiState.userPresence) {
        UserPresence.ONLINE -> colors.online
        UserPresence.FOCUSED -> colors.amber
        UserPresence.INVISIBLE -> colors.text3
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Você", style = MaterialTheme.typography.titleLarge, color = colors.text1)
            Surface(
                modifier = Modifier.clip(CircleShape).clickable { onOpenQr() },
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.borderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.QrCode2, contentDescription = null, tint = colors.text1, modifier = Modifier.size(18.dp))
                    Text("Meu QR", style = MaterialTheme.typography.labelMedium, color = colors.text1)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 124.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Identity Card
            item(key = "identity_card") {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            AvatarBadge(
                                avatar = NovaSeedRepository.avatarMota,
                                size = 64.dp,
                                cornerRadius = 20.dp,
                                showOnlineDot = uiState.userPresence == UserPresence.ONLINE,
                                onlineDotBorderColor = colors.surface1
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(uiState.userName, style = MaterialTheme.typography.titleLarge, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Icon(Icons.Rounded.Verified, contentDescription = "Verificado", tint = colors.accent, modifier = Modifier.size(17.dp))
                                }
                                Text(uiState.userBio, style = MaterialTheme.typography.bodyMedium, color = colors.text2)
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    modifier = Modifier.clip(CircleShape).clickable { onCyclePresence() },
                                    color = colors.surface2,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(Modifier.size(8.dp).clip(CircleShape).background(presenceColor))
                                        Text(uiState.userPresence.label, style = MaterialTheme.typography.labelSmall, color = colors.text1)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = colors.border)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Telefone", style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                Text(uiState.userPhone, style = MaterialTheme.typography.labelLarge, color = colors.text1)
                            }
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { onCopyPhone() },
                                color = colors.surface2
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = colors.text2, modifier = Modifier.size(14.dp))
                                    Text("Copiar", style = MaterialTheme.typography.labelMedium, color = colors.text2)
                                }
                            }
                        }
                    }
                }
            }

            // Appearance & Accessibility Group
            item(key = "appearance_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("EXPERIÊNCIA & APARÊNCIA", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp, modifier = Modifier.padding(start = 6.dp))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(38.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.Palette, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Tema do Aplicativo", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text(uiState.themeMode.subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                                    }
                                }

                                // 3-Way Segmented Selector (Lights Out X / Ink Dark / Warm Ceramic)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = colors.canvas,
                                    border = BorderStroke(1.dp, colors.border)
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        NovaThemeMode.entries.forEach { mode ->
                                            val selected = uiState.themeMode == mode
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(if (selected) colors.accent else Color.Transparent)
                                                    .clickable { onSelectTheme(mode) }
                                                    .padding(vertical = 8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = mode.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (selected) Color.White else colors.text2
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = colors.border)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleReducedMotion() }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(38.dp)) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Outlined.SlowMotionVideo, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                    Column {
                                        Text("Reduzir Movimento", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                                        Text("Respeita acessibilidade de movimento", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                                    }
                                }
                                Switch(
                                    checked = uiState.reducedMotion,
                                    onCheckedChange = { onToggleReducedMotion() },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = colors.accent
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Unified Monochrome/Tonal System Settings (zero rainbow iOS icons)
            item(key = "account_group") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("CONTA & SISTEMA", style = MaterialTheme.typography.labelSmall, color = colors.text3, letterSpacing = 1.sp, modifier = Modifier.padding(start = 6.dp))
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = colors.surface1,
                        border = BorderStroke(1.dp, colors.border)
                    ) {
                        Column {
                            SettingsRow(Icons.Outlined.Shield, "Privacidade e Segurança", "Verificação em 2 etapas, biometria") { onSettingTap("Privacidade e Segurança") }
                            HorizontalDivider(color = colors.border)
                            SettingsRow(Icons.Outlined.Storage, "Armazenamento e Dados", "1,4 GB em uso · Download inteligente") { onSettingTap("Armazenamento e Dados") }
                            HorizontalDivider(color = colors.border)
                            SettingsRow(Icons.Outlined.Language, "Idioma", "Português (Brasil)") { onSettingTap("Idioma") }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = NovaTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(shape = RoundedCornerShape(12.dp), color = colors.surface2, modifier = Modifier.size(38.dp)) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, tint = colors.text2, modifier = Modifier.size(20.dp))
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = colors.text1)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.text3, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = colors.text3, modifier = Modifier.size(18.dp))
    }
}
