package com.novachat.data

import androidx.compose.runtime.Immutable
import com.novachat.model.ArtKind
import com.novachat.model.CallMediaType
import com.novachat.model.ReplyReference
import com.novachat.model.UserPresence
import kotlinx.coroutines.flow.Flow

@Immutable
data class AuthSession(
    val uid: String,
    val email: String,
    val isEmailVerified: Boolean
)

@Immutable
data class UserProfile(
    val uid: String,
    val displayName: String,
    val handle: String,
    val email: String = "",
    val bio: String,
    val presence: UserPresence,
    val avatarStartHex: Long,
    val avatarEndHex: Long,
    val avatarPhotoBytes: ByteArray? = null,
    val blockedUids: Set<String> = emptySet(),
    val hideOnlineStatus: Boolean = false,
    val hideReadReceipts: Boolean = false,
    val avatarVisibility: com.novachat.model.AvatarVisibility = com.novachat.model.AvatarVisibility.EVERYONE,
    val createdAt: Long,
    val lastSeenAt: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is UserProfile) return false
        return uid == other.uid &&
            displayName == other.displayName &&
            handle == other.handle &&
            email == other.email &&
            bio == other.bio &&
            presence == other.presence &&
            avatarStartHex == other.avatarStartHex &&
            avatarEndHex == other.avatarEndHex &&
            blockedUids == other.blockedUids &&
            hideOnlineStatus == other.hideOnlineStatus &&
            hideReadReceipts == other.hideReadReceipts &&
            avatarVisibility == other.avatarVisibility &&
            createdAt == other.createdAt &&
            lastSeenAt == other.lastSeenAt &&
            (avatarPhotoBytes === other.avatarPhotoBytes || (avatarPhotoBytes != null && other.avatarPhotoBytes != null && avatarPhotoBytes.contentEquals(other.avatarPhotoBytes)))
    }

    override fun hashCode(): Int {
        var result = uid.hashCode()
        result = 31 * result + displayName.hashCode()
        result = 31 * result + handle.hashCode()
        result = 31 * result + bio.hashCode()
        result = 31 * result + presence.hashCode()
        result = 31 * result + blockedUids.hashCode()
        result = 31 * result + hideOnlineStatus.hashCode()
        result = 31 * result + hideReadReceipts.hashCode()
        result = 31 * result + avatarVisibility.hashCode()
        result = 31 * result + (avatarPhotoBytes?.size ?: 0)
        return result
    }
}

@Immutable
data class ConversationRecord(
    val id: String,
    val type: String, // DIRECT | GROUP
    val title: String,
    val description: String,
    val participantIds: List<String>,
    val adminIds: List<String>,
    val participantNames: Map<String, String>,
    val participantHandles: Map<String, String>,
    val avatarPhotoBytes: ByteArray? = null,
    val lastMessageText: String,
    val lastMessageSenderId: String,
    val lastMessageAt: Long,
    val readBy: Map<String, Long> = emptyMap(),
    val typingBy: Map<String, Long> = emptyMap(),
    val pinnedMessageId: String? = null,
    val pinnedMessageText: String? = null,
    val pinnedMessageSender: String? = null,
    val disappearingSeconds: Long = 0L,
    val createdAt: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ConversationRecord) return false
        return id == other.id &&
            type == other.type &&
            title == other.title &&
            description == other.description &&
            participantIds == other.participantIds &&
            adminIds == other.adminIds &&
            participantNames == other.participantNames &&
            participantHandles == other.participantHandles &&
            lastMessageText == other.lastMessageText &&
            lastMessageSenderId == other.lastMessageSenderId &&
            lastMessageAt == other.lastMessageAt &&
            readBy == other.readBy &&
            typingBy == other.typingBy &&
            pinnedMessageId == other.pinnedMessageId &&
            pinnedMessageText == other.pinnedMessageText &&
            pinnedMessageSender == other.pinnedMessageSender &&
            disappearingSeconds == other.disappearingSeconds &&
            createdAt == other.createdAt &&
            (avatarPhotoBytes === other.avatarPhotoBytes || (avatarPhotoBytes != null && other.avatarPhotoBytes != null && avatarPhotoBytes.contentEquals(other.avatarPhotoBytes)))
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + title.hashCode()
        result = 31 * result + participantIds.hashCode()
        result = 31 * result + lastMessageAt.hashCode()
        result = 31 * result + disappearingSeconds.hashCode()
        result = 31 * result + (avatarPhotoBytes?.size ?: 0)
        return result
    }
}

