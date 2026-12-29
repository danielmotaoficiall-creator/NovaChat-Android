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
import com.novachat.model.CallMediaType

class NovaRealtimeService : Service() {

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

                for (doc in snap.documents) {
                    val senderId = doc.getString("lastMessageSenderId").orEmpty()
                    val lastAt = doc.getLong("lastMessageAt") ?: 0L
                    val text = doc.getString("lastMessageText").orEmpty()
                    if (senderId.isBlank() || senderId == uid || text.isBlank() || lastAt <= 0L) continue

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
                        NovaNotificationManager.showMessageNotification(
                            context = this,
                            conversationId = doc.id,
                            senderName = senderLabel,
                            messageText = text,
                            timestampMs = lastAt
                        )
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
                    // Still notify if an incoming call was placed in the last 30 seconds
                }
                for (doc in snap.documents) {
                    val callId = doc.getString("id") ?: doc.id
                    val calleeUid = doc.getString("calleeUid").orEmpty()
                    val callerName = doc.getString("callerName") ?: "Chamada"
                    val status = doc.getString("status").orEmpty()
                    val createdAt = doc.getLong("createdAt") ?: 0L
                    val mediaType = runCatching {
                        CallMediaType.valueOf(doc.getString("mediaType") ?: CallMediaType.VOICE.name)
                    }.getOrDefault(CallMediaType.VOICE)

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
