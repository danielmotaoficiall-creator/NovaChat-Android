package com.novachat.state

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.novachat.calls.NovaWebRtcEngine
import com.novachat.calls.WebRtcUiState
import com.novachat.data.AttachmentPayload
import com.novachat.data.CallHistoryRecord
import com.novachat.data.ConversationRecord
import com.novachat.data.FirebaseNovaRepository
import com.novachat.data.MessageRecord
import com.novachat.data.NovaAvatarStore
import com.novachat.data.NovaRepository
import com.novachat.data.StatusRecord
import com.novachat.data.UserProfile
import com.novachat.media.NovaMediaHelper
import com.novachat.model.ActiveCallOverlay
import com.novachat.model.ArtKind
import com.novachat.model.AvatarStyle
import com.novachat.model.CallDirection
import com.novachat.model.CallMediaType
import com.novachat.model.CallPhase
import com.novachat.model.CallRecord
import com.novachat.model.ChatCategory
import com.novachat.model.ChatMessage
import com.novachat.model.ChatThread
import com.novachat.model.ContactPerson
import com.novachat.model.GroupDetail
import com.novachat.model.GroupMember
import com.novachat.model.LightboxMedia
import com.novachat.model.MediaDocument
import com.novachat.model.MediaPhoto
import com.novachat.model.MediaVideo
import com.novachat.model.MessageType
import com.novachat.model.NovaThemeMode
import com.novachat.model.ReplyReference
import com.novachat.model.SharedLink
import com.novachat.model.StoryItem
import com.novachat.model.UserPresence
import com.novachat.notifications.NovaForegroundTracker
import com.novachat.notifications.NovaNotificationManager
import com.novachat.notifications.NovaReadStore
import com.novachat.notifications.NovaRealtimeService
import com.novachat.security.AuthValidator
import com.novachat.security.NovaBackupManager
import com.novachat.security.PasswordStrength
import com.novachat.security.ValidationResult
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class IncomingMessageAlert(
    val conversationId: String,
    val senderName: String,
    val preview: String,
    val avatar: AvatarStyle
)