@Immutable
data class AttachmentPayload(
    val messageType: com.novachat.model.MessageType,
    val caption: String = "",
    val mediaBytes: ByteArray? = null,
    val mediaThumbBytes: ByteArray? = null,
    val mediaMime: String? = null,
    val mediaFileName: String? = null,
    val mediaSizeBytes: Long = 0L,
    val mediaDurationMs: Long = 0L,
    val contactUid: String? = null,
    val contactName: String? = null,
    val contactHandle: String? = null,
    val contactPhone: String? = null
)

@Immutable
data class MessageRecord(
    val id: String,
    val senderId: String,
    val senderName: String,
    val text: String,
    val messageType: com.novachat.model.MessageType = com.novachat.model.MessageType.TEXT,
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
    val replyToId: String? = null,
    val replyToSender: String? = null,
    val replyToPreview: String? = null,
    val reactions: Map<String, String> = emptyMap(),
    val pollOptions: List<String> = emptyList(),
    val pollAllowMultiple: Boolean = false,
    val pollVotes: Map<String, List<Int>> = emptyMap(),
    val editedAt: Long = 0L,
    val expiresAt: Long = 0L,
    val createdAt: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is MessageRecord) return false
        return id == other.id &&
            senderId == other.senderId &&
            senderName == other.senderName &&
            text == other.text &&
            messageType == other.messageType &&
            mediaChunkCount == other.mediaChunkCount &&
            mediaMime == other.mediaMime &&
            mediaFileName == other.mediaFileName &&
            mediaSizeBytes == other.mediaSizeBytes &&
            mediaDurationMs == other.mediaDurationMs &&
            contactUid == other.contactUid &&
            contactName == other.contactName &&
            contactHandle == other.contactHandle &&
            contactPhone == other.contactPhone &&
            replyToId == other.replyToId &&
            reactions == other.reactions &&
            pollOptions == other.pollOptions &&
            pollAllowMultiple == other.pollAllowMultiple &&
            pollVotes == other.pollVotes &&
            editedAt == other.editedAt &&
            expiresAt == other.expiresAt &&
            createdAt == other.createdAt &&
            (mediaBytes === other.mediaBytes || (mediaBytes != null && other.mediaBytes != null && mediaBytes.contentEquals(other.mediaBytes))) &&
            (mediaThumbBytes === other.mediaThumbBytes || (mediaThumbBytes != null && other.mediaThumbBytes != null && mediaThumbBytes.contentEquals(other.mediaThumbBytes)))
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + text.hashCode()
        result = 31 * result + messageType.hashCode()
        result = 31 * result + reactions.hashCode()
        result = 31 * result + pollOptions.hashCode()
        result = 31 * result + pollVotes.hashCode()
        result = 31 * result + editedAt.hashCode()
        result = 31 * result + expiresAt.hashCode()
        result = 31 * result + createdAt.hashCode()
        return result
    }
}

