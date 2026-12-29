package com.novachat.state

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.novachat.data.NovaSeedRepository
import com.novachat.model.ActiveCallOverlay
import com.novachat.model.ArtKind
import com.novachat.model.AvatarStyle
import com.novachat.model.CallMediaType
import com.novachat.model.CallRecord
import com.novachat.model.ChatMessage
import com.novachat.model.ChatThread
import com.novachat.model.ContactPerson
import com.novachat.model.GroupDetail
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
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class NovaUiState(
    val themeMode: NovaThemeMode = NovaThemeMode.LIGHTS_OUT,
    val reducedMotion: Boolean = false,
    val userName: String = "Mota Play",
    val userHandle: String = "motaplay",
    val userPhone: String = "+55 11 98755-4321",
    val userBio: String = "Desenvolvedor Android",
    val userPresence: UserPresence = UserPresence.ONLINE,
    val chats: List<ChatThread> = NovaSeedRepository.initialChats(),
    val calls: List<CallRecord> = NovaSeedRepository.initialCalls(),
    val contacts: List<ContactPerson> = NovaSeedRepository.initialContacts(),
    val stories: List<StoryItem> = NovaSeedRepository.initialStories(),
    val groups: Map<String, GroupDetail> = NovaSeedRepository.initialGroups(),
    val photos: List<MediaPhoto> = NovaSeedRepository.initialPhotos(),
    val videos: List<MediaVideo> = NovaSeedRepository.initialVideos(),
    val docs: List<MediaDocument> = NovaSeedRepository.initialDocs(),
    val links: List<SharedLink> = NovaSeedRepository.initialLinks(),
    val pinnedChatIds: Set<String> = setOf("ana", "familia", "carlos", "galera"),
    val mutedChatIds: Set<String> = setOf("galera"),
    val chatFilter: String = "Todas",
    val callFilter: String = "Todas",
    val contactFilter: String = "Todos",
    val contactSearch: String = "",
    val globalQuery: String = "Compose",
    val globalScope: String = "Tudo",
    val recentSearches: List<String> = listOf("Compose", "Mantiqueira", "Ana", "Android 15"),
    val mediaTab: String = "Fotos",
    val activeChatId: String = "ana",
    val activeGroupId: String = "familia",
    val composerText: String = "",
    val replyingTo: ReplyReference? = null,
    val activeReactionMessageId: String? = null,
    val typingIndicatorActive: Boolean = false,
    val playingAudioMessageId: String? = null,
    val audioProgress: Float = 0f,
    val loginLoading: Boolean = false,
    val signupStep: Int = 1,
    val signupName: String = "Mota Play",
    val signupHandle: String = "motaplay",
    val signupPhone: String = "+55 11 98755-4321",
    val signupOtp: List<String> = List(6) { "" },
    val signupVerifying: Boolean = false,
    val qrSheetOpen: Boolean = false,
    val activeCall: ActiveCallOverlay? = null,
    val lightboxMedia: LightboxMedia? = null,
    val activeStoryIndex: Int? = null,
    val snackbarMessage: String? = null
) {
    val totalUnreadCount: Int get() = chats.sumOf { it.unreadCount }
    val unseenStoriesCount: Int get() = stories.count { !it.seen }
    val isSignupHandleValid: Boolean get() = signupHandle.trim().length >= 3
    val isSignupOtpComplete: Boolean get() = signupOtp.size == 6 && signupOtp.all { it.length == 1 && it[0].isDigit() }
    val activeChat: ChatThread get() = chats.firstOrNull { it.id == activeChatId } ?: chats.first()
    val activeGroup: GroupDetail get() = groups[activeGroupId] ?: groups.values.first()
}

class NovaChatViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(NovaUiState())
    val uiState: StateFlow<NovaUiState> = _uiState.asStateFlow()

    private var audioJob: Job? = null
    private var snackbarJob: Job? = null
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")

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

    fun cycleUserPresence() {
        val next = _uiState.value.userPresence.next()
        _uiState.update { it.copy(userPresence = next) }
        showSnackbar("Status alterado para ${next.label}")
    }

    fun performWelcomeLogin(onSuccess: () -> Unit) {
        if (_uiState.value.loginLoading) return
        _uiState.update { it.copy(loginLoading = true) }
        viewModelScope.launch {
            delay(500)
            _uiState.update { it.copy(loginLoading = false) }
            onSuccess()
            showSnackbar("Bem-vindo de volta, ${_uiState.value.userName}")
        }
    }

    fun resetSignup() {
        _uiState.update {
            it.copy(
                signupStep = 1,
                signupOtp = List(6) { "" },
                signupVerifying = false
            )
        }
    }

    fun updateSignupName(value: String) {
        _uiState.update { it.copy(signupName = value.take(40)) }
    }

    fun updateSignupHandle(value: String) {
        val sanitized = value.filter { it.isLetterOrDigit() || it == '_' || it == '.' }.take(24)
        _uiState.update { it.copy(signupHandle = sanitized) }
    }

    fun updateSignupPhone(value: String) {
        _uiState.update { it.copy(signupPhone = value.take(20)) }
    }

    fun advanceToOtpStep(): Boolean {
        if (!_uiState.value.isSignupHandleValid) {
            showSnackbar("Escolha um @usuario com pelo menos 3 caracteres")
            return false
        }
        _uiState.update { it.copy(signupStep = 2) }
        return true
    }

    fun backToSignupStep1() {
        _uiState.update { it.copy(signupStep = 1) }
    }

    fun updateOtpDigit(index: Int, rawValue: String) {
        if (index !in 0..5) return
        val digit = rawValue.filter { it.isDigit() }.takeLast(1)
        _uiState.update { state ->
            val updated = state.signupOtp.toMutableList()
            updated[index] = digit
            state.copy(signupOtp = updated)
        }
    }

    fun autofillDemoOtp() {
        _uiState.update { it.copy(signupOtp = listOf("4", "8", "2", "9", "1", "0")) }
        showSnackbar("Código 482 910 preenchido via SMS Retriever")
    }

    fun confirmSignupOtp(onSuccess: () -> Unit) {
        val current = _uiState.value
        if (current.signupVerifying) return
        if (!current.isSignupOtpComplete) {
            showSnackbar("Preencha os 6 dígitos do código SMS")
            return
        }
        _uiState.update { it.copy(signupVerifying = true) }
        viewModelScope.launch {
            delay(550)
            _uiState.update {
                it.copy(
                    signupVerifying = false,
                    userName = it.signupName.ifBlank { "Mota Play" },
                    userHandle = it.signupHandle.ifBlank { "motaplay" },
                    userPhone = it.signupPhone.ifBlank { "+55 11 98755-4321" }
                )
            }
            onSuccess()
            showSnackbar("Conta @${_uiState.value.userHandle} verificada com sucesso!")
        }
    }

    fun setChatFilter(filter: String) {
        _uiState.update { it.copy(chatFilter = filter) }
    }

    fun setCallFilter(filter: String) {
        _uiState.update { it.copy(callFilter = filter) }
    }

    fun setContactFilter(filter: String) {
        _uiState.update { it.copy(contactFilter = filter) }
    }

    fun updateContactSearch(query: String) {
        _uiState.update { it.copy(contactSearch = query) }
    }

    fun updateGlobalQuery(query: String) {
        _uiState.update { it.copy(globalQuery = query) }
    }

    fun setGlobalScope(scope: String) {
        _uiState.update { it.copy(globalScope = scope) }
    }

    fun removeRecentSearch(term: String) {
        _uiState.update { it.copy(recentSearches = it.recentSearches.filterNot { item -> item == term }) }
    }

    fun setMediaTab(tab: String) {
        _uiState.update { it.copy(mediaTab = tab) }
    }

    fun openChat(chatId: String) {
        val resolvedId = if (_uiState.value.chats.any { it.id == chatId }) chatId else _uiState.value.chats.first().id
        _uiState.update { state ->
            state.copy(
                activeChatId = resolvedId,
                replyingTo = null,
                activeReactionMessageId = null,
                chats = state.chats.map { c ->
                    if (c.id == resolvedId) c.copy(unreadCount = 0, typing = false) else c
                }
            )
        }
    }

    fun openGroup(groupId: String) {
        val resolved = if (_uiState.value.groups.containsKey(groupId)) groupId else "familia"
        _uiState.update { it.copy(activeGroupId = resolved) }
    }

    fun toggleGroupMute(groupId: String) {
        val currentlyMuted = _uiState.value.mutedChatIds.contains(groupId)
        _uiState.update { state ->
            val updated = state.mutedChatIds.toMutableSet()
            if (currentlyMuted) updated.remove(groupId) else updated.add(groupId)
            state.copy(mutedChatIds = updated)
        }
        showSnackbar(if (currentlyMuted) "Notificações do grupo reativadas" else "Grupo silenciado")
    }

    fun updateComposerText(text: String) {
        _uiState.update { it.copy(composerText = text) }
    }

    fun toggleReactionBar(messageId: String) {
        _uiState.update { state ->
            state.copy(
                activeReactionMessageId = if (state.activeReactionMessageId == messageId) null else messageId
            )
        }
    }

    fun reactToMessage(messageId: String, emoji: String) {
        val chatId = _uiState.value.activeChatId
        _uiState.update { state ->
            state.copy(
                activeReactionMessageId = null,
                chats = state.chats.map { chat ->
                    if (chat.id != chatId) chat else chat.copy(
                        messages = chat.messages.map { msg ->
                            if (msg.id != messageId) msg else msg.copy(
                                reaction = if (msg.reaction == emoji) null else emoji
                            )
                        }
                    )
                }
            )
        }
    }

    fun startReply(message: ChatMessage) {
        val chat = _uiState.value.activeChat
        val sender = if (message.fromMe) "Você" else (message.senderName ?: chat.name)
        val preview = when (message.type) {
            MessageType.AUDIO -> "Mensagem de voz (${message.audioDuration ?: "0:18"})"
            MessageType.PHOTO -> message.text.ifBlank { "Foto" }
            MessageType.TEXT -> message.text
        }
        _uiState.update {
            it.copy(
                replyingTo = ReplyReference(message.id, sender, preview),
                activeReactionMessageId = null
            )
        }
    }

    fun cancelReply() {
        _uiState.update { it.copy(replyingTo = null) }
    }

    fun sendMessage(simulateReply: Boolean = true) {
        val state = _uiState.value
        val trimmed = state.composerText.trim()
        if (trimmed.isEmpty()) return

        val nowLabel = runCatching { LocalTime.now().format(timeFormatter) }.getOrDefault("19:25")
        val chatId = state.activeChatId
        val newMsgId = "m_${System.nanoTime()}"
        val newMessage = ChatMessage(
            id = newMsgId,
            fromMe = true,
            text = trimmed,
            time = nowLabel,
            isRead = false,
            replyTo = state.replyingTo
        )

        _uiState.update { current ->
            current.copy(
                composerText = "",
                replyingTo = null,
                typingIndicatorActive = simulateReply,
                chats = current.chats.map { chat ->
                    if (chat.id != chatId) chat else chat.copy(
                        preview = trimmed,
                        time = nowLabel,
                        lastFromMeRead = true,
                        messages = chat.messages + newMessage
                    )
                }
            )
        }

        if (simulateReply) {
            viewModelScope.launch {
                delay(400)
                _uiState.update { current ->
                    current.copy(
                        chats = current.chats.map { chat ->
                            if (chat.id != chatId) chat else chat.copy(
                                messages = chat.messages.map { m ->
                                    if (m.id == newMsgId) m.copy(isRead = true) else m
                                }
                            )
                        }
                    )
                }
                delay(900)
                val replyText = "Perfeito! O Lights Out estilo X com Material 3 Expressive ficou absurdo."
                val replyMsg = ChatMessage(
                    id = "r_${System.nanoTime()}",
                    fromMe = false,
                    text = replyText,
                    time = nowLabel
                )
                _uiState.update { current ->
                    current.copy(
                        typingIndicatorActive = false,
                        chats = current.chats.map { chat ->
                            if (chat.id != chatId) chat else chat.copy(
                                preview = replyText,
                                time = nowLabel,
                                messages = chat.messages + replyMsg
                            )
                        }
                    )
                }
            }
        }
    }

    fun toggleAudioPlayback(messageId: String) {
        if (_uiState.value.playingAudioMessageId == messageId) {
            audioJob?.cancel()
            _uiState.update { it.copy(playingAudioMessageId = null, audioProgress = 0f) }
            return
        }
        audioJob?.cancel()
        _uiState.update { it.copy(playingAudioMessageId = messageId, audioProgress = 0.08f) }
        audioJob = viewModelScope.launch {
            var p = 0.08f
            while (p < 1f) {
                delay(200)
                p = (p + 0.06f).coerceAtMost(1f)
                _uiState.update { it.copy(audioProgress = p) }
            }
            _uiState.update { it.copy(playingAudioMessageId = null, audioProgress = 0f) }
        }
    }

    fun publishQuickStory() {
        val story = StoryItem(
            id = "st_me_${System.nanoTime()}",
            authorName = "Você (${_uiState.value.userName})",
            avatar = NovaSeedRepository.avatarMota,
            timeLabel = "Agora mesmo",
            caption = "NovaChat 2.0 rodando nativo em Jetpack Compose no Lights Out OLED.",
            art = ArtKind.CITY,
            seen = false
        )
        _uiState.update { it.copy(stories = listOf(story) + it.stories) }
        showSnackbar("Momento publicado para seus contatos!")
    }

    fun openStory(index: Int) {
        val stories = _uiState.value.stories
        if (index !in stories.indices) return
        _uiState.update { state ->
            state.copy(
                activeStoryIndex = index,
                stories = state.stories.mapIndexed { i, item ->
                    if (i == index) item.copy(seen = true) else item
                }
            )
        }
    }

    fun stepStory(delta: Int) {
        val currentIdx = _uiState.value.activeStoryIndex ?: return
        val next = currentIdx + delta
        if (next !in _uiState.value.stories.indices) {
            closeStory()
        } else {
            openStory(next)
        }
    }

    fun closeStory() {
        _uiState.update { it.copy(activeStoryIndex = null) }
    }

    fun sendStoryReply(reply: String) {
        if (reply.isBlank()) return
        val idx = _uiState.value.activeStoryIndex
        val author = idx?.let { _uiState.value.stories.getOrNull(it)?.authorName } ?: "contato"
        closeStory()
        showSnackbar("Resposta enviada para $author")
    }

    fun setQrSheetOpen(open: Boolean) {
        _uiState.update { it.copy(qrSheetOpen = open) }
    }

    fun startCall(name: String, avatar: AvatarStyle, mediaType: CallMediaType) {
        _uiState.update { it.copy(activeCall = ActiveCallOverlay(name, avatar, mediaType)) }
    }

    fun toggleCallMute() {
        _uiState.update { state ->
            state.activeCall?.let { call -> state.copy(activeCall = call.copy(muted = !call.muted)) } ?: state
        }
    }

    fun toggleCallSpeaker() {
        _uiState.update { state ->
            state.activeCall?.let { call -> state.copy(activeCall = call.copy(speakerOn = !call.speakerOn)) } ?: state
        }
    }

    fun endCall() {
        _uiState.update { it.copy(activeCall = null) }
        showSnackbar("Chamada encerrada")
    }

    fun openLightbox(title: String, subtitle: String, art: ArtKind) {
        _uiState.update { it.copy(lightboxMedia = LightboxMedia(title, subtitle, art)) }
    }

    fun closeLightbox() {
        _uiState.update { it.copy(lightboxMedia = null) }
    }

    fun showSnackbar(message: String) {
        snackbarJob?.cancel()
        _uiState.update { it.copy(snackbarMessage = message) }
        snackbarJob = viewModelScope.launch {
            delay(2200)
            _uiState.update { it.copy(snackbarMessage = null) }
        }
    }

    fun dismissSnackbar() {
        snackbarJob?.cancel()
        _uiState.update { it.copy(snackbarMessage = null) }
    }
}
