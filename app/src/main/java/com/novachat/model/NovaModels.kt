package com.novachat.model

import androidx.compose.runtime.Immutable

enum class NovaThemeMode(val label: String, val subtitle: String) {
    LIGHTS_OUT("Lights Out", "Lights Out (Preto Puro X)"),
    INK_DARK("Ink Dark", "Ink Obsidian (Grafite)"),
    WARM_CERAMIC("Ceramic", "Warm Ceramic (Claro)")
}

enum class UserPresence(val label: String) {
    ONLINE("Online"),
    FOCUSED("Focado"),
    INVISIBLE("Invisível");

    fun next(): UserPresence = when (this) {
        ONLINE -> FOCUSED
        FOCUSED -> INVISIBLE
        INVISIBLE -> ONLINE
    }
}

enum class ChatCategory(val label: String) {
    DIRECT("Direta"),
    GROUP("Grupos"),
    CHANNEL("Canais")
}

enum class MessageType {
    TEXT,
    AUDIO,
    PHOTO
}

enum class ArtKind {
    SUNSET,
    MOUNTAIN,
    CITY,
    LAKE,
    STUDIO,
    NIGHT
}

@Immutable
data class AvatarStyle(
    val initials: String,
    val startColorHex: Long,
    val endColorHex: Long
)

@Immutable
data class ReplyReference(
    val messageId: String,
    val senderName: String,
    val preview: String
)

@Immutable
data class ChatMessage(
    val id: String,
    val fromMe: Boolean,
    val senderName: String? = null,
    val text: String = "",
    val time: String,
    val isRead: Boolean = false,
    val type: MessageType = MessageType.TEXT,
    val audioDuration: String? = null,
    val photoArt: ArtKind? = null,
    val reaction: String? = null,
    val replyTo: ReplyReference? = null
)

@Immutable
data class ChatThread(
    val id: String,
    val name: String,
    val avatar: AvatarStyle,
    val online: Boolean,
    val category: ChatCategory,
    val membersLabel: String? = null,
    val time: String,
    val unreadCount: Int,
    val typing: Boolean = false,
    val preview: String,
    val lastFromMeRead: Boolean = false,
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
    val favorite: Boolean,
    val role: String
)

@Immutable
data class StoryItem(
    val id: String,
    val authorName: String,
    val avatar: AvatarStyle,
    val timeLabel: String,
    val caption: String,
    val art: ArtKind,
    val seen: Boolean
)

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
    val members: List<GroupMember>
)

@Immutable
data class MediaPhoto(
    val id: String,
    val periodGroup: String,
    val title: String,
    val dateLabel: String,
    val art: ArtKind
)

@Immutable
data class MediaVideo(
    val id: String,
    val title: String,
    val durationLabel: String,
    val dateLabel: String,
    val art: ArtKind
)

@Immutable
data class MediaDocument(
    val id: String,
    val extension: String,
    val name: String,
    val sizeLabel: String,
    val dateLabel: String
)

@Immutable
data class SharedLink(
    val id: String,
    val title: String,
    val domain: String,
    val chatName: String,
    val dateLabel: String
)

@Immutable
data class ActiveCallOverlay(
    val name: String,
    val avatar: AvatarStyle,
    val mediaType: CallMediaType,
    val muted: Boolean = false,
    val speakerOn: Boolean = false
)

@Immutable
data class LightboxMedia(
    val title: String,
    val subtitle: String,
    val art: ArtKind
)
