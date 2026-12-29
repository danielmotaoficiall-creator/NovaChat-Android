package com.novachat.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.content.ContextCompat
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.novachat.model.CallMediaType
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

class NovaRealtimeService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val avatarCache = ConcurrentHashMap<String, ByteArray>()
    private var convListener: ListenerRegistration? = null
    private var callsListener: ListenerRegistration? = null
    private var initialConvLoaded = false
    private var initialCallsLoaded = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val uid = FirebaseAuth.getInstance().currentUser?.uid
        if (uid.isNullOrBlank()) {
            stopSelf()
            return START_NOT_STICKY
        }

        NovaNotificationManager.ensureChannels(this)
        val fgNotification = NovaNotificationManager.buildSyncForegroundNotification(this)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NovaNotificationManager.SYNC_NOTIFICATION_ID,
                    fgNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(NovaNotificationManager.SYNC_NOTIFICATION_ID, fgNotification)
            }
        }

        attachListeners(uid)
        return START_STICKY
    }

    private fun attachListeners(uid: String) {
        if (convListener != null && callsListener != null) return
        val db = FirebaseFirestore.getInstance()

        convListener?.remove()
        initialConvLoaded = false
        convListener = db.collection("conversations")
            .whereArrayContains("participantIds", uid)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                if (!initialConvLoaded) {
                    snap.documents.forEach { doc ->
                        val lastAt = doc.getLong("lastMessageAt") ?: 0L
                        NovaForegroundTracker.markConversationSeen(doc.id, lastAt)
                    }
                    initialConvLoaded = true
                    return@addSnapshotListener
                }

                val prefsStore = com.novachat.data.NovaChatPrefsStore(this@NovaRealtimeService)
                val blockedUids = prefsStore.loadBlockedUsers(uid)
                val mutedChatIds = prefsStore.loadMutedChats(uid)

                for (doc in snap.documents) {
                    val senderId = doc.getString("lastMessageSenderId").orEmpty()
                    val lastAt = doc.getLong("lastMessageAt") ?: 0L
                    val text = doc.getString("lastMessageText").orEmpty()
                    if (senderId.isBlank() || senderId == uid || text.isBlank() || lastAt <= 0L) continue
                    if (senderId in blockedUids || doc.id in mutedChatIds) continue

                    if (NovaForegroundTracker.shouldNotifyMessage(doc.id, lastAt)) {
                        @Suppress("UNCHECKED_CAST")
                        val names = doc.get("participantNames") as? Map<String, String> ?: emptyMap()
                        val type = doc.getString("type") ?: "DIRECT"
                        val senderLabel = if (type == "GROUP") {
                            val title = doc.getString("title").orEmpty().ifBlank { "Grupo" }
                            val who = names[senderId]
                            if (who != null) "$title · $who" else title
                        } else {
                            names[senderId] ?: "Nova mensagem"
                        }
                        val convId = doc.id
                        val expectsMediaPreview = text.startsWith("📷") || text.startsWith("🎬")
                        serviceScope.launch {
                            val avatarBytes = avatarCache[senderId] ?: runCatching {
                                db.collection("users").document(senderId).get().await()
                                    .getBlob("avatarPhoto")?.toBytes()
                            }.getOrNull()?.also { bytes ->
                                if (bytes.isNotEmpty()) avatarCache[senderId] = bytes
                            }

                            val mediaPreviewBytes = if (expectsMediaPreview) {
                                runCatching {
                                    val latest = db.collection("conversations")
                                        .document(convId)
                                        .collection("messages")
                                        .orderBy("createdAt", Query.Direction.DESCENDING)
                                        .limit(1)
                                        .get()
                                        .await()
                                        .documents
                                        .firstOrNull()
                                    latest?.getBlob("mediaData")?.toBytes()
                                        ?: latest?.getBlob("mediaThumb")?.toBytes()
                                }.getOrNull()
                            } else null

                            NovaNotificationManager.showMessageNotification(
                                context = this@NovaRealtimeService,
                                conversationId = convId,
                                senderName = senderLabel,
                                messageText = text,
                                timestampMs = lastAt,
                                senderAvatarBytes = avatarBytes,
                                mediaPreviewBytes = mediaPreviewBytes,
                                senderSeedId = senderId
                            )
                        }
                    }
                }
            }

        callsListener?.remove()
        initialCallsLoaded = false
        callsListener = db.collection("calls")
            .whereArrayContains("participantIds", uid)
            .addSnapshotListener { snap, _ ->
                if (snap == null) return@addSnapshotListener
                val now = System.currentTimeMillis()
                if (!initialCallsLoaded) {
                    initialCallsLoaded = true
                }
                val blockedUids = com.novachat.data.NovaChatPrefsStore(this@NovaRealtimeService).loadBlockedUsers(uid)
                for (doc in snap.documents) {
                    val callId = doc.getString("id") ?: doc.id
                    val callerUid = doc.getString("callerUid").orEmpty()
                    val calleeUid = doc.getString("calleeUid").orEmpty()
                    val callerName = doc.getString("callerName") ?: "Chamada"
                    val status = doc.getString("status").orEmpty()
                    val createdAt = doc.getLong("createdAt") ?: 0L
                    val mediaType = runCatching {
                        CallMediaType.valueOf(doc.getString("mediaType") ?: CallMediaType.VOICE.name)
                    }.getOrDefault(CallMediaType.VOICE)

                    if (callerUid in blockedUids) continue

                    if (calleeUid == uid && status == "RINGING" && (now - createdAt) in 0L..75_000L) {
                        if (NovaForegroundTracker.shouldNotifyCall(callId)) {
                            NovaNotificationManager.showIncomingCallNotification(
                                context = this,
                                callId = callId,
                                callerName = callerName,
                                mediaType = mediaType
                            )
                        }
                    } else if (status != "RINGING") {
                        NovaForegroundTracker.clearCallNotified(callId)
                        NovaNotificationManager.cancelCallNotification(this)
                    }
                }
            }
    }

    override fun onDestroy() {
        convListener?.remove()
        callsListener?.remove()
        convListener = null
        callsListener = null
        avatarCache.clear()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        fun startIfSignedIn(context: Context) {
            if (FirebaseAuth.getInstance().currentUser == null) return
            val intent = Intent(context, NovaRealtimeService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            runCatching {
                context.stopService(Intent(context, NovaRealtimeService::class.java))
            }
        }
    }
}
