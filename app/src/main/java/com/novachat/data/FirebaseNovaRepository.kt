package com.novachat.data

import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.EmailAuthProvider
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.firestore.Blob
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.novachat.media.NovaMediaHelper
import com.novachat.model.ArtKind
import com.novachat.model.CallMediaType
import com.novachat.model.MessageType
import com.novachat.model.ReplyReference
import com.novachat.model.UserPresence
import com.novachat.security.AuthValidator
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await

class FirebaseNovaRepository(
    private val auth: FirebaseAuth = FirebaseAuth.getInstance(),
    private val db: FirebaseFirestore = FirebaseFirestore.getInstance()
) : NovaRepository {

    init {
        runCatching {
            db.firestoreSettings = firestoreSettings {
                setLocalCacheSettings(persistentCacheSettings {})
            }
        }
    }

    override fun currentSession(): AuthSession? {
        val user = auth.currentUser ?: return null
        return AuthSession(
            uid = user.uid,
            email = user.email.orEmpty(),
            isEmailVerified = user.isEmailVerified
        )
    }

    override suspend fun signIn(email: String, password: String): Result<UserProfile> = runCatching {
        val normalized = AuthValidator.normalizeEmail(email)
        val result = auth.signInWithEmailAndPassword(normalized, password).await()
        val firebaseUser = result.user ?: error("Falha ao autenticar usuário.")
        val now = System.currentTimeMillis()
        val userRef = db.collection("users").document(firebaseUser.uid)
        val doc = userRef.get().await()
        if (doc.exists()) {
            runCatching {
                userRef.update(
                    mapOf(
                        "presence" to UserPresence.ONLINE.name,
                        "lastSeenAt" to now,
                        "email" to FieldValue.delete()
                    )
                ).await()
            }.onFailure {
                runCatching {
                    userRef.update(mapOf("presence" to UserPresence.ONLINE.name, "lastSeenAt" to now)).await()
                }
            }
            doc.toUserProfile() ?: error("Perfil corrompido.")
        } else {
            // Fallback profile creation if Auth account existed without Firestore profile
            val fallbackName = firebaseUser.displayName?.takeIf { it.length >= 2 } ?: normalized.substringBefore("@").take(24)
            val fallbackHandle = AuthValidator.sanitizeHandle(normalized.substringBefore("@") + "_" + firebaseUser.uid.take(4))
            val avatar = AuthValidator.avatarFor(fallbackName, firebaseUser.uid)
            val profile = UserProfile(
                uid = firebaseUser.uid,
                displayName = fallbackName,
                handle = fallbackHandle,
                email = normalized,
                bio = "Disponível no NovaChat",
                presence = UserPresence.ONLINE,
                avatarStartHex = avatar.startColorHex,
                avatarEndHex = avatar.endColorHex,
                createdAt = now,
                lastSeenAt = now
            )
            reserveHandleAndCreateProfile(profile)
            profile
        }
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun signUp(
        displayName: String,
        handle: String,
        email: String,
        password: String
    ): Result<UserProfile> = runCatching {
        val cleanName = displayName.trim()
        val cleanHandle = AuthValidator.sanitizeHandle(handle)
        val cleanEmail = AuthValidator.normalizeEmail(email)

        val authResult = auth.createUserWithEmailAndPassword(cleanEmail, password).await()
        val firebaseUser = authResult.user ?: error("Falha ao criar credencial.")

        val now = System.currentTimeMillis()
        val avatar = AuthValidator.avatarFor(cleanName, firebaseUser.uid)
        val profile = UserProfile(
            uid = firebaseUser.uid,
            displayName = cleanName,
            handle = cleanHandle,
            email = cleanEmail,
            bio = "Conectado no NovaChat",
            presence = UserPresence.ONLINE,
            avatarStartHex = avatar.startColorHex,
            avatarEndHex = avatar.endColorHex,
            createdAt = now,
            lastSeenAt = now
        )

        try {
            reserveHandleAndCreateProfile(profile)
            runCatching {
                firebaseUser.updateProfile(
                    UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
                ).await()
            }
            runCatching { firebaseUser.sendEmailVerification().await() }
            profile
        } catch (ex: Exception) {
            // Roll back Auth user so failed handle reservation leaves zero orphaned accounts
            runCatching { firebaseUser.delete().await() }
            throw ex
        }
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    private suspend fun reserveHandleAndCreateProfile(profile: UserProfile) {
        val handleRef = db.collection("usernames").document(profile.handle)
        val userRef = db.collection("users").document(profile.uid)

        db.runTransaction { tx ->
            val existingHandle = tx.get(handleRef)
            if (existingHandle.exists()) {
                throw IllegalStateException("HANDLE_TAKEN")
            }
            tx.set(
                handleRef,
                mapOf(
                    "uid" to profile.uid,
                    "createdAt" to profile.createdAt
                )
            )
            tx.set(
                userRef,
                mapOf(
                    "uid" to profile.uid,
                    "displayName" to profile.displayName,
                    "handle" to profile.handle,
                    "bio" to profile.bio,
                    "presence" to profile.presence.name,
                    "avatarStartHex" to profile.avatarStartHex,
                    "avatarEndHex" to profile.avatarEndHex,
                    "createdAt" to profile.createdAt,
                    "lastSeenAt" to profile.lastSeenAt
                )
            )
        }.await()
    }

    override suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        auth.sendPasswordResetEmail(AuthValidator.normalizeEmail(email)).await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun resendEmailVerification(): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Sessão não encontrada.")
        user.sendEmailVerification().await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun reloadEmailVerified(): Result<Boolean> = runCatching {
        val user = auth.currentUser ?: return@runCatching false
        user.reload().await()
        user.isEmailVerified
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override fun signOut() {
        val uid = auth.currentUser?.uid
        if (uid != null) {
            db.collection("users").document(uid).update(
                mapOf(
                    "presence" to UserPresence.OFFLINE.name,
                    "lastSeenAt" to System.currentTimeMillis()
                )
            )
        }
        auth.signOut()
    }

    override suspend fun deleteAccount(password: String): Result<Unit> = runCatching {
        val user = auth.currentUser ?: error("Sessão não encontrada.")
        val email = user.email ?: error("Conta sem e-mail vinculado.")
        if (password.isBlank()) error("Informe sua senha atual para confirmar a exclusão.")

        // Mandatory reauthentication so an abandoned session cannot delete the account
        val cred = EmailAuthProvider.getCredential(email, password)
        user.reauthenticate(cred).await()

        val uid = user.uid
        val userRef = db.collection("users").document(uid)
        val userSnap = runCatching { userRef.get().await() }.getOrNull()
        val handle = userSnap?.getString("handle").orEmpty()

        // Delete user's own status stories
        runCatching {
            val myStatuses = db.collection("statuses").whereEqualTo("authorUid", uid).get().await()
            myStatuses.documents.forEach { doc -> runCatching { doc.reference.delete().await() } }
        }

        // Release exclusive @handle and delete user profile document
        if (handle.isNotBlank()) {
            runCatching { db.collection("usernames").document(handle).delete().await() }
        }
        runCatching { userRef.delete().await() }

        // Delete credential from authentication service
        user.delete().await()
        auth.signOut()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override fun observeCurrentUser(uid: String): Flow<UserProfile?> = callbackFlow {
        val reg = db.collection("users").document(uid).addSnapshotListener { snap, _ ->
            trySend(snap?.toUserProfile())
        }
        awaitClose { reg.remove() }
    }

    override fun observeAllUsers(): Flow<List<UserProfile>> = flowOf(emptyList())

    override suspend fun fetchUsersByIds(uids: Set<String>): List<UserProfile> {
        val clean = uids.filter { it.isNotBlank() }.distinct().take(100)
        if (clean.isEmpty()) return emptyList()
        val results = mutableListOf<UserProfile>()
        for (targetUid in clean) {
            runCatching {
                db.collection("users").document(targetUid).get().await().toUserProfile()
            }.getOrNull()?.let { results.add(it) }
        }
        return results.sortedBy { it.displayName.lowercase() }
    }

    override suspend fun findUserByHandle(handle: String): Result<UserProfile?> = runCatching {
        val clean = AuthValidator.sanitizeHandle(handle)
        if (clean.length < 3) return@runCatching null
        val handleSnap = db.collection("usernames").document(clean).get().await()
        val uid = handleSnap.getString("uid") ?: return@runCatching null
        db.collection("users").document(uid).get().await().toUserProfile()
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun updatePresence(uid: String, presence: UserPresence): Result<Unit> = runCatching {
        val ref = db.collection("users").document(uid)
        val now = System.currentTimeMillis()
        try {
            ref.update(
                mapOf(
                    "presence" to presence.name,
                    "lastSeenAt" to now,
                    "email" to FieldValue.delete()
                )
            ).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                ref.update(mapOf("presence" to presence.name, "lastSeenAt" to now)).await()
            } else {
                throw e
            }
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun updateProfile(
        uid: String,
        displayName: String,
        bio: String,
        avatarPhotoBytes: ByteArray?,
        removeAvatar: Boolean
    ): Result<Unit> = runCatching {
        val ref = db.collection("users").document(uid)
        val cleanName = displayName.trim()
        val cleanBio = bio.trim()
        val now = System.currentTimeMillis()

        val baseUpdates = mutableMapOf<String, Any>(
            "displayName" to cleanName,
            "bio" to cleanBio,
            "lastSeenAt" to now
        )
        val avatarUpdates = LinkedHashMap(baseUpdates)
        when {
            removeAvatar -> avatarUpdates["avatarPhoto"] = FieldValue.delete()
            avatarPhotoBytes != null && avatarPhotoBytes.isNotEmpty() -> {
                avatarUpdates["avatarPhoto"] = Blob.fromBytes(avatarPhotoBytes)
            }
        }
        val fullUpdates = LinkedHashMap(avatarUpdates).apply {
            put("email", FieldValue.delete())
        }

        try {
            ref.update(fullUpdates).await()
        } catch (e1: FirebaseFirestoreException) {
            if (e1.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e1
            try {
                ref.update(avatarUpdates).await()
            } catch (e2: FirebaseFirestoreException) {
                if (e2.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e2
                // Fallback for accounts whose remote rules do not yet allow avatarPhoto field
                ref.update(baseUpdates).await()
            }
        }
        runCatching {
            auth.currentUser?.updateProfile(
                UserProfileChangeRequest.Builder().setDisplayName(cleanName).build()
            )?.await()
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun updateBlockedUsers(uid: String, blockedUids: Set<String>): Result<Unit> = runCatching {
        val ref = db.collection("users").document(uid)
        try {
            ref.update("blockedUids", blockedUids.toList().take(200)).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun updatePrivacySettings(
        uid: String,
        hideOnlineStatus: Boolean,
        hideReadReceipts: Boolean,
        avatarVisibility: com.novachat.model.AvatarVisibility
    ): Result<Unit> = runCatching {
        val ref = db.collection("users").document(uid)
        try {
            ref.update(
                mapOf(
                    "hideOnlineStatus" to hideOnlineStatus,
                    "hideReadReceipts" to hideReadReceipts,
                    "avatarVisibility" to avatarVisibility.name
                )
            ).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override fun observeConversations(uid: String): Flow<List<ConversationRecord>> = callbackFlow {
        val reg = db.collection("conversations")
            .whereArrayContains("participantIds", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { it.toConversationRecord() }
                    ?.sortedByDescending { it.lastMessageAt }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    override suspend fun getOrCreateDirectConversation(
        me: UserProfile,
        other: UserProfile
    ): Result<String> = runCatching {
        val convId = AuthValidator.directConversationId(me.uid, other.uid)
        val ref = db.collection("conversations").document(convId)
        val existing = ref.get().await()
        if (!existing.exists()) {
            val now = System.currentTimeMillis()
            val payload = mapOf(
                "id" to convId,
                "type" to "DIRECT",
                "title" to "",
                "description" to "",
                "participantIds" to listOf(me.uid, other.uid).sorted(),
                "adminIds" to emptyList<String>(),
                "participantNames" to mapOf(me.uid to me.displayName, other.uid to other.displayName),
                "participantHandles" to mapOf(me.uid to me.handle, other.uid to other.handle),
                "lastMessageText" to "Conversa iniciada",
                "lastMessageSenderId" to me.uid,
                "lastMessageAt" to now,
                "createdAt" to now
            )
            ref.set(payload).await()
        }
        convId
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun createGroupConversation(
        me: UserProfile,
        title: String,
        description: String,
        members: List<UserProfile>
    ): Result<String> = runCatching {
        val allMembers = (listOf(me) + members).distinctBy { it.uid }
        if (allMembers.size < 2) error("Selecione pelo menos 1 contato para criar o grupo.")
        val convId = "grp_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val now = System.currentTimeMillis()
        val payload = mapOf(
            "id" to convId,
            "type" to "GROUP",
            "title" to title.trim(),
            "description" to description.trim(),
            "participantIds" to allMembers.map { it.uid },
            "adminIds" to listOf(me.uid),
            "participantNames" to allMembers.associate { it.uid to it.displayName },
            "participantHandles" to allMembers.associate { it.uid to it.handle },
            "lastMessageText" to "${me.displayName} criou o grupo",
            "lastMessageSenderId" to me.uid,
            "lastMessageAt" to now,
            "createdAt" to now
        )
        db.collection("conversations").document(convId).set(payload).await()
        convId
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun updateGroupInfo(
        groupId: String,
        title: String,
        description: String,
        avatarPhotoBytes: ByteArray?,
        removeAvatar: Boolean
    ): Result<Unit> = runCatching {
        val cleanTitle = title.trim()
        val cleanDesc = description.trim().take(220)
        val updates = mutableMapOf<String, Any>(
            "title" to cleanTitle,
            "description" to cleanDesc
        )
        when {
            removeAvatar -> updates["avatarPhoto"] = FieldValue.delete()
            avatarPhotoBytes != null && avatarPhotoBytes.isNotEmpty() -> {
                updates["avatarPhoto"] = Blob.fromBytes(avatarPhotoBytes)
            }
        }
        db.collection("conversations").document(groupId).update(updates).await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun addGroupMembers(
        groupId: String,
        actorName: String,
        newMembers: List<UserProfile>
    ): Result<Unit> = runCatching {
        if (newMembers.isEmpty()) return@runCatching
        val ref = db.collection("conversations").document(groupId)
        val now = System.currentTimeMillis()
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            @Suppress("UNCHECKED_CAST")
            val currentIds = (snap.get("participantIds") as? List<String>)?.toMutableList() ?: mutableListOf()
            @Suppress("UNCHECKED_CAST")
            val currentNames = (snap.get("participantNames") as? Map<String, String>)?.toMutableMap() ?: mutableMapOf()
            @Suppress("UNCHECKED_CAST")
            val currentHandles = (snap.get("participantHandles") as? Map<String, String>)?.toMutableMap() ?: mutableMapOf()
            val addedNames = mutableListOf<String>()
            newMembers.forEach { member ->
                if (member.uid !in currentIds) {
                    currentIds.add(member.uid)
                    addedNames.add(member.displayName)
                }
                currentNames[member.uid] = member.displayName
                currentHandles[member.uid] = member.handle
            }
            if (addedNames.isEmpty()) return@runTransaction
            val summary = if (addedNames.size == 1) {
                "$actorName adicionou ${addedNames.first()}"
            } else {
                "$actorName adicionou ${addedNames.size} participantes"
            }
            tx.update(
                ref,
                mapOf(
                    "participantIds" to currentIds,
                    "participantNames" to currentNames,
                    "participantHandles" to currentHandles,
                    "lastMessageText" to summary.take(480),
                    "lastMessageAt" to now
                )
            )
        }.await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun removeGroupMember(
        groupId: String,
        targetUid: String,
        targetName: String
    ): Result<Unit> = runCatching {
        val ref = db.collection("conversations").document(groupId)
        val now = System.currentTimeMillis()
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            @Suppress("UNCHECKED_CAST")
            val currentIds = (snap.get("participantIds") as? List<String>)?.filterNot { it == targetUid } ?: emptyList()
            @Suppress("UNCHECKED_CAST")
            val currentAdmins = (snap.get("adminIds") as? List<String>)?.filterNot { it == targetUid } ?: emptyList()
            tx.update(
                ref,
                mapOf(
                    "participantIds" to currentIds,
                    "adminIds" to currentAdmins,
                    "lastMessageText" to "$targetName foi removido do grupo",
                    "lastMessageAt" to now
                )
            )
        }.await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun setGroupMemberAdmin(
        groupId: String,
        targetUid: String,
        makeAdmin: Boolean
    ): Result<Unit> = runCatching {
        val ref = db.collection("conversations").document(groupId)
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            @Suppress("UNCHECKED_CAST")
            val currentAdmins = (snap.get("adminIds") as? List<String>)?.toMutableList() ?: mutableListOf()
            if (makeAdmin) {
                if (targetUid !in currentAdmins) currentAdmins.add(targetUid)
            } else {
                if (currentAdmins.size > 1) currentAdmins.remove(targetUid)
            }
            tx.update(ref, "adminIds", currentAdmins)
        }.await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun leaveGroup(
        groupId: String,
        me: UserProfile
    ): Result<Unit> = runCatching {
        val ref = db.collection("conversations").document(groupId)
        val now = System.currentTimeMillis()
        db.runTransaction { tx ->
            val snap = tx.get(ref)
            @Suppress("UNCHECKED_CAST")
            val remainingIds = (snap.get("participantIds") as? List<String>)?.filterNot { it == me.uid } ?: emptyList()
            @Suppress("UNCHECKED_CAST")
            var remainingAdmins = (snap.get("adminIds") as? List<String>)?.filterNot { it == me.uid } ?: emptyList()
            // Never leave a non-empty group without an admin
            if (remainingAdmins.isEmpty() && remainingIds.isNotEmpty()) {
                remainingAdmins = listOf(remainingIds.first())
            }
            tx.update(
                ref,
                mapOf(
                    "participantIds" to remainingIds,
                    "adminIds" to remainingAdmins,
                    "lastMessageText" to "${me.displayName} saiu do grupo",
                    "lastMessageSenderId" to me.uid,
                    "lastMessageAt" to now
                )
            )
        }.await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun joinGroupByCode(
        me: UserProfile,
        rawCodeOrLink: String
    ): Result<String> = runCatching {
        val cleaned = rawCodeOrLink
            .trim()
            .substringAfterLast("/g/", missingDelimiterValue = rawCodeOrLink.trim())
            .substringAfterLast("/", missingDelimiterValue = rawCodeOrLink.trim())
            .trim()
        if (!cleaned.startsWith("grp_") || cleaned.length < 12) {
            error("Código ou link de grupo inválido. Cole o link completo copiado do grupo.")
        }
        val ref = db.collection("conversations").document(cleaned)
        val now = System.currentTimeMillis()
        val snap = ref.get().await()
        if (!snap.exists() || snap.getString("type") != "GROUP") {
            error("Grupo não encontrado. Verifique o link de convite.")
        }
        @Suppress("UNCHECKED_CAST")
        val existingIds = (snap.get("participantIds") as? List<String>) ?: emptyList()
        if (me.uid in existingIds) {
            return@runCatching cleaned
        }
        @Suppress("UNCHECKED_CAST")
        val names = (snap.get("participantNames") as? Map<String, String>)?.toMutableMap() ?: mutableMapOf()
        @Suppress("UNCHECKED_CAST")
        val handles = (snap.get("participantHandles") as? Map<String, String>)?.toMutableMap() ?: mutableMapOf()
        names[me.uid] = me.displayName
        handles[me.uid] = me.handle
        ref.update(
            mapOf(
                "participantIds" to (existingIds + me.uid),
                "participantNames" to names,
                "participantHandles" to handles,
                "lastMessageText" to "${me.displayName} entrou pelo convite",
                "lastMessageSenderId" to me.uid,
                "lastMessageAt" to now
            )
        ).await()
        cleaned
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun markConversationReadRemote(
        conversationId: String,
        uid: String,
        timestampMs: Long
    ): Result<Unit> = runCatching {
        if (conversationId.isBlank() || uid.isBlank()) return@runCatching
        try {
            db.collection("conversations")
                .document(conversationId)
                .update("readBy.$uid", timestampMs)
                .await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
        }
        Unit
    }

    override suspend fun setTypingStatus(
        conversationId: String,
        uid: String,
        typing: Boolean
    ): Result<Unit> = runCatching {
        if (conversationId.isBlank() || uid.isBlank()) return@runCatching
        val ts = if (typing) System.currentTimeMillis() else 0L
        try {
            db.collection("conversations")
                .document(conversationId)
                .update("typingBy.$uid", ts)
                .await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
        }
        Unit
    }

    override suspend fun pinMessage(
        conversationId: String,
        messageId: String?,
        previewText: String?,
        senderName: String?
    ): Result<Unit> = runCatching {
        if (conversationId.isBlank()) return@runCatching
        val updates: Map<String, Any> = if (messageId.isNullOrBlank()) {
            mapOf(
                "pinnedMessageId" to FieldValue.delete(),
                "pinnedMessageText" to FieldValue.delete(),
                "pinnedMessageSender" to FieldValue.delete()
            )
        } else {
            mapOf(
                "pinnedMessageId" to messageId,
                "pinnedMessageText" to previewText.orEmpty().trim().take(240),
                "pinnedMessageSender" to senderName.orEmpty().trim().take(60)
            )
        }
        try {
            db.collection("conversations").document(conversationId).update(updates).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun setDisappearingTimer(
        conversationId: String,
        actorUid: String,
        actorName: String,
        seconds: Long
    ): Result<Unit> = runCatching {
        if (conversationId.isBlank()) return@runCatching
        val timer = com.novachat.model.DisappearingTimer.fromSeconds(seconds)
        val preview = if (timer == com.novachat.model.DisappearingTimer.OFF) {
            "$actorName desativou as mensagens temporárias"
        } else {
            "⏱ $actorName ativou mensagens temporárias (${timer.label})"
        }
        val now = System.currentTimeMillis()
        try {
            db.collection("conversations").document(conversationId).update(
                mapOf(
                    "disappearingSeconds" to timer.seconds,
                    "lastMessageText" to preview.take(480),
                    "lastMessageSenderId" to actorUid,
                    "lastMessageAt" to now
                )
            ).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override fun observeMessages(conversationId: String): Flow<List<MessageRecord>> = callbackFlow {
        val reg = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .limitToLast(150)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { it.toMessageRecord() }.orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    override suspend fun fetchMessagesForBackup(conversationId: String): List<MessageRecord> {
        return runCatching {
            val snap = db.collection("conversations")
                .document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limitToLast(500)
                .get()
                .await()
            snap.documents.mapNotNull { it.toMessageRecord() }
        }.getOrDefault(emptyList())
    }

    override suspend fun sendMessage(
        conversationId: String,
        me: UserProfile,
        text: String,
        replyTo: ReplyReference?,
        expiresAt: Long
    ): Result<Unit> = runCatching {
        val cleanText = text.trim()
        val now = System.currentTimeMillis()
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document(msgId)

        val msgData = mutableMapOf<String, Any>(
            "id" to msgId,
            "senderId" to me.uid,
            "senderName" to me.displayName,
            "text" to cleanText,
            "reactions" to emptyMap<String, String>(),
            "createdAt" to now
        )
        if (expiresAt > 0L) {
            msgData["expiresAt"] = expiresAt
        }
        if (replyTo != null) {
            msgData["replyToId"] = replyTo.messageId
            msgData["replyToSender"] = replyTo.senderName
            msgData["replyToPreview"] = replyTo.preview.take(180)
        }

        val batch = db.batch()
        batch.set(msgRef, msgData)
        batch.update(
            convRef,
            mapOf(
                "lastMessageText" to cleanText.take(480),
                "lastMessageSenderId" to me.uid,
                "lastMessageAt" to now
            )
        )
        batch.commit().await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun sendAttachmentMessage(
        conversationId: String,
        me: UserProfile,
        payload: AttachmentPayload,
        replyTo: ReplyReference?,
        expiresAt: Long
    ): Result<Unit> = runCatching {
        val now = System.currentTimeMillis()
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val convRef = db.collection("conversations").document(conversationId)
        val msgsCol = convRef.collection("messages")
        val msgRef = msgsCol.document(msgId)

        val previewText = buildAttachmentPreviewText(payload)
        val msgText = payload.caption.trim().take(3900).ifBlank { previewText }

        val bytes = payload.mediaBytes
        var chunkCount = 0
        if (bytes != null && bytes.size > NovaMediaHelper.MAX_INLINE_BYTES) {
            if (bytes.size.toLong() > NovaMediaHelper.MAX_MEDIA_UPLOAD_BYTES) {
                error("O arquivo excede o limite atual de ${NovaMediaHelper.formatFileSize(NovaMediaHelper.MAX_MEDIA_UPLOAD_BYTES)}.")
            }
            val chunkSize = NovaMediaHelper.CHUNK_SIZE_BYTES
            var offset = 0
            var index = 0
            while (offset < bytes.size) {
                val end = minOf(offset + chunkSize, bytes.size)
                val slice = bytes.copyOfRange(offset, end)
                val chunkId = "chk_${msgId}_$index"
                val chunkData = mapOf(
                    "id" to chunkId,
                    "senderId" to me.uid,
                    "senderName" to me.displayName,
                    "text" to "chunk",
                    "messageType" to "CHUNK",
                    "parentMessageId" to msgId,
                    "chunkIndex" to index,
                    "chunkData" to Blob.fromBytes(slice),
                    "reactions" to emptyMap<String, String>(),
                    "createdAt" to 0L
                )
                msgsCol.document(chunkId).set(chunkData).await()
                offset = end
                index++
            }
            chunkCount = index
        }

        val msgData = mutableMapOf<String, Any>(
            "id" to msgId,
            "senderId" to me.uid,
            "senderName" to me.displayName,
            "text" to msgText,
            "messageType" to payload.messageType.name,
            "mediaChunkCount" to chunkCount,
            "mediaSizeBytes" to payload.mediaSizeBytes,
            "mediaDurationMs" to payload.mediaDurationMs,
            "reactions" to emptyMap<String, String>(),
            "createdAt" to now
        )
        if (expiresAt > 0L) {
            msgData["expiresAt"] = expiresAt
        }
        if (bytes != null && chunkCount == 0) {
            msgData["mediaData"] = Blob.fromBytes(bytes)
        }
        payload.mediaThumbBytes?.takeIf { it.isNotEmpty() }?.let {
            msgData["mediaThumb"] = Blob.fromBytes(it)
        }
        payload.mediaMime?.takeIf { it.isNotBlank() }?.let { msgData["mediaMime"] = it.take(120) }
        payload.mediaFileName?.takeIf { it.isNotBlank() }?.let { msgData["mediaFileName"] = it.take(100) }
        payload.contactUid?.takeIf { it.isNotBlank() }?.let { msgData["contactUid"] = it.take(64) }
        payload.contactName?.takeIf { it.isNotBlank() }?.let { msgData["contactName"] = it.take(60) }
        payload.contactHandle?.takeIf { it.isNotBlank() }?.let { msgData["contactHandle"] = it.take(32) }
        payload.contactPhone?.takeIf { it.isNotBlank() }?.let { msgData["contactPhone"] = it.take(32) }

        if (replyTo != null) {
            msgData["replyToId"] = replyTo.messageId
            msgData["replyToSender"] = replyTo.senderName
            msgData["replyToPreview"] = replyTo.preview.take(180)
        }

        val batch = db.batch()
        batch.set(msgRef, msgData)
        batch.update(
            convRef,
            mapOf(
                "lastMessageText" to previewText.take(480),
                "lastMessageSenderId" to me.uid,
                "lastMessageAt" to now
            )
        )
        batch.commit().await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun sendPollMessage(
        conversationId: String,
        me: UserProfile,
        question: String,
        options: List<String>,
        allowMultiple: Boolean,
        expiresAt: Long
    ): Result<Unit> = runCatching {
        val cleanQuestion = question.trim().take(280)
        val cleanOptions = options.map { it.trim().take(120) }.filter { it.isNotBlank() }.distinct().take(6)
        if (cleanQuestion.length < 2) error("Digite uma pergunta para a enquete.")
        if (cleanOptions.size < 2) error("Adicione pelo menos 2 opções para a enquete.")

        val now = System.currentTimeMillis()
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document(msgId)

        val msgData = mutableMapOf<String, Any>(
            "id" to msgId,
            "senderId" to me.uid,
            "senderName" to me.displayName,
            "text" to cleanQuestion,
            "messageType" to MessageType.POLL.name,
            "pollOptions" to cleanOptions,
            "pollAllowMultiple" to allowMultiple,
            "pollVotes" to emptyMap<String, List<Long>>(),
            "reactions" to emptyMap<String, String>(),
            "createdAt" to now
        )
        if (expiresAt > 0L) {
            msgData["expiresAt"] = expiresAt
        }

        val batch = db.batch()
        batch.set(msgRef, msgData)
        batch.update(
            convRef,
            mapOf(
                "lastMessageText" to "📊 Enquete: $cleanQuestion".take(480),
                "lastMessageSenderId" to me.uid,
                "lastMessageAt" to now
            )
        )
        batch.commit().await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun votePoll(
        conversationId: String,
        messageId: String,
        uid: String,
        optionIndex: Int,
        allowMultiple: Boolean
    ): Result<Unit> = runCatching {
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
        db.runTransaction { tx ->
            val snap = tx.get(msgRef)
            @Suppress("UNCHECKED_CAST")
            val votes = (snap.get("pollVotes") as? Map<String, List<*>>)?.toMutableMap() ?: mutableMapOf()
            val currentForUser = votes[uid]?.mapNotNull { (it as? Number)?.toInt() }?.toMutableList() ?: mutableListOf()
            val nextForUser: List<Long> = if (allowMultiple) {
                if (optionIndex in currentForUser) {
                    currentForUser.filterNot { it == optionIndex }.map { it.toLong() }
                } else {
                    (currentForUser + optionIndex).distinct().sorted().map { it.toLong() }
                }
            } else {
                if (optionIndex in currentForUser) emptyList() else listOf(optionIndex.toLong())
            }
            if (nextForUser.isEmpty()) {
                votes.remove(uid)
            } else {
                votes[uid] = nextForUser
            }
            tx.update(msgRef, "pollVotes", votes)
        }.await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun downloadMessageMedia(
        conversationId: String,
        messageId: String,
        chunkCount: Int
    ): Result<ByteArray> = runCatching {
        val msgsCol = db.collection("conversations").document(conversationId).collection("messages")
        if (chunkCount <= 0) {
            val snap = msgsCol.document(messageId).get().await()
            val blob = snap.getBlob("mediaData") ?: error("Mídia indisponível.")
            return@runCatching blob.toBytes()
        }
        val out = ByteArrayOutputStream()
        for (idx in 0 until chunkCount) {
            val snap = msgsCol.document("chk_${messageId}_$idx").get().await()
            val blob = snap.getBlob("chunkData") ?: error("Parte do arquivo não encontrada.")
            out.write(blob.toBytes())
        }
        out.toByteArray()
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    private fun buildAttachmentPreviewText(payload: AttachmentPayload): String = when (payload.messageType) {
        MessageType.IMAGE -> if (payload.caption.isNotBlank()) "📷 ${payload.caption.trim()}" else "📷 Foto"
        MessageType.VIDEO -> {
            val dur = if (payload.mediaDurationMs > 0L) " (${NovaMediaHelper.formatDuration(payload.mediaDurationMs)})" else ""
            if (payload.caption.isNotBlank()) "🎬 ${payload.caption.trim()}" else "🎬 Vídeo$dur"
        }
        MessageType.AUDIO -> "🎤 Áudio (${NovaMediaHelper.formatDuration(payload.mediaDurationMs)})"
        MessageType.DOCUMENT -> "📄 ${payload.mediaFileName ?: "Documento"}"
        MessageType.CONTACT -> "👤 Contato: ${payload.contactName ?: "Contato"}"
        MessageType.POLL -> "📊 Enquete: ${payload.caption.trim().ifBlank { "Enquete" }}"
        MessageType.TEXT -> payload.caption.trim().ifBlank { "Mensagem" }
    }

    override suspend fun toggleReaction(
        conversationId: String,
        messageId: String,
        uid: String,
        emoji: String
    ): Result<Unit> = runCatching {
        val msgRef = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)

        db.runTransaction { tx ->
            val snap = tx.get(msgRef)
            @Suppress("UNCHECKED_CAST")
            val currentReactions = (snap.get("reactions") as? Map<String, String>) ?: emptyMap()
            val updated = currentReactions.toMutableMap()
            if (updated[uid] == emoji) {
                updated.remove(uid)
            } else {
                updated[uid] = emoji
            }
            tx.update(msgRef, "reactions", updated)
        }.await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun editMessage(
        conversationId: String,
        messageId: String,
        newText: String,
        updateConversationPreview: Boolean
    ): Result<Unit> = runCatching {
        val clean = newText.trim()
        val now = System.currentTimeMillis()
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document(messageId)
        msgRef.update(
            mapOf(
                "text" to clean,
                "editedAt" to now
            )
        ).await()
        if (updateConversationPreview) {
            runCatching {
                convRef.update("lastMessageText", clean.take(480)).await()
            }
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> = runCatching {
        val msgsCol = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
        val msgRef = msgsCol.document(messageId)
        val snap = runCatching { msgRef.get().await() }.getOrNull()
        val chunkCount = snap?.getLong("mediaChunkCount")?.toInt() ?: 0
        msgRef.delete().await()
        for (idx in 0 until chunkCount) {
            runCatching { msgsCol.document("chk_${messageId}_$idx").delete().await() }
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override fun observeStatuses(): Flow<List<StatusRecord>> = callbackFlow {
        val reg = db.collection("statuses")
            .whereGreaterThan("createdAt", 0L)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(60)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val now = System.currentTimeMillis()
                val list = snap.documents
                    .mapNotNull { it.toStatusRecord() }
                    .filter { it.expiresAt <= 0L || it.expiresAt > now }
                    .sortedByDescending { it.createdAt }
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    override suspend fun publishStatus(
        me: UserProfile,
        caption: String,
        artKind: ArtKind,
        fontStyle: com.novachat.model.StatusFontStyle,
        textAlign: com.novachat.model.StatusTextAlign,
        textSize: com.novachat.model.StatusTextSize,
        textHighlight: com.novachat.model.StatusTextHighlight,
        mediaType: com.novachat.model.StatusMediaType,
        mediaBytes: ByteArray?,
        mediaThumbBytes: ByteArray?,
        mediaMime: String?,
        mediaDurationMs: Long
    ): Result<StatusRecord> = runCatching {
        val now = System.currentTimeMillis()
        val expiresAt = now + 24L * 60L * 60L * 1000L
        val id = "st_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val fallbackCaption = when (mediaType) {
            com.novachat.model.StatusMediaType.IMAGE -> "📷 Foto"
            com.novachat.model.StatusMediaType.VIDEO -> "🎬 Vídeo"
            com.novachat.model.StatusMediaType.TEXT -> ""
        }
        val cleanCaption = caption.trim().take(280).ifBlank { fallbackCaption }
        val statusesCol = db.collection("statuses")
        val ref = statusesCol.document(id)

        var chunkCount = 0
        if (mediaBytes != null && mediaBytes.size > NovaMediaHelper.MAX_INLINE_BYTES) {
            if (mediaBytes.size.toLong() > NovaMediaHelper.MAX_MEDIA_UPLOAD_BYTES) {
                throw NovaUserMessageException(
                    "O vídeo excede o limite atual de ${NovaMediaHelper.formatFileSize(NovaMediaHelper.MAX_MEDIA_UPLOAD_BYTES)}."
                )
            }
            val chunkSize = NovaMediaHelper.CHUNK_SIZE_BYTES
            var offset = 0
            var index = 0
            try {
                while (offset < mediaBytes.size) {
                    val end = minOf(offset + chunkSize, mediaBytes.size)
                    val slice = mediaBytes.copyOfRange(offset, end)
                    val chunkId = "chk_${id}_$index"
                    statusesCol.document(chunkId).set(
                        mapOf(
                            "id" to chunkId,
                            "authorUid" to me.uid,
                            "caption" to "chunk",
                            "mediaType" to "CHUNK",
                            "parentStatusId" to id,
                            "chunkIndex" to index,
                            "chunkData" to Blob.fromBytes(slice),
                            "createdAt" to 0L,
                            "expiresAt" to 1L
                        )
                    ).await()
                    offset = end
                    index++
                }
            } catch (t: Throwable) {
                for (cleanupIdx in 0 until index) {
                    runCatching { statusesCol.document("chk_${id}_$cleanupIdx").delete().await() }
                }
                throw t
            }
            chunkCount = index
        }

        val fullPayload = mutableMapOf<String, Any>(
            "id" to id,
            "authorUid" to me.uid,
            "authorName" to me.displayName,
            "authorHandle" to me.handle,
            "caption" to cleanCaption,
            "artKind" to artKind.name,
            "mediaType" to mediaType.name,
            "mediaChunkCount" to chunkCount,
            "mediaDurationMs" to mediaDurationMs,
            "fontStyle" to fontStyle.name,
            "textAlign" to textAlign.name,
            "textSize" to textSize.name,
            "textHighlight" to textHighlight.name,
            "viewers" to emptyMap<String, Long>(),
            "viewerNames" to emptyMap<String, String>(),
            "createdAt" to now,
            "expiresAt" to expiresAt
        )
        if (mediaBytes != null && mediaBytes.isNotEmpty() && chunkCount == 0) {
            fullPayload["mediaData"] = Blob.fromBytes(mediaBytes)
        }
        if (mediaThumbBytes != null && mediaThumbBytes.isNotEmpty()) {
            fullPayload["mediaThumb"] = Blob.fromBytes(mediaThumbBytes)
        }
        mediaMime?.takeIf { it.isNotBlank() }?.let { fullPayload["mediaMime"] = it.take(120) }

        try {
            ref.set(fullPayload).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED && mediaType == com.novachat.model.StatusMediaType.TEXT) {
                val legacyArt = if (artKind.name in setOf("SUNSET", "MOUNTAIN", "CITY", "LAKE", "STUDIO", "NIGHT")) {
                    artKind.name
                } else {
                    ArtKind.STUDIO.name
                }
                val legacyPayload = mapOf(
                    "id" to id,
                    "authorUid" to me.uid,
                    "authorName" to me.displayName,
                    "authorHandle" to me.handle,
                    "caption" to cleanCaption,
                    "artKind" to legacyArt,
                    "createdAt" to now,
                    "expiresAt" to expiresAt
                )
                ref.set(legacyPayload).await()
            } else {
                for (cleanupIdx in 0 until chunkCount) {
                    runCatching { statusesCol.document("chk_${id}_$cleanupIdx").delete().await() }
                }
                throw e
            }
        }
        StatusRecord(
            id = id,
            authorUid = me.uid,
            authorName = me.displayName,
            authorHandle = me.handle,
            caption = cleanCaption,
            artKind = artKind,
            mediaType = mediaType,
            mediaBytes = if (chunkCount == 0) mediaBytes else null,
            mediaThumbBytes = mediaThumbBytes,
            mediaChunkCount = chunkCount,
            mediaMime = mediaMime,
            mediaDurationMs = mediaDurationMs,
            fontStyle = fontStyle,
            textAlign = textAlign,
            textSize = textSize,
            textHighlight = textHighlight,
            viewers = emptyMap(),
            viewerNames = emptyMap(),
            createdAt = now,
            expiresAt = expiresAt
        )
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun downloadStatusMedia(statusId: String, chunkCount: Int): Result<ByteArray> = runCatching {
        val statusesCol = db.collection("statuses")
        val ref = statusesCol.document(statusId)
        if (chunkCount <= 0) {
            val snap = ref.get().await()
            val blob = snap.getBlob("mediaData") ?: error("Mídia do momento indisponível.")
            return@runCatching blob.toBytes()
        }
        val out = ByteArrayOutputStream()
        val legacyChunksCol = ref.collection("chunks")
        for (idx in 0 until chunkCount) {
            val siblingSnap = statusesCol.document("chk_${statusId}_$idx").get().await()
            val blob = siblingSnap.getBlob("chunkData")
                ?: runCatching { legacyChunksCol.document("c_$idx").get().await().getBlob("chunkData") }.getOrNull()
                ?: error("Parte do vídeo não encontrada.")
            out.write(blob.toBytes())
        }
        out.toByteArray()
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun markStatusViewed(
        statusId: String,
        viewerUid: String,
        viewerName: String
    ): Result<Unit> = runCatching {
        if (statusId.isBlank() || viewerUid.isBlank()) return@runCatching
        val now = System.currentTimeMillis()
        try {
            db.collection("statuses").document(statusId).update(
                mapOf(
                    "viewers.$viewerUid" to now,
                    "viewerNames.$viewerUid" to viewerName.trim().take(40)
                )
            ).await()
        } catch (e: FirebaseFirestoreException) {
            if (e.code != FirebaseFirestoreException.Code.PERMISSION_DENIED) throw e
        }
        Unit
    }

    override suspend fun deleteStatus(statusId: String): Result<Unit> = runCatching {
        val statusesCol = db.collection("statuses")
        val ref = statusesCol.document(statusId)
        val snap = runCatching { ref.get().await() }.getOrNull()
        val chunkCount = snap?.getLong("mediaChunkCount")?.toInt() ?: 0
        ref.delete().await()
        for (idx in 0 until chunkCount) {
            runCatching { statusesCol.document("chk_${statusId}_$idx").delete().await() }
            runCatching { ref.collection("chunks").document("c_$idx").delete().await() }
        }
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override fun observeCalls(uid: String): Flow<List<CallHistoryRecord>> = callbackFlow {
        val reg = db.collection("calls")
            .whereArrayContains("participantIds", uid)
            .addSnapshotListener { snap, _ ->
                val list = snap?.documents?.mapNotNull { it.toCallHistoryRecord() }
                    ?.sortedByDescending { it.createdAt }
                    .orEmpty()
                trySend(list)
            }
        awaitClose { reg.remove() }
    }

    override suspend fun createCall(
        me: UserProfile,
        calleeUid: String,
        calleeName: String,
        mediaType: CallMediaType
    ): Result<String> = runCatching {
        val now = System.currentTimeMillis()
        val id = "call_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val payload = mapOf(
            "id" to id,
            "callerUid" to me.uid,
            "callerName" to me.displayName,
            "calleeUid" to calleeUid,
            "calleeName" to calleeName,
            "participantIds" to listOf(me.uid, calleeUid),
            "mediaType" to mediaType.name,
            "status" to "RINGING",
            "createdAt" to now
        )
        db.collection("calls").document(id).set(payload).await()
        id
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun updateCallStatus(callId: String, status: String): Result<Unit> = runCatching {
        db.collection("calls").document(callId).update("status", status).await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun endCall(callId: String): Result<Unit> = updateCallStatus(callId, "ENDED")

    override fun observeCallSignals(conversationId: String, callId: String): Flow<List<CallSignalRecord>> = callbackFlow {
        val reg = db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .whereEqualTo("callId", callId)
            .addSnapshotListener { snap, _ ->
                val signals = snap?.documents?.mapNotNull { doc ->
                    if (doc.getString("messageType") != "SIGNAL") return@mapNotNull null
                    val senderId = doc.getString("senderId") ?: return@mapNotNull null
                    val signalType = doc.getString("signalType") ?: return@mapNotNull null
                    CallSignalRecord(
                        id = doc.id,
                        callId = callId,
                        senderId = senderId,
                        signalType = signalType,
                        sdp = doc.getString("sdp"),
                        iceMid = doc.getString("iceMid"),
                        iceIndex = doc.getLong("iceIndex")?.toInt(),
                        iceCandidate = doc.getString("iceCandidate")
                    )
                }.orEmpty()
                trySend(signals)
            }
        awaitClose { reg.remove() }
    }

    override suspend fun sendCallSignal(
        conversationId: String,
        me: UserProfile,
        callId: String,
        signalType: String,
        sdp: String?,
        iceMid: String?,
        iceIndex: Int?,
        iceCandidate: String?
    ): Result<Unit> = runCatching {
        val sigId = "sig_${callId}_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        val data = mutableMapOf<String, Any>(
            "id" to sigId,
            "senderId" to me.uid,
            "senderName" to me.displayName,
            "text" to "signal",
            "messageType" to "SIGNAL",
            "callId" to callId,
            "signalType" to signalType,
            "reactions" to emptyMap<String, String>(),
            "createdAt" to 0L
        )
        sdp?.let { data["sdp"] = it }
        iceMid?.let { data["iceMid"] = it }
        iceIndex?.let { data["iceIndex"] = it }
        iceCandidate?.let { data["iceCandidate"] = it }

        db.collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(sigId)
            .set(data)
            .await()
        Unit
    }.recoverCatching { throw IllegalStateException(mapFirebaseError(it)) }

    override suspend fun cleanupCallSignals(conversationId: String, callId: String, myUid: String) {
        runCatching {
            val col = db.collection("conversations").document(conversationId).collection("messages")
            val snap = col.whereEqualTo("callId", callId).get().await()
            snap.documents.forEach { doc ->
                if (doc.getString("senderId") == myUid) {
                    runCatching { doc.reference.delete().await() }
                }
            }
        }
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toUserProfile(): UserProfile? {
        val uid = getString("uid") ?: return null
        val name = getString("displayName") ?: return null
        val handle = getString("handle") ?: return null
        val isOwn = auth.currentUser?.uid == uid
        // Never expose another user's private email or blocked list
        val ownEmail = if (isOwn) auth.currentUser?.email.orEmpty() else ""
        val blocked = if (isOwn) {
            (get("blockedUids") as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
        } else {
            emptySet()
        }
        val bio = getString("bio") ?: ""
        val presence = UserPresence.fromRaw(getString("presence"))
        val fallbackAvatar = AuthValidator.avatarFor(name, uid)
        return UserProfile(
            uid = uid,
            displayName = name,
            handle = handle,
            email = ownEmail,
            bio = bio,
            presence = presence,
            avatarStartHex = getLong("avatarStartHex") ?: fallbackAvatar.startColorHex,
            avatarEndHex = getLong("avatarEndHex") ?: fallbackAvatar.endColorHex,
            avatarPhotoBytes = getBlob("avatarPhoto")?.toBytes(),
            blockedUids = blocked,
            hideOnlineStatus = getBoolean("hideOnlineStatus") ?: false,
            hideReadReceipts = getBoolean("hideReadReceipts") ?: false,
            avatarVisibility = com.novachat.model.AvatarVisibility.fromRaw(getString("avatarVisibility")),
            createdAt = getLong("createdAt") ?: 0L,
            lastSeenAt = getLong("lastSeenAt") ?: 0L
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toConversationRecord(): ConversationRecord? {
        val id = getString("id") ?: id
        val type = getString("type") ?: "DIRECT"
        val participantIds = (get("participantIds") as? List<String>) ?: return null
        val adminIds = (get("adminIds") as? List<String>) ?: emptyList()
        val names = (get("participantNames") as? Map<String, String>) ?: emptyMap()
        val handles = (get("participantHandles") as? Map<String, String>) ?: emptyMap()
        val readBy = (get("readBy") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val ts = (v as? Number)?.toLong() ?: return@mapNotNull null
            key to ts
        }?.toMap().orEmpty()
        val typingBy = (get("typingBy") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val ts = (v as? Number)?.toLong() ?: return@mapNotNull null
            key to ts
        }?.toMap().orEmpty()
        return ConversationRecord(
            id = id,
            type = type,
            title = getString("title") ?: "",
            description = getString("description") ?: "",
            participantIds = participantIds,
            adminIds = adminIds,
            participantNames = names,
            participantHandles = handles,
            avatarPhotoBytes = getBlob("avatarPhoto")?.toBytes(),
            lastMessageText = getString("lastMessageText") ?: "",
            lastMessageSenderId = getString("lastMessageSenderId") ?: "",
            lastMessageAt = getLong("lastMessageAt") ?: 0L,
            readBy = readBy,
            typingBy = typingBy,
            pinnedMessageId = getString("pinnedMessageId")?.takeIf { it.isNotBlank() },
            pinnedMessageText = getString("pinnedMessageText")?.takeIf { it.isNotBlank() },
            pinnedMessageSender = getString("pinnedMessageSender")?.takeIf { it.isNotBlank() },
            disappearingSeconds = getLong("disappearingSeconds") ?: 0L,
            createdAt = getLong("createdAt") ?: 0L
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toMessageRecord(): MessageRecord? {
        val rawType = getString("messageType")
        if (rawType == "CHUNK" || rawType == "SIGNAL") return null
        val id = getString("id") ?: id
        val senderId = getString("senderId") ?: return null
        val text = getString("text") ?: return null
        val reactions = (get("reactions") as? Map<String, String>) ?: emptyMap()
        val pollOptions = (get("pollOptions") as? List<*>)?.mapNotNull { it as? String }.orEmpty()
        val pollAllowMultiple = getBoolean("pollAllowMultiple") ?: false
        val pollVotes = (get("pollVotes") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val list = (v as? List<*>)?.mapNotNull { (it as? Number)?.toInt() }.orEmpty()
            key to list
        }?.toMap().orEmpty()
        val msgType = runCatching {
            if (rawType.isNullOrBlank()) MessageType.TEXT else MessageType.valueOf(rawType)
        }.getOrDefault(MessageType.TEXT)
        return MessageRecord(
            id = id,
            senderId = senderId,
            senderName = getString("senderName") ?: "Usuário",
            text = text,
            messageType = msgType,
            mediaBytes = getBlob("mediaData")?.toBytes(),
            mediaThumbBytes = getBlob("mediaThumb")?.toBytes(),
            mediaChunkCount = getLong("mediaChunkCount")?.toInt() ?: 0,
            mediaMime = getString("mediaMime"),
            mediaFileName = getString("mediaFileName"),
            mediaSizeBytes = getLong("mediaSizeBytes") ?: 0L,
            mediaDurationMs = getLong("mediaDurationMs") ?: 0L,
            contactUid = getString("contactUid"),
            contactName = getString("contactName"),
            contactHandle = getString("contactHandle"),
            contactPhone = getString("contactPhone"),
            replyToId = getString("replyToId"),
            replyToSender = getString("replyToSender"),
            replyToPreview = getString("replyToPreview"),
            reactions = reactions,
            pollOptions = pollOptions,
            pollAllowMultiple = pollAllowMultiple,
            pollVotes = pollVotes,
            editedAt = getLong("editedAt") ?: 0L,
            expiresAt = getLong("expiresAt") ?: 0L,
            createdAt = getLong("createdAt") ?: 0L
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toStatusRecord(): StatusRecord? {
        if (getString("mediaType") == "CHUNK") return null
        val id = getString("id") ?: id
        val authorUid = getString("authorUid") ?: return null
        val caption = getString("caption") ?: return null
        val viewers = (get("viewers") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val ts = (v as? Number)?.toLong() ?: return@mapNotNull null
            key to ts
        }?.toMap().orEmpty()
        val viewerNames = (get("viewerNames") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String ?: return@mapNotNull null
            val name = v as? String ?: return@mapNotNull null
            key to name
        }?.toMap().orEmpty()
        return StatusRecord(
            id = id,
            authorUid = authorUid,
            authorName = getString("authorName") ?: "Usuário",
            authorHandle = getString("authorHandle") ?: "usuario",
            caption = caption,
            artKind = ArtKind.fromRaw(getString("artKind")),
            mediaType = com.novachat.model.StatusMediaType.fromRaw(getString("mediaType")),
            mediaBytes = getBlob("mediaData")?.toBytes(),
            mediaThumbBytes = getBlob("mediaThumb")?.toBytes(),
            mediaChunkCount = getLong("mediaChunkCount")?.toInt() ?: 0,
            mediaMime = getString("mediaMime"),
            mediaDurationMs = getLong("mediaDurationMs") ?: 0L,
            fontStyle = com.novachat.model.StatusFontStyle.fromRaw(getString("fontStyle")),
            textAlign = com.novachat.model.StatusTextAlign.fromRaw(getString("textAlign")),
            textSize = com.novachat.model.StatusTextSize.fromRaw(getString("textSize")),
            textHighlight = com.novachat.model.StatusTextHighlight.fromRaw(getString("textHighlight")),
            viewers = viewers,
            viewerNames = viewerNames,
            createdAt = getLong("createdAt") ?: 0L,
            expiresAt = getLong("expiresAt") ?: 0L
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun DocumentSnapshot.toCallHistoryRecord(): CallHistoryRecord? {
        val id = getString("id") ?: id
        val callerUid = getString("callerUid") ?: return null
        val calleeUid = getString("calleeUid") ?: return null
        val participantIds = (get("participantIds") as? List<String>) ?: return null
        val mediaType = runCatching {
            CallMediaType.valueOf(getString("mediaType") ?: CallMediaType.VOICE.name)
        }.getOrDefault(CallMediaType.VOICE)
        return CallHistoryRecord(
            id = id,
            callerUid = callerUid,
            callerName = getString("callerName") ?: "Usuário",
            calleeUid = calleeUid,
            calleeName = getString("calleeName") ?: "Usuário",
            participantIds = participantIds,
            mediaType = mediaType,
            status = getString("status") ?: "ENDED",
            createdAt = getLong("createdAt") ?: 0L
        )
    }

    private class NovaUserMessageException(message: String) : IllegalStateException(message)

    private fun mapFirebaseError(t: Throwable): String {
        if (t is NovaUserMessageException && !t.message.isNullOrBlank()) return t.message!!
        if (t.message == "HANDLE_TAKEN") return "Este @usuario já está em uso. Escolha outro."
        return when (t) {
            is FirebaseNetworkException -> "Sem conexão com a internet. Verifique sua rede."
            is FirebaseAuthWeakPasswordException -> "A senha é fraca demais. Use ao menos 8 caracteres com letras e números."
            is FirebaseAuthUserCollisionException -> "Este e-mail já está cadastrado. Tente entrar na sua conta."
            is FirebaseAuthInvalidUserException -> "Conta não encontrada. Verifique o e-mail ou crie uma conta."
            is FirebaseAuthInvalidCredentialsException -> "E-mail ou senha incorretos."
            is FirebaseAuthException -> when (t.errorCode) {
                "ERROR_TOO_MANY_REQUESTS" -> "Muitas tentativas. Aguarde alguns minutos e tente novamente."
                "ERROR_OPERATION_NOT_ALLOWED" -> "O acesso por e-mail e senha está temporariamente indisponível."
                else -> "Não foi possível entrar agora. Tente novamente."
            }
            is FirebaseFirestoreException -> when (t.code) {
                FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                    "Você não tem permissão para realizar esta ação."
                FirebaseFirestoreException.Code.UNAVAILABLE ->
                    "Serviço temporariamente indisponível. Tente novamente em instantes."
                else -> "Não foi possível concluir a operação. Tente novamente."
            }
            else -> "Erro inesperado. Tente novamente."
        }
    }
}
