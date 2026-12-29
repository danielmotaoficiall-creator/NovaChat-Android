package com.novachat.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.novachat.model.ArtKind
import com.novachat.model.ContactPerson
import com.novachat.security.AuthValidator
import com.novachat.ui.theme.NovaTheme

@Composable
fun FindByHandleDialog(
    onDismiss: () -> Unit,
    onSubmitHandle: (String) -> Unit
) {
    val colors = NovaTheme.colors
    var handle by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Conversar por @usuario", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        tint = colors.text2,
                        modifier = Modifier.size(20.dp).clickable { onDismiss() }
                    )
                }

                Text(
                    "Digite o @usuario exato de alguém cadastrado no NovaChat para abrir uma conversa segura.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text2
                )

                OutlinedTextField(
                    value = handle,
                    onValueChange = { handle = AuthValidator.sanitizeHandle(it) },
                    label = { Text("Usuário") },
                    prefix = { Text("@", color = colors.text3) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderStrong,
                        focusedContainerColor = colors.canvas,
                        unfocusedContainerColor = colors.canvas,
                        focusedTextColor = colors.text1,
                        unfocusedTextColor = colors.text1
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = { onSubmitHandle(handle) },
                    enabled = handle.length >= 3,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text("Buscar e iniciar chat", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun CreateGroupDialog(
    contacts: List<ContactPerson>,
    onDismiss: () -> Unit,
    onCreateGroup: (title: String, description: String, memberUids: Set<String>) -> Unit
) {
    val colors = NovaTheme.colors
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedIds by remember { mutableStateOf(emptySet<String>()) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Novo Grupo", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        tint = colors.text2,
                        modifier = Modifier.size(20.dp).clickable { onDismiss() }
                    )
                }

                val fieldColors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = colors.accent,
                    unfocusedBorderColor = colors.borderStrong,
                    focusedContainerColor = colors.canvas,
                    unfocusedContainerColor = colors.canvas,
                    focusedTextColor = colors.text1,
                    unfocusedTextColor = colors.text1
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(60) },
                    label = { Text("Nome do grupo") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(200) },
                    label = { Text("Descrição (opcional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    "Participantes (${selectedIds.size} selecionados)",
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.text2
                )

                if (contacts.isEmpty()) {
                    Text(
                        "Nenhum outro usuário cadastrado ainda. Convide alguém para criar conta no NovaChat.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text3
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().heightIn(max = 190.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(contacts, key = { it.id }) { ct ->
                            val picked = ct.id in selectedIds
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        selectedIds = if (picked) selectedIds - ct.id else selectedIds + ct.id
                                    },
                                color = if (picked) colors.accentSoft else colors.canvas,
                                border = BorderStroke(1.dp, if (picked) colors.accent else colors.border)
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    AvatarBadge(avatar = ct.avatar, size = 34.dp, cornerRadius = 11.dp)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(ct.name, style = MaterialTheme.typography.labelLarge, color = colors.text1)
                                        Text(ct.role, style = MaterialTheme.typography.labelSmall, color = colors.text3)
                                    }
                                    if (picked) {
                                        Box(
                                            modifier = Modifier.size(22.dp).clip(CircleShape).background(colors.accent),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = { onCreateGroup(title, description, selectedIds) },
                    enabled = title.trim().length >= 2 && selectedIds.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text("Criar grupo", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun PublishStatusDialog(
    onDismiss: () -> Unit,
    onPublish: (caption: String, art: ArtKind) -> Unit
) {
    val colors = NovaTheme.colors
    var caption by remember { mutableStateOf("") }
    var selectedArt by remember { mutableStateOf(ArtKind.STUDIO) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = colors.surface1,
            border = BorderStroke(1.dp, colors.borderStrong)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Publicar Momento", style = MaterialTheme.typography.titleMedium, color = colors.text1)
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Fechar",
                        tint = colors.text2,
                        modifier = Modifier.size(20.dp).clickable { onDismiss() }
                    )
                }

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(280) },
                    label = { Text("O que você quer compartilhar?") },
                    minLines = 2,
                    maxLines = 4,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.borderStrong,
                        focusedContainerColor = colors.canvas,
                        unfocusedContainerColor = colors.canvas,
                        focusedTextColor = colors.text1,
                        unfocusedTextColor = colors.text1
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Estilo visual de fundo", style = MaterialTheme.typography.labelMedium, color = colors.text2)

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ArtKind.entries) { art ->
                        val picked = selectedArt == art
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { selectedArt = art }
                        ) {
                            EditorialArtCanvas(kind = art, modifier = Modifier.matchParentSize())
                            if (picked) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(Color.Black.copy(alpha = 0.35f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(2.dp))

                Button(
                    onClick = { onPublish(caption, selectedArt) },
                    enabled = caption.trim().isNotEmpty(),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text("Publicar por 24h", color = Color.White, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
