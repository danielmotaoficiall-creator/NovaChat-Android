package com.novachat.model

import androidx.compose.runtime.Immutable

enum class NovaThemeMode(val label: String, val subtitle: String) {
    LIGHTS_OUT("Lights Out", "Lights Out (Preto Puro X)"),
    INK_DARK("Ink Dark", "Ink Obsidian (Grafite)"),
    WARM_CERAMIC("Ceramic", "Warm Ceramic (Claro)")
}

enum class UserPresence(val label: String) {
    ONLINE("Disponível"),
    BUSY("Ocupado"),
    UNAVAILABLE("Indisponível"),
    OFFLINE("Offline");

    fun next(): UserPresence = when (this) {
        ONLINE -> BUSY
        BUSY -> UNAVAILABLE
        UNAVAILABLE -> OFFLINE
        OFFLINE -> ONLINE
    }

    companion object {
        fun fromRaw(raw: String?): UserPresence = when (raw?.uppercase()) {
            "ONLINE" -> ONLINE
            "BUSY", "FOCUSED" -> BUSY
            "UNAVAILABLE" -> UNAVAILABLE
            "OFFLINE", "INVISIBLE" -> OFFLINE
            else -> OFFLINE
        }
    }
}

enum class ChatCategory(val label: String) {
    DIRECT("Direta"),
    GROUP("Grupos"),
    CHANNEL("Canais")
}

enum class MessageType {
    TEXT,
    IMAGE,
    VIDEO,
    AUDIO,
    DOCUMENT,
    CONTACT,
    POLL
}

enum class ArtKind(val label: String) {
    AURORA("Aurora"),
    SUNSET("Pôr do Sol"),
    NEON_PULSE("Neon"),
    OBSIDIAN_GOLD("Ouro"),
    CRIMSON_VELVET("Rubi"),
    MIDNIGHT_OCEAN("Oceano"),
    EMERALD_GLASS("Esmeralda"),
    RETRO_SYNTH("Synth"),
    PEACH_DREAM("Pêssego"),
    STUDIO("Índigo"),
    NIGHT("Noite"),
    MOUNTAIN("Montanha"),
    CITY("Cidade"),
    LAKE("Lago");

    companion object {
        val studioPresets: List<ArtKind> = listOf(
            AURORA, SUNSET, NEON_PULSE, OBSIDIAN_GOLD, CRIMSON_VELVET,
            MIDNIGHT_OCEAN, EMERALD_GLASS, RETRO_SYNTH, PEACH_DREAM, STUDIO, NIGHT, MOUNTAIN
        )

        fun fromRaw(raw: String?): ArtKind =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: AURORA
    }
}

enum class StatusFontStyle(val label: String) {
    MODERNA("Moderna"),
    ELEGANTE("Elegante"),
    MAQUINA("Máquina"),
    IMPACTO("Impacto"),
    MANUSCRITA("Manuscrita");

    fun next(): StatusFontStyle = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromRaw(raw: String?): StatusFontStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MODERNA
    }
}

enum class StatusTextAlign(val label: String) {
    CENTER("Centro"),
    LEFT("Esquerda"),
    RIGHT("Direita");

    fun next(): StatusTextAlign = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromRaw(raw: String?): StatusTextAlign =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CENTER
    }
}

enum class StatusTextSize(val label: String, val spValue: Int) {
    SMALL("P", 20),
    MEDIUM("M", 28),
    LARGE("G", 36);

    fun next(): StatusTextSize = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromRaw(raw: String?): StatusTextSize =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MEDIUM
    }
}

enum class StatusTextHighlight(val label: String) {
    NONE("Limpo"),
    DARK_PILL("Fundo escuro"),
    LIGHT_PILL("Fundo claro");

    fun next(): StatusTextHighlight = entries[(ordinal + 1) % entries.size]

    companion object {
        fun fromRaw(raw: String?): StatusTextHighlight =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

@Immutable
data class AvatarStyle(
    val initials: String,
    val startColorHex: Long,
    val endColorHex: Long,
    val photoBytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AvatarStyle) return false
        return initials == other.initials &&
            startColorHex == other.startColorHex &&
            endColorHex == other.endColorHex &&
            (photoBytes === other.photoBytes || (photoBytes != null && other.photoBytes != null && photoBytes.contentEquals(other.photoBytes)))
    }

    override fun hashCode(): Int {
        var result = initials.hashCode()
        result = 31 * result + startColorHex.hashCode()
        result = 31 * result + endColorHex.hashCode()
        result = 31 * result + (photoBytes?.size ?: 0)
        return result
    }
}

