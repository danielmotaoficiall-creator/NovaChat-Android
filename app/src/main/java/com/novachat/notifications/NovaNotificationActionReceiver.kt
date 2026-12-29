package com.novachat.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.novachat.security.AuthValidator
import com.novachat.security.ValidationResult
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Handles interactive notification actions directly from the lock screen or notification shade:
 * - ACTION_DIRECT_REPLY ("Responder"): sends the typed reply to the conversation without opening the app.
 * - ACTION_MARK_READ ("Marcar lido"): marks the conversation read and dismisses the notification.
 */
class NovaNotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val conversationId = intent.getStringExtra(NovaNotificationManager.EXTRA_CONVERSATION_ID).orEmpty()
        if (conversationId.isBlank()) return

        when (intent.action) {
            NovaNotificationManager.ACTION_MARK_READ -> {
                val ts = maxOf(
                    intent.getLongExtra(NovaNotificationManager.EXTRA_TIMESTAMP_MS, 0L),
                    System.currentTimeMillis()
                )
                val uid = FirebaseAuth.getInstance().currentUser?.uid.orEmpty()
                if (uid.isNotBlank()) {
                    NovaReadStore(context).markRead(uid, conversationId, ts)
                }
                NovaForegroundTracker.markConversationSeen(conversationId, ts)
                NovaNotificationManager.cancelConversationNotification(context, conversationId)
            }

            NovaNotificationManager.ACTION_DIRECT_REPLY -> {
                val replyText = RemoteInput.getResultsFromIntent(intent)
                    ?.getCharSequence(NovaNotificationManager.KEY_TEXT_REPLY)
                    ?.toString()
                    ?.trim()
                    .orEmpty()
                val senderName = intent.getStringExtra(NovaNotificationManager.EXTRA_SENDER_NAME) ?: "Conversa"
                if (AuthValidator.validateMessageText(replyText) !is ValidationResult.Valid) {
                    return
                }

                val pendingResult = goAsync()
                val appContext = context.applicationContext
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        val user = FirebaseAuth.getInstance().currentUser ?: return@launch
                        val uid = user.uid
                        val db = FirebaseFirestore.getInstance()
                        val displayName = runCatching {
                            db.collection("users").document(uid).get().await().getString("displayName")
                        }.getOrNull()?.takeIf { it.isNotBlank() }
                            ?: user.displayName?.takeIf { it.isNotBlank() }
                            ?: "Você"

                        val now = System.currentTimeMillis()
                        val msgId = "msg_${now}_${UUID.randomUUID().toString().replace("-", "").take(8)}"
                        val convRef = db.collection("conversations").document(conversationId)
                        val msgRef = convRef.collection("messages").document(msgId)

                        val msgData = mapOf(
                            "id" to msgId,
                            "senderId" to uid,
                            "senderName" to displayName,
                            "text" to replyText,
                            "messageType" to "TEXT",
                            "reactions" to emptyMap<String, String>(),
                            "createdAt" to now
                        )

                        val batch = db.batch()
                        batch.set(msgRef, msgData)
                        batch.update(
                            convRef,
                            mapOf(
                                "lastMessageText" to replyText.take(480),
                                "lastMessageSenderId" to uid,
                                "lastMessageAt" to now
                            )
                        )
                        batch.commit().await()

                        NovaReadStore(appContext).markRead(uid, conversationId, now)
                        NovaForegroundTracker.markConversationSeen(conversationId, now)
                        NovaNotificationManager.showMessageNotification(
                            context = appContext,
                            conversationId = conversationId,
                            senderName = senderName,
                            messageText = replyText,
                            timestampMs = now,
                            isReplyConfirmation = true
                        )
                    } catch (_: Exception) {
                        // Keep notification visible so user can retry or tap to open app
                    } finally {
                        pendingResult.finish()
                    }
                }
            }
        }
    }
}