@Immutable
data class NovaUiState(
    val isAuthenticated: Boolean = false,
    val isEmailVerified: Boolean = false,
    val currentUser: UserProfile? = null,
    val themeMode: NovaThemeMode = NovaThemeMode.LIGHTS_OUT,
    val reducedMotion: Boolean = false,
    // Auth form state
    val loginEmail: String = "",
    val loginPassword: String = "",
    val loginError: String? = null,
    val loginLoading: Boolean = false,
    val signupName: String = "",
    val signupHandle: String = "",
    val signupEmail: String = "",
    val signupPassword: String = "",
    val signupConfirmPassword: String = "",
    val signupError: String? = null,
    val signupLoading: Boolean = false,
    // Live cloud datasets
    val allUsers: List<UserProfile> = emptyList(),
    val conversations: List<ConversationRecord> = emptyList(),
    val activeMessages: List<MessageRecord> = emptyList(),
    val statusRecords: List<StatusRecord> = emptyList(),
    val callRecords: List<CallHistoryRecord> = emptyList(),
    val lastReadAtByChat: Map<String, Long> = emptyMap(),
    val seenStatusIds: Set<String> = emptySet(),
    val pinnedChatIds: Set<String> = emptySet(),
    val mutedChatIds: Set<String> = emptySet(),
    // Screen UI state
    val chatFilter: String = "Todas",
    val callFilter: String = "Todas",
    val contactFilter: String = "Todos",
    val contactSearch: String = "",
    val globalQuery: String = "",
    val globalScope: String = "Tudo",
    val recentSearches: List<String> = emptyList(),
    val mediaTab: String = "Fotos",
    val activeChatId: String = "",
    val activeGroupId: String = "",
    val composerText: String = "",
    val sendingMessage: Boolean = false,
    val loadingMediaMessageId: String? = null,
    val replyingTo: ReplyReference? = null,
    val activeReactionMessageId: String? = null,
    // Modals, Notifications & Overlays
    val qrSheetOpen: Boolean = false,
    val addByHandleDialogOpen: Boolean = false,
    val createGroupDialogOpen: Boolean = false,
    val publishStatusDialogOpen: Boolean = false,
    val activeCallId: String? = null,
    val activeCall: ActiveCallOverlay? = null,
    val incomingBanner: IncomingMessageAlert? = null,
    val pendingOpenChatId: String? = null,
    val backupBusy: Boolean = false,
    val lastBackupSummary: String? = null,
    val profileSaving: Boolean = false,
    val profileError: String? = null,
    val statusPublishing: Boolean = false,
    val statusError: String? = null,
    val deleteAccountBusy: Boolean = false,
    val lightboxMedia: LightboxMedia? = null,
    val activeStoryIndex: Int? = null,
    val snackbarMessage: String? = null
) {
    val userUid: String get() = currentUser?.uid.orEmpty()
    val userName: String get() = currentUser?.displayName ?: "Usuário"
    val userHandle: String get() = currentUser?.handle ?: "usuario"
    val userEmail: String get() = currentUser?.email.orEmpty()
    val userBio: String get() = currentUser?.bio ?: "Disponível no NovaChat"
    val userPresence: UserPresence get() = currentUser?.presence ?: UserPresence.ONLINE
    val userAvatar: AvatarStyle
        get() = currentUser?.let {
            AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, it.avatarPhotoBytes)
        } ?: AvatarStyle("NC", 0xFF3B47E0, 0xFF6366F1)

    val signupPasswordStrength: PasswordStrength get() = AuthValidator.passwordStrength(signupPassword)
    val isSignupHandleValid: Boolean get() = AuthValidator.validateHandle(signupHandle).isValid

    val contacts: List<ContactPerson>
        get() = allUsers
            .filter { it.uid != userUid }
            .map { u ->
                ContactPerson(
                    id = u.uid,
                    name = u.displayName,
                    avatar = AvatarStyle(AuthValidator.initialsFrom(u.displayName), u.avatarStartHex, u.avatarEndHex, u.avatarPhotoBytes),
                    statusText = when (u.presence) {
                        UserPresence.ONLINE -> "Disponível"
                        UserPresence.BUSY -> "Ocupado"
                        UserPresence.UNAVAILABLE -> "Indisponível"
                        UserPresence.OFFLINE -> "Offline"
                    },
                    online = u.presence == UserPresence.ONLINE,
                    presence = u.presence,
                    favorite = pinnedChatIds.contains(AuthValidator.directConversationId(userUid, u.uid)),
                    role = "@${u.handle}"
                )
            }

    val chats: List<ChatThread>
        get() = conversations.map { conv ->
            val isGroup = conv.type == "GROUP"
            val otherUid = conv.participantIds.firstOrNull { it != userUid }
            val otherUser = otherUid?.let { id -> allUsers.firstOrNull { it.uid == id } }
            val displayName = if (isGroup) {
                conv.title.ifBlank { "Grupo" }
            } else {
                otherUser?.displayName ?: conv.participantNames[otherUid] ?: "Contato"
            }
            val avatar = if (!isGroup && otherUser != null) {
                AvatarStyle(AuthValidator.initialsFrom(otherUser.displayName), otherUser.avatarStartHex, otherUser.avatarEndHex, otherUser.avatarPhotoBytes)
            } else {
                AuthValidator.avatarFor(displayName, conv.id)
            }
            val msgs = if (conv.id == activeChatId) {
                activeMessages.map { m ->
                    ChatMessage(
                        id = m.id,
                        fromMe = m.senderId == userUid,
                        senderName = if (isGroup && m.senderId != userUid) m.senderName else null,
                        text = m.text,
                        time = formatEpochTime(m.createdAt),
                        isRead = true,
                        type = m.messageType,
                        audioDuration = if (m.messageType == MessageType.AUDIO) {
                            com.novachat.media.NovaMediaHelper.formatDuration(m.mediaDurationMs)
                        } else null,
                        mediaBytes = m.mediaBytes,
                        mediaThumbBytes = m.mediaThumbBytes,
                        mediaChunkCount = m.mediaChunkCount,
                        mediaMime = m.mediaMime,
                        mediaFileName = m.mediaFileName,
                        mediaSizeBytes = m.mediaSizeBytes,
                        mediaDurationMs = m.mediaDurationMs,
                        contactUid = m.contactUid,
                        contactName = m.contactName,
                        contactHandle = m.contactHandle,
                        contactPhone = m.contactPhone,
                        reaction = m.reactions[userUid] ?: m.reactions.values.firstOrNull(),
                        reactionCount = m.reactions.size,
                        likedByMe = m.reactions[userUid] == "❤️",
                        replyTo = if (m.replyToId != null && m.replyToSender != null && m.replyToPreview != null) {
                            ReplyReference(m.replyToId, m.replyToSender, m.replyToPreview)
                        } else null
                    )
                }
            } else {
                emptyList()
            }

            val readAt = lastReadAtByChat[conv.id] ?: 0L
            val hasUnread = conv.lastMessageAt > 0L &&
                conv.lastMessageSenderId.isNotBlank() &&
                conv.lastMessageSenderId != userUid &&
                conv.lastMessageAt > readAt &&
                conv.id != activeChatId

            ChatThread(
                id = conv.id,
                name = displayName,
                avatar = avatar,
                online = !isGroup && otherUser?.presence == UserPresence.ONLINE,
                presence = if (isGroup) UserPresence.ONLINE else (otherUser?.presence ?: UserPresence.OFFLINE),
                category = if (isGroup) ChatCategory.GROUP else ChatCategory.DIRECT,
                membersLabel = if (isGroup) "${conv.participantIds.size} membros" else null,
                time = formatEpochTime(conv.lastMessageAt),
                unreadCount = if (hasUnread) 1 else 0,
                typing = false,
                preview = conv.lastMessageText.ifBlank { "Sem mensagens ainda" },
                lastFromMeRead = conv.lastMessageSenderId == userUid,
                messages = msgs
            )
        }

    val activeChat: ChatThread? get() = chats.firstOrNull { it.id == activeChatId }

    val activeGroup: GroupDetail?
        get() {
            val conv = conversations.firstOrNull { it.id == activeGroupId && it.type == "GROUP" } ?: return null
            val members = conv.participantIds.map { pid ->
                val user = allUsers.firstOrNull { it.uid == pid }
                val name = when {
                    pid == userUid -> "${userName} (Você)"
                    user != null -> user.displayName
                    else -> conv.participantNames[pid] ?: "Membro"
                }
                val avatar = user?.let {
                    AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, it.avatarPhotoBytes)
                } ?: AuthValidator.avatarFor(name, pid)
                GroupMember(
                    id = pid,
                    name = name,
                    avatar = avatar,
                    isAdmin = pid in conv.adminIds,
                    online = user?.presence == UserPresence.ONLINE
                )
            }
            return GroupDetail(
                id = conv.id,
                name = conv.title,
                avatar = AuthValidator.avatarFor(conv.title, conv.id),
                description = conv.description.ifBlank { "Grupo privado no NovaChat." },
                inviteLink = "novachat.app/g/${conv.id.takeLast(8)}",
                members = members
            )
        }

    val stories: List<StoryItem>
        get() = statusRecords.map { st ->
            val user = if (st.authorUid == userUid) currentUser else allUsers.firstOrNull { it.uid == st.authorUid }
            val avatar = user?.let {
                AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, it.avatarPhotoBytes)
            } ?: AuthValidator.avatarFor(st.authorName, st.authorUid)
            StoryItem(
                id = st.id,
                authorUid = st.authorUid,
                authorName = if (st.authorUid == userUid) "Você (${st.authorName})" else st.authorName,
                avatar = avatar,
                timeLabel = formatEpochTime(st.createdAt),
                caption = st.caption,
                art = st.artKind,
                fontStyle = st.fontStyle,
                textAlign = st.textAlign,
                textSize = st.textSize,
                textHighlight = st.textHighlight,
                isMine = st.authorUid == userUid,
                seen = st.id in seenStatusIds
            )
        }

    val calls: List<CallRecord>
        get() = callRecords.map { cr ->
            val isOutgoing = cr.callerUid == userUid
            val otherName = if (isOutgoing) cr.calleeName else cr.callerName
            val otherUid = if (isOutgoing) cr.calleeUid else cr.callerUid
            val otherUser = allUsers.firstOrNull { it.uid == otherUid }
            val avatar = otherUser?.let {
                AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, it.avatarPhotoBytes)
            } ?: AuthValidator.avatarFor(otherName, otherUid)
            val direction = when {
                (cr.status == "MISSED" || cr.status == "DECLINED") && !isOutgoing -> CallDirection.MISSED
                isOutgoing -> CallDirection.OUTGOING
                else -> CallDirection.INCOMING
            }
            CallRecord(
                id = cr.id,
                name = otherName,
                avatar = avatar,
                direction = direction,
                mediaType = cr.mediaType,
                timeLabel = formatEpochTime(cr.createdAt),
                durationLabel = when (cr.status) {
                    "RINGING" -> "Chamando"
                    "ACCEPTED" -> "Em andamento"
                    "DECLINED" -> "Recusada"
                    "MISSED" -> "Não atendida"
                    else -> "Encerrada"
                }
            )
        }

    val totalUnreadCount: Int get() = chats.count { it.unreadCount > 0 }
    val unseenStoriesCount: Int get() = stories.count { !it.seen }

    val photos: List<MediaPhoto>
        get() = activeMessages
            .filter { it.messageType == MessageType.IMAGE }
            .reversed()
            .map { m ->
                MediaPhoto(
                    id = m.id,
                    periodGroup = "Nesta conversa",
                    title = m.mediaFileName ?: "Foto",
                    dateLabel = formatEpochTime(m.createdAt),
                    imageBytes = m.mediaBytes
                )
            }

    val videos: List<MediaVideo>
        get() = activeMessages
            .filter { it.messageType == MessageType.VIDEO }
            .reversed()
            .map { m ->
                MediaVideo(
                    id = m.id,
                    title = m.mediaFileName ?: "Vídeo",
                    durationLabel = com.novachat.media.NovaMediaHelper.formatDuration(m.mediaDurationMs),
                    dateLabel = formatEpochTime(m.createdAt),
                    thumbBytes = m.mediaThumbBytes,
                    mediaBytes = m.mediaBytes,
                    chunkCount = m.mediaChunkCount,
                    mime = m.mediaMime
                )
            }

    val docs: List<MediaDocument>
        get() = activeMessages
            .filter { it.messageType == MessageType.DOCUMENT }
            .reversed()
            .map { m ->
                val fileName = m.mediaFileName ?: "Documento"
                val ext = fileName.substringAfterLast('.', "ARQ").uppercase().take(4)
                MediaDocument(
                    id = m.id,
                    extension = ext,
                    name = fileName,
                    sizeLabel = com.novachat.media.NovaMediaHelper.formatFileSize(m.mediaSizeBytes),
                    dateLabel = formatEpochTime(m.createdAt),
                    mediaBytes = m.mediaBytes,
                    chunkCount = m.mediaChunkCount,
                    mime = m.mediaMime
                )
            }

    val links: List<SharedLink>
        get() = activeMessages.mapNotNull { m ->
            val match = Regex("https?://\\S+").find(m.text) ?: return@mapNotNull null
            SharedLink(
                id = m.id,
                title = m.text.take(60),
                domain = match.value.removePrefix("https://").removePrefix("http://").take(45),
                chatName = activeChat?.name ?: "Conversa",
                dateLabel = formatEpochTime(m.createdAt)
            )
        }

    companion object {
        private val HH_MM = DateTimeFormatter.ofPattern("HH:mm")
        fun formatEpochTime(epochMillis: Long): String {
            if (epochMillis <= 0L) return ""
            return runCatching {
                Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(HH_MM)
            }.getOrDefault("")
        }
    }
}