@Immutable
data class ReplyReference(
    val messageId: String,
    val senderName: String,
    val preview: String
)

@Immutable
data class PollOptionUi(
    val index: Int,
    val text: String,
    val voteCount: Int,
    val votedByMe: Boolean,
    val fraction: Float
)

@Immutable
data class StarredMessageItem(
    val conversationId: String,
    val chatName: String,
    val messageId: String,
    val senderName: String,
    val text: String,
    val timeLabel: String,
    val starredAtMs: Long
)

@Immutable
data class ChatMessage(
    val id: String,
    val fromMe: Boolean,
    val senderName: String? = null,
    val text: String = "",
    val time: String,
    val createdAtMs: Long = 0L,
    val editedAtMs: Long = 0L,
    val isRead: Boolean = false,
    val type: MessageType = MessageType.TEXT,
    val audioDuration: String? = null,
    val photoArt: ArtKind? = null,
    val mediaBytes: ByteArray? = null,
    val mediaThumbBytes: ByteArray? = null,
    val mediaChunkCount: Int = 0,
    val mediaMime: String? = null,
    val mediaFileName: String? = null,
    val mediaSizeBytes: Long = 0L,
    val mediaDurationMs: Long = 0L,
    val contactUid: String? = null,
    val contactName: String? = null,
    val contactHandle: String? = null,
    val contactPhone: String? = null,
    val reaction: String? = null,
    val reactionCount: Int = 0,
    val likedByMe: Boolean = false,
    val isStarred: Boolean = false,
    val pollOptions: List<PollOptionUi> = emptyList(),
    val pollAllowMultiple: Boolean = false,
    val pollTotalVotes: Int = 0,
    val replyTo: ReplyReference? = null,
    val expiresAtMs: Long = 0L
) {
    val isEdited: Boolean get() = editedAtMs > 0L
    val isDisappearing: Boolean get() = expiresAtMs > 0L

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ChatMessage) return false
        return id == other.id &&
            fromMe == other.fromMe &&
            senderName == other.senderName &&
            text == other.text &&
            time == other.time &&
            createdAtMs == other.createdAtMs &&
            editedAtMs == other.editedAtMs &&
            isRead == other.isRead &&
            type == other.type &&
            audioDuration == other.audioDuration &&
            photoArt == other.photoArt &&
            mediaChunkCount == other.mediaChunkCount &&
            mediaMime == other.mediaMime &&
            mediaFileName == other.mediaFileName &&
            mediaSizeBytes == other.mediaSizeBytes &&
            mediaDurationMs == other.mediaDurationMs &&
            contactUid == other.contactUid &&
            contactName == other.contactName &&
            contactHandle == other.contactHandle &&
            contactPhone == other.contactPhone &&
            reaction == other.reaction &&
            reactionCount == other.reactionCount &&
            likedByMe == other.likedByMe &&
            isStarred == other.isStarred &&
            pollOptions == other.pollOptions &&
            pollAllowMultiple == other.pollAllowMultiple &&
            pollTotalVotes == other.pollTotalVotes &&
            replyTo == other.replyTo &&
            expiresAtMs == other.expiresAtMs &&
            (mediaBytes === other.mediaBytes || (mediaBytes != null && other.mediaBytes != null && mediaBytes.contentEquals(other.mediaBytes))) &&
            (mediaThumbBytes === other.mediaThumbBytes || (mediaThumbBytes != null && other.mediaThumbBytes != null && mediaThumbBytes.contentEquals(other.mediaThumbBytes)))
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + fromMe.hashCode()
        result = 31 * result + (senderName?.hashCode() ?: 0)
        result = 31 * result + text.hashCode()
        result = 31 * result + time.hashCode()
        result = 31 * result + editedAtMs.hashCode()
        result = 31 * result + isRead.hashCode()
        result = 31 * result + type.hashCode()
        result = 31 * result + mediaChunkCount
        result = 31 * result + (mediaFileName?.hashCode() ?: 0)
        result = 31 * result + (reaction?.hashCode() ?: 0)
        result = 31 * result + reactionCount
        result = 31 * result + likedByMe.hashCode()
        result = 31 * result + isStarred.hashCode()
        result = 31 * result + pollOptions.hashCode()
        result = 31 * result + pollTotalVotes
        result = 31 * result + expiresAtMs.hashCode()
        result = 31 * result + (mediaBytes?.size ?: 0)
        result = 31 * result + (mediaThumbBytes?.size ?: 0)
        return result
    }
}