@Immutable
data class StatusRecord(
    val id: String,
    val authorUid: String,
    val authorName: String,
    val authorHandle: String,
    val caption: String,
    val artKind: ArtKind,
    val mediaType: com.novachat.model.StatusMediaType = com.novachat.model.StatusMediaType.TEXT,
    val mediaBytes: ByteArray? = null,
    val mediaThumbBytes: ByteArray? = null,
    val mediaChunkCount: Int = 0,
    val mediaMime: String? = null,
    val mediaDurationMs: Long = 0L,
    val fontStyle: com.novachat.model.StatusFontStyle = com.novachat.model.StatusFontStyle.MODERNA,
    val textAlign: com.novachat.model.StatusTextAlign = com.novachat.model.StatusTextAlign.CENTER,
    val textSize: com.novachat.model.StatusTextSize = com.novachat.model.StatusTextSize.MEDIUM,
    val textHighlight: com.novachat.model.StatusTextHighlight = com.novachat.model.StatusTextHighlight.NONE,
    val viewers: Map<String, Long> = emptyMap(),
    val viewerNames: Map<String, String> = emptyMap(),
    val createdAt: Long,
    val expiresAt: Long
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is StatusRecord) return false
        return id == other.id &&
            authorUid == other.authorUid &&
            caption == other.caption &&
            artKind == other.artKind &&
            mediaType == other.mediaType &&
            mediaChunkCount == other.mediaChunkCount &&
            mediaMime == other.mediaMime &&
            mediaDurationMs == other.mediaDurationMs &&
            fontStyle == other.fontStyle &&
            textAlign == other.textAlign &&
            textSize == other.textSize &&
            textHighlight == other.textHighlight &&
            viewers == other.viewers &&
            viewerNames == other.viewerNames &&
            createdAt == other.createdAt &&
            expiresAt == other.expiresAt &&
            (mediaBytes === other.mediaBytes || (mediaBytes != null && other.mediaBytes != null && mediaBytes.contentEquals(other.mediaBytes))) &&
            (mediaThumbBytes === other.mediaThumbBytes || (mediaThumbBytes != null && other.mediaThumbBytes != null && mediaThumbBytes.contentEquals(other.mediaThumbBytes)))
    }

    override fun hashCode(): Int {
        var result = id.hashCode()
        result = 31 * result + caption.hashCode()
        result = 31 * result + mediaType.hashCode()
        result = 31 * result + viewers.hashCode()
        result = 31 * result + createdAt.hashCode()
        return result
    }
}

@Immutable
data class CallHistoryRecord(
    val id: String,
    val callerUid: String,
    val callerName: String,
    val calleeUid: String,
    val calleeName: String,
    val participantIds: List<String>,
    val mediaType: CallMediaType,
    val status: String, // RINGING | ACCEPTED | DECLINED | ENDED | MISSED
    val createdAt: Long
)

@Immutable
data class CallSignalRecord(
    val id: String,
    val callId: String,
    val senderId: String,
    val signalType: String, // OFFER | ANSWER | ICE
    val sdp: String? = null,
    val iceMid: String? = null,
    val iceIndex: Int? = null,
    val iceCandidate: String? = null
)

interface NovaRepository {
    fun currentSession(): AuthSession?
    suspend fun signIn(email: String, password: String): Result<UserProfile>
    suspend fun signUp(displayName: String, handle: String, email: String, password: String): Result<UserProfile>
    suspend fun sendPasswordReset(email: String): Result<Unit>
    suspend fun resendEmailVerification(): Result<Unit>
    suspend fun reloadEmailVerified(): Result<Boolean>
    fun signOut()
    suspend fun deleteAccount(password: String): Result<Unit>

    fun observeCurrentUser(uid: String): Flow<UserProfile?>
    fun observeAllUsers(): Flow<List<UserProfile>>
    suspend fun fetchUsersByIds(uids: Set<String>): List<UserProfile>
    suspend fun findUserByHandle(handle: String): Result<UserProfile?>
    suspend fun updatePresence(uid: String, presence: UserPresence): Result<Unit>
    suspend fun updateProfile(
        uid: String,
        displayName: String,
        bio: String,
        avatarPhotoBytes: ByteArray? = null,
        removeAvatar: Boolean = false
    ): Result<Unit>
    suspend fun updateBlockedUsers(uid: String, blockedUids: Set<String>): Result<Unit>
    suspend fun updatePrivacySettings(
        uid: String,
        hideOnlineStatus: Boolean,
        hideReadReceipts: Boolean,
        avatarVisibility: com.novachat.model.AvatarVisibility
    ): Result<Unit>