class NovaChatViewModel(
    private val repository: NovaRepository = FirebaseNovaRepository(),
    private val appContext: Context? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(NovaUiState())
    val uiState: StateFlow<NovaUiState> = _uiState.asStateFlow()

    private val _webRtcState = MutableStateFlow(WebRtcUiState())
    val webRtcState: StateFlow<WebRtcUiState> = _webRtcState.asStateFlow()

    private val readStore: NovaReadStore? = appContext?.let { NovaReadStore(it) }
    private val avatarStore: NovaAvatarStore? = appContext?.let { NovaAvatarStore(it) }
    private var sessionJobs: MutableList<Job> = mutableListOf()
    private var messagesJob: Job? = null
    private var snackbarJob: Job? = null
    private var bannerJob: Job? = null

    private var webRtcEngine: NovaWebRtcEngine? = null
    private var callSignalsJob: Job? = null
    private var webRtcStateJob: Job? = null
    private val processedSignalIds = mutableSetOf<String>()
    private val handledCallIds = mutableSetOf<String>()
    private var initialConversationsLoaded = false
    private val lastSeenConvTimestamps = mutableMapOf<String, Long>()

    init {
        val existing = repository.currentSession()
        if (existing != null) {
            _uiState.update {
                it.copy(
                    isAuthenticated = true,
                    isEmailVerified = existing.isEmailVerified
                )
            }
            startSessionListeners(existing.uid)
        }
    }

    private fun startSessionListeners(uid: String) {
        cancelSessionListeners()
        initialConversationsLoaded = false
        lastSeenConvTimestamps.clear()

        val savedReads = readStore?.loadAll(uid).orEmpty()
        if (savedReads.isNotEmpty()) {
            _uiState.update { it.copy(lastReadAtByChat = savedReads) }
        }
        appContext?.let { NovaRealtimeService.startIfSignedIn(it) }

        sessionJobs += viewModelScope.launch {
            repository.observeCurrentUser(uid).collect { profile ->
                if (profile != null) {
                    val cloudPhoto = profile.avatarPhotoBytes?.takeIf { it.isNotEmpty() }
                    val resolvedProfile = if (cloudPhoto != null) {
                        avatarStore?.save(uid, cloudPhoto)
                        profile
                    } else {
                        val localPhoto = avatarStore?.load(uid)
                            ?: _uiState.value.currentUser?.takeIf { it.uid == uid }?.avatarPhotoBytes
                        if (localPhoto != null) profile.copy(avatarPhotoBytes = localPhoto) else profile
                    }
                    _uiState.update { it.copy(currentUser = resolvedProfile) }
                }
            }
        }
        sessionJobs += viewModelScope.launch {
            repository.observeAllUsers().collect { users ->
                if (users.isNotEmpty()) {
                    mergeKnownUsers(users)
                }
            }
        }
        sessionJobs += viewModelScope.launch {
            repository.observeConversations(uid).collect { convs ->
                if (!initialConversationsLoaded) {
                    convs.forEach { c ->
                        lastSeenConvTimestamps[c.id] = c.lastMessageAt
                        NovaForegroundTracker.markConversationSeen(c.id, c.lastMessageAt)
                    }
                    initialConversationsLoaded = true
                } else {
                    val activeId = _uiState.value.activeChatId
                    convs.forEach { c ->
                        val prevTs = lastSeenConvTimestamps[c.id] ?: 0L
                        if (c.lastMessageAt > prevTs) {
                            lastSeenConvTimestamps[c.id] = c.lastMessageAt
                            if (c.lastMessageSenderId.isNotBlank() && c.lastMessageSenderId != uid) {
                                if (c.id == activeId && NovaForegroundTracker.isAppInForeground) {
                                    markConversationRead(c.id, c.lastMessageAt)
                                } else {
                                    triggerIncomingMessageNotification(c)
                                }
                            }
                        }
                    }
                }
                _uiState.update { it.copy(conversations = convs) }

                // Privacy-preserving lookup: fetch ONLY profiles of users who share a conversation with me
                val participantUids = convs
                    .flatMap { it.participantIds }
                    .filter { it.isNotBlank() && it != uid }
                    .toSet()
                if (participantUids.isNotEmpty()) {
                    launch {
                        val fetched = repository.fetchUsersByIds(participantUids)
                        if (fetched.isNotEmpty()) {
                            mergeKnownUsers(fetched)
                        }
                    }
                }
            }
        }
        sessionJobs += viewModelScope.launch {
            repository.observeStatuses().collect { list ->
                _uiState.update { it.copy(statusRecords = list) }
            }
        }
        sessionJobs += viewModelScope.launch {
            repository.observeCalls(uid).collect { list ->
                _uiState.update { it.copy(callRecords = list) }
                syncIncomingAndActiveCalls(uid, list)
            }
        }
    }

    private fun mergeKnownUsers(incoming: List<UserProfile>) {
        if (incoming.isEmpty()) return
        _uiState.update { state ->
            val merged = LinkedHashMap<String, UserProfile>()
            state.allUsers.forEach { merged[it.uid] = it }
            incoming.forEach { merged[it.uid] = it }
            state.copy(allUsers = merged.values.toList())
        }
    }

    private fun triggerIncomingMessageNotification(conv: ConversationRecord) {
        val state = _uiState.value
        val isGroup = conv.type == "GROUP"
        val senderUser = state.allUsers.firstOrNull { it.uid == conv.lastMessageSenderId }
        val senderName = if (isGroup) {
            val title = conv.title.ifBlank { "Grupo" }
            val who = senderUser?.displayName ?: conv.participantNames[conv.lastMessageSenderId]
            if (who != null) "$title · $who" else title
        } else {
            senderUser?.displayName ?: conv.participantNames[conv.lastMessageSenderId] ?: "Nova mensagem"
        }
        val avatar = senderUser?.let {
            AvatarStyle(
                AuthValidator.initialsFrom(it.displayName),
                it.avatarStartHex,
                it.avatarEndHex,
                it.avatarPhotoBytes
            )
        } ?: AuthValidator.avatarFor(senderName, conv.id)
        val preview = conv.lastMessageText.ifBlank { "Nova mensagem" }

        // Native Android rich expanded notification + sound + vibration + Direct Reply + Mark Read
        appContext?.let { ctx ->
            if (NovaForegroundTracker.shouldNotifyMessage(conv.id, conv.lastMessageAt)) {
                NovaNotificationManager.showMessageNotification(
                    context = ctx,
                    conversationId = conv.id,
                    senderName = senderName,
                    messageText = preview,
                    timestampMs = conv.lastMessageAt,
                    senderAvatarBytes = senderUser?.avatarPhotoBytes,
                    senderSeedId = conv.lastMessageSenderId.ifBlank { conv.id }
                )
            }
        }

        // In-app clickable expanded heads-up banner if user is on another screen
        showIncomingBanner(
            IncomingMessageAlert(
                conversationId = conv.id,
                senderName = senderName,
                preview = preview,
                avatar = avatar
            )
        )
    }

    private fun showIncomingBanner(alert: IncomingMessageAlert) {
        bannerJob?.cancel()
        _uiState.update { it.copy(incomingBanner = alert) }
        bannerJob = viewModelScope.launch {
            delay(7000L)
            _uiState.update { it.copy(incomingBanner = null) }
        }
    }

    fun pauseIncomingBannerTimeout() {
        bannerJob?.cancel()
    }

    fun dismissIncomingBanner() {
        bannerJob?.cancel()
        _uiState.update { it.copy(incomingBanner = null) }
    }

    fun markBannerRead(conversationId: String) {
        if (conversationId.isBlank()) return
        val convTs = _uiState.value.conversations.firstOrNull { it.id == conversationId }?.lastMessageAt ?: 0L
        markConversationRead(conversationId, convTs)
        dismissIncomingBanner()
        showSnackbar("Marcada como lida")
    }

    fun quickReplyFromBanner(conversationId: String, rawText: String) {
        val me = _uiState.value.currentUser ?: return
        val check = AuthValidator.validateMessageText(rawText)
        if (check is ValidationResult.Invalid) {
            showSnackbar(check.message)
            return
        }
        val clean = rawText.trim()
        val convTs = _uiState.value.conversations.firstOrNull { it.id == conversationId }?.lastMessageAt ?: 0L
        markConversationRead(conversationId, convTs)
        dismissIncomingBanner()
        viewModelScope.launch {
            repository.sendMessage(conversationId, me, clean, null).fold(
                onSuccess = { showSnackbar("Resposta enviada!") },
                onFailure = { showSnackbar(it.message ?: "Não foi possível enviar a resposta.") }
            )
        }
    }

    fun requestOpenChatFromNotification(conversationId: String) {
        if (conversationId.isBlank()) return
        openConversation(conversationId)
        _uiState.update { it.copy(pendingOpenChatId = conversationId, incomingBanner = null) }
    }

    fun consumePendingOpenChat() {
        _uiState.update { it.copy(pendingOpenChatId = null) }
    }

    private fun markConversationRead(conversationId: String, timestampMs: Long) {
        val uid = _uiState.value.userUid
        val ts = maxOf(timestampMs, System.currentTimeMillis())
        _uiState.update { s ->
            val current = s.lastReadAtByChat[conversationId] ?: 0L
            if (ts <= current) s else s.copy(lastReadAtByChat = s.lastReadAtByChat + (conversationId to ts))
        }
        if (uid.isNotBlank()) {
            readStore?.markRead(uid, conversationId, ts)
        }
        NovaForegroundTracker.markConversationSeen(conversationId, ts)
        appContext?.let { NovaNotificationManager.cancelConversationNotification(it, conversationId) }
    }

    private fun syncIncomingAndActiveCalls(uid: String, calls: List<CallHistoryRecord>) {
        val currentCall = _uiState.value.activeCall
        val now = System.currentTimeMillis()

        // 1. Track remote state changes for our active call
        if (currentCall != null && currentCall.callId.isNotBlank()) {
            val match = calls.firstOrNull { it.id == currentCall.callId }
            if (match != null) {
                when (match.status) {
                    "ACCEPTED" -> {
                        if (currentCall.phase == CallPhase.OUTGOING_RINGING) {
                            _uiState.update { s ->
                                s.activeCall?.let { c -> s.copy(activeCall = c.copy(phase = CallPhase.CONNECTING)) } ?: s
                            }
                        }
                    }
                    "DECLINED", "ENDED", "MISSED" -> {
                        val msg = if (match.status == "DECLINED") "Chamada recusada" else "Chamada encerrada"
                        teardownActiveCallLocally(notifyMessage = msg)
                        return
                    }
                }
            }
            return
        }

        // 2. Detect new incoming RINGING call for this user
        val incoming = calls.firstOrNull { c ->
            c.calleeUid == uid &&
                c.status == "RINGING" &&
                c.id !in handledCallIds &&
                (now - c.createdAt) in 0L..90_000L
        } ?: return

        handledCallIds.add(incoming.id)
        val callerUser = _uiState.value.allUsers.firstOrNull { it.uid == incoming.callerUid }
        val avatar = callerUser?.let {
            AvatarStyle(
                AuthValidator.initialsFrom(it.displayName),
                it.avatarStartHex,
                it.avatarEndHex,
                it.avatarPhotoBytes
            )
        } ?: AuthValidator.avatarFor(incoming.callerName, incoming.callerUid)
        val convId = AuthValidator.directConversationId(uid, incoming.callerUid)

        _uiState.update {
            it.copy(
                activeCallId = incoming.id,
                activeCall = ActiveCallOverlay(
                    callId = incoming.id,
                    conversationId = convId,
                    remoteUid = incoming.callerUid,
                    name = incoming.callerName,
                    avatar = avatar,
                    mediaType = incoming.mediaType,
                    phase = CallPhase.INCOMING_RINGING,
                    isIncoming = true,
                    speakerOn = incoming.mediaType == CallMediaType.VIDEO
                )
            )
        }
    }

    private fun cancelSessionListeners() {
        sessionJobs.forEach { it.cancel() }
        sessionJobs.clear()
        messagesJob?.cancel()
        messagesJob = null
        teardownActiveCallLocally(notifyMessage = null)
    }

    override fun onCleared() {
        teardownActiveCallLocally(notifyMessage = null)
        super.onCleared()
    }

    // -------------------------------------------------------------------------
    // Theme & Accessibility
    // -------------------------------------------------------------------------
    fun setThemeMode(mode: NovaThemeMode) {
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun cycleThemeMode() {
        val next = when (_uiState.value.themeMode) {
            NovaThemeMode.LIGHTS_OUT -> NovaThemeMode.INK_DARK
            NovaThemeMode.INK_DARK -> NovaThemeMode.WARM_CERAMIC
            NovaThemeMode.WARM_CERAMIC -> NovaThemeMode.LIGHTS_OUT
        }
        _uiState.update { it.copy(themeMode = next) }
        showSnackbar("Tema: ${next.subtitle}")
    }

    fun toggleReducedMotion() {
        _uiState.update { it.copy(reducedMotion = !it.reducedMotion) }
    }

    // -------------------------------------------------------------------------
    // Real Authentication (Firebase Auth + Atomic Username Transaction)
    // -------------------------------------------------------------------------
    fun updateLoginEmail(v: String) = _uiState.update { it.copy(loginEmail = v, loginError = null) }
    fun updateLoginPassword(v: String) = _uiState.update { it.copy(loginPassword = v, loginError = null) }

    fun signIn(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (state.loginLoading) return

        val emailCheck = AuthValidator.validateEmail(state.loginEmail)
        if (emailCheck is ValidationResult.Invalid) {
            _uiState.update { it.copy(loginError = emailCheck.message) }
            return
        }
        if (state.loginPassword.isEmpty()) {
            _uiState.update { it.copy(loginError = "Informe sua senha.") }
            return
        }

        _uiState.update { it.copy(loginLoading = true, loginError = null) }
        viewModelScope.launch {
            val result = repository.signIn(state.loginEmail, state.loginPassword)
            result.fold(
                onSuccess = { profile ->
                    val session = repository.currentSession()
                    _uiState.update {
                        it.copy(
                            isAuthenticated = true,
                            isEmailVerified = session?.isEmailVerified == true,
                            currentUser = profile,
                            loginLoading = false,
                            loginPassword = "",
                            loginError = null
                        )
                    }
                    startSessionListeners(profile.uid)
                    onSuccess()
                    showSnackbar("Bem-vindo, ${profile.displayName}")
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            loginLoading = false,
                            loginError = err.message ?: "Não foi possível entrar."
                        )
                    }
                }
            )
        }
    }

    fun sendPasswordReset() {
        val email = _uiState.value.loginEmail
        val check = AuthValidator.validateEmail(email)
        if (check is ValidationResult.Invalid) {
            _uiState.update { it.copy(loginError = "Digite seu e-mail acima para recuperar a senha.") }
            return
        }
        viewModelScope.launch {
            repository.sendPasswordReset(email).fold(
                onSuccess = { showSnackbar("E-mail de recuperação enviado para ${AuthValidator.normalizeEmail(email)}") },
                onFailure = { err -> showSnackbar(err.message ?: "Erro ao enviar recuperação.") }
            )
        }
    }

    fun resetSignupForm() {
        _uiState.update {
            it.copy(
                signupName = "",
                signupHandle = "",
                signupEmail = "",
                signupPassword = "",
                signupConfirmPassword = "",
                signupError = null,
                signupLoading = false
            )
        }
    }

    fun updateSignupName(v: String) = _uiState.update { it.copy(signupName = v.take(40), signupError = null) }
    fun updateSignupHandle(v: String) = _uiState.update { it.copy(signupHandle = AuthValidator.sanitizeHandle(v), signupError = null) }
    fun updateSignupEmail(v: String) = _uiState.update { it.copy(signupEmail = v.take(120), signupError = null) }
    fun updateSignupPassword(v: String) = _uiState.update { it.copy(signupPassword = v.take(128), signupError = null) }
    fun updateSignupConfirmPassword(v: String) = _uiState.update { it.copy(signupConfirmPassword = v.take(128), signupError = null) }

    fun submitSignup(onSuccess: () -> Unit) {
        val s = _uiState.value
        if (s.signupLoading) return

        val checks = listOf(
            AuthValidator.validateDisplayName(s.signupName),
            AuthValidator.validateHandle(s.signupHandle),
            AuthValidator.validateEmail(s.signupEmail),
            AuthValidator.validatePassword(s.signupPassword),
            AuthValidator.validatePasswordConfirmation(s.signupPassword, s.signupConfirmPassword)
        )
        val firstErr = checks.filterIsInstance<ValidationResult.Invalid>().firstOrNull()
        if (firstErr != null) {
            _uiState.update { it.copy(signupError = firstErr.message) }
            return
        }

        _uiState.update { it.copy(signupLoading = true, signupError = null) }
        viewModelScope.launch {
            repository.signUp(
                displayName = s.signupName,
                handle = s.signupHandle,
                email = s.signupEmail,
                password = s.signupPassword
            ).fold(
                onSuccess = { profile ->
                    _uiState.update {
                        it.copy(
                            isAuthenticated = true,
                            isEmailVerified = false,
                            currentUser = profile,
                            signupLoading = false,
                            signupPassword = "",
                            signupConfirmPassword = "",
                            signupError = null
                        )
                    }
                    startSessionListeners(profile.uid)
                    onSuccess()
                    showSnackbar("Conta @${profile.handle} criada! Verifique seu e-mail.")
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            signupLoading = false,
                            signupError = err.message ?: "Não foi possível criar a conta."
                        )
                    }
                }
            )
        }
    }

    fun resendVerificationEmail() {
        viewModelScope.launch {
            repository.resendEmailVerification().fold(
                onSuccess = { showSnackbar("E-mail de verificação reenviado!") },
                onFailure = { showSnackbar(it.message ?: "Erro ao reenviar.") }
            )
        }
    }

    fun refreshEmailVerification() {
        viewModelScope.launch {
            repository.reloadEmailVerified().fold(
                onSuccess = { verified ->
                    _uiState.update { it.copy(isEmailVerified = verified) }
                    showSnackbar(if (verified) "E-mail verificado com sucesso!" else "Ainda não verificado. Confira sua caixa de entrada.")
                },
                onFailure = { showSnackbar(it.message ?: "Erro ao atualizar status.") }
            )
        }
    }

    fun signOut(onSignedOut: () -> Unit) {
        val uid = _uiState.value.userUid
        if (uid.isNotBlank()) avatarStore?.clear(uid)
        appContext?.let { NovaRealtimeService.stop(it) }
        cancelSessionListeners()
        repository.signOut()
        val preservedTheme = _uiState.value.themeMode
        val preservedMotion = _uiState.value.reducedMotion
        _uiState.value = NovaUiState(
            isAuthenticated = false,
            themeMode = preservedTheme,
            reducedMotion = preservedMotion
        )
        onSignedOut()
        showSnackbar("Você saiu da sua conta com segurança.")
    }

    fun deleteAccount(password: String, onDeleted: () -> Unit) {
        if (_uiState.value.deleteAccountBusy) return
        if (password.isBlank()) {
            showSnackbar("Informe sua senha atual para excluir a conta.")
            return
        }
        val uid = _uiState.value.userUid
        _uiState.update { it.copy(deleteAccountBusy = true) }
        viewModelScope.launch {
            repository.deleteAccount(password).fold(
                onSuccess = {
                    if (uid.isNotBlank()) avatarStore?.clear(uid)
                    appContext?.let { NovaRealtimeService.stop(it) }
                    cancelSessionListeners()
                    val preservedTheme = _uiState.value.themeMode
                    val preservedMotion = _uiState.value.reducedMotion
                    _uiState.value = NovaUiState(
                        isAuthenticated = false,
                        themeMode = preservedTheme,
                        reducedMotion = preservedMotion
                    )
                    onDeleted()
                    showSnackbar("Sua conta foi excluída permanentemente.")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(deleteAccountBusy = false) }
                    showSnackbar(err.message ?: "Não foi possível excluir a conta.")
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Profile, Avatar, Presence & Encrypted Backup
    // -------------------------------------------------------------------------
    fun setUserPresence(presence: UserPresence) {
        val me = _uiState.value.currentUser ?: return
        _uiState.update { it.copy(currentUser = me.copy(presence = presence)) }
        viewModelScope.launch {
            repository.updatePresence(me.uid, presence).onFailure {
                showSnackbar(it.message ?: "Falha ao atualizar status.")
            }
        }
        showSnackbar("Status: ${presence.label}")
    }

    fun cycleUserPresence() {
        val me = _uiState.value.currentUser ?: return
        setUserPresence(me.presence.next())
    }

    fun clearProfileError() {
        _uiState.update { it.copy(profileError = null) }
    }

    fun updateUserProfile(
        displayName: String,
        bio: String,
        avatarPhotoBytes: ByteArray? = null,
        removeAvatar: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        if (_uiState.value.profileSaving) return
        val me = _uiState.value.currentUser
        if (me == null) {
            _uiState.update { it.copy(profileError = "Sessão ainda carregando. Tente novamente em instantes.") }
            return
        }
        val nameCheck = AuthValidator.validateDisplayName(displayName)
        if (nameCheck is ValidationResult.Invalid) {
            _uiState.update { it.copy(profileError = nameCheck.message) }
            return
        }
        val cleanName = displayName.trim()
        val cleanBio = bio.trim().take(120)
        _uiState.update { it.copy(profileSaving = true, profileError = null) }
        viewModelScope.launch {
            repository.updateProfile(
                uid = me.uid,
                displayName = cleanName,
                bio = cleanBio,
                avatarPhotoBytes = avatarPhotoBytes,
                removeAvatar = removeAvatar
            ).fold(
                onSuccess = {
                    val updatedPhoto = when {
                        removeAvatar -> {
                            avatarStore?.clear(me.uid)
                            null
                        }
                        avatarPhotoBytes != null && avatarPhotoBytes.isNotEmpty() -> {
                            avatarStore?.save(me.uid, avatarPhotoBytes)
                            avatarPhotoBytes
                        }
                        else -> _uiState.value.currentUser?.avatarPhotoBytes
                    }
                    _uiState.update { state ->
                        state.copy(
                            profileSaving = false,
                            profileError = null,
                            currentUser = state.currentUser?.copy(
                                displayName = cleanName,
                                bio = cleanBio,
                                avatarPhotoBytes = updatedPhoto
                            )
                        )
                    }
                    onDone()
                    showSnackbar("Perfil atualizado!")
                },
                onFailure = { err ->
                    val message = err.message ?: "Não foi possível salvar o perfil."
                    _uiState.update { it.copy(profileSaving = false, profileError = message) }
                    showSnackbar(message)
                }
            )
        }
    }

    fun exportBackup(
        context: Context,
        outputUri: Uri,
        password: String,
        onDone: () -> Unit = {}
    ) {
        val me = _uiState.value.currentUser ?: return
        if (_uiState.value.backupBusy) return
        if (password.length < 6) {
            showSnackbar("Use uma senha de backup com pelo menos 6 caracteres.")
            return
        }
        _uiState.update { it.copy(backupBusy = true) }
        viewModelScope.launch {
            try {
                val ownConvs = _uiState.value.conversations.filter { me.uid in it.participantIds }
                val messagesByConv = LinkedHashMap<String, List<MessageRecord>>()
                for (conv in ownConvs) {
                    messagesByConv[conv.id] = repository.fetchMessagesForBackup(conv.id)
                }
                val result = NovaBackupManager.exportEncryptedBackup(
                    context = context,
                    outputUri = outputUri,
                    ownerUid = me.uid,
                    password = password,
                    conversations = ownConvs,
                    messagesByConv = messagesByConv,
                    resolveChunkedMedia = { convId, msgId, chunks ->
                        repository.downloadMessageMedia(convId, msgId, chunks).getOrNull()
                    }
                )
                result.fold(
                    onSuccess = { stats ->
                        val sizeText = NovaMediaHelper.formatFileSize(stats.totalBytes)
                        val summary = "${stats.conversationCount} conversas · ${stats.messageCount} msgs · ${stats.mediaCount} mídias ($sizeText)"
                        _uiState.update { it.copy(backupBusy = false, lastBackupSummary = summary) }
                        onDone()
                        showSnackbar("Backup criptografado salvo! $summary")
                    },
                    onFailure = { err ->
                        _uiState.update { it.copy(backupBusy = false) }
                        showSnackbar(err.message ?: "Não foi possível concluir o backup.")
                    }
                )
            } catch (e: Exception) {
                _uiState.update { it.copy(backupBusy = false) }
                showSnackbar(e.message ?: "Não foi possível concluir o backup.")
            }
        }
    }

    fun restoreBackup(
        context: Context,
        inputUri: Uri,
        password: String,
        onDone: () -> Unit = {}
    ) {
        val me = _uiState.value.currentUser ?: return
        if (_uiState.value.backupBusy) return
        if (password.length < 6) {
            showSnackbar("Informe a senha usada na criação do backup.")
            return
        }
        _uiState.update { it.copy(backupBusy = true) }
        viewModelScope.launch {
            val result = NovaBackupManager.importEncryptedBackup(
                context = context,
                inputUri = inputUri,
                expectedOwnerUid = me.uid,
                password = password
            )
            result.fold(
                onSuccess = { restored ->
                    var restoredMessages = 0
                    val existingConvIds = _uiState.value.conversations.map { it.id }.toSet()

                    for (conv in restored.conversations) {
                        if (me.uid !in conv.participantIds) continue
                        var targetConvId: String? = if (conv.id in existingConvIds) conv.id else null

                        // Recreate direct conversation if missing and peer still exists
                        if (targetConvId == null && conv.type == "DIRECT") {
                            val otherUid = conv.participantIds.firstOrNull { it != me.uid }
                            if (!otherUid.isNullOrBlank()) {
                                val peer = _uiState.value.allUsers.firstOrNull { it.uid == otherUid }
                                    ?: repository.fetchUsersByIds(setOf(otherUid)).firstOrNull()
                                if (peer != null) {
                                    mergeKnownUsers(listOf(peer))
                                    targetConvId = repository.getOrCreateDirectConversation(me, peer).getOrNull()
                                }
                            }
                        }
                        if (targetConvId == null) continue

                        val existingMsgs = repository.fetchMessagesForBackup(targetConvId)
                        val existingSignatures = existingMsgs.map { m ->
                            "${m.messageType.name}|${m.text.trim()}|${m.mediaFileName.orEmpty()}|${m.mediaSizeBytes}"
                        }.toSet()

                        val msgsToRestore = restored.messagesByConversation[conv.id].orEmpty()
                        for (m in msgsToRestore) {
                            val sig = "${m.messageType.name}|${m.text.trim()}|${m.mediaFileName.orEmpty()}|${m.mediaSizeBytes}"
                            if (sig in existingSignatures) continue
                            val sendRes = if (m.messageType == MessageType.TEXT) {
                                repository.sendMessage(targetConvId, me, m.text, null)
                            } else {
                                repository.sendAttachmentMessage(
                                    conversationId = targetConvId,
                                    me = me,
                                    payload = AttachmentPayload(
                                        messageType = m.messageType,
                                        caption = m.text,
                                        mediaBytes = m.mediaBytes,
                                        mediaThumbBytes = m.mediaThumbBytes,
                                        mediaMime = m.mediaMime,
                                        mediaFileName = m.mediaFileName,
                                        mediaSizeBytes = m.mediaSizeBytes,
                                        mediaDurationMs = m.mediaDurationMs,
                                        contactUid = m.contactUid,
                                        contactName = m.contactName,
                                        contactHandle = m.contactHandle,
                                        contactPhone = m.contactPhone
                                    ),
                                    replyTo = null
                                )
                            }
                            if (sendRes.isSuccess) restoredMessages++
                        }
                    }

                    val summary = "Restaurado: $restoredMessages mensagens recuperadas"
                    _uiState.update { it.copy(backupBusy = false, lastBackupSummary = summary) }
                    onDone()
                    showSnackbar(
                        if (restoredMessages > 0) "$summary com segurança."
                        else "Backup verificado! Todas as mensagens já estavam atualizadas."
                    )
                },
                onFailure = { err ->
                    _uiState.update { it.copy(backupBusy = false) }
                    showSnackbar(err.message ?: "Não foi possível restaurar o backup.")
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Filters & Search
    // -------------------------------------------------------------------------
    fun setChatFilter(filter: String) = _uiState.update { it.copy(chatFilter = filter) }
    fun setCallFilter(filter: String) = _uiState.update { it.copy(callFilter = filter) }
    fun setContactFilter(filter: String) = _uiState.update { it.copy(contactFilter = filter) }
    fun updateContactSearch(query: String) = _uiState.update { it.copy(contactSearch = query) }
    fun setMediaTab(tab: String) = _uiState.update { it.copy(mediaTab = tab) }

    fun updateGlobalQuery(query: String) {
        _uiState.update { state ->
            val recents = if (query.trim().length >= 3 && query.trim() !in state.recentSearches) {
                (listOf(query.trim()) + state.recentSearches).take(6)
            } else state.recentSearches
            state.copy(globalQuery = query, recentSearches = recents)
        }
    }

    fun setGlobalScope(scope: String) = _uiState.update { it.copy(globalScope = scope) }
    fun removeRecentSearch(term: String) = _uiState.update {
        it.copy(recentSearches = it.recentSearches.filterNot { item -> item == term })
    }

    // -------------------------------------------------------------------------
    // Conversations, Direct Chats & Real Groups
    // -------------------------------------------------------------------------
    fun openConversation(conversationId: String) {
        val convLastAt = _uiState.value.conversations.firstOrNull { it.id == conversationId }?.lastMessageAt ?: 0L
        _uiState.update {
            it.copy(
                activeChatId = conversationId,
                activeMessages = emptyList(),
                replyingTo = null,
                activeReactionMessageId = null,
                incomingBanner = if (it.incomingBanner?.conversationId == conversationId) null else it.incomingBanner
            )
        }
        markConversationRead(conversationId, convLastAt)
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            repository.observeMessages(conversationId).collect { msgs ->
                _uiState.update { it.copy(activeMessages = msgs) }
                val latestTs = msgs.maxOfOrNull { it.createdAt } ?: 0L
                if (latestTs > 0L) {
                    markConversationRead(conversationId, latestTs)
                }
            }
        }
    }

    fun startDirectChatWithUser(otherUid: String, onOpened: () -> Unit) {
        val me = _uiState.value.currentUser ?: return
        val other = _uiState.value.allUsers.firstOrNull { it.uid == otherUid } ?: return
        viewModelScope.launch {
            repository.getOrCreateDirectConversation(me, other).fold(
                onSuccess = { convId ->
                    openConversation(convId)
                    onOpened()
                },
                onFailure = { showSnackbar(it.message ?: "Erro ao abrir conversa.") }
            )
        }
    }

    fun setAddByHandleDialogOpen(open: Boolean) = _uiState.update { it.copy(addByHandleDialogOpen = open) }

    fun findAndOpenChatByHandle(rawHandle: String, onOpened: () -> Unit) {
        val me = _uiState.value.currentUser ?: return
        val clean = AuthValidator.sanitizeHandle(rawHandle)
        if (clean == me.handle) {
            showSnackbar("Esse é o seu próprio @usuario.")
            return
        }
        val check = AuthValidator.validateHandle(clean)
        if (check is ValidationResult.Invalid) {
            showSnackbar(check.message)
            return
        }
        viewModelScope.launch {
            repository.findUserByHandle(clean).fold(
                onSuccess = { user ->
                    if (user == null) {
                        showSnackbar("Nenhum usuário encontrado com @$clean.")
                    } else {
                        mergeKnownUsers(listOf(user))
                        _uiState.update { it.copy(addByHandleDialogOpen = false) }
                        repository.getOrCreateDirectConversation(me, user).fold(
                            onSuccess = { convId ->
                                openConversation(convId)
                                onOpened()
                            },
                            onFailure = { showSnackbar(it.message ?: "Erro ao criar conversa.") }
                        )
                    }
                },
                onFailure = { showSnackbar(it.message ?: "Erro ao buscar usuário.") }
            )
        }
    }

    fun setCreateGroupDialogOpen(open: Boolean) = _uiState.update { it.copy(createGroupDialogOpen = open) }

    fun createGroup(title: String, description: String, memberUids: Set<String>, onCreated: () -> Unit) {
        val me = _uiState.value.currentUser ?: return
        val titleCheck = AuthValidator.validateGroupTitle(title)
        if (titleCheck is ValidationResult.Invalid) {
            showSnackbar(titleCheck.message)
            return
        }
        val selectedUsers = _uiState.value.allUsers.filter { it.uid in memberUids }
        if (selectedUsers.isEmpty()) {
            showSnackbar("Selecione pelo menos 1 contato para o grupo.")
            return
        }
        viewModelScope.launch {
            repository.createGroupConversation(me, title, description, selectedUsers).fold(
                onSuccess = { convId ->
                    _uiState.update { it.copy(createGroupDialogOpen = false) }
                    openConversation(convId)
                    onCreated()
                    showSnackbar("Grupo \"$title\" criado!")
                },
                onFailure = { showSnackbar(it.message ?: "Erro ao criar grupo.") }
            )
        }
    }

    fun openGroup(groupId: String) = _uiState.update { it.copy(activeGroupId = groupId) }

    fun toggleGroupMute(groupId: String) {
        val muted = groupId in _uiState.value.mutedChatIds
        setConversationMuted(
            conversationId = groupId,
            muted = !muted,
            summary = if (muted) "Notificações reativadas" else "Grupo silenciado"
        )
    }

    fun setConversationMuted(conversationId: String, muted: Boolean, summary: String) {
        if (conversationId.isBlank()) return
        _uiState.update { s ->
            val set = s.mutedChatIds.toMutableSet()
            if (muted) set.add(conversationId) else set.remove(conversationId)
            s.copy(mutedChatIds = set)
        }
        showSnackbar(summary)
    }

    // -------------------------------------------------------------------------
    // Real-Time Messaging, Reactions, Likes, Sharing, Replies & Delete
    // -------------------------------------------------------------------------
    fun updateComposerText(text: String) = _uiState.update { it.copy(composerText = text) }

    fun toggleReactionBar(messageId: String) = _uiState.update {
        it.copy(activeReactionMessageId = if (it.activeReactionMessageId == messageId) null else messageId)
    }

    fun toggleLikeMessage(messageId: String) {
        reactToMessage(messageId, "❤️")
    }

    fun reactToMessage(messageId: String, emoji: String) {
        val uid = _uiState.value.userUid
        val convId = _uiState.value.activeChatId
        if (uid.isEmpty() || convId.isEmpty()) return
        _uiState.update { it.copy(activeReactionMessageId = null) }
        viewModelScope.launch {
            repository.toggleReaction(convId, messageId, uid, emoji).onFailure {
                showSnackbar(it.message ?: "Erro ao reagir.")
            }
        }
    }

    fun forwardMessageToConversation(targetConversationId: String, msg: ChatMessage) {
        val me = _uiState.value.currentUser ?: return
        val sourceConvId = _uiState.value.activeChatId
        if (targetConversationId.isBlank()) return
        _uiState.update { it.copy(activeReactionMessageId = null) }
        viewModelScope.launch {
            val result = if (msg.type == MessageType.TEXT) {
                repository.sendMessage(targetConversationId, me, msg.text, null)
            } else {
                val resolvedBytes = when {
                    msg.mediaBytes != null && msg.mediaBytes.isNotEmpty() -> msg.mediaBytes
                    msg.mediaChunkCount > 0 && sourceConvId.isNotBlank() ->
                        repository.downloadMessageMedia(sourceConvId, msg.id, msg.mediaChunkCount).getOrNull()
                    else -> null
                }
                if (msg.type != MessageType.CONTACT && (resolvedBytes == null || resolvedBytes.isEmpty())) {
                    Result.failure(IllegalStateException("Não foi possível carregar o arquivo para encaminhar."))
                } else {
                    repository.sendAttachmentMessage(
                        conversationId = targetConversationId,
                        me = me,
                        payload = AttachmentPayload(
                            messageType = msg.type,
                            caption = msg.text,
                            mediaBytes = resolvedBytes,
                            mediaThumbBytes = msg.mediaThumbBytes,
                            mediaMime = msg.mediaMime,
                            mediaFileName = msg.mediaFileName,
                            mediaSizeBytes = msg.mediaSizeBytes,
                            mediaDurationMs = msg.mediaDurationMs,
                            contactUid = msg.contactUid,
                            contactName = msg.contactName,
                            contactHandle = msg.contactHandle,
                            contactPhone = msg.contactPhone
                        ),
                        replyTo = null
                    )
                }
            }
            result.fold(
                onSuccess = { showSnackbar("Mensagem encaminhada!") },
                onFailure = { err -> showSnackbar(err.message ?: "Não foi possível encaminhar a mensagem.") }
            )
        }
    }

    fun deleteMessage(messageId: String) {
        val convId = _uiState.value.activeChatId
        if (convId.isEmpty()) return
        _uiState.update { it.copy(activeReactionMessageId = null) }
        viewModelScope.launch {
            repository.deleteMessage(convId, messageId).fold(
                onSuccess = { showSnackbar("Mensagem apagada") },
                onFailure = { showSnackbar(it.message ?: "Sem permissão para apagar.") }
            )
        }
    }

    fun startReply(message: ChatMessage) {
        val sender = if (message.fromMe) "Você" else (message.senderName ?: _uiState.value.activeChat?.name ?: "Contato")
        _uiState.update {
            it.copy(
                replyingTo = ReplyReference(message.id, sender, message.text),
                activeReactionMessageId = null
            )
        }
    }

    fun cancelReply() = _uiState.update { it.copy(replyingTo = null) }

    fun sendMessage() {
        val state = _uiState.value
        if (state.sendingMessage) return
        val me = state.currentUser ?: return
        val convId = state.activeChatId
        if (convId.isEmpty()) return

        val check = AuthValidator.validateMessageText(state.composerText)
        if (check is ValidationResult.Invalid) {
            if (state.composerText.isNotEmpty()) showSnackbar(check.message)
            return
        }

        val textToSend = state.composerText.trim()
        val replyRef = state.replyingTo
        _uiState.update { it.copy(composerText = "", replyingTo = null, sendingMessage = true) }

        viewModelScope.launch {
            repository.sendMessage(convId, me, textToSend, replyRef).fold(
                onSuccess = { _uiState.update { it.copy(sendingMessage = false) } },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            sendingMessage = false,
                            composerText = textToSend,
                            replyingTo = replyRef
                        )
                    }
                    showSnackbar(err.message ?: "Falha ao enviar mensagem.")
                }
            )
        }
    }

    fun sendAttachment(payload: com.novachat.data.AttachmentPayload) {
        val state = _uiState.value
        if (state.sendingMessage) return
        val me = state.currentUser ?: return
        val convId = state.activeChatId
        if (convId.isEmpty()) return

        val replyRef = state.replyingTo
        val finalCaption = payload.caption.ifBlank { state.composerText.trim() }
        val finalPayload = payload.copy(caption = finalCaption)
        _uiState.update { it.copy(composerText = "", replyingTo = null, sendingMessage = true) }

        viewModelScope.launch {
            repository.sendAttachmentMessage(convId, me, finalPayload, replyRef).fold(
                onSuccess = { _uiState.update { it.copy(sendingMessage = false) } },
                onFailure = { err ->
                    _uiState.update { it.copy(sendingMessage = false) }
                    showSnackbar(err.message ?: "Não foi possível enviar o anexo.")
                }
            )
        }
    }

    fun sendVoiceMessage(audioBytes: ByteArray, durationMs: Long) {
        sendAttachment(
            com.novachat.data.AttachmentPayload(
                messageType = MessageType.AUDIO,
                mediaBytes = audioBytes,
                mediaMime = "audio/mp4",
                mediaFileName = "audio_${System.currentTimeMillis()}.m4a",
                mediaSizeBytes = audioBytes.size.toLong(),
                mediaDurationMs = durationMs
            )
        )
    }

    fun sendContactMessage(uid: String?, name: String, handle: String?, phone: String?) {
        val cleanName = name.trim().take(60)
        if (cleanName.isEmpty()) {
            showSnackbar("Contato inválido.")
            return
        }
        sendAttachment(
            com.novachat.data.AttachmentPayload(
                messageType = MessageType.CONTACT,
                contactUid = uid?.takeIf { it.isNotBlank() },
                contactName = cleanName,
                contactHandle = handle?.takeIf { it.isNotBlank() },
                contactPhone = phone?.takeIf { it.isNotBlank() }
            )
        )
    }

    fun downloadMediaBytes(messageId: String, chunkCount: Int, onResult: (ByteArray) -> Unit) {
        val convId = _uiState.value.activeChatId
        if (convId.isEmpty()) return
        if (_uiState.value.loadingMediaMessageId == messageId) return
        _uiState.update { it.copy(loadingMediaMessageId = messageId) }
        viewModelScope.launch {
            repository.downloadMessageMedia(convId, messageId, chunkCount).fold(
                onSuccess = { bytes ->
                    _uiState.update { it.copy(loadingMediaMessageId = null) }
                    onResult(bytes)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(loadingMediaMessageId = null) }
                    showSnackbar(err.message ?: "Não foi possível baixar o arquivo.")
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Real-Time Status / Momentos
    // -------------------------------------------------------------------------
    fun setPublishStatusDialogOpen(open: Boolean) = _uiState.update {
        it.copy(publishStatusDialogOpen = open, statusError = null)
    }

    fun clearStatusError() = _uiState.update { it.copy(statusError = null) }

    fun publishStatus(
        caption: String,
        artKind: ArtKind,
        fontStyle: com.novachat.model.StatusFontStyle = com.novachat.model.StatusFontStyle.MODERNA,
        textAlign: com.novachat.model.StatusTextAlign = com.novachat.model.StatusTextAlign.CENTER,
        textSize: com.novachat.model.StatusTextSize = com.novachat.model.StatusTextSize.MEDIUM,
        textHighlight: com.novachat.model.StatusTextHighlight = com.novachat.model.StatusTextHighlight.NONE
    ) {
        if (_uiState.value.statusPublishing) return
        val me = _uiState.value.currentUser
        if (me == null) {
            _uiState.update { it.copy(statusError = "Sessão carregando. Tente novamente em instantes.") }
            return
        }
        val check = AuthValidator.validateStatusCaption(caption)
        if (check is ValidationResult.Invalid) {
            _uiState.update { it.copy(statusError = check.message) }
            return
        }
        _uiState.update { it.copy(statusPublishing = true, statusError = null) }
        viewModelScope.launch {
            repository.publishStatus(
                me = me,
                caption = caption,
                artKind = artKind,
                fontStyle = fontStyle,
                textAlign = textAlign,
                textSize = textSize,
                textHighlight = textHighlight
            ).fold(
                onSuccess = { created ->
                    _uiState.update { state ->
                        val merged = (listOf(created) + state.statusRecords.filterNot { it.id == created.id })
                            .sortedByDescending { it.createdAt }
                        state.copy(
                            statusPublishing = false,
                            statusError = null,
                            publishStatusDialogOpen = false,
                            statusRecords = merged
                        )
                    }
                    showSnackbar("Momento publicado para seus contatos!")
                },
                onFailure = { err ->
                    val msg = err.message ?: "Não foi possível publicar o momento."
                    _uiState.update { it.copy(statusPublishing = false, statusError = msg) }
                    showSnackbar(msg)
                }
            )
        }
    }

    fun deleteStatus(statusId: String) {
        if (statusId.isBlank()) return
        closeStory()
        _uiState.update { s -> s.copy(statusRecords = s.statusRecords.filterNot { it.id == statusId }) }
        viewModelScope.launch {
            repository.deleteStatus(statusId).fold(
                onSuccess = { showSnackbar("Momento apagado") },
                onFailure = { showSnackbar(it.message ?: "Não foi possível apagar o momento.") }
            )
        }
    }

    fun openStory(index: Int) {
        val list = _uiState.value.stories
        val target = list.getOrNull(index) ?: return
        _uiState.update {
            it.copy(
                activeStoryIndex = index,
                seenStatusIds = it.seenStatusIds + target.id
            )
        }
    }

    fun stepStory(delta: Int) {
        val current = _uiState.value.activeStoryIndex ?: return
        val next = current + delta
        if (next !in _uiState.value.stories.indices) closeStory() else openStory(next)
    }

    fun closeStory() = _uiState.update { it.copy(activeStoryIndex = null) }

    fun sendStoryReply(reply: String) {
        val idx = _uiState.value.activeStoryIndex ?: return
        val stRecord = _uiState.value.statusRecords.getOrNull(idx) ?: return
        val me = _uiState.value.currentUser ?: return
        val other = _uiState.value.allUsers.firstOrNull { it.uid == stRecord.authorUid }
        closeStory()
        if (other == null || other.uid == me.uid) {
            showSnackbar("Resposta registrada")
            return
        }
        viewModelScope.launch {
            repository.getOrCreateDirectConversation(me, other).onSuccess { convId ->
                repository.sendMessage(
                    conversationId = convId,
                    me = me,
                    text = "Resposta ao seu momento: ${reply.trim()}",
                    replyTo = null
                )
                showSnackbar("Resposta enviada para ${other.displayName}")
            }
        }
    }

    // -------------------------------------------------------------------------
    // Real Call History & Overlays
    // -------------------------------------------------------------------------
    fun setQrSheetOpen(open: Boolean) = _uiState.update { it.copy(qrSheetOpen = open) }

    fun startCallWithUser(calleeUid: String, calleeName: String, avatar: AvatarStyle, mediaType: CallMediaType) {
        val me = _uiState.value.currentUser ?: return
        if (calleeUid.isBlank() || calleeUid == me.uid) {
            showSnackbar("Chamadas em tempo real estão disponíveis em conversas 1 a 1.")
            return
        }
        val directConvId = AuthValidator.directConversationId(me.uid, calleeUid)
        _uiState.update {
            it.copy(
                activeCall = ActiveCallOverlay(
                    callId = "",
                    conversationId = directConvId,
                    remoteUid = calleeUid,
                    name = calleeName,
                    avatar = avatar,
                    mediaType = mediaType,
                    phase = CallPhase.OUTGOING_RINGING,
                    isIncoming = false,
                    speakerOn = mediaType == CallMediaType.VIDEO
                )
            )
        }

        viewModelScope.launch {
            // Ensure direct conversation exists so signaling security rule p(c) passes
            val otherUser = _uiState.value.allUsers.firstOrNull { it.uid == calleeUid }
            if (otherUser != null) {
                repository.getOrCreateDirectConversation(me, otherUser)
            }

            repository.createCall(me, calleeUid, calleeName, mediaType).fold(
                onSuccess = { callId ->
                    handledCallIds.add(callId)
                    _uiState.update { s ->
                        s.copy(
                            activeCallId = callId,
                            activeCall = s.activeCall?.copy(callId = callId)
                        )
                    }
                    startWebRtcSession(
                        callId = callId,
                        conversationId = directConvId,
                        mediaType = mediaType,
                        isCaller = true
                    )
                },
                onFailure = { err ->
                    teardownActiveCallLocally(notifyMessage = err.message ?: "Não foi possível iniciar a chamada.")
                }
            )
        }
    }

    fun acceptIncomingCall() {
        val call = _uiState.value.activeCall ?: return
        val me = _uiState.value.currentUser ?: return
        if (call.callId.isBlank()) return
        appContext?.let { NovaNotificationManager.cancelCallNotification(it) }

        _uiState.update { s ->
            s.copy(activeCall = call.copy(phase = CallPhase.CONNECTING))
        }

        viewModelScope.launch {
            // Ensure direct conversation exists for signaling
            val callerUser = _uiState.value.allUsers.firstOrNull { it.uid == call.remoteUid }
            if (callerUser != null) {
                repository.getOrCreateDirectConversation(me, callerUser)
            }
            repository.updateCallStatus(call.callId, "ACCEPTED")
            startWebRtcSession(
                callId = call.callId,
                conversationId = call.conversationId,
                mediaType = call.mediaType,
                isCaller = false
            )
        }
    }

    fun declineIncomingCall() {
        val call = _uiState.value.activeCall ?: return
        appContext?.let { NovaNotificationManager.cancelCallNotification(it) }
        val callId = call.callId
        teardownActiveCallLocally(notifyMessage = "Chamada recusada")
        if (callId.isNotBlank()) {
            viewModelScope.launch { repository.updateCallStatus(callId, "DECLINED") }
        }
    }

    private fun startWebRtcSession(
        callId: String,
        conversationId: String,
        mediaType: CallMediaType,
        isCaller: Boolean
    ) {
        val ctx = appContext ?: return
        val me = _uiState.value.currentUser ?: return

        disposeWebRtcOnly()
        processedSignalIds.clear()

        val engine = NovaWebRtcEngine(
            context = ctx,
            onLocalOffer = { sdp ->
                viewModelScope.launch {
                    repository.sendCallSignal(conversationId, me, callId, "OFFER", sdp = sdp)
                }
            },
            onLocalAnswer = { sdp ->
                viewModelScope.launch {
                    repository.sendCallSignal(conversationId, me, callId, "ANSWER", sdp = sdp)
                }
            },
            onLocalIceCandidate = { mid, index, candidate ->
                viewModelScope.launch {
                    repository.sendCallSignal(
                        conversationId = conversationId,
                        me = me,
                        callId = callId,
                        signalType = "ICE",
                        iceMid = mid,
                        iceIndex = index,
                        iceCandidate = candidate
                    )
                }
            },
            onConnected = {
                _uiState.update { s ->
                    s.activeCall?.let { c ->
                        s.copy(
                            activeCall = c.copy(
                                phase = CallPhase.CONNECTED,
                                connectedAtMs = if (c.connectedAtMs > 0L) c.connectedAtMs else System.currentTimeMillis()
                            )
                        )
                    } ?: s
                }
            },
            onDisconnected = {
                // Keep UI controlled by call document status or explicit hangup
            }
        )
        webRtcEngine = engine
        engine.start(mediaType = mediaType, isCaller = isCaller)

        webRtcStateJob = viewModelScope.launch {
            engine.uiState.collect { st ->
                _webRtcState.value = st
            }
        }

        callSignalsJob = viewModelScope.launch {
            repository.observeCallSignals(conversationId, callId).collect { signals ->
                signals.forEach { sig ->
                    if (sig.senderId == me.uid) return@forEach
                    if (!processedSignalIds.add(sig.id)) return@forEach
                    when (sig.signalType) {
                        "OFFER" -> if (!isCaller && !sig.sdp.isNullOrBlank()) {
                            engine.handleRemoteOfferAndCreateAnswer(sig.sdp, mediaType == CallMediaType.VIDEO)
                        }
                        "ANSWER" -> if (isCaller && !sig.sdp.isNullOrBlank()) {
                            engine.handleRemoteAnswer(sig.sdp)
                        }
                        "ICE" -> {
                            val mid = sig.iceMid
                            val idx = sig.iceIndex
                            val cand = sig.iceCandidate
                            if (mid != null && idx != null && cand != null) {
                                engine.addRemoteIceCandidate(mid, idx, cand)
                            }
                        }
                    }
                }
            }
        }
    }

    fun toggleCallMute() {
        var newMuted = false
        _uiState.update { s ->
            s.activeCall?.let { c ->
                newMuted = !c.muted
                s.copy(activeCall = c.copy(muted = newMuted))
            } ?: s
        }
        webRtcEngine?.setMuted(newMuted)
    }

    fun toggleCallSpeaker() {
        var newSpeaker = false
        _uiState.update { s ->
            s.activeCall?.let { c ->
                newSpeaker = !c.speakerOn
                s.copy(activeCall = c.copy(speakerOn = newSpeaker))
            } ?: s
        }
        webRtcEngine?.setSpeakerphone(newSpeaker)
    }

    fun toggleCallCamera() {
        var newCam = true
        _uiState.update { s ->
            s.activeCall?.let { c ->
                newCam = !c.cameraEnabled
                s.copy(activeCall = c.copy(cameraEnabled = newCam))
            } ?: s
        }
        webRtcEngine?.setCameraEnabled(newCam)
    }

    fun switchCallCamera() {
        webRtcEngine?.switchCamera()
    }

    fun endCall() {
        val call = _uiState.value.activeCall
        val callId = _uiState.value.activeCallId ?: call?.callId
        val convId = call?.conversationId.orEmpty()
        val myUid = _uiState.value.userUid
        teardownActiveCallLocally(notifyMessage = "Chamada encerrada")
        if (!callId.isNullOrBlank()) {
            viewModelScope.launch {
                repository.endCall(callId)
                if (convId.isNotBlank() && myUid.isNotBlank()) {
                    repository.cleanupCallSignals(convId, callId, myUid)
                }
            }
        }
    }

    private fun disposeWebRtcOnly() {
        callSignalsJob?.cancel()
        callSignalsJob = null
        webRtcStateJob?.cancel()
        webRtcStateJob = null
        webRtcEngine?.dispose()
        webRtcEngine = null
        _webRtcState.value = WebRtcUiState()
    }

    private fun teardownActiveCallLocally(notifyMessage: String?) {
        disposeWebRtcOnly()
        appContext?.let { NovaNotificationManager.cancelCallNotification(it) }
        _uiState.update { it.copy(activeCall = null, activeCallId = null) }
        if (!notifyMessage.isNullOrBlank()) {
            showSnackbar(notifyMessage)
        }
    }

    fun openLightbox(title: String, subtitle: String, art: ArtKind) =
        _uiState.update { it.copy(lightboxMedia = LightboxMedia(title, subtitle, art)) }

    fun openImageLightbox(title: String, subtitle: String, imageBytes: ByteArray) =
        _uiState.update { it.copy(lightboxMedia = LightboxMedia(title, subtitle, imageBytes = imageBytes)) }

    fun closeLightbox() = _uiState.update { it.copy(lightboxMedia = null) }

    fun showSnackbar(message: String) {
        snackbarJob?.cancel()
        _uiState.update { it.copy(snackbarMessage = message) }
        snackbarJob = viewModelScope.launch {
            delay(2600)
            _uiState.update { it.copy(snackbarMessage = null) }
        }
    }

    companion object {
        fun factory(context: Context): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NovaChatViewModel(FirebaseNovaRepository(), context.applicationContext) as T
            }
        }
    }
}