@Immutable
data class ChatThread(
    val id: String,
    val name: String,
    val avatar: AvatarStyle,
    val online: Boolean,
    val presence: UserPresence = UserPresence.OFFLINE,
    val category: ChatCategory,
    val membersLabel: String? = null,
    val time: String,
    val unreadCount: Int,
    val typing: Boolean = false,
    val typingLabel: String? = null,
    val preview: String,
    val draftText: String? = null,
    val lastFromMe: Boolean = false,
    val lastFromMeRead: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val pinnedMessageSender: String? = null,
    val disappearingSeconds: Long = 0L,
    val messages: List<ChatMessage>
)

enum class CallDirection {
    INCOMING,
    OUTGOING,
    MISSED
}

enum class CallMediaType(val label: String) {
    VOICE("voz"),
    VIDEO("vídeo")
}

@Immutable
data class CallRecord(
    val id: String,
    val name: String,
    val avatar: AvatarStyle,
    val direction: CallDirection,
    val mediaType: CallMediaType,
    val timeLabel: String,
    val durationLabel: String
)

@Immutable
data class ContactPerson(
    val id: String,
    val name: String,
    val avatar: AvatarStyle,
    val statusText: String,
    val online: Boolean,
    val presence: UserPresence = UserPresence.OFFLINE,
    val favorite: Boolean,
    val role: String
)

enum class StatusMediaType {
    TEXT,
    IMAGE,
    VIDEO;

    companion object {
        fun fromRaw(raw: String?): StatusMediaType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: TEXT
    }
}

@Immutable
data class StoryViewerEntry(
    val uid: String,
    val name: String,
    val avatar: AvatarStyle,
    val timeLabel: String,
    val viewedAtMs: Long
)

@Immutable
data class StoryItem(
    val id: String,
    val authorUid: String = "",
    val authorName: String,
    val avatar: AvatarStyle,
    val timeLabel: String,
    val caption: String,
    val art: ArtKind,
    val mediaType: StatusMediaType = StatusMediaType.TEXT,
    val mediaBytes: ByteArray? = null,
    val mediaThumbBytes: ByteArray? = null,
    val mediaChunkCount: Int = 0,
    val mediaMime: String? = null,
    val mediaDurationMs: Long = 0L,
    val fontStyle: StatusFontStyle = StatusFontStyle.MODERNA,
    val textAlign: StatusTextAlign = StatusTextAlign.CENTER,
    val textSize: StatusTextSize = StatusTextSize.MEDIUM,
    val textHighlight: StatusTextHighlight = StatusTextHighlight.NONE,
    val viewers: List<StoryViewerEntry> = emptyList(),
    val isMine: Boolean = false,
    val seen: Boolean
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StoryItem) return false
        return id == other.id &&
            authorUid == other.authorUid &&
            authorName == other.authorName &&
            avatar == other.avatar &&
            timeLabel == other.timeLabel &&
            caption == other.caption &&
            art == other.art &&
            mediaType == other.mediaType &&
            mediaChunkCount == other.mediaChunkCount &&
            mediaMime == other.mediaMime &&
            mediaDurationMs == other.mediaDurationMs &&
            fontStyle == other.fontStyle &&
            textAlign == other.textAlign &&
            textSize == other.textSize &&
            textHighlight == other.textHighlight &&
            viewers == other.viewers &&
            isMine == other.isMine &&
            seen == other.seen &&
            (mediaBytes === other.mediaBytes || (mediaBytes != null && other.mediaBytes != null && mediaBytes.contentEquals(other.mediaBytes))) &&
            (mediaThumbBytes === other.mediaThumbBytes || (mediaThumbBytes != null && other.mediaThumbBytes != null && mediaThumbBytes.contentEquals(other.mediaThumbBytes)))
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + caption.hashCode()
        result = 31 * result + mediaType.hashCode()
        result = 31 * result + viewers.size
        result = 31 * result + seen.hashCode()
        return result
    }
}

data class StatusDraftItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val mediaType: StatusMediaType,
    val caption: String = "",
    val mediaBytes: ByteArray,
    val mediaThumbBytes: ByteArray? = null,
    val mediaMime: String? = null,
    val mediaDurationMs: Long = 0L
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StatusDraftItem) return false
        return id == other.id &&
            mediaType == other.mediaType &&
            caption == other.caption &&
            mediaMime == other.mediaMime &&
            mediaDurationMs == other.mediaDurationMs &&
            mediaBytes.contentEquals(other.mediaBytes) &&
            (mediaThumbBytes === other.mediaThumbBytes || (mediaThumbBytes != null && other.mediaThumbBytes != null && mediaThumbBytes.contentEquals(other.mediaThumbBytes)))
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + mediaType.hashCode()
        result = 31 * result + caption.hashCode()
        result = 31 * result + mediaBytes.size
        return result
    }
}

