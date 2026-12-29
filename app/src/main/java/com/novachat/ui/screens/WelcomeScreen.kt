package com.novachat.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novachat.state.NovaUiState
import com.novachat.ui.components.NovaBrandMark
import com.novachat.ui.theme.NovaTheme

@Composable
fun WelcomeScreen(
    uiState: NovaUiState,
    onLoginClick: () -> Unit,
    onCreateAccountClick: () -> Unit,
    onGuestClick: () -> Unit,
    onCycleTheme: () -> Unit
) {
    val colors = NovaTheme.colors

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .background(
                Brush.radialGradient(
                    colors = listOf(colors.accent.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(520f, 260f),
                    radius = 780f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Text(
                        text = "Criptografia ponta a ponta",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.text2,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable { onCycleTheme() },
                    color = colors.surface1,
                    border = BorderStroke(1.dp, colors.border)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (colors.isDark) Icons.Outlined.LightMode else Icons.Outlined.DarkMode,
                            contentDescription = "Alternar tema",
                            tint = colors.text2,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            Column {
                NovaBrandMark(size = 64.dp)
                Spacer(Modifier.height(22.dp))
                Text(
                    text = "NOVACHAT 2.0",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentText,
                    letterSpacing = 1.6.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Conversas claras.\nPrivacidade real.",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.text1
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "Mensagens instantâneas, voz cristalina e mídia organizada sem ruído visual. Feito para telas OLED e gestos fluidos.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = colors.text2
                )
                Spacer(Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureProofCard(
                        title = "Zero Anúncios",
                        subtitle = "Seus dados ficam no seu aparelho.",
                        modifier = Modifier.weight(1f)
                    )
                    FeatureProofCard(
                        title = "120 Hz Fluido",
                        subtitle = "Física natural em cada gesto.",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onLoginClick,
                    enabled = !uiState.loginLoading,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.accent,
                        disabledContainerColor = colors.accent.copy(alpha = 0.85f)
                    )
                ) {
                    if (uiState.loginLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = Color.White
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Conectando...", color = Color.White, fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("Entrar no NovaChat", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }

                OutlinedButton(
                    onClick = onCreateAccountClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, colors.borderStrong),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = colors.surface1,
                        contentColor = colors.text1
                    )
                ) {
                    Text("Criar nova conta", fontWeight = FontWeight.SemiBold)
                }

                TextButton(
                    onClick = onGuestClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Explorar como convidado", color = colors.text2, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun FeatureProofCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = NovaTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = colors.surface1,
        border = BorderStroke(1.dp, colors.border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = colors.text1)
            Spacer(Modifier.height(3.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = colors.text3)
        }
    }
}
