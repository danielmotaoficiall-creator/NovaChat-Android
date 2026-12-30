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
import com.novachat.data.LocalPinnedMessage
import com.novachat.data.MessageRecord
import com.novachat.data.NovaAvatarStore
import com.novachat.data.NovaChatPrefsStore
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
    val archivedChatIds: Set<String> = emptySet(),
    val showArchivedChats: Boolean = false,
    val mutedChatIds: Set<String> = emptySet(),
    val blockedUserIds: Set<String> = emptySet(),
    val localPinnedMessages: Map<String, LocalPinnedMessage> = emptyMap(),
    val localDisappearingTimers: Map<String, Long> = emptyMap(),
    val starredMessages: List<com.novachat.model.StarredMessageItem> = emptyList(),
    val draftsByChat: Map<String, String> = emptyMap(),
    val typingClockMs: Long = 0L,
    // App Lock (Biometric / PIN)
    val appLockEnabled: Boolean = false,
    val appLockHasPin: Boolean = false,
    val appLockBiometricEnabled: Boolean = true,
    val appLockTimeout: com.novachat.model.AppLockTimeout = com.novachat.model.AppLockTimeout.ONE_MIN,
    val isAppLocked: Boolean = false,
    val appLockError: String? = null,
    val appLockFailedAttempts: Int = 0,
    val appLockLockedUntilMs: Long = 0L,
    // Privacy Controls
    val sendReadReceipts: Boolean = true,
    val showTypingIndicator: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val avatarVisibility: com.novachat.model.AvatarVisibility = com.novachat.model.AvatarVisibility.EVERYONE,
    val blockScreenshots: Boolean = false,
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
    val editingMessageId: String? = null,
    val editingOriginalText: String? = null,
    val activeReactionMessageId: String? = null,
    // Modals, Notifications & Overlays
    val qrSheetOpen: Boolean = false,
    val addByHandleDialogOpen: Boolean = false,
    val createGroupDialogOpen: Boolean = false,
    val joinGroupDialogOpen: Boolean = false,
    val publishStatusDialogOpen: Boolean = false,
    val activeCallId: String? = null,
    val activeCall: ActiveCallOverlay? = null,
    val incomingBanner: IncomingMessageAlert? = null,
    val pendingOpenChatId: String? = null,
    val backupBusy: Boolean = false,
    val lastBackupSummary: String? = null,
    val profileSaving: Boolean = false,
    val profileError: String? = null,
    val groupActionBusy: Boolean = false,
    val statusPublishing: Boolean = false,
    val statusPublishProgress: String? = null,
    val statusError: String? = null,
    val loadingStatusMediaId: String? = null,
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
    val isEditingMessage: Boolean get() = editingMessageId != null

    private fun peerVisiblePhoto(peer: UserProfile?, hasSharedChat: Boolean): ByteArray? {
        if (peer == null) return null
        if (peer.uid == userUid) return peer.avatarPhotoBytes
        return when (peer.avatarVisibility) {
            com.novachat.model.AvatarVisibility.EVERYONE -> peer.avatarPhotoBytes
            com.novachat.model.AvatarVisibility.CONTACTS -> if (hasSharedChat) peer.avatarPhotoBytes else null
            com.novachat.model.AvatarVisibility.NOBODY -> null
        }
    }

    val activeDirectOtherUid: String?
        get() {
            val conv = conversations.firstOrNull { it.id == activeChatId && it.type != "GROUP" } ?: return null
            return conv.participantIds.firstOrNull { it != userUid }
        }

    val isActiveDirectChatBlocked: Boolean
        get() = activeDirectOtherUid?.let { it in blockedUserIds } == true

    val blockedContacts: List<ContactPerson>
        get() = blockedUserIds.map { blockedUid ->
            val user = allUsers.firstOrNull { it.uid == blockedUid }
            val fallbackName = conversations
                .firstOrNull { blockedUid in it.participantIds }
                ?.participantNames?.get(blockedUid)
                ?: "Usuário bloqueado"
            val name = user?.displayName ?: fallbackName
            val handle = user?.handle
                ?: conversations.firstOrNull { blockedUid in it.participantIds }?.participantHandles?.get(blockedUid)
                ?: "usuario"
            val avatar = user?.let {
                AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, null)
            } ?: AuthValidator.avatarFor(name, blockedUid)
            ContactPerson(
                id = blockedUid,
                name = name,
                avatar = avatar,
                statusText = "Bloqueado",
                online = false,
                presence = UserPresence.OFFLINE,
                favorite = false,
                role = "@$handle"
            )
        }.sortedBy { it.name.lowercase() }

    val contacts: List<ContactPerson>
        get() {
            val sharedPeerUids = conversations.flatMap { it.participantIds }.toSet()
            return allUsers
                .filter { it.uid != userUid }
                .map { u ->
                    val hiddenOnline = u.hideOnlineStatus || !showOnlineStatus
                    val visiblePhoto = peerVisiblePhoto(u, u.uid in sharedPeerUids)
                    ContactPerson(
                        id = u.uid,
                        name = u.displayName,
                        avatar = AvatarStyle(AuthValidator.initialsFrom(u.displayName), u.avatarStartHex, u.avatarEndHex, visiblePhoto),
                        statusText = when {
                            u.uid in blockedUserIds -> "Bloqueado"
                            hiddenOnline -> "Visto recentemente"
                            else -> when (u.presence) {
                                UserPresence.ONLINE -> "Disponível"
                                UserPresence.BUSY -> "Ocupado"
                                UserPresence.UNAVAILABLE -> "Indisponível"
                                UserPresence.OFFLINE -> "Offline"
                            }
                        },
                        online = u.uid !in blockedUserIds && !hiddenOnline && u.presence == UserPresence.ONLINE,
                        presence = if (u.uid in blockedUserIds || hiddenOnline) UserPresence.OFFLINE else u.presence,
                        favorite = pinnedChatIds.contains(AuthValidator.directConversationId(userUid, u.uid)),
                        role = "@${u.handle}"
                    )
                }
        }

    val chats: List<ChatThread>
        get() {
            val nowMs = maxOf(typingClockMs, System.currentTimeMillis())
            return conversations
                .sortedWith(
                    compareByDescending<ConversationRecord> { it.id in pinnedChatIds }
                        .thenByDescending { it.lastMessageAt }
                )
                .map { conv ->
                    val isGroup = conv.type == "GROUP"
                    val otherUid = conv.participantIds.firstOrNull { it != userUid }
                    val otherUser = otherUid?.let { id -> allUsers.firstOrNull { it.uid == id } }
                    val isBlockedDirect = !isGroup && otherUid != null && otherUid in blockedUserIds
                    val peerHidesOnline = !isGroup && (otherUser?.hideOnlineStatus == true || !showOnlineStatus)
                    val displayName = if (isGroup) {
                        conv.title.ifBlank { "Grupo" }
                    } else {
                        otherUser?.displayName ?: conv.participantNames[otherUid] ?: "Contato"
                    }
                    val avatar = if (!isGroup && otherUser != null) {
                        val photo = if (isBlockedDirect) null else peerVisiblePhoto(otherUser, hasSharedChat = true)
                        AvatarStyle(AuthValidator.initialsFrom(otherUser.displayName), otherUser.avatarStartHex, otherUser.avatarEndHex, photo)
                    } else {
                        AuthValidator.avatarFor(displayName, conv.id).copy(photoBytes = conv.avatarPhotoBytes)
                    }

                    val otherReadAt = conv.readBy
                        .filterKeys { it != userUid }
                        .values
                        .maxOrNull() ?: 0L
                    val allowReadCheckmarks = isGroup || (sendReadReceipts && otherUser?.hideReadReceipts != true)

                    val activeTyperEntry = if (isBlockedDirect) null else conv.typingBy.entries
                        .firstOrNull { (typerUid, ts) ->
                            typerUid != userUid &&
                                typerUid !in blockedUserIds &&
                                ts > 0L &&
                                (nowMs - ts) < TYPING_WINDOW_MS
                        }
                    val typingLabel = activeTyperEntry?.let { (typerUid, _) ->
                        if (isGroup) {
                            val typerName = allUsers.firstOrNull { it.uid == typerUid }?.displayName
                                ?: conv.participantNames[typerUid]
                                ?: "Alguém"
                            "${typerName.substringBefore(" ")} está digitando..."
                        } else {
                            "digitando..."
                        }
                    }

                    val starredIds = starredMessages.map { it.messageId }.toSet()
                    val msgs = if (conv.id == activeChatId) {
                        activeMessages
                            .filter { it.expiresAt <= 0L || it.expiresAt > nowMs }
                            .map { m ->
                                val fromMe = m.senderId == userUid
                                val isMsgRead = if (fromMe) {
                                    allowReadCheckmarks && otherReadAt > 0L && m.createdAt > 0L && otherReadAt >= m.createdAt
                                } else {
                                    true
                                }
                                val myVotes = m.pollVotes[userUid].orEmpty().toSet()
                                val totalVoters = m.pollVotes.values.count { it.isNotEmpty() }
                                val mappedPollOptions = if (m.messageType == MessageType.POLL && m.pollOptions.isNotEmpty()) {
                                    m.pollOptions.mapIndexed { optIdx, label ->
                                        val votesForOpt = m.pollVotes.values.count { optIdx in it }
                                        val frac = if (totalVoters > 0) votesForOpt.toFloat() / totalVoters.toFloat() else 0f
                                        com.novachat.model.PollOptionUi(
                                            index = optIdx,
                                            text = label,
                                            voteCount = votesForOpt,
                                            votedByMe = optIdx in myVotes,
                                            fraction = frac.coerceIn(0f, 1f)
                                        )
                                    }
                                } else {
                                    emptyList()
                                }
                                ChatMessage(
                                    id = m.id,
                                    fromMe = fromMe,
                                    senderName = if (isGroup && !fromMe) m.senderName else null,
                                    text = m.text,
                                    time = formatEpochTime(m.createdAt),
                                    createdAtMs = m.createdAt,
                                    editedAtMs = m.editedAt,
                                    isRead = isMsgRead,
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
                                    isStarred = m.id in starredIds,
                                    pollOptions = mappedPollOptions,
                                    pollAllowMultiple = m.pollAllowMultiple,
                                    pollTotalVotes = totalVoters,
                                    replyTo = if (m.replyToId != null && m.replyToSender != null && m.replyToPreview != null) {
                                        ReplyReference(m.replyToId, m.replyToSender, m.replyToPreview)
                                    } else null,
                                    expiresAtMs = m.expiresAt
                                )
                            }
                    } else {
                        emptyList()
                    }

                    val localReadAt = lastReadAtByChat[conv.id] ?: 0L
                    val remoteSelfReadAt = conv.readBy[userUid] ?: 0L
                    val readAt = maxOf(localReadAt, remoteSelfReadAt)
                    val hasUnread = !isBlockedDirect &&
                        conv.lastMessageAt > 0L &&
                        conv.lastMessageSenderId.isNotBlank() &&
                        conv.lastMessageSenderId != userUid &&
                        conv.lastMessageAt > readAt &&
                        conv.id != activeChatId

                    val lastFromMe = conv.lastMessageSenderId == userUid
                    val lastFromMeRead = lastFromMe && allowReadCheckmarks && otherReadAt > 0L && conv.lastMessageAt > 0L && otherReadAt >= conv.lastMessageAt

                    val localPin = localPinnedMessages[conv.id]
                    val resolvedPinId = conv.pinnedMessageId ?: localPin?.messageId
                    val resolvedPinText = conv.pinnedMessageText ?: localPin?.text
                    val resolvedPinSender = conv.pinnedMessageSender ?: localPin?.senderName
                    val resolvedDisappearing = conv.disappearingSeconds.takeIf { it > 0L }
                        ?: localDisappearingTimers[conv.id]
                        ?: 0L
                    val draft = draftsByChat[conv.id]?.takeIf { it.isNotBlank() }

                    ChatThread(
                        id = conv.id,
                        name = displayName,
                        avatar = avatar,
                        online = !isGroup && !isBlockedDirect && !peerHidesOnline && otherUser?.presence == UserPresence.ONLINE,
                        presence = when {
                            isGroup -> UserPresence.ONLINE
                            isBlockedDirect || peerHidesOnline -> UserPresence.OFFLINE
                            else -> otherUser?.presence ?: UserPresence.OFFLINE
                        },
                        category = if (isGroup) ChatCategory.GROUP else ChatCategory.DIRECT,
                        membersLabel = if (isGroup) "${conv.participantIds.size} membros" else null,
                        time = formatEpochTime(conv.lastMessageAt),
                        unreadCount = if (hasUnread) 1 else 0,
                        typing = typingLabel != null,
                        typingLabel = typingLabel,
                        preview = conv.lastMessageText.ifBlank { "Sem mensagens ainda" },
                        draftText = draft,
                        lastFromMe = lastFromMe,
                        lastFromMeRead = lastFromMeRead,
                        isPinned = conv.id in pinnedChatIds,
                        isArchived = conv.id in archivedChatIds,
                        pinnedMessageId = resolvedPinId,
                        pinnedMessageText = resolvedPinText,
                        pinnedMessageSender = resolvedPinSender,
                        disappearingSeconds = resolvedDisappearing,
                        messages = msgs
                    )
                }
        }

    val activeChat: ChatThread? get() = chats.firstOrNull { it.id == activeChatId }
    val archivedChatsCount: Int get() = chats.count { it.isArchived }

    val activeGroup: GroupDetail?
        get() {
            val conv = conversations.firstOrNull { it.id == activeGroupId && it.type == "GROUP" } ?: return null
            val members = conv.participantIds.map { pid ->
                val user = if (pid == userUid) currentUser else allUsers.firstOrNull { it.uid == pid }
                val name = when {
                    pid == userUid -> "${userName} (Você)"
                    user != null -> user.displayName
                    else -> conv.participantNames[pid] ?: "Membro"
                }
                val photo = peerVisiblePhoto(user, hasSharedChat = true)
                val avatar = user?.let {
                    AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, photo)
                } ?: AuthValidator.avatarFor(name, pid)
                val hiddenOnline = pid != userUid && (user?.hideOnlineStatus == true || !showOnlineStatus)
                GroupMember(
                    id = pid,
                    name = name,
                    avatar = avatar,
                    isAdmin = pid in conv.adminIds,
                    online = !hiddenOnline && user?.presence == UserPresence.ONLINE
                )
            }
            val resolvedDisappearing = conv.disappearingSeconds.takeIf { it > 0L }
                ?: localDisappearingTimers[conv.id]
                ?: 0L
            return GroupDetail(
                id = conv.id,
                name = conv.title,
                avatar = AuthValidator.avatarFor(conv.title, conv.id).copy(photoBytes = conv.avatarPhotoBytes),
                description = conv.description.ifBlank { "Grupo privado no NovaChat." },
                inviteLink = "novachat.app/g/${conv.id}",
                isMeAdmin = userUid in conv.adminIds,
                disappearingSeconds = resolvedDisappearing,
                members = members
            )
        }

    val stories: List<StoryItem>
        get() {
            val grouped = statusRecords
                .groupBy { it.authorUid }
                .entries
                .sortedWith(
                    compareByDescending<Map.Entry<String, List<StatusRecord>>> { it.key == userUid }
                        .thenByDescending { entry -> entry.value.maxOfOrNull { it.createdAt } ?: 0L }
                )
                .flatMap { entry -> entry.value.sortedBy { it.createdAt } }
            return grouped.map { st ->
                val user = if (st.authorUid == userUid) currentUser else allUsers.firstOrNull { it.uid == st.authorUid }
                val avatar = user?.let {
                    AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, peerVisiblePhoto(it, hasSharedChat = true))
                } ?: AuthValidator.avatarFor(st.authorName, st.authorUid)
                val viewerList = st.viewers
                    .filterKeys { it != st.authorUid }
                    .entries
                    .sortedByDescending { it.value }
                    .map { (vUid, ts) ->
                        val vu = allUsers.firstOrNull { it.uid == vUid }
                        val vName = vu?.displayName ?: st.viewerNames[vUid] ?: "Contato"
                        val vAvatar = vu?.let {
                            AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, peerVisiblePhoto(it, hasSharedChat = true))
                        } ?: AuthValidator.avatarFor(vName, vUid)
                        com.novachat.model.StoryViewerEntry(
                            uid = vUid,
                            name = vName,
                            avatar = vAvatar,
                            timeLabel = formatEpochTime(ts),
                            viewedAtMs = ts
                        )
                    }
                StoryItem(
                    id = st.id,
                    authorUid = st.authorUid,
                    authorName = if (st.authorUid == userUid) "Você (${st.authorName})" else st.authorName,
                    avatar = avatar,
                    timeLabel = formatEpochTime(st.createdAt),
                    caption = st.caption,
                    art = st.artKind,
                    mediaType = st.mediaType,
                    mediaBytes = st.mediaBytes,
                    mediaThumbBytes = st.mediaThumbBytes,
                    mediaChunkCount = st.mediaChunkCount,
                    mediaMime = st.mediaMime,
                    mediaDurationMs = st.mediaDurationMs,
                    fontStyle = st.fontStyle,
                    textAlign = st.textAlign,
                    textSize = st.textSize,
                    textHighlight = st.textHighlight,
                    viewers = viewerList,
                    isMine = st.authorUid == userUid,
                    seen = st.id in seenStatusIds
                )
            }
        }

    val calls: List<CallRecord>
        get() = callRecords.map { cr ->
            val isOutgoing = cr.callerUid == userUid
            val otherName = if (isOutgoing) cr.calleeName else cr.callerName
            val otherUid = if (isOutgoing) cr.calleeUid else cr.callerUid
            val otherUser = allUsers.firstOrNull { it.uid == otherUid }
            val avatar = otherUser?.let {
                AvatarStyle(AuthValidator.initialsFrom(it.displayName), it.avatarStartHex, it.avatarEndHex, peerVisiblePhoto(it, hasSharedChat = true))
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

    val totalUnreadCount: Int get() = chats.count { !it.isArchived && it.unreadCount > 0 }
    val unseenStoriesCount: Int get() = stories.count { !it.seen }

    val photos: List<MediaPhoto>
        get() {
            val nowMs = System.currentTimeMillis()
            return activeMessages
                .filter { it.messageType == MessageType.IMAGE && (it.expiresAt <= 0L || it.expiresAt > nowMs) }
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
        }

    val videos: List<MediaVideo>
        get() {
            val nowMs = System.currentTimeMillis()
            return activeMessages
                .filter { it.messageType == MessageType.VIDEO && (it.expiresAt <= 0L || it.expiresAt > nowMs) }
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
        }

    val docs: List<MediaDocument>
        get() {
            val nowMs = System.currentTimeMillis()
            return activeMessages
                .filter { it.messageType == MessageType.DOCUMENT && (it.expiresAt <= 0L || it.expiresAt > nowMs) }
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
        }

    val links: List<SharedLink>
        get() {
            val nowMs = System.currentTimeMillis()
            return activeMessages
                .filter { it.expiresAt <= 0L || it.expiresAt > nowMs }
                .mapNotNull { m ->
                    val match = Regex("https?://\\S+").find(m.text) ?: return@mapNotNull null
                    SharedLink(
                        id = m.id,
                        title = m.text.take(60),
                        domain = match.value.removePrefix("https://").removePrefix("http://").take(45),
                        chatName = activeChat?.name ?: "Conversa",
                        dateLabel = formatEpochTime(m.createdAt)
                    )
                }
        }

    companion object {
        const val TYPING_WINDOW_MS = 8_000L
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
    private val prefsStore: NovaChatPrefsStore? = appContext?.let { NovaChatPrefsStore(it) }
    private var sessionJobs: MutableList<Job> = mutableListOf()
    private var messagesJob: Job? = null
    private var snackbarJob: Job? = null
    private var bannerJob: Job? = null
    private var typingClearJob: Job? = null
    private var typingExpireRefreshJob: Job? = null
    private var lastTypingSentAtMs: Long = 0L
    private var lastTypingConvId: String = ""

    private var appLockPinHash: String? = null
    private var appLockPinSalt: String? = null
    private var lastBackgroundedAtMs: Long = 0L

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
            startSessionListeners(existing.uid, lockIfEnabled = true)
        }
    }

    private fun startSessionListeners(uid: String, lockIfEnabled: Boolean = false) {
        cancelSessionListeners()
        initialConversationsLoaded = false
        lastSeenConvTimestamps.clear()

        val savedReads = readStore?.loadAll(uid).orEmpty()
        val savedPinned = prefsStore?.loadPinnedChats(uid).orEmpty()
        val savedArchived = prefsStore?.loadArchivedChats(uid).orEmpty()
        val savedMuted = prefsStore?.loadMutedChats(uid).orEmpty()
        val savedBlocked = prefsStore?.loadBlockedUsers(uid).orEmpty()
        val savedPinnedMsgs = prefsStore?.loadPinnedMessages(uid).orEmpty()
        val savedDisappearing = prefsStore?.loadDisappearingTimers(uid).orEmpty()
        val savedStarred = prefsStore?.loadStarredMessages(uid).orEmpty()
        val savedDrafts = prefsStore?.loadDrafts(uid).orEmpty()
        val savedLock = prefsStore?.loadAppLock(uid) ?: com.novachat.data.LocalAppLockPrefs()
        val savedPrivacy = prefsStore?.loadPrivacy(uid) ?: com.novachat.data.LocalPrivacyPrefs()
        appLockPinHash = savedLock.pinHash
        appLockPinSalt = savedLock.pinSalt
        val hasValidPin = !savedLock.pinHash.isNullOrBlank() && !savedLock.pinSalt.isNullOrBlank()
        val effectiveLockEnabled = savedLock.enabled && hasValidPin
        _uiState.update {
            it.copy(
                lastReadAtByChat = savedReads,
                pinnedChatIds = savedPinned,
                archivedChatIds = savedArchived,
                mutedChatIds = savedMuted,
                blockedUserIds = savedBlocked,
                localPinnedMessages = savedPinnedMsgs,
                localDisappearingTimers = savedDisappearing,
                starredMessages = savedStarred,
                draftsByChat = savedDrafts,
                appLockEnabled = effectiveLockEnabled,
                appLockHasPin = hasValidPin,
                appLockBiometricEnabled = savedLock.biometricEnabled,
                appLockTimeout = com.novachat.model.AppLockTimeout.fromSeconds(savedLock.timeoutSeconds),
                isAppLocked = lockIfEnabled && effectiveLockEnabled,
                appLockError = null,
                appLockFailedAttempts = 0,
                appLockLockedUntilMs = 0L,
                sendReadReceipts = savedPrivacy.sendReadReceipts,
                showTypingIndicator = savedPrivacy.showTypingIndicator,
                showOnlineStatus = savedPrivacy.showOnlineStatus,
                avatarVisibility = savedPrivacy.avatarVisibility,
                blockScreenshots = savedPrivacy.blockScreenshots
            )
        }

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
                    _uiState.update { state ->
                        val mergedBlocked = if (profile.blockedUids.isNotEmpty()) {
                            profile.blockedUids + state.blockedUserIds
                        } else {
                            state.blockedUserIds
                        }
                        if (mergedBlocked != state.blockedUserIds) {
                            prefsStore?.saveBlockedUsers(uid, mergedBlocked)
                        }
                        state.copy(
                            currentUser = resolvedProfile,
                            blockedUserIds = mergedBlocked
                        )
                    }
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
                    val blockedSet = _uiState.value.blockedUserIds
                    val mutedSet = _uiState.value.mutedChatIds
                    convs.forEach { c ->
                        val prevTs = lastSeenConvTimestamps[c.id] ?: 0L
                        if (c.lastMessageAt > prevTs) {
                            lastSeenConvTimestamps[c.id] = c.lastMessageAt
                            if (c.lastMessageSenderId.isNotBlank() &&
                                c.lastMessageSenderId != uid &&
                                c.lastMessageSenderId !in blockedSet
                            ) {
                                if (c.id == activeId && NovaForegroundTracker.isAppInForeground) {
                                    markConversationRead(c.id, c.lastMessageAt)
                                } else if (c.id !in mutedSet) {
                                    triggerIncomingMessageNotification(c)
                                }
                            }
                        }
                    }
                }
                val nowMs = System.currentTimeMillis()
                val hasActiveTyper = convs.any { conv ->
                    conv.typingBy.any { (typerUid, ts) ->
                        typerUid != uid && ts > 0L && (nowMs - ts) < NovaUiState.TYPING_WINDOW_MS
                    }
                }
                _uiState.update { it.copy(conversations = convs, typingClockMs = nowMs) }
                if (hasActiveTyper) {
                    scheduleTypingExpiryRefresh()
                }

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

    private fun scheduleTypingExpiryRefresh() {
        typingExpireRefreshJob?.cancel()
        typingExpireRefreshJob = viewModelScope.launch {
            delay(NovaUiState.TYPING_WINDOW_MS + 400L)
            _uiState.update { it.copy(typingClockMs = System.currentTimeMillis()) }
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
        if (conv.lastMessageSenderId in state.blockedUserIds) return
        if (conv.id in state.mutedChatIds) return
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
        val expiresAt = computeExpiresAtForConversation(conversationId)
        viewModelScope.launch {
            repository.sendMessage(conversationId, me, clean, null, expiresAt).fold(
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
        val state = _uiState.value
        val uid = state.userUid
        val ts = maxOf(timestampMs, System.currentTimeMillis())
        val currentLocal = state.lastReadAtByChat[conversationId] ?: 0L
        val conv = state.conversations.firstOrNull { it.id == conversationId }
        val isGroup = conv?.type == "GROUP"
        val remoteSelf = conv?.readBy?.get(uid) ?: 0L
        if (ts > currentLocal) {
            _uiState.update { s ->
                s.copy(lastReadAtByChat = s.lastReadAtByChat + (conversationId to ts))
            }
            if (uid.isNotBlank()) {
                readStore?.markRead(uid, conversationId, ts)
            }
        }
        val shouldSyncRemoteRead = isGroup || state.sendReadReceipts
        if (shouldSyncRemoteRead && uid.isNotBlank() && ts > remoteSelf) {
            viewModelScope.launch {
                repository.markConversationReadRemote(conversationId, uid, ts)
            }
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

        // 2. Detect new incoming RINGING call for this user (ignoring blocked callers)
        val blockedSet = _uiState.value.blockedUserIds
        val incoming = calls.firstOrNull { c ->
            c.calleeUid == uid &&
                c.callerUid !in blockedSet &&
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

        if (!NovaForegroundTracker.isAppInForeground && NovaForegroundTracker.shouldNotifyCall(incoming.id)) {
            appContext?.let { ctx ->
                NovaNotificationManager.showIncomingCallNotification(
                    context = ctx,
                    callId = incoming.id,
                    callerName = incoming.callerName,
                    mediaType = incoming.mediaType
                )
            }
        }
    }

    private fun cancelSessionListeners() {
        sessionJobs.forEach { it.cancel() }
        sessionJobs.clear()
        messagesJob?.cancel()
        messagesJob = null
        typingClearJob?.cancel()
        typingClearJob = null
        typingExpireRefreshJob?.cancel()
        typingExpireRefreshJob = null
        lastTypingSentAtMs = 0L
        lastTypingConvId = ""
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
        cancelSessionListeners()
        appLockPinHash = null
        appLockPinSalt = null
        lastBackgroundedAtMs = 0L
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
                    if (uid.isNotBlank()) {
                        avatarStore?.clear(uid)
                        prefsStore?.clearForUser(uid)
                    }
                    appLockPinHash = null
                    appLockPinSalt = null
                    lastBackgroundedAtMs = 0L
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
    private fun saveDraftForConversation(conversationId: String, rawText: String) {
        if (conversationId.isBlank()) return
        val uid = _uiState.value.userUid
        var updatedDrafts = emptyMap<String, String>()
        _uiState.update { s ->
            val next = s.draftsByChat.toMutableMap()
            val trimmed = rawText.trim()
            if (trimmed.isNotEmpty()) {
                next[conversationId] = rawText.take(1000)
            } else {
                next.remove(conversationId)
            }
            updatedDrafts = next
            s.copy(draftsByChat = next)
        }
        if (uid.isNotBlank()) {
            prefsStore?.saveDrafts(uid, updatedDrafts)
        }
    }

    fun openConversation(conversationId: String) {
        val currentState = _uiState.value
        val prevConvId = currentState.activeChatId
        if (prevConvId.isNotBlank() && prevConvId != conversationId) {
            clearTypingIndicator(prevConvId)
            if (!currentState.isEditingMessage) {
                saveDraftForConversation(prevConvId, currentState.composerText)
            }
        }
        val convLastAt = _uiState.value.conversations.firstOrNull { it.id == conversationId }?.lastMessageAt ?: 0L
        val restoredDraft = _uiState.value.draftsByChat[conversationId].orEmpty()
        _uiState.update {
            it.copy(
                activeChatId = conversationId,
                activeMessages = emptyList(),
                composerText = restoredDraft,
                replyingTo = null,
                editingMessageId = null,
                editingOriginalText = null,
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

    fun leaveActiveConversation() {
        val state = _uiState.value
        val convId = state.activeChatId
        if (convId.isNotBlank()) {
            clearTypingIndicator(convId)
            if (!state.isEditingMessage) {
                saveDraftForConversation(convId, state.composerText)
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

    fun setJoinGroupDialogOpen(open: Boolean) = _uiState.update { it.copy(joinGroupDialogOpen = open) }

    fun updateGroupInfo(
        groupId: String,
        title: String,
        description: String,
        avatarPhotoBytes: ByteArray? = null,
        removeAvatar: Boolean = false,
        onDone: () -> Unit = {}
    ) {
        if (_uiState.value.groupActionBusy) return
        val check = AuthValidator.validateGroupTitle(title)
        if (check is ValidationResult.Invalid) {
            showSnackbar(check.message)
            return
        }
        _uiState.update { it.copy(groupActionBusy = true) }
        viewModelScope.launch {
            repository.updateGroupInfo(groupId, title, description, avatarPhotoBytes, removeAvatar).fold(
                onSuccess = {
                    _uiState.update { it.copy(groupActionBusy = false) }
                    onDone()
                    showSnackbar("Grupo atualizado!")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar(err.message ?: "Não foi possível atualizar o grupo.")
                }
            )
        }
    }

    fun addMembersToGroup(
        groupId: String,
        selectedUids: Set<String>,
        rawHandle: String = "",
        onDone: () -> Unit = {}
    ) {
        if (_uiState.value.groupActionBusy) return
        val me = _uiState.value.currentUser ?: return
        _uiState.update { it.copy(groupActionBusy = true) }
        viewModelScope.launch {
            val toAdd = _uiState.value.allUsers.filter { it.uid in selectedUids }.toMutableList()
            val cleanHandle = AuthValidator.sanitizeHandle(rawHandle)
            if (cleanHandle.isNotBlank()) {
                val found = repository.findUserByHandle(cleanHandle).getOrNull()
                if (found == null) {
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar("Nenhum usuário encontrado com @$cleanHandle.")
                    return@launch
                }
                mergeKnownUsers(listOf(found))
                if (toAdd.none { it.uid == found.uid }) {
                    toAdd.add(found)
                }
            }
            val conv = _uiState.value.conversations.firstOrNull { it.id == groupId }
            val existingIds = conv?.participantIds?.toSet().orEmpty()
            val fresh = toAdd.filter { it.uid !in existingIds }
            if (fresh.isEmpty()) {
                _uiState.update { it.copy(groupActionBusy = false) }
                showSnackbar("Selecione novos contatos ou informe um @usuario.")
                return@launch
            }
            repository.addGroupMembers(groupId, me.displayName, fresh).fold(
                onSuccess = {
                    _uiState.update { it.copy(groupActionBusy = false) }
                    onDone()
                    val label = if (fresh.size == 1) "${fresh.first().displayName} adicionado!" else "${fresh.size} membros adicionados!"
                    showSnackbar(label)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar(err.message ?: "Não foi possível adicionar membros.")
                }
            )
        }
    }

    fun removeMemberFromGroup(groupId: String, targetUid: String, targetName: String) {
        if (_uiState.value.groupActionBusy || targetUid == _uiState.value.userUid) return
        _uiState.update { it.copy(groupActionBusy = true) }
        viewModelScope.launch {
            repository.removeGroupMember(groupId, targetUid, targetName).fold(
                onSuccess = {
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar("$targetName foi removido do grupo")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar(err.message ?: "Não foi possível remover o membro.")
                }
            )
        }
    }

    fun toggleMemberAdmin(groupId: String, targetUid: String, targetName: String, currentlyAdmin: Boolean) {
        if (_uiState.value.groupActionBusy) return
        _uiState.update { it.copy(groupActionBusy = true) }
        viewModelScope.launch {
            repository.setGroupMemberAdmin(groupId, targetUid, makeAdmin = !currentlyAdmin).fold(
                onSuccess = {
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar(
                        if (!currentlyAdmin) "$targetName agora é administrador"
                        else "$targetName deixou de ser administrador"
                    )
                },
                onFailure = { err ->
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar(err.message ?: "Não foi possível alterar a permissão.")
                }
            )
        }
    }

    fun leaveGroup(groupId: String, onLeft: () -> Unit) {
        if (_uiState.value.groupActionBusy) return
        val me = _uiState.value.currentUser ?: return
        _uiState.update { it.copy(groupActionBusy = true) }
        viewModelScope.launch {
            repository.leaveGroup(groupId, me).fold(
                onSuccess = {
                    _uiState.update { s ->
                        s.copy(
                            groupActionBusy = false,
                            activeGroupId = if (s.activeGroupId == groupId) "" else s.activeGroupId,
                            activeChatId = if (s.activeChatId == groupId) "" else s.activeChatId
                        )
                    }
                    onLeft()
                    showSnackbar("Você saiu do grupo.")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar(err.message ?: "Não foi possível sair do grupo.")
                }
            )
        }
    }

    fun joinGroupByInvite(rawCodeOrLink: String, onJoined: () -> Unit) {
        if (_uiState.value.groupActionBusy) return
        val me = _uiState.value.currentUser ?: return
        if (rawCodeOrLink.isBlank()) {
            showSnackbar("Cole o link ou código do grupo.")
            return
        }
        _uiState.update { it.copy(groupActionBusy = true) }
        viewModelScope.launch {
            repository.joinGroupByCode(me, rawCodeOrLink).fold(
                onSuccess = { convId ->
                    _uiState.update { it.copy(groupActionBusy = false, joinGroupDialogOpen = false) }
                    openConversation(convId)
                    onJoined()
                    showSnackbar("Você entrou no grupo!")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(groupActionBusy = false) }
                    showSnackbar(err.message ?: "Não foi possível entrar no grupo.")
                }
            )
        }
    }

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
        val uid = _uiState.value.userUid
        var updatedSet = emptySet<String>()
        _uiState.update { s ->
            val set = s.mutedChatIds.toMutableSet()
            if (muted) set.add(conversationId) else set.remove(conversationId)
            updatedSet = set
            s.copy(mutedChatIds = set)
        }
        if (uid.isNotBlank()) prefsStore?.saveMutedChats(uid, updatedSet)
        showSnackbar(summary)
    }

    fun togglePinChat(conversationId: String) {
        if (conversationId.isBlank()) return
        val uid = _uiState.value.userUid
        var nowPinned = false
        var updatedSet = emptySet<String>()
        _uiState.update { s ->
            val set = s.pinnedChatIds.toMutableSet()
            nowPinned = if (conversationId in set) {
                set.remove(conversationId)
                false
            } else {
                set.add(conversationId)
                true
            }
            updatedSet = set
            s.copy(pinnedChatIds = set)
        }
        if (uid.isNotBlank()) prefsStore?.savePinnedChats(uid, updatedSet)
        showSnackbar(if (nowPinned) "Conversa fixada no topo" else "Conversa desfixada")
    }

    fun toggleArchiveChat(conversationId: String) {
        if (conversationId.isBlank()) return
        val uid = _uiState.value.userUid
        var nowArchived = false
        var updatedArchived = emptySet<String>()
        var updatedPinned = _uiState.value.pinnedChatIds
        _uiState.update { s ->
            val archived = s.archivedChatIds.toMutableSet()
            val pinned = s.pinnedChatIds.toMutableSet()
            nowArchived = if (conversationId in archived) {
                archived.remove(conversationId)
                false
            } else {
                archived.add(conversationId)
                pinned.remove(conversationId)
                true
            }
            updatedArchived = archived
            updatedPinned = pinned
            val stillHasArchived = s.conversations.any { it.id in archived }
            s.copy(
                archivedChatIds = archived,
                pinnedChatIds = pinned,
                showArchivedChats = if (!stillHasArchived) false else s.showArchivedChats
            )
        }
        if (uid.isNotBlank()) {
            prefsStore?.saveArchivedChats(uid, updatedArchived)
            prefsStore?.savePinnedChats(uid, updatedPinned)
        }
        showSnackbar(if (nowArchived) "Conversa arquivada" else "Conversa desarquivada")
    }

    fun setShowArchivedChats(show: Boolean) {
        _uiState.update { it.copy(showArchivedChats = show) }
    }

    fun markChatAsReadManually(conversationId: String) {
        if (conversationId.isBlank()) return
        val convTs = _uiState.value.conversations.firstOrNull { it.id == conversationId }?.lastMessageAt ?: 0L
        markConversationRead(conversationId, convTs)
        showSnackbar("Conversa marcada como lida")
    }

    fun toggleBlockUser(targetUid: String, displayName: String) {
        val me = _uiState.value.currentUser ?: return
        if (targetUid.isBlank() || targetUid == me.uid) return
        var nowBlocked = false
        var updatedBlocked = emptySet<String>()
        _uiState.update { s ->
            val set = s.blockedUserIds.toMutableSet()
            nowBlocked = if (targetUid in set) {
                set.remove(targetUid)
                false
            } else {
                set.add(targetUid)
                true
            }
            updatedBlocked = set
            s.copy(
                blockedUserIds = set,
                currentUser = s.currentUser?.copy(blockedUids = set)
            )
        }
        prefsStore?.saveBlockedUsers(me.uid, updatedBlocked)
        if (nowBlocked) {
            clearTypingIndicator(_uiState.value.activeChatId)
        }
        viewModelScope.launch {
            repository.updateBlockedUsers(me.uid, updatedBlocked)
        }
        val cleanName = displayName.ifBlank { "Contato" }
        showSnackbar(if (nowBlocked) "$cleanName foi bloqueado" else "$cleanName foi desbloqueado")
    }

    // -------------------------------------------------------------------------
    // App Lock (Biometric / PIN), Privacy Controls & Disappearing Messages
    // -------------------------------------------------------------------------
    fun enableAppLock(
        pin: String,
        confirmPin: String,
        biometricEnabled: Boolean,
        timeout: com.novachat.model.AppLockTimeout,
        onDone: () -> Unit = {}
    ) {
        val uid = _uiState.value.userUid
        if (uid.isBlank()) return
        if (!com.novachat.security.NovaAppLockManager.isValidPinFormat(pin)) {
            _uiState.update { it.copy(appLockError = "Digite um PIN numérico de 4 a 6 dígitos.") }
            return
        }
        if (pin != confirmPin) {
            _uiState.update { it.copy(appLockError = "Os dois PINs não coincidem.") }
            return
        }
        val digest = com.novachat.security.NovaAppLockManager.hashPin(pin)
        appLockPinHash = digest.hashBase64
        appLockPinSalt = digest.saltBase64
        prefsStore?.saveAppLock(
            uid,
            com.novachat.data.LocalAppLockPrefs(
                enabled = true,
                pinHash = digest.hashBase64,
                pinSalt = digest.saltBase64,
                biometricEnabled = biometricEnabled,
                timeoutSeconds = timeout.seconds
            )
        )
        _uiState.update {
            it.copy(
                appLockEnabled = true,
                appLockHasPin = true,
                appLockBiometricEnabled = biometricEnabled,
                appLockTimeout = timeout,
                isAppLocked = false,
                appLockError = null,
                appLockFailedAttempts = 0,
                appLockLockedUntilMs = 0L
            )
        }
        onDone()
        showSnackbar("Bloqueio do aplicativo ativado!")
    }

    fun disableAppLock(currentPin: String, onDone: () -> Unit = {}) {
        val uid = _uiState.value.userUid
        if (uid.isBlank()) return
        if (!com.novachat.security.NovaAppLockManager.verifyPin(currentPin, appLockPinHash, appLockPinSalt)) {
            _uiState.update { it.copy(appLockError = "PIN incorreto. Tente novamente.") }
            return
        }
        appLockPinHash = null
        appLockPinSalt = null
        lastBackgroundedAtMs = 0L
        prefsStore?.saveAppLock(uid, com.novachat.data.LocalAppLockPrefs(enabled = false))
        _uiState.update {
            it.copy(
                appLockEnabled = false,
                appLockHasPin = false,
                isAppLocked = false,
                appLockError = null,
                appLockFailedAttempts = 0,
                appLockLockedUntilMs = 0L
            )
        }
        onDone()
        showSnackbar("Bloqueio do aplicativo desativado")
    }

    fun updateAppLockSettings(
        biometricEnabled: Boolean? = null,
        timeout: com.novachat.model.AppLockTimeout? = null
    ) {
        val state = _uiState.value
        val uid = state.userUid
        if (uid.isBlank()) return
        val nextBio = biometricEnabled ?: state.appLockBiometricEnabled
        val nextTimeout = timeout ?: state.appLockTimeout
        prefsStore?.saveAppLock(
            uid,
            com.novachat.data.LocalAppLockPrefs(
                enabled = state.appLockEnabled,
                pinHash = appLockPinHash,
                pinSalt = appLockPinSalt,
                biometricEnabled = nextBio,
                timeoutSeconds = nextTimeout.seconds
            )
        )
        _uiState.update {
            it.copy(
                appLockBiometricEnabled = nextBio,
                appLockTimeout = nextTimeout
            )
        }
        if (timeout != null) {
            showSnackbar("Bloqueio automático: ${timeout.label}")
        }
    }

    fun lockAppNow() {
        val state = _uiState.value
        if (!state.isAuthenticated || !state.appLockEnabled) return
        _uiState.update { it.copy(isAppLocked = true, appLockError = null) }
    }

    fun onAppBackgrounded(nowMs: Long = System.currentTimeMillis()) {
        if (_uiState.value.isAuthenticated && _uiState.value.appLockEnabled) {
            lastBackgroundedAtMs = nowMs
        }
    }

    fun onAppForegrounded(nowMs: Long = System.currentTimeMillis()) {
        val state = _uiState.value
        if (!state.isAuthenticated || !state.appLockEnabled || state.isAppLocked) {
            lastBackgroundedAtMs = 0L
            return
        }
        val bgAt = lastBackgroundedAtMs
        lastBackgroundedAtMs = 0L
        if (bgAt > 0L && (nowMs - bgAt) >= state.appLockTimeout.seconds * 1000L) {
            _uiState.update { it.copy(isAppLocked = true, appLockError = null) }
        }
    }

    fun unlockWithPin(pin: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val state = _uiState.value
        if (state.appLockLockedUntilMs > nowMs) {
            val secs = ((state.appLockLockedUntilMs - nowMs) / 1000L).coerceAtLeast(1L)
            _uiState.update { it.copy(appLockError = "Muitas tentativas. Aguarde ${secs}s.") }
            return false
        }
        if (com.novachat.security.NovaAppLockManager.verifyPin(pin, appLockPinHash, appLockPinSalt)) {
            _uiState.update {
                it.copy(
                    isAppLocked = false,
                    appLockError = null,
                    appLockFailedAttempts = 0,
                    appLockLockedUntilMs = 0L
                )
            }
            return true
        }
        val nextAttempts = state.appLockFailedAttempts + 1
        val lockedUntil = if (nextAttempts >= com.novachat.security.NovaAppLockManager.MAX_FAILED_ATTEMPTS) {
            nowMs + com.novachat.security.NovaAppLockManager.LOCKOUT_DURATION_MS
        } else {
            0L
        }
        val msg = if (lockedUntil > 0L) {
            "Muitas tentativas incorretas. Aguarde 30 segundos."
        } else {
            "PIN incorreto (${com.novachat.security.NovaAppLockManager.MAX_FAILED_ATTEMPTS - nextAttempts} tentativa(s) restante(s))."
        }
        _uiState.update {
            it.copy(
                appLockError = msg,
                appLockFailedAttempts = if (lockedUntil > 0L) 0 else nextAttempts,
                appLockLockedUntilMs = lockedUntil
            )
        }
        return false
    }

    fun unlockWithBiometricSuccess() {
        _uiState.update {
            it.copy(
                isAppLocked = false,
                appLockError = null,
                appLockFailedAttempts = 0,
                appLockLockedUntilMs = 0L
            )
        }
    }

    fun clearAppLockError() {
        _uiState.update { it.copy(appLockError = null) }
    }

    private fun persistPrivacyState() {
        val s = _uiState.value
        val uid = s.userUid
        if (uid.isBlank()) return
        prefsStore?.savePrivacy(
            uid,
            com.novachat.data.LocalPrivacyPrefs(
                sendReadReceipts = s.sendReadReceipts,
                showTypingIndicator = s.showTypingIndicator,
                showOnlineStatus = s.showOnlineStatus,
                avatarVisibility = s.avatarVisibility,
                blockScreenshots = s.blockScreenshots
            )
        )
        viewModelScope.launch {
            repository.updatePrivacySettings(
                uid = uid,
                hideOnlineStatus = !s.showOnlineStatus,
                hideReadReceipts = !s.sendReadReceipts,
                avatarVisibility = s.avatarVisibility
            )
        }
    }

    fun setSendReadReceipts(enabled: Boolean) {
        _uiState.update {
            it.copy(
                sendReadReceipts = enabled,
                currentUser = it.currentUser?.copy(hideReadReceipts = !enabled)
            )
        }
        persistPrivacyState()
        showSnackbar(if (enabled) "Recibos de leitura ativados" else "Recibos de leitura desativados")
    }

    fun setShowTypingIndicator(enabled: Boolean) {
        if (!enabled) clearTypingIndicator(_uiState.value.activeChatId)
        _uiState.update { it.copy(showTypingIndicator = enabled) }
        persistPrivacyState()
        showSnackbar(if (enabled) "Indicador \"digitando...\" ativado" else "Indicador \"digitando...\" ocultado")
    }

    fun setShowOnlineStatus(enabled: Boolean) {
        _uiState.update {
            it.copy(
                showOnlineStatus = enabled,
                currentUser = it.currentUser?.copy(hideOnlineStatus = !enabled)
            )
        }
        persistPrivacyState()
        showSnackbar(if (enabled) "Status online e visto por último visíveis" else "Status online e visto por último ocultos")
    }

    fun setAvatarVisibility(visibility: com.novachat.model.AvatarVisibility) {
        _uiState.update {
            it.copy(
                avatarVisibility = visibility,
                currentUser = it.currentUser?.copy(avatarVisibility = visibility)
            )
        }
        persistPrivacyState()
        showSnackbar("Foto de perfil visível para: ${visibility.label}")
    }

    fun setBlockScreenshots(enabled: Boolean) {
        _uiState.update { it.copy(blockScreenshots = enabled) }
        persistPrivacyState()
        showSnackbar(if (enabled) "Proteção contra capturas de tela ativada" else "Proteção contra capturas desativada")
    }

    private fun computeExpiresAtForConversation(conversationId: String, nowMs: Long = System.currentTimeMillis()): Long {
        val state = _uiState.value
        val convSec = state.conversations.firstOrNull { it.id == conversationId }?.disappearingSeconds ?: 0L
        val effectiveSec = convSec.takeIf { it > 0L } ?: state.localDisappearingTimers[conversationId] ?: 0L
        return if (effectiveSec > 0L) nowMs + effectiveSec * 1000L else 0L
    }

    fun setDisappearingTimer(conversationId: String, timer: com.novachat.model.DisappearingTimer) {
        val me = _uiState.value.currentUser ?: return
        if (conversationId.isBlank()) return
        var updatedTimers = emptyMap<String, Long>()
        _uiState.update { s ->
            val next = s.localDisappearingTimers.toMutableMap()
            if (timer.seconds > 0L) next[conversationId] = timer.seconds else next.remove(conversationId)
            updatedTimers = next
            s.copy(localDisappearingTimers = next)
        }
        prefsStore?.saveDisappearingTimers(me.uid, updatedTimers)
        viewModelScope.launch {
            repository.setDisappearingTimer(conversationId, me.uid, me.displayName, timer.seconds).fold(
                onSuccess = {
                    val label = if (timer == com.novachat.model.DisappearingTimer.OFF) {
                        "Mensagens temporárias desativadas"
                    } else {
                        "Mensagens temporárias ativadas (${timer.label})"
                    }
                    showSnackbar(label)
                },
                onFailure = {
                    showSnackbar("Temporizador salvo neste dispositivo (${timer.label})")
                }
            )
        }
    }

    // -------------------------------------------------------------------------
    // Real-Time Messaging, Typing, Edit, Pin, Reactions, Likes, Replies & Delete
    // -------------------------------------------------------------------------
    private fun clearTypingIndicator(conversationId: String) {
        typingClearJob?.cancel()
        typingClearJob = null
        val uid = _uiState.value.userUid
        if (conversationId.isBlank() || uid.isBlank()) return
        if (lastTypingConvId == conversationId && lastTypingSentAtMs > 0L) {
            lastTypingSentAtMs = 0L
            lastTypingConvId = ""
            viewModelScope.launch {
                repository.setTypingStatus(conversationId, uid, false)
            }
        }
    }

    fun updateComposerText(text: String) {
        _uiState.update { it.copy(composerText = text) }
        val state = _uiState.value
        val convId = state.activeChatId
        val uid = state.userUid
        if (convId.isNotBlank() && !state.isEditingMessage) {
            saveDraftForConversation(convId, text)
        }
        if (convId.isBlank() || uid.isBlank() || state.isActiveDirectChatBlocked || state.isEditingMessage || !state.showTypingIndicator) return

        if (text.isBlank()) {
            clearTypingIndicator(convId)
            return
        }

        val now = System.currentTimeMillis()
        if (lastTypingConvId != convId || (now - lastTypingSentAtMs) >= 2_500L) {
            lastTypingConvId = convId
            lastTypingSentAtMs = now
            viewModelScope.launch {
                repository.setTypingStatus(convId, uid, true)
            }
        }
        typingClearJob?.cancel()
        typingClearJob = viewModelScope.launch {
            delay(4_500L)
            if (lastTypingConvId == convId) {
                lastTypingSentAtMs = 0L
                lastTypingConvId = ""
                repository.setTypingStatus(convId, uid, false)
            }
        }
    }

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

    fun startEditMessage(message: ChatMessage) {
        if (!message.fromMe || message.type != MessageType.TEXT) {
            showSnackbar("Apenas suas mensagens de texto podem ser editadas.")
            return
        }
        clearTypingIndicator(_uiState.value.activeChatId)
        _uiState.update {
            it.copy(
                editingMessageId = message.id,
                editingOriginalText = message.text,
                composerText = message.text,
                replyingTo = null,
                activeReactionMessageId = null
            )
        }
    }

    fun cancelEditMessage() {
        _uiState.update {
            it.copy(
                editingMessageId = null,
                editingOriginalText = null,
                composerText = ""
            )
        }
    }

    fun togglePinMessage(message: ChatMessage) {
        val state = _uiState.value
        val convId = state.activeChatId
        val uid = state.userUid
        if (convId.isBlank() || uid.isBlank()) return
        val currentlyPinnedId = state.activeChat?.pinnedMessageId
        val shouldUnpin = currentlyPinnedId == message.id
        _uiState.update { it.copy(activeReactionMessageId = null) }

        if (shouldUnpin) {
            unpinActiveConversationMessage()
            return
        }

        val sender = if (message.fromMe) "Você" else (message.senderName ?: state.activeChat?.name ?: "Contato")
        val preview = when (message.type) {
            MessageType.TEXT -> message.text.trim()
            MessageType.IMAGE -> message.text.ifBlank { "📷 Foto" }
            MessageType.VIDEO -> message.text.ifBlank { "🎬 Vídeo" }
            MessageType.AUDIO -> "🎤 Áudio"
            MessageType.DOCUMENT -> "📄 ${message.mediaFileName ?: "Documento"}"
            MessageType.CONTACT -> "👤 ${message.contactName ?: "Contato"}"
            MessageType.POLL -> "📊 ${message.text.trim()}"
        }.take(240)

        var updatedMap = emptyMap<String, LocalPinnedMessage>()
        _uiState.update { s ->
            val next = s.localPinnedMessages + (convId to LocalPinnedMessage(message.id, preview, sender))
            updatedMap = next
            s.copy(localPinnedMessages = next)
        }
        prefsStore?.savePinnedMessages(uid, updatedMap)

        viewModelScope.launch {
            repository.pinMessage(convId, message.id, preview, sender).fold(
                onSuccess = { showSnackbar("Mensagem fixada no topo da conversa") },
                onFailure = { showSnackbar("Mensagem fixada neste dispositivo") }
            )
        }
    }

    fun unpinActiveConversationMessage() {
        val state = _uiState.value
        val convId = state.activeChatId
        val uid = state.userUid
        if (convId.isBlank()) return
        var updatedMap = emptyMap<String, LocalPinnedMessage>()
        _uiState.update { s ->
            val next = s.localPinnedMessages - convId
            updatedMap = next
            s.copy(localPinnedMessages = next)
        }
        if (uid.isNotBlank()) prefsStore?.savePinnedMessages(uid, updatedMap)
        viewModelScope.launch {
            repository.pinMessage(convId, null, null, null)
            showSnackbar("Mensagem desfixada")
        }
    }

    fun toggleStarMessage(message: ChatMessage) {
        val state = _uiState.value
        val uid = state.userUid
        val convId = state.activeChatId
        if (uid.isBlank() || convId.isBlank()) return
        val chatName = state.activeChat?.name ?: "Conversa"
        val sender = if (message.fromMe) "Você" else (message.senderName ?: chatName)
        val summary = when (message.type) {
            MessageType.TEXT -> message.text.trim()
            MessageType.IMAGE -> message.text.ifBlank { "📷 Foto" }
            MessageType.VIDEO -> message.text.ifBlank { "🎬 Vídeo" }
            MessageType.AUDIO -> "🎤 Áudio (${message.audioDuration ?: "0:00"})"
            MessageType.DOCUMENT -> "📄 ${message.mediaFileName ?: "Documento"}"
            MessageType.CONTACT -> "👤 ${message.contactName ?: "Contato"}"
            MessageType.POLL -> "📊 Enquete: ${message.text.trim()}"
        }.take(400)

        var nowStarred = false
        var updatedList = emptyList<com.novachat.model.StarredMessageItem>()
        _uiState.update { s ->
            val exists = s.starredMessages.any { it.messageId == message.id }
            val next = if (exists) {
                nowStarred = false
                s.starredMessages.filterNot { it.messageId == message.id }
            } else {
                nowStarred = true
                listOf(
                    com.novachat.model.StarredMessageItem(
                        conversationId = convId,
                        chatName = chatName,
                        messageId = message.id,
                        senderName = sender,
                        text = summary,
                        timeLabel = message.time,
                        starredAtMs = System.currentTimeMillis()
                    )
                ) + s.starredMessages
            }
            updatedList = next
            s.copy(starredMessages = next, activeReactionMessageId = null)
        }
        prefsStore?.saveStarredMessages(uid, updatedList)
        showSnackbar(if (nowStarred) "Mensagem salva nas favoritas ⭐" else "Removida das favoritas")
    }

    fun unstarMessage(messageId: String) {
        val uid = _uiState.value.userUid
        if (uid.isBlank()) return
        var updatedList = emptyList<com.novachat.model.StarredMessageItem>()
        _uiState.update { s ->
            val next = s.starredMessages.filterNot { it.messageId == messageId }
            updatedList = next
            s.copy(starredMessages = next)
        }
        prefsStore?.saveStarredMessages(uid, updatedList)
        showSnackbar("Removida das favoritas")
    }

    fun sendPoll(
        question: String,
        options: List<String>,
        allowMultiple: Boolean,
        onSent: () -> Unit = {}
    ) {
        val state = _uiState.value
        if (state.sendingMessage) return
        val me = state.currentUser ?: return
        val convId = state.activeChatId
        if (convId.isBlank()) return
        if (state.isActiveDirectChatBlocked) {
            showSnackbar("Você bloqueou este contato. Desbloqueie para enviar enquetes.")
            return
        }
        val cleanQuestion = question.trim()
        val cleanOptions = options.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        if (cleanQuestion.length < 2) {
            showSnackbar("Digite uma pergunta para a enquete.")
            return
        }
        if (cleanOptions.size < 2) {
            showSnackbar("Adicione pelo menos 2 opções distintas.")
            return
        }
        val expiresAt = computeExpiresAtForConversation(convId)
        _uiState.update { it.copy(sendingMessage = true) }
        viewModelScope.launch {
            repository.sendPollMessage(convId, me, cleanQuestion, cleanOptions, allowMultiple, expiresAt).fold(
                onSuccess = {
                    _uiState.update { it.copy(sendingMessage = false) }
                    onSent()
                    showSnackbar("Enquete enviada!")
                },
                onFailure = { err ->
                    _uiState.update { it.copy(sendingMessage = false) }
                    showSnackbar(err.message ?: "Não foi possível enviar a enquete.")
                }
            )
        }
    }

    fun votePoll(messageId: String, optionIndex: Int, allowMultiple: Boolean) {
        val state = _uiState.value
        val uid = state.userUid
        val convId = state.activeChatId
        if (uid.isBlank() || convId.isBlank() || messageId.isBlank()) return
        if (state.isActiveDirectChatBlocked) {
            showSnackbar("Desbloqueie o contato para interagir nesta conversa.")
            return
        }
        viewModelScope.launch {
            repository.votePoll(convId, messageId, uid, optionIndex, allowMultiple).onFailure { err ->
                showSnackbar(err.message ?: "Não foi possível registrar seu voto.")
            }
        }
    }

    fun forwardMessageToConversation(targetConversationId: String, msg: ChatMessage) {
        val me = _uiState.value.currentUser ?: return
        val sourceConvId = _uiState.value.activeChatId
        if (targetConversationId.isBlank()) return
        val targetConv = _uiState.value.conversations.firstOrNull { it.id == targetConversationId }
        val targetOtherUid = targetConv?.takeIf { it.type != "GROUP" }?.participantIds?.firstOrNull { it != me.uid }
        if (targetOtherUid != null && targetOtherUid in _uiState.value.blockedUserIds) {
            showSnackbar("Desbloqueie o contato para encaminhar mensagens.")
            return
        }
        val expiresAt = computeExpiresAtForConversation(targetConversationId)
        _uiState.update { it.copy(activeReactionMessageId = null) }
        viewModelScope.launch {
            val result = when (msg.type) {
                MessageType.TEXT -> repository.sendMessage(targetConversationId, me, msg.text, null, expiresAt)
                MessageType.POLL -> repository.sendPollMessage(
                    conversationId = targetConversationId,
                    me = me,
                    question = msg.text,
                    options = msg.pollOptions.map { it.text },
                    allowMultiple = msg.pollAllowMultiple,
                    expiresAt = expiresAt
                )
                else -> {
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
                            replyTo = null,
                            expiresAt = expiresAt
                        )
                    }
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
        val wasPinned = _uiState.value.activeChat?.pinnedMessageId == messageId
        _uiState.update {
            it.copy(
                activeReactionMessageId = null,
                editingMessageId = if (it.editingMessageId == messageId) null else it.editingMessageId,
                editingOriginalText = if (it.editingMessageId == messageId) null else it.editingOriginalText
            )
        }
        viewModelScope.launch {
            repository.deleteMessage(convId, messageId).fold(
                onSuccess = {
                    if (wasPinned) unpinActiveConversationMessage()
                    showSnackbar("Mensagem apagada")
                },
                onFailure = { showSnackbar(it.message ?: "Sem permissão para apagar.") }
            )
        }
    }

    fun startReply(message: ChatMessage) {
        val sender = if (message.fromMe) "Você" else (message.senderName ?: _uiState.value.activeChat?.name ?: "Contato")
        _uiState.update {
            it.copy(
                replyingTo = ReplyReference(message.id, sender, message.text),
                editingMessageId = null,
                editingOriginalText = null,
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

        if (state.isActiveDirectChatBlocked) {
            showSnackbar("Você bloqueou este contato. Desbloqueie para enviar mensagens.")
            return
        }

        val check = AuthValidator.validateMessageText(state.composerText)
        if (check is ValidationResult.Invalid) {
            if (state.composerText.isNotEmpty()) showSnackbar(check.message)
            return
        }

        val textToSend = state.composerText.trim()

        // Edit existing message mode
        val editId = state.editingMessageId
        if (editId != null) {
            if (textToSend == state.editingOriginalText?.trim()) {
                cancelEditMessage()
                return
            }
            val isLatest = state.activeMessages.lastOrNull()?.id == editId
            _uiState.update {
                it.copy(
                    composerText = "",
                    editingMessageId = null,
                    editingOriginalText = null,
                    sendingMessage = true
                )
            }
            viewModelScope.launch {
                repository.editMessage(convId, editId, textToSend, updateConversationPreview = isLatest).fold(
                    onSuccess = {
                        _uiState.update { it.copy(sendingMessage = false) }
                        showSnackbar("Mensagem editada")
                    },
                    onFailure = { err ->
                        _uiState.update {
                            it.copy(
                                sendingMessage = false,
                                composerText = textToSend,
                                editingMessageId = editId,
                                editingOriginalText = state.editingOriginalText
                            )
                        }
                        showSnackbar(err.message ?: "Não foi possível editar a mensagem.")
                    }
                )
            }
            return
        }

        val replyRef = state.replyingTo
        val expiresAt = computeExpiresAtForConversation(convId)
        clearTypingIndicator(convId)
        saveDraftForConversation(convId, "")
        _uiState.update { it.copy(composerText = "", replyingTo = null, sendingMessage = true) }

        viewModelScope.launch {
            repository.sendMessage(convId, me, textToSend, replyRef, expiresAt).fold(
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
        if (state.isActiveDirectChatBlocked) {
            showSnackbar("Você bloqueou este contato. Desbloqueie para enviar mídia.")
            return
        }

        val replyRef = state.replyingTo
        val expiresAt = computeExpiresAtForConversation(convId)
        val finalCaption = payload.caption.ifBlank { state.composerText.trim() }
        val finalPayload = payload.copy(caption = finalCaption)
        clearTypingIndicator(convId)
        saveDraftForConversation(convId, "")
        _uiState.update { it.copy(composerText = "", replyingTo = null, sendingMessage = true) }

        viewModelScope.launch {
            repository.sendAttachmentMessage(convId, me, finalPayload, replyRef, expiresAt).fold(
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
        textHighlight: com.novachat.model.StatusTextHighlight = com.novachat.model.StatusTextHighlight.NONE,
        mediaType: com.novachat.model.StatusMediaType = com.novachat.model.StatusMediaType.TEXT,
        mediaBytes: ByteArray? = null,
        mediaThumbBytes: ByteArray? = null,
        mediaMime: String? = null,
        mediaDurationMs: Long = 0L
    ) {
        if (_uiState.value.statusPublishing) return
        val me = _uiState.value.currentUser
        if (me == null) {
            _uiState.update { it.copy(statusError = "Sessão carregando. Tente novamente em instantes.") }
            return
        }
        if (mediaType == com.novachat.model.StatusMediaType.TEXT) {
            val check = AuthValidator.validateStatusCaption(caption)
            if (check is ValidationResult.Invalid) {
                _uiState.update { it.copy(statusError = check.message) }
                return
            }
        } else {
            if (mediaBytes == null || mediaBytes.isEmpty()) {
                _uiState.update { it.copy(statusError = "Selecione uma foto ou vídeo antes de publicar.") }
                return
            }
            if (mediaType == com.novachat.model.StatusMediaType.VIDEO &&
                mediaDurationMs > com.novachat.media.NovaMediaHelper.MAX_STATUS_VIDEO_DURATION_MS
            ) {
                _uiState.update { it.copy(statusError = "Vídeos no Status podem ter no máximo 1 minuto (1:00).") }
                return
            }
            if (caption.trim().length > 280) {
                _uiState.update { it.copy(statusError = "A legenda pode ter no máximo 280 caracteres.") }
                return
            }
        }
        _uiState.update { it.copy(statusPublishing = true, statusPublishProgress = null, statusError = null) }
        viewModelScope.launch {
            repository.publishStatus(
                me = me,
                caption = caption,
                artKind = artKind,
                fontStyle = fontStyle,
                textAlign = textAlign,
                textSize = textSize,
                textHighlight = textHighlight,
                mediaType = mediaType,
                mediaBytes = mediaBytes,
                mediaThumbBytes = mediaThumbBytes,
                mediaMime = mediaMime,
                mediaDurationMs = mediaDurationMs
            ).fold(
                onSuccess = { created ->
                    _uiState.update { state ->
                        val merged = (listOf(created) + state.statusRecords.filterNot { it.id == created.id })
                            .sortedByDescending { it.createdAt }
                        state.copy(
                            statusPublishing = false,
                            statusPublishProgress = null,
                            statusError = null,
                            publishStatusDialogOpen = false,
                            statusRecords = merged
                        )
                    }
                    val kindMsg = when (mediaType) {
                        com.novachat.model.StatusMediaType.IMAGE -> "Foto publicada no seu Status!"
                        com.novachat.model.StatusMediaType.VIDEO -> "Vídeo publicado no seu Status!"
                        com.novachat.model.StatusMediaType.TEXT -> "Momento publicado para seus contatos!"
                    }
                    showSnackbar(kindMsg)
                },
                onFailure = { err ->
                    val msg = err.message ?: "Não foi possível publicar o momento."
                    _uiState.update { it.copy(statusPublishing = false, statusPublishProgress = null, statusError = msg) }
                    showSnackbar(msg)
                }
            )
        }
    }

    fun publishStatusBatch(items: List<com.novachat.model.StatusDraftItem>) {
        if (_uiState.value.statusPublishing) return
        val me = _uiState.value.currentUser
        if (me == null) {
            _uiState.update { it.copy(statusError = "Sessão carregando. Tente novamente em instantes.") }
            return
        }
        if (items.isEmpty()) {
            _uiState.update { it.copy(statusError = "Selecione pelo menos uma foto ou vídeo antes de publicar.") }
            return
        }
        if (items.size > com.novachat.media.NovaMediaHelper.MAX_STATUS_BATCH_ITEMS) {
            _uiState.update {
                it.copy(statusError = "Você pode publicar no máximo ${com.novachat.media.NovaMediaHelper.MAX_STATUS_BATCH_ITEMS} mídias por postagem no Status.")
            }
            return
        }
        val tooLong = items.firstOrNull {
            it.mediaType == com.novachat.model.StatusMediaType.VIDEO &&
                it.mediaDurationMs > com.novachat.media.NovaMediaHelper.MAX_STATUS_VIDEO_DURATION_MS
        }
        if (tooLong != null) {
            _uiState.update {
                it.copy(
                    statusError = "Vídeo muito longo (${com.novachat.media.NovaMediaHelper.formatDuration(tooLong.mediaDurationMs)}). O limite no Status é de no máximo 1 minuto (1:00)."
                )
            }
            return
        }
        if (items.any { it.mediaBytes.isEmpty() }) {
            _uiState.update { it.copy(statusError = "Uma das mídias selecionadas está vazia ou ilegível.") }
            return
        }
        if (items.any { it.caption.trim().length > 280 }) {
            _uiState.update { it.copy(statusError = "Cada legenda pode ter no máximo 280 caracteres.") }
            return
        }

        val total = items.size
        _uiState.update {
            it.copy(
                statusPublishing = true,
                statusPublishProgress = if (total > 1) "Publicando 1/$total..." else "Publicando...",
                statusError = null
            )
        }
        viewModelScope.launch {
            var publishedCount = 0
            var firstError: String? = null
            for ((idx, item) in items.withIndex()) {
                if (total > 1) {
                    _uiState.update { it.copy(statusPublishProgress = "Publicando ${idx + 1}/$total...") }
                }
                val result = repository.publishStatus(
                    me = me,
                    caption = item.caption,
                    artKind = ArtKind.STUDIO,
                    mediaType = item.mediaType,
                    mediaBytes = item.mediaBytes,
                    mediaThumbBytes = item.mediaThumbBytes,
                    mediaMime = item.mediaMime,
                    mediaDurationMs = item.mediaDurationMs
                )
                result.fold(
                    onSuccess = { created ->
                        publishedCount++
                        _uiState.update { state ->
                            val merged = (listOf(created) + state.statusRecords.filterNot { it.id == created.id })
                                .sortedByDescending { it.createdAt }
                            state.copy(statusRecords = merged)
                        }
                    },
                    onFailure = { err ->
                        firstError = err.message ?: "Não foi possível publicar a mídia ${idx + 1}."
                    }
                )
                if (firstError != null) break
            }

            if (firstError == null) {
                _uiState.update {
                    it.copy(
                        statusPublishing = false,
                        statusPublishProgress = null,
                        statusError = null,
                        publishStatusDialogOpen = false
                    )
                }
                val msg = when {
                    total == 1 && items.first().mediaType == com.novachat.model.StatusMediaType.VIDEO ->
                        "Vídeo publicado no seu Status!"
                    total == 1 ->
                        "Foto publicada no seu Status!"
                    items.all { it.mediaType == com.novachat.model.StatusMediaType.IMAGE } ->
                        "$total fotos publicadas no seu Status!"
                    items.all { it.mediaType == com.novachat.model.StatusMediaType.VIDEO } ->
                        "$total vídeos publicados no seu Status!"
                    else ->
                        "$total mídias publicadas no seu Status!"
                }
                showSnackbar(msg)
            } else {
                val errText = if (publishedCount > 0) {
                    "$publishedCount de $total publicadas. Erro na próxima: $firstError"
                } else {
                    firstError!!
                }
                _uiState.update {
                    it.copy(
                        statusPublishing = false,
                        statusPublishProgress = null,
                        statusError = errText
                    )
                }
                showSnackbar(errText)
            }
        }
    }

    fun downloadStatusMedia(statusId: String, chunkCount: Int, onResult: (ByteArray) -> Unit) {
        if (statusId.isBlank()) return
        if (_uiState.value.loadingStatusMediaId == statusId) return
        _uiState.update { it.copy(loadingStatusMediaId = statusId) }
        viewModelScope.launch {
            repository.downloadStatusMedia(statusId, chunkCount).fold(
                onSuccess = { bytes ->
                    _uiState.update { it.copy(loadingStatusMediaId = null) }
                    onResult(bytes)
                },
                onFailure = { err ->
                    _uiState.update { it.copy(loadingStatusMediaId = null) }
                    showSnackbar(err.message ?: "Não foi possível carregar o vídeo.")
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
        val state = _uiState.value
        val target = state.stories.getOrNull(index) ?: return
        val me = state.currentUser
        _uiState.update { s ->
            val updatedRecords = if (me != null && !target.isMine && me.uid !in (s.statusRecords.firstOrNull { it.id == target.id }?.viewers ?: emptyMap())) {
                val now = System.currentTimeMillis()
                s.statusRecords.map { rec ->
                    if (rec.id != target.id) rec else rec.copy(
                        viewers = rec.viewers + (me.uid to now),
                        viewerNames = rec.viewerNames + (me.uid to me.displayName)
                    )
                }
            } else {
                s.statusRecords
            }
            s.copy(
                activeStoryIndex = index,
                seenStatusIds = s.seenStatusIds + target.id,
                statusRecords = updatedRecords
            )
        }
        if (me != null && !target.isMine) {
            viewModelScope.launch {
                repository.markStatusViewed(target.id, me.uid, me.displayName)
            }
        }
    }

    fun stepStory(delta: Int) {
        val current = _uiState.value.activeStoryIndex ?: return
        val next = current + delta
        if (next !in _uiState.value.stories.indices) closeStory() else openStory(next)
    }

    fun closeStory() = _uiState.update { it.copy(activeStoryIndex = null) }

    fun sendStoryReply(reply: String) {
        val clean = reply.trim()
        if (clean.isEmpty()) return
        val idx = _uiState.value.activeStoryIndex ?: return
        val targetStory = _uiState.value.stories.getOrNull(idx) ?: return
        val stRecord = _uiState.value.statusRecords.firstOrNull { it.id == targetStory.id } ?: return
        val me = _uiState.value.currentUser ?: return
        closeStory()
        if (stRecord.authorUid == me.uid) {
            showSnackbar("Você não pode responder ao seu próprio status.")
            return
        }
        viewModelScope.launch {
            val other = _uiState.value.allUsers.firstOrNull { it.uid == stRecord.authorUid }
                ?: repository.fetchUsersByIds(setOf(stRecord.authorUid)).firstOrNull()?.also {
                    mergeKnownUsers(listOf(it))
                }
            if (other == null) {
                showSnackbar("Não foi possível localizar o contato para responder.")
                return@launch
            }
            if (other.uid in _uiState.value.blockedUserIds) {
                showSnackbar("Desbloqueie ${other.displayName} para responder ao status.")
                return@launch
            }
            repository.getOrCreateDirectConversation(me, other).onSuccess { convId ->
                val snippet = stRecord.caption.take(40)
                val body = if (clean.length <= 4) {
                    "Reagiu $clean ao seu status \"$snippet\""
                } else {
                    "Resposta ao status \"$snippet\": $clean"
                }
                repository.sendMessage(
                    conversationId = convId,
                    me = me,
                    text = body,
                    replyTo = null
                )
                showSnackbar("Enviado para ${other.displayName}")
            }.onFailure { err ->
                showSnackbar(err.message ?: "Não foi possível enviar a resposta.")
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
        if (calleeUid in _uiState.value.blockedUserIds) {
            showSnackbar("Desbloqueie este contato para iniciar uma chamada.")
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