    fun observeConversations(uid: String): Flow<List<ConversationRecord>>
    suspend fun getOrCreateDirectConversation(me: UserProfile, other: UserProfile): Result<String>
    suspend fun createGroupConversation(
        me: UserProfile,
        title: String,
        description: String,
        members: List<UserProfile>
    ): Result<String>
    suspend fun updateGroupInfo(
        groupId: String,
        title: String,
        description: String,
        avatarPhotoBytes: ByteArray? = null,
        removeAvatar: Boolean = false
    ): Result<Unit>
    suspend fun addGroupMembers(
        groupId: String,
        actorName: String,
        newMembers: List<UserProfile>
    ): Result<Unit>
    suspend fun removeGroupMember(
        groupId: String,
        targetUid: String,
        targetName: String
    ): Result<Unit>
    suspend fun setGroupMemberAdmin(
        groupId: String,
        targetUid: String,
        makeAdmin: Boolean
    ): Result<Unit>
    suspend fun leaveGroup(
        groupId: String,
        me: UserProfile
    ): Result<Unit>
    suspend fun joinGroupByCode(
        me: UserProfile,
        rawCodeOrLink: String
    ): Result<String>
    suspend fun markConversationReadRemote(conversationId: String, uid: String, timestampMs: Long): Result<Unit>
    suspend fun setTypingStatus(conversationId: String, uid: String, typing: Boolean): Result<Unit>
    suspend fun pinMessage(
        conversationId: String,
        messageId: String?,
        previewText: String?,
        senderName: String?
    ): Result<Unit>
    suspend fun setDisappearingTimer(
        conversationId: String,
        actorUid: String,
        actorName: String,
        seconds: Long
    ): Result<Unit>

    fun observeMessages(conversationId: String): Flow<List<MessageRecord>>
    suspend fun fetchMessagesForBackup(conversationId: String): List<MessageRecord>
    suspend fun sendMessage(
        conversationId: String,
        me: UserProfile,
        text: String,
        replyTo: ReplyReference?,
        expiresAt: Long = 0L
    ): Result<Unit>
    suspend fun sendAttachmentMessage(
        conversationId: String,
        me: UserProfile,
        payload: AttachmentPayload,
        replyTo: ReplyReference?,
        expiresAt: Long = 0L
    ): Result<Unit>
    suspend fun sendPollMessage(
        conversationId: String,
        me: UserProfile,
        question: String,
        options: List<String>,
        allowMultiple: Boolean,
        expiresAt: Long = 0L
    ): Result<Unit>
    suspend fun votePoll(
        conversationId: String,
        messageId: String,
        uid: String,
        optionIndex: Int,
        allowMultiple: Boolean
    ): Result<Unit>
    suspend fun downloadMessageMedia(
        conversationId: String,
        messageId: String,
        chunkCount: Int
    ): Result<ByteArray>
    suspend fun toggleReaction(
        conversationId: String,
        messageId: String,
        uid: String,
        emoji: String
    ): Result<Unit>
    suspend fun editMessage(
        conversationId: String,
        messageId: String,
        newText: String,
        updateConversationPreview: Boolean = false
    ): Result<Unit>
    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit>

    fun observeStatuses(): Flow<List<StatusRecord>>
    suspend fun publishStatus(
        me: UserProfile,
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
    ): Result<StatusRecord>
    suspend fun downloadStatusMedia(statusId: String, chunkCount: Int): Result<ByteArray>
    suspend fun markStatusViewed(statusId: String, viewerUid: String, viewerName: String): Result<Unit>
    suspend fun deleteStatus(statusId: String): Result<Unit>

    fun observeCalls(uid: String): Flow<List<CallHistoryRecord>>
    suspend fun createCall(
        me: UserProfile,
        calleeUid: String,
        calleeName: String,
        mediaType: CallMediaType
    ): Result<String>
    suspend fun updateCallStatus(callId: String, status: String): Result<Unit>
    suspend fun endCall(callId: String): Result<Unit>
    fun observeCallSignals(conversationId: String, callId: String): Flow<List<CallSignalRecord>>
    suspend fun sendCallSignal(
        conversationId: String,
        me: UserProfile,
        callId: String,
        signalType: String,
        sdp: String? = null,
        iceMid: String? = null,
        iceIndex: Int? = null,
        iceCandidate: String? = null
    ): Result<Unit>
    suspend fun cleanupCallSignals(conversationId: String, callId: String, myUid: String)
}
