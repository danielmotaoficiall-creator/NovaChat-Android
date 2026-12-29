package com.novachat.ui.screens

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.Block
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Poll
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Done
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.novachat.data.AttachmentPayload
import com.novachat.media.NovaMediaHelper
import com.novachat.media.NovaVoicePlayer
import com.novachat.media.NovaVoiceRecorder
import com.novachat.model.CallMediaType
import com.novachat.model.ChatCategory
import com.novachat.model.ChatMessage
import com.novachat.model.MessageType
import com.novachat.notifications.NovaForegroundTracker
import com.novachat.state.NovaUiState
import com.novachat.ui.components.AttachmentPickerDialog
import com.novachat.ui.components.AvatarBadge
import com.novachat.ui.components.ContactShareDialog
import com.novachat.ui.components.RichMessageContent
import com.novachat.ui.components.ShareMessageDialog
import com.novachat.ui.components.VoiceRecordingBar
import com.novachat.ui.components.presenceDotColor
import com.novachat.ui.theme.NovaMotion
import com.novachat.ui.theme.NovaTheme
import java.io.File
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ChatDetailScreen(
    uiState: NovaUiState,
    onBack: () -> Unit,
    onLeaveChat: () -> Unit,
    onOpenGroup: (String) -> Unit,
    onOpenContactDetail: () -> Unit,
    onOpenMedia: () -> Unit,
    onSetMuteOption: (conversationId: String, muted: Boolean, summary: String) -> Unit,
    onToggleBlockUser: (targetUid: String, displayName: String) -> Unit,
    onSetDisappearingTimer: (conversationId: String, timer: com.novachat.model.DisappearingTimer) -> Unit,
    onSendPoll: (question: String, options: List<String>, allowMultiple: Boolean, onSent: () -> Unit) -> Unit,
    onVotePoll: (messageId: String, optionIndex: Int, allowMultiple: Boolean) -> Unit,
    onToggleStarMessage: (ChatMessage) -> Unit,
    onStartCall: (CallMediaType) -> Unit,
    onComposerChange: (String) -> Unit,
    onSendMessage: () -> Unit,
    onSendAttachment: (AttachmentPayload) -> Unit,
    onSendVoice: (ByteArray, Long) -> Unit,
    onSendContact: (uid: String?, name: String, handle: String?, phone: String?) -> Unit,
    onDownloadMedia: (messageId: String, chunkCount: Int, onResult: (ByteArray) -> Unit) -> Unit,
    onOpenImageLightbox: (title: String, subtitle: String, bytes: ByteArray) -> Unit,
    onOpenContactChat: (uid: String) -> Unit,
    onShowMessage: (String) -> Unit,
    onToggleMessageActions: (String) -> Unit,
    onLikeMessage: (String) -> Unit,
    onReactMessage: (String, String) -> Unit,
    onStartEditMessage: (ChatMessage) -> Unit,
    onCancelEditMessage: () -> Unit,
    onTogglePinMessage: (ChatMessage) -> Unit,
    onUnpinMessage: () -> Unit,
    onForwardMessage: (targetConversationId: String, msg: ChatMessage) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onStartReply: (ChatMessage) -> Unit,
    onCancelReply: () -> Unit
) {
    val colors = NovaTheme.colors
    val reduced = NovaTheme.reducedMotion
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val chat = uiState.activeChat

    var showAttachmentDialog by remember { mutableStateOf(false) }
    var showContactDialog by remember { mutableStateOf(false) }
    var showDisappearingDialog by remember { mutableStateOf(false) }
    var showPollDialog by remember { mutableStateOf(false) }
    var inChatSearchOpen by remember { mutableStateOf(false) }
    var inChatSearchQuery by remember { mutableStateOf("") }
    var activeSearchMatchCursor by remember { mutableStateOf(0) }
    var sharingMessage by remember { mutableStateOf<ChatMessage?>(null) }
    var isProcessingAttachment by remember { mutableStateOf(false) }
    var pendingCameraAction by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var pendingCameraFilePath by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }

    // Voice recorder & player (properly released on dispose)
    val voiceRecorder = remember { NovaVoiceRecorder() }
    val voicePlayer = remember { NovaVoicePlayer() }
    val voicePlayback by voicePlayer.state.collectAsStateWithLifecycle()
    var isRecordingAudio by remember { mutableStateOf(false) }
    var recordingElapsedMs by remember { mutableLongStateOf(0L) }
    val recordingAmplitudes = remember { mutableStateListOf<Float>() }

    DisposableEffect(chat?.id) {
        NovaForegroundTracker.activeVisibleChatId = chat?.id.orEmpty()
        onDispose {
            if (NovaForegroundTracker.activeVisibleChatId == chat?.id.orEmpty()) {
                NovaForegroundTracker.activeVisibleChatId = ""
            }
            onLeaveChat()
            voiceRecorder.cancel()
            voicePlayer.stopAndRelease()
        }
    }

    LaunchedEffect(isRecordingAudio) {
        if (isRecordingAudio) {
            recordingAmplitudes.clear()
            while (isActive && isRecordingAudio) {
                recordingElapsedMs = voiceRecorder.elapsedMs()
                recordingAmplitudes.add(voiceRecorder.currentAmplitude())
                if (recordingAmplitudes.size > 30) recordingAmplitudes.removeAt(0)
                if (recordingElapsedMs >= 178_000L) {
                    isRecordingAudio = false
                    voiceRecorder.stopAndRead().fold(
                        onSuccess = { (bytes, dur) -> onSendVoice(bytes, dur) },
                        onFailure = { onShowMessage(it.message ?: "Não foi possível enviar o áudio.") }
                    )
                    break
                }
                delay(90L)
            }
        }
    }

    fun startAudioRecording() {
        voicePlayer.stopAndRelease()
        voiceRecorder.start(context).fold(
            onSuccess = {
                recordingElapsedMs = 0L
                isRecordingAudio = true
            },
            onFailure = {
                isRecordingAudio = false
                onShowMessage("Não foi possível acessar o microfone.")
            }
        )
    }

    // Launchers
    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        val file = path?.let { File(it) }
        if (success && file != null && file.exists() && file.length() > 0L) {
            scope.launch {
                isProcessingAttachment = true
                NovaMediaHelper.prepareImageFromFile(context, file).fold(
                    onSuccess = { onSendAttachment(it) },
                    onFailure = { onShowMessage(it.message ?: "Não foi possível preparar a foto.") }
                )
                runCatching { file.delete() }
                isProcessingAttachment = false
            }
        } else {
            runCatching { file?.delete() }
            if (success) onShowMessage("Não foi possível recuperar a foto capturada. Tente novamente.")
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { success ->
        val path = pendingCameraFilePath
        pendingCameraFilePath = null
        val file = path?.let { File(it) }
        if (success && file != null && file.exists() && file.length() > 0L) {
            scope.launch {
                isProcessingAttachment = true
                val uri = androidx.core.content.FileProvider.getUriForFile(
                    context,
                    NovaMediaHelper.authority(context),
                    file
                )
                NovaMediaHelper.prepareVideo(context, uri).fold(
                    onSuccess = { onSendAttachment(it) },
                    onFailure = { onShowMessage(it.message ?: "Não foi possível preparar o vídeo.") }
                )
                runCatching { file.delete() }
                isProcessingAttachment = false
            }
        } else {
            runCatching { file?.delete() }
            if (success) onShowMessage("Não foi possível recuperar o vídeo gravado. Tente novamente.")
        }
    }

    fun launchCameraPhotoNow() {
        runCatching {
            val (uri, file) = NovaMediaHelper.createTempCameraImageUri(context)
            pendingCameraFilePath = file.absolutePath
            takePictureLauncher.launch(uri)
        }.onFailure {
            onShowMessage("Não foi possível abrir a câmera.")
        }
    }

    fun launchCameraVideoNow() {
        runCatching {
            val (uri, file) = NovaMediaHelper.createTempCameraVideoUri(context)
            pendingCameraFilePath = file.absolutePath
            captureVideoLauncher.launch(uri)
        }.onFailure {
            onShowMessage("Não foi possível abrir a câmera de vídeo.")
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingCameraAction
        pendingCameraAction = null
        if (granted) {
            if (action == "VIDEO") launchCameraVideoNow() else launchCameraPhotoNow()
        } else {
            onShowMessage("Permissão de câmera negada. Ative nas configurações para tirar fotos.")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startAudioRecording()
        } else {
            onShowMessage("Permissão de microfone negada. Ative nas configurações para gravar áudio.")
        }
    }

    val pickImageLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingAttachment = true
                NovaMediaHelper.prepareImage(context, uri).fold(
                    onSuccess = { onSendAttachment(it) },
                    onFailure = { onShowMessage(it.message ?: "Não foi possível enviar a imagem.") }
                )
                isProcessingAttachment = false
            }
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingAttachment = true
                NovaMediaHelper.prepareVideo(context, uri).fold(
                    onSuccess = { onSendAttachment(it) },
                    onFailure = { onShowMessage(it.message ?: "Não foi possível enviar o vídeo.") }
                )
                isProcessingAttachment = false
            }
        }
    }

    val pickDocumentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingAttachment = true
                NovaMediaHelper.prepareDocument(context, uri).fold(
                    onSuccess = { onSendAttachment(it) },
                    onFailure = { onShowMessage(it.message ?: "Não foi possível enviar o documento.") }
                )
                isProcessingAttachment = false
            }
        }
    }

    val pickPhoneContactLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { res ->
        val uri = res.data?.data
        if (res.resultCode == Activity.RESULT_OK && uri != null) {
            NovaMediaHelper.readPickedPhoneContact(context, uri).fold(
                onSuccess = { (name, phone) -> onSendContact(null, name, null, phone) },
                onFailure = { onShowMessage(it.message ?: "Não foi possível ler o contato.") }
            )
        }
    }

    fun requestCamera(action: String) {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            if (action == "VIDEO") launchCameraVideoNow() else launchCameraPhotoNow()
        } else {
            pendingCameraAction = action
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    fun requestAudioRecord() {
        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            startAudioRecording()
        } else {
            audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openMessageFile(msg: ChatMessage) {
        val cached = NovaMediaHelper.getCachedFile(context, msg.id, msg.mediaFileName, msg.mediaMime)
        if (cached != null) {
            NovaMediaHelper.openFileExternally(context, cached, msg.mediaMime).onFailure {
                onShowMessage(it.message ?: "Não foi possível abrir o arquivo.")
            }
            return
        }
        val inlineBytes = msg.mediaBytes
        if (inlineBytes != null && inlineBytes.isNotEmpty()) {
            val file = NovaMediaHelper.cacheFile(context, msg.id, msg.mediaFileName, msg.mediaMime, inlineBytes)
            NovaMediaHelper.openFileExternally(context, file, msg.mediaMime).onFailure {
                onShowMessage(it.message ?: "Não foi possível abrir o arquivo.")
            }
            return
        }
        onDownloadMedia(msg.id, msg.mediaChunkCount) { bytes ->
            val file = NovaMediaHelper.cacheFile(context, msg.id, msg.mediaFileName, msg.mediaMime, bytes)
            NovaMediaHelper.openFileExternally(context, file, msg.mediaMime).onFailure {
                onShowMessage(it.message ?: "Não foi possível abrir o arquivo.")
            }
        }
    }

    fun shareMessageExternally(msg: ChatMessage) {
        when (msg.type) {
            MessageType.TEXT -> {
                NovaMediaHelper.shareTextExternally(context, msg.text).onFailure {
                    onShowMessage(it.message ?: "Não foi possível compartilhar a mensagem.")
                }
            }
            MessageType.CONTACT -> {
                val summary = buildString {
                    append(msg.contactName ?: "Contato")
                    if (!msg.contactHandle.isNullOrBlank()) append(" (@${msg.contactHandle.removePrefix("@")})")
                    if (!msg.contactPhone.isNullOrBlank()) append(" · ${msg.contactPhone}")
                }
                NovaMediaHelper.shareTextExternally(context, summary).onFailure {
                    onShowMessage(it.message ?: "Não foi possível compartilhar o contato.")
                }
            }
            MessageType.POLL -> {
                val pollSummary = buildString {
                    append("📊 Enquete: ${msg.text}")
                    msg.pollOptions.forEachIndexed { idx, opt ->
                        append("\n${idx + 1}. ${opt.text} (${opt.voteCount})")
                    }
                }
                NovaMediaHelper.shareTextExternally(context, pollSummary).onFailure {
                    onShowMessage(it.message ?: "Não foi possível compartilhar a enquete.")
                }
            }
            MessageType.IMAGE, MessageType.VIDEO, MessageType.AUDIO, MessageType.DOCUMENT -> {
                val caption = msg.text.takeIf { it.isNotBlank() && !it.startsWith("📷") && !it.startsWith("🎬") && !it.startsWith("🎤") }
                val cached = NovaMediaHelper.getCachedFile(context, msg.id, msg.mediaFileName, msg.mediaMime)
                if (cached != null) {
                    NovaMediaHelper.shareFileExternally(context, cached, msg.mediaMime, caption).onFailure {
                        onShowMessage(it.message ?: "Não foi possível compartilhar o arquivo.")
                    }
                    return
                }
                val inlineBytes = msg.mediaBytes
                if (inlineBytes != null && inlineBytes.isNotEmpty()) {
                    val file = NovaMediaHelper.cacheFile(context, msg.id, msg.mediaFileName, msg.mediaMime, inlineBytes)
                    NovaMediaHelper.shareFileExternally(context, file, msg.mediaMime, caption).onFailure {
                        onShowMessage(it.message ?: "Não foi possível compartilhar o arquivo.")
                    }
                    return
                }
                if (msg.mediaChunkCount > 0) {
                    onDownloadMedia(msg.id, msg.mediaChunkCount) { bytes ->
                        val file = NovaMediaHelper.cacheFile(context, msg.id, msg.mediaFileName, msg.mediaMime, bytes)
                        NovaMediaHelper.shareFileExternally(context, file, msg.mediaMime, caption).onFailure {
                            onShowMessage(it.message ?: "Não foi possível compartilhar o arquivo.")
                        }
                    }
                } else {
                    onShowMessage("Arquivo indisponível para compartilhamento.")
                }
            }
        }
    }

    if (chat == null) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.canvas)
                .statusBarsPadding()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Carregando conversa...", style = MaterialTheme.typography.titleMedium, color = colors.text1)
        }
        return
    }

    val isGroup = chat.category == ChatCategory.GROUP
    val hasText = uiState.composerText.isNotBlank()
    val busySending = uiState.sendingMessage || isProcessingAttachment
    val listState = rememberLazyListState()

    val searchMatchIndices = remember(chat.messages, inChatSearchOpen, inChatSearchQuery) {
        val q = inChatSearchQuery.trim().lowercase()
        if (!inChatSearchOpen || q.isEmpty()) {
            emptyList()
        } else {
            chat.messages.mapIndexedNotNull { idx, m ->
                val matchesText = m.text.lowercase().contains(q)
                val matchesOption = m.pollOptions.any { it.text.lowercase().contains(q) }
                val matchesFile = m.mediaFileName?.lowercase()?.contains(q) == true
                if (matchesText || matchesOption || matchesFile) idx else null
            }
        }
    }
    val activeMatchedMsgId = searchMatchIndices.getOrNull(activeSearchMatchCursor)?.let { chat.messages.getOrNull(it)?.id }

    LaunchedEffect(searchMatchIndices) {
        if (searchMatchIndices.isNotEmpty()) {
            activeSearchMatchCursor = searchMatchIndices.lastIndex
            listState.animateScrollToItem(searchMatchIndices.last() + 1)
        } else {
            activeSearchMatchCursor = 0
        }
    }

    LaunchedEffect(chat.messages.size) {
        if (chat.messages.isNotEmpty() && !inChatSearchOpen) {
            listState.animateScrollToItem(chat.messages.size)
        }
    }

    if (showAttachmentDialog) {
        AttachmentPickerDialog(
            onDismiss = { showAttachmentDialog = false },
            onCameraPhoto = { requestCamera("PHOTO") },
            onGalleryImage = {
                pickImageLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onVideoPick = {
                pickVideoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
            },
            onCameraVideo = { requestCamera("VIDEO") },
            onDocumentPick = { pickDocumentLauncher.launch(arrayOf("*/*")) },
            onVoiceRecord = { requestAudioRecord() },
            onContactPick = { showContactDialog = true },
            onCreatePoll = { showPollDialog = true }
        )
    }

    if (showPollDialog) {
        com.novachat.ui.components.CreatePollDialog(
            isSending = uiState.sendingMessage,
            onDismiss = { showPollDialog = false },
            onCreatePoll = { q, opts, allowMulti ->
                onSendPoll(q, opts, allowMulti) {
                    showPollDialog = false
                }
            }
        )
    }

    if (showContactDialog) {
        ContactShareDialog(
            contacts = uiState.contacts,
            onDismiss = { showContactDialog = false },
            onPickFromPhone = {
                runCatching {
                    val intent = Intent(Intent.ACTION_PICK, ContactsContract.CommonDataKinds.Phone.CONTENT_URI)
                    pickPhoneContactLauncher.launch(intent)
                }.onFailure {
                    onShowMessage("Não foi possível abrir a agenda do aparelho.")
                }
            },
            onSelectNovaContact = { person ->
                onSendContact(person.id, person.name, person.role.removePrefix("@"), null)
            }
        )
    }

    sharingMessage?.let { targetMsg ->
        ShareMessageDialog(
            message = targetMsg,
            chats = uiState.chats,
            onDismiss = { sharingMessage = null },
            onForwardToChat = { targetConvId -> onForwardMessage(targetConvId, targetMsg) },
            onShareExternal = { shareMessageExternally(targetMsg) }
        )
    }

    if (showDisappearingDialog) {
        com.novachat.ui.components.DisappearingTimerDialog(
            currentSeconds = chat.disappearingSeconds,
            onSelect = { timer -> onSetDisappearingTimer(chat.id, timer) },
            onDismiss = { showDisappearingDialog = false }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Header
        val isMuted = uiState.mutedChatIds.contains(chat.id)
        val isBlocked = uiState.isActiveDirectChatBlocked
        val otherUid = uiState.activeDirectOtherUid.orEmpty()
        var showHeaderMenu by remember { mutableStateOf(false) }

        Surface(color = colors.glass) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    com.novachat.ui.components.NovaFloatingCircleButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Voltar",
                        onClick = onBack,
                        size = 38.dp
                    )
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { if (isGroup) onOpenGroup(chat.id) else onOpenContactDetail() }
                            .padding(vertical = 2.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AvatarBadge(
                            avatar = chat.avatar,
                            size = 38.dp,
                            cornerRadius = 19.dp,
                            presence = if (isGroup || isBlocked) null else chat.presence,
                            onlineDotBorderColor = colors.surface1
                        )
                        Column {
                            Text(chat.name, style = MaterialTheme.typography.titleMedium, color = colors.text1, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val headerSubtitle = when {
                                isBlocked -> "Contato bloqueado"
                                chat.typing && !chat.typingLabel.isNullOrBlank() -> chat.typingLabel
                                else -> chat.membersLabel ?: chat.presence.label
                            }
                            val headerSubtitleColor = when {
                                isBlocked -> colors.coral
                                chat.typing -> colors.online
                                isGroup -> colors.text3
                                else -> presenceDotColor(chat.presence)
                            }
                            Text(
                                text = headerSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontStyle = if (chat.typing) FontStyle.Italic else FontStyle.Normal,
                                fontWeight = if (chat.typing) FontWeight.SemiBold else FontWeight.Normal,
                                color = headerSubtitleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    com.novachat.ui.components.NovaFloatingCircleButton(
                        icon = Icons.Rounded.Call,
                        contentDescription = "Chamada de voz",
                        onClick = { onStartCall(CallMediaType.VOICE) },
                        size = 36.dp,
                        tint = colors.text2,
                        containerColor = Color.Transparent
                    )
                    com.novachat.ui.components.NovaFloatingCircleButton(
                        icon = Icons.Rounded.Videocam,
                        contentDescription = "Chamada de vídeo",
                        onClick = { onStartCall(CallMediaType.VIDEO) },
                        size = 36.dp,
                        tint = colors.text2,
                        containerColor = Color.Transparent
                    )
                    Box {
                        com.novachat.ui.components.NovaFloatingCircleButton(
                            icon = androidx.compose.material.icons.Icons.Rounded.MoreVert,
                            contentDescription = "Mais opções",
                            onClick = { showHeaderMenu = true },
                            size = 36.dp,
                            tint = colors.text2,
                            containerColor = Color.Transparent
                        )
                        com.novachat.ui.components.NovaAnchoredMenu(
                            expanded = showHeaderMenu,
                            onDismiss = { showHeaderMenu = false },
                            entries = buildList {
                                add(
                                    com.novachat.ui.components.NovaAnchoredMenuEntry(
                                        label = "Buscar na conversa",
                                        icon = Icons.Outlined.Search,
                                        onClick = {
                                            inChatSearchOpen = true
                                            inChatSearchQuery = ""
                                        }
                                    )
                                )
                                add(
                                    com.novachat.ui.components.NovaAnchoredMenuEntry(
                                        label = "Criar enquete",
                                        icon = Icons.Outlined.Poll,
                                        onClick = { showPollDialog = true }
                                    )
                                )
                                add(
                                    com.novachat.ui.components.NovaAnchoredMenuEntry(
                                        label = if (isGroup) "Detalhes do grupo" else "Ver perfil do contato",
                                        icon = Icons.Outlined.PersonOutline,
                                        onClick = { if (isGroup) onOpenGroup(chat.id) else onOpenContactDetail() }
                                    )
                                )
                                add(
                                    com.novachat.ui.components.NovaAnchoredMenuEntry(
                                        label = "Mídia e documentos",
                                        icon = Icons.Outlined.PhotoLibrary,
                                        onClick = onOpenMedia
                                    )
                                )
                                val currentTimer = com.novachat.model.DisappearingTimer.fromSeconds(chat.disappearingSeconds)
                                add(
                                    com.novachat.ui.components.NovaAnchoredMenuEntry(
                                        label = if (currentTimer == com.novachat.model.DisappearingTimer.OFF) {
                                            "Mensagens temporárias"
                                        } else {
                                            "Temporárias (${currentTimer.shortLabel})"
                                        },
                                        icon = Icons.Outlined.Timer,
                                        onClick = { showDisappearingDialog = true }
                                    )
                                )
                                add(
                                    com.novachat.ui.components.NovaAnchoredMenuEntry(
                                        label = if (isMuted) "Reativar som" else "Desativar som",
                                        icon = if (isMuted) Icons.Outlined.NotificationsActive else Icons.Outlined.MusicOff,
                                        onClick = {
                                            onSetMuteOption(
                                                chat.id,
                                                !isMuted,
                                                if (isMuted) "Notificações reativadas" else "Som desativado para esta conversa"
                                            )
                                        }
                                    )
                                )
                                add(
                                    com.novachat.ui.components.NovaAnchoredMenuEntry(
                                        label = "Silenciar Para Sempre",
                                        icon = Icons.Outlined.NotificationsOff,
                                        destructive = !isGroup && otherUid.isBlank(),
                                        onClick = {
                                            onSetMuteOption(chat.id, true, "Conversa silenciada permanentemente")
                                        }
                                    )
                                )
                                if (!isGroup && otherUid.isNotBlank()) {
                                    add(
                                        com.novachat.ui.components.NovaAnchoredMenuEntry(
                                            label = if (isBlocked) "Desbloquear contato" else "Bloquear contato",
                                            icon = if (isBlocked) Icons.Outlined.CheckCircle else Icons.Outlined.Block,
                                            destructive = !isBlocked,
                                            onClick = { onToggleBlockUser(otherUid, chat.name) }
                                        )
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
        HorizontalDivider(color = colors.border)

        // Inline In-Chat Search Bar (WhatsApp / Telegram style)
        if (inChatSearchOpen) {
            Surface(color = colors.surface1, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Outlined.Search, contentDescription = null, tint = colors.text3, modifier = Modifier.size(18.dp))
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (inChatSearchQuery.isEmpty()) {
                            Text("Buscar nesta conversa...", style = MaterialTheme.typography.bodyMedium, color = colors.text3)
                        }
                        BasicTextField(
                            value = inChatSearchQuery,
                            onValueChange = { inChatSearchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = colors.text1),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (inChatSearchQuery.isNotBlank()) {
                        val counterText = if (searchMatchIndices.isEmpty()) {
                            "0/0"
                        } else {
                            "${activeSearchMatchCursor + 1}/${searchMatchIndices.size}"
                        }
                        Text(counterText, style = MaterialTheme.typography.labelSmall, color = colors.text3)
                        Icon(
                            Icons.Rounded.KeyboardArrowUp,
                            contentDescription = "Resultado anterior",
                            tint = if (searchMatchIndices.isNotEmpty()) colors.text1 else colors.text3,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable(enabled = searchMatchIndices.isNotEmpty()) {
                                    val prev = if (activeSearchMatchCursor <= 0) searchMatchIndices.lastIndex else activeSearchMatchCursor - 1
                                    activeSearchMatchCursor = prev
                                    scope.launch { listState.animateScrollToItem(searchMatchIndices[prev] + 1) }
                                }
                        )
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = "Próximo resultado",
                            tint = if (searchMatchIndices.isNotEmpty()) colors.text1 else colors.text3,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable(enabled = searchMatchIndices.isNotEmpty()) {
                                    val next = (activeSearchMatchCursor + 1) % searchMatchIndices.size
                                    activeSearchMatchCursor = next
                                    scope.launch { listState.animateScrollToItem(searchMatchIndices[next] + 1) }
                                }
                        )
                    }
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Fechar busca",
                        tint = colors.text2,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable {
                                inChatSearchOpen = false
                                inChatSearchQuery = ""
                            }
                    )
                }
            }
            HorizontalDivider(color = colors.border)
        }

        // Active Disappearing Messages Banner
        if (chat.disappearingSeconds > 0L) {
            val activeTimer = com.novachat.model.DisappearingTimer.fromSeconds(chat.disappearingSeconds)
            Surface(
                color = colors.accentSoft,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDisappearingDialog = true }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        androidx.compose.material.icons.Icons.Outlined.Timer,
                        contentDescription = null,
                        tint = colors.accentText,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "Mensagens temporárias ativas · somem após ${activeTimer.label}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentText,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "Alterar",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.accentText,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            HorizontalDivider(color = colors.border)
        }

        // Pinned Message Banner (WhatsApp / Telegram style)
        if (!chat.pinnedMessageId.isNullOrBlank() && !chat.pinnedMessageText.isNullOrBlank()) {
            Surface(
                color = colors.surface1,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        val targetIndex = chat.messages.indexOfFirst { it.id == chat.pinnedMessageId }
                        if (targetIndex >= 0) {
                            scope.launch {
                                listState.animateScrollToItem(targetIndex + 1)
                            }
                        } else {
                            onShowMessage("Mensagem fixada fora da janela recente.")
                        }
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(30.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = "Mensagem fixada",
                        tint = colors.accentText,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mensagem fixada${chat.pinnedMessageSender?.let { " · $it" }.orEmpty()}",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = colors.accentText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = chat.pinnedMessageText,
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.text2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Desfixar mensagem",
                        tint = colors.text3,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { onUnpinMessage() }
                    )
                }
            }
            HorizontalDivider(color = colors.border)
        }

        // Messages Canvas
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 18.dp.toPx()
                var x = step / 2f
                while (x < size.width) {
                    var y = step / 2f
                    while (y < size.height) {
                        drawCircle(color = colors.dotGrid, radius = 1.2.dp.toPx(), center = Offset(x, y))
                        y += step
                    }
                    x += step
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (chat.messages.isEmpty()) {
                    item(key = "empty_msgs") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = colors.surface1,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text(
                                    text = "Envie a primeira mensagem segura para ${chat.name}.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.text2,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                                )
                            }
                        }
                    }
                } else {
                    item(key = "e2e_badge") {
                        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
                            Surface(
                                shape = CircleShape,
                                color = colors.surface1,
                                border = BorderStroke(1.dp, colors.border)
                            ) {
                                Text(
                                    text = "Conversa privada no NovaChat",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.text3,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    itemsIndexed(chat.messages, key = { _, m -> m.id }) { idx, msg ->
                        val prev = chat.messages.getOrNull(idx - 1)
                        val samePrev = prev != null && prev.fromMe == msg.fromMe && prev.senderName == msg.senderName
                        val shape = if (msg.fromMe) {
                            RoundedCornerShape(
                                topStart = 20.dp,
                                topEnd = if (samePrev) 6.dp else 20.dp,
                                bottomEnd = 6.dp,
                                bottomStart = 20.dp
                            )
                        } else {
                            RoundedCornerShape(
                                topStart = if (samePrev) 6.dp else 20.dp,
                                topEnd = 20.dp,
                                bottomEnd = 20.dp,
                                bottomStart = 6.dp
                            )
                        }

                        val showActions = uiState.activeReactionMessageId == msg.id
                        val isPinnedMsg = chat.pinnedMessageId == msg.id
                        val bubblePadding = if (msg.type == MessageType.IMAGE || msg.type == MessageType.VIDEO) 6.dp else 12.dp

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = if (samePrev) 1.dp else 7.dp),
                            horizontalAlignment = if (msg.fromMe) Alignment.End else Alignment.Start
                        ) {
                            if (showActions) {
                                Surface(
                                    shape = RoundedCornerShape(20.dp),
                                    color = colors.surface1,
                                    border = BorderStroke(1.dp, colors.borderStrong),
                                    shadowElevation = 6.dp,
                                    modifier = Modifier.padding(bottom = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        listOf("❤️", "🔥", "😂", "👍").forEach { emoji ->
                                            Text(
                                                text = emoji,
                                                fontSize = 16.sp,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .clickable { onReactMessage(msg.id, emoji) }
                                                    .padding(4.dp)
                                            )
                                        }
                                        Box(Modifier.width(1.dp).height(16.dp).background(colors.borderStrong))
                                        Text(
                                            text = "Resp.",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = colors.accentText,
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable { onStartReply(msg) }
                                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                        )
                                        Icon(
                                            Icons.Rounded.PushPin,
                                            contentDescription = if (isPinnedMsg) "Desfixar mensagem" else "Fixar mensagem",
                                            tint = if (isPinnedMsg) colors.accentText else colors.text1,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .clickable { onTogglePinMessage(msg) }
                                                .padding(3.dp)
                                        )
                                        Icon(
                                            imageVector = if (msg.isStarred) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                                            contentDescription = if (msg.isStarred) "Remover das favoritas" else "Salvar nas favoritas",
                                            tint = if (msg.isStarred) Color(0xFFF59E0B) else colors.text1,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .clickable { onToggleStarMessage(msg) }
                                                .padding(3.dp)
                                        )
                                        if (msg.fromMe && msg.type == MessageType.TEXT) {
                                            Icon(
                                                Icons.Rounded.Edit,
                                                contentDescription = "Editar mensagem",
                                                tint = colors.text1,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onStartEditMessage(msg) }
                                                    .padding(3.dp)
                                            )
                                        }
                                        Icon(
                                            Icons.Rounded.Share,
                                            contentDescription = "Compartilhar mensagem",
                                            tint = colors.text1,
                                            modifier = Modifier
                                                .size(24.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    onToggleMessageActions(msg.id)
                                                    sharingMessage = msg
                                                }
                                                .padding(3.dp)
                                        )
                                        if (msg.fromMe) {
                                            Icon(
                                                Icons.Rounded.DeleteOutline,
                                                contentDescription = "Apagar mensagem",
                                                tint = colors.coral,
                                                modifier = Modifier
                                                    .size(24.dp)
                                                    .clip(CircleShape)
                                                    .clickable { onDeleteMessage(msg.id) }
                                                    .padding(3.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            val isActiveSearchMatch = activeMatchedMsgId == msg.id
                            Box {
                                Box(
                                    modifier = Modifier
                                        .widthIn(max = 296.dp)
                                        .clip(shape)
                                        .then(
                                            if (msg.fromMe) {
                                                Modifier
                                                    .background(
                                                        Brush.linearGradient(listOf(colors.sentBubbleStart, colors.sentBubbleEnd))
                                                    )
                                                    .then(
                                                        if (isActiveSearchMatch) Modifier.border(2.dp, Color(0xFFF59E0B), shape)
                                                        else Modifier
                                                    )
                                            } else {
                                                Modifier
                                                    .background(colors.recvBubble)
                                                    .border(
                                                        width = if (isActiveSearchMatch) 2.dp else 1.dp,
                                                        color = when {
                                                            isActiveSearchMatch -> Color(0xFFF59E0B)
                                                            isPinnedMsg -> colors.accent
                                                            else -> colors.border
                                                        },
                                                        shape = shape
                                                    )
                                            }
                                        )
                                        .combinedClickable(
                                            onClick = { onToggleMessageActions(msg.id) },
                                            onDoubleClick = { onLikeMessage(msg.id) },
                                            onLongClick = { onToggleMessageActions(msg.id) }
                                        )
                                ) {
                                    Column {
                                        if (msg.senderName != null && !samePrev) {
                                            Text(
                                                text = msg.senderName,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold,
                                                color = colors.accentText,
                                                modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 8.dp)
                                            )
                                        }

                                        msg.replyTo?.let { ref ->
                                            Row(
                                                modifier = Modifier
                                                    .padding(start = 10.dp, end = 10.dp, top = 8.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .background(Color.Black.copy(alpha = 0.18f))
                                                    .padding(8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Box(
                                                    Modifier
                                                        .width(3.dp)
                                                        .height(28.dp)
                                                        .clip(CircleShape)
                                                        .background(if (msg.fromMe) Color.White else colors.accent)
                                                )
                                                Column {
                                                    Text(ref.senderName, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold, color = if (msg.fromMe) Color.White else colors.text1)
                                                    Text(ref.preview, style = MaterialTheme.typography.labelSmall, color = if (msg.fromMe) Color.White.copy(alpha = 0.8f) else colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                }
                                            }
                                        }

                                        Column(modifier = Modifier.padding(horizontal = bubblePadding, vertical = 8.dp)) {
                                            RichMessageContent(
                                                msg = msg,
                                                isLoadingMedia = uiState.loadingMediaMessageId == msg.id,
                                                voicePlayback = voicePlayback,
                                                onOpenImage = { target ->
                                                    val bytes = target.mediaBytes
                                                    if (bytes != null) {
                                                        onOpenImageLightbox(
                                                            target.mediaFileName ?: "Foto",
                                                            "${if (target.fromMe) "Você" else chat.name} · ${target.time}",
                                                            bytes
                                                        )
                                                    } else if (target.mediaChunkCount > 0) {
                                                        onDownloadMedia(target.id, target.mediaChunkCount) { downloaded ->
                                                            onOpenImageLightbox(
                                                                target.mediaFileName ?: "Foto",
                                                                "${if (target.fromMe) "Você" else chat.name} · ${target.time}",
                                                                downloaded
                                                            )
                                                        }
                                                    }
                                                },
                                                onOpenVideo = { target -> openMessageFile(target) },
                                                onToggleAudio = { target ->
                                                    val bytes = target.mediaBytes
                                                    if (bytes != null && bytes.isNotEmpty()) {
                                                        voicePlayer.togglePlay(context, target.id, bytes, scope, onShowMessage)
                                                    } else {
                                                        onDownloadMedia(target.id, target.mediaChunkCount) { downloaded ->
                                                            voicePlayer.togglePlay(context, target.id, downloaded, scope, onShowMessage)
                                                        }
                                                    }
                                                },
                                                onCycleAudioSpeed = {
                                                    val spd = voicePlayer.cyclePlaybackSpeed()
                                                    val txt = if (spd == 1.5f) "1.5x" else "${spd.toInt()}x"
                                                    onShowMessage("Velocidade do áudio: $txt")
                                                },
                                                onSeekAudio = { target, frac ->
                                                    voicePlayer.seekToFraction(target.id, frac)
                                                },
                                                onOpenDocument = { target -> openMessageFile(target) },
                                                onContactAction = { target ->
                                                    when {
                                                        !target.contactUid.isNullOrBlank() -> onOpenContactChat(target.contactUid)
                                                        !target.contactPhone.isNullOrBlank() -> {
                                                            NovaMediaHelper.openDialer(context, target.contactPhone).onFailure {
                                                                onShowMessage(it.message ?: "Não foi possível abrir o discador.")
                                                            }
                                                        }
                                                        else -> onShowMessage("Contato: ${target.contactName ?: "Contato"}")
                                                    }
                                                },
                                                onVotePoll = onVotePoll,
                                                onDoubleTapLike = { onLikeMessage(msg.id) },
                                                onLongPressActions = { onToggleMessageActions(msg.id) }
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.End)
                                                    .padding(horizontal = if (msg.type == MessageType.IMAGE || msg.type == MessageType.VIDEO) 6.dp else 0.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                if (msg.isStarred) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Star,
                                                        contentDescription = "Favorita",
                                                        tint = Color(0xFFF59E0B),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                                if (isPinnedMsg) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.PushPin,
                                                        contentDescription = "Fixada",
                                                        tint = if (msg.fromMe) Color.White.copy(alpha = 0.8f) else colors.accentText,
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                }
                                                Icon(
                                                    imageVector = if (msg.likedByMe) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                                    contentDescription = "Curtir mensagem",
                                                    tint = if (msg.likedByMe) colors.coral else if (msg.fromMe) Color.White.copy(alpha = 0.72f) else colors.text3,
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .clickable { onLikeMessage(msg.id) }
                                                )
                                                Icon(
                                                    imageVector = Icons.Rounded.Share,
                                                    contentDescription = "Compartilhar mensagem",
                                                    tint = if (msg.fromMe) Color.White.copy(alpha = 0.72f) else colors.text3,
                                                    modifier = Modifier
                                                        .size(15.dp)
                                                        .clip(CircleShape)
                                                        .clickable { sharingMessage = msg }
                                                )
                                                val metaLabel = if (msg.isEdited) "editada · ${msg.time}" else msg.time
                                                Text(
                                                    text = metaLabel,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontStyle = if (msg.isEdited) FontStyle.Italic else FontStyle.Normal,
                                                    color = if (msg.fromMe) Color.White.copy(alpha = 0.8f) else colors.text3
                                                )
                                                if (msg.fromMe) {
                                                    Icon(
                                                        imageVector = if (msg.isRead) Icons.Rounded.DoneAll else Icons.Rounded.Done,
                                                        contentDescription = if (msg.isRead) "Lida" else "Enviada",
                                                        tint = if (msg.isRead) colors.online else Color.White.copy(alpha = 0.72f),
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (msg.reaction != null) {
                                    val badgeText = if (msg.reactionCount > 1) "${msg.reaction} ${msg.reactionCount}" else msg.reaction
                                    Surface(
                                        shape = CircleShape,
                                        color = colors.surface1,
                                        border = BorderStroke(1.dp, colors.borderStrong),
                                        modifier = Modifier
                                            .align(if (msg.fromMe) Alignment.BottomStart else Alignment.BottomEnd)
                                            .padding(top = 4.dp)
                                            .clip(CircleShape)
                                            .clickable { onLikeMessage(msg.id) }
                                    ) {
                                        Text(
                                            text = badgeText,
                                            fontSize = 12.sp,
                                            color = colors.text1,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Editing Banner
        if (uiState.isEditingMessage) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.accent.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.width(3.dp).height(30.dp).clip(CircleShape).background(colors.accent))
                        Icon(Icons.Rounded.Edit, contentDescription = null, tint = colors.accentText, modifier = Modifier.size(16.dp))
                        Column {
                            Text("Editando mensagem", style = MaterialTheme.typography.labelSmall, color = colors.accentText, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = uiState.editingOriginalText.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.text2,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Cancelar edição",
                        tint = colors.text3,
                        modifier = Modifier.size(20.dp).clickable { onCancelEditMessage() }
                    )
                }
            }
        }

        // Reply Banner
        uiState.replyingTo?.let { ref ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 4.dp),
                shape = RoundedCornerShape(16.dp),
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.borderStrong)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(Modifier.width(3.dp).height(30.dp).clip(CircleShape).background(colors.accent))
                        Column {
                            Text("Respondendo a ${ref.senderName}", style = MaterialTheme.typography.labelSmall, color = colors.accentText, fontWeight = FontWeight.SemiBold)
                            Text(ref.preview, style = MaterialTheme.typography.bodyMedium, color = colors.text2, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = "Cancelar resposta",
                        tint = colors.text3,
                        modifier = Modifier.size(20.dp).clickable { onCancelReply() }
                    )
                }
            }
        }

        // Blocked Contact Banner OR Voice Recording Bar OR Floating Pill Composer
        if (isBlocked && otherUid.isNotBlank()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                shape = RoundedCornerShape(20.dp),
                color = colors.surface1,
                border = BorderStroke(1.dp, colors.coral.copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = colors.coral, modifier = Modifier.size(20.dp))
                        Text(
                            text = "Você bloqueou ${chat.name}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.text2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Button(
                        onClick = { onToggleBlockUser(otherUid, chat.name) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Text("Desbloquear", style = MaterialTheme.typography.labelMedium, color = Color.White)
                    }
                }
            }
        } else if (isRecordingAudio) {
            VoiceRecordingBar(
                elapsedMs = recordingElapsedMs,
                amplitudes = recordingAmplitudes,
                onCancel = {
                    isRecordingAudio = false
                    voiceRecorder.cancel()
                    onShowMessage("Gravação cancelada")
                },
                onSend = {
                    isRecordingAudio = false
                    voiceRecorder.stopAndRead().fold(
                        onSuccess = { (bytes, dur) -> onSendVoice(bytes, dur) },
                        onFailure = { onShowMessage(it.message ?: "Não foi possível gravar o áudio.") }
                    )
                }
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 50.dp, max = 120.dp),
                    shape = RoundedCornerShape(26.dp),
                    color = colors.surface1,
                    border = BorderStroke(1.dp, if (uiState.isEditingMessage) colors.accent else colors.borderStrong)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (uiState.composerText.isEmpty()) {
                                Text(
                                    text = if (uiState.isEditingMessage) "Editar mensagem..." else "Mensagem...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.text3
                                )
                            }
                            BasicTextField(
                                value = uiState.composerText,
                                onValueChange = onComposerChange,
                                maxLines = 4,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.text1),
                                cursorBrush = SolidColor(colors.accent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                keyboardActions = KeyboardActions(onSend = { onSendMessage() }),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        if (!uiState.isEditingMessage) {
                            // Paperclip (Documents, Image, Video, Audio, Contact, Camera)
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !busySending) { showAttachmentDialog = true },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AttachFile,
                                    contentDescription = "Anexar mídia ou documento",
                                    tint = colors.text2,
                                    modifier = Modifier.size(21.dp).rotate(45f)
                                )
                            }

                            // Quick Camera button (WhatsApp style — visible when input is empty)
                            if (!hasText) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = !busySending) { requestCamera("PHOTO") },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PhotoCamera,
                                        contentDescription = "Tirar foto com a câmera",
                                        tint = colors.text2,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Dynamic Action Button: Check (Edit) / Send (Typing) / Mic (Empty)
                Surface(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !busySending) {
                            if (uiState.isEditingMessage || hasText) onSendMessage() else requestAudioRecord()
                        },
                    color = colors.accent
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        AnimatedContent(
                            targetState = Triple(busySending, uiState.isEditingMessage, hasText),
                            transitionSpec = {
                                (fadeIn(NovaMotion.fastTween(reduced)) + scaleIn(NovaMotion.fastTween(reduced), initialScale = 0.85f))
                                    .togetherWith(fadeOut(NovaMotion.fastTween(reduced)) + scaleOut(NovaMotion.fastTween(reduced), targetScale = 0.85f))
                            },
                            label = "composerAction"
                        ) { (loading, editingMode, textMode) ->
                            when {
                                loading -> CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = Color.White)
                                editingMode -> Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Salvar edição",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                                textMode -> Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = "Enviar mensagem",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                else -> Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = "Gravar áudio",
                                    tint = Color.White,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