@Immutable
data class GroupMember(
    val id: String,
    val name: String,
    val avatar: AvatarStyle,
    val isAdmin: Boolean,
    val online: Boolean
)

@Immutable
data class GroupDetail(
    val id: String,
    val name: String,
    val avatar: AvatarStyle,
    val description: String,
    val inviteLink: String,
    val isMeAdmin: Boolean = false,
    val disappearingSeconds: Long = 0L,
    val members: List<GroupMember>
)

enum class AppLockTimeout(val seconds: Long, val label: String) {
    IMMEDIATE(0L, "Imediatamente"),
    ONE_MIN(60L, "Após 1 minuto"),
    FIVE_MIN(300L, "Após 5 minutos"),
    FIFTEEN_MIN(900L, "Após 15 minutos");

    companion object {
        fun fromSeconds(seconds: Long): AppLockTimeout =
            entries.firstOrNull { it.seconds == seconds } ?: ONE_MIN
    }
}

enum class AvatarVisibility(val label: String, val subtitle: String) {
    EVERYONE("Todos", "Qualquer usuário pode ver sua foto"),
    CONTACTS("Meus contatos", "Apenas pessoas com conversa ativa"),
    NOBODY("Ninguém", "Ocultar sua foto para outros usuários");

    companion object {
        fun fromRaw(raw: String?): AvatarVisibility =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: EVERYONE
    }
}

enum class DisappearingTimer(val seconds: Long, val label: String, val shortLabel: String) {
    OFF(0L, "Desativado", "Off"),
    HOURS_24(86_400L, "24 horas", "24h"),
    DAYS_7(604_800L, "7 dias", "7d"),
    DAYS_90(7_776_000L, "90 dias", "90d");

    companion object {
        fun fromSeconds(seconds: Long): DisappearingTimer =
            entries.firstOrNull { it.seconds == seconds } ?: OFF
    }
}

@Immutable
data class MediaPhoto(
    val id: String,
    val periodGroup: String,
    val title: String,
    val dateLabel: String,
    val art: ArtKind = ArtKind.STUDIO,
    val imageBytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean = other is MediaPhoto && id == other.id && title == other.title && dateLabel == other.dateLabel
    override fun hashCode(): Int = id.hashCode()
}

@Immutable
data class MediaVideo(
    val id: String,
    val title: String,
    val durationLabel: String,
    val dateLabel: String,
    val art: ArtKind = ArtKind.NIGHT,
    val thumbBytes: ByteArray? = null,
    val mediaBytes: ByteArray? = null,
    val chunkCount: Int = 0,
    val mime: String? = null
) {
    override fun equals(other: Any?): Boolean = other is MediaVideo && id == other.id && title == other.title && durationLabel == other.durationLabel
    override fun hashCode(): Int = id.hashCode()
}

@Immutable
data class MediaDocument(
    val id: String,
    val extension: String,
    val name: String,
    val sizeLabel: String,
    val dateLabel: String,
    val mediaBytes: ByteArray? = null,
    val chunkCount: Int = 0,
    val mime: String? = null
) {
    override fun equals(other: Any?): Boolean = other is MediaDocument && id == other.id && name == other.name
    override fun hashCode(): Int = id.hashCode()
}

@Immutable
data class SharedLink(
    val id: String,
    val title: String,
    val domain: String,
    val chatName: String,
    val dateLabel: String
)

enum class CallPhase {
    OUTGOING_RINGING,
    INCOMING_RINGING,
    CONNECTING,
    CONNECTED
}

@Immutable
data class ActiveCallOverlay(
    val callId: String = "",
    val conversationId: String = "",
    val remoteUid: String = "",
    val name: String,
    val avatar: AvatarStyle,
    val mediaType: CallMediaType,
    val phase: CallPhase = CallPhase.OUTGOING_RINGING,
    val isIncoming: Boolean = false,
    val connectedAtMs: Long = 0L,
    val muted: Boolean = false,
    val speakerOn: Boolean = false,
    val cameraEnabled: Boolean = true
)

@Immutable
data class LightboxMedia(
    val title: String,
    val subtitle: String,
    val art: ArtKind = ArtKind.STUDIO,
    val imageBytes: ByteArray? = null
) {
    override fun equals(other: Any?): Boolean = other is LightboxMedia && title == other.title && subtitle == other.subtitle && (imageBytes === other.imageBytes || (imageBytes != null && other.imageBytes != null && imageBytes.contentEquals(other.imageBytes)))
    override fun hashCode(): Int = 31 * title.hashCode() + subtitle.hashCode()
}
