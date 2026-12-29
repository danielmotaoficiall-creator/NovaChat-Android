package com.novachat.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import com.novachat.MainActivity
import com.novachat.R
import com.novachat.model.CallMediaType
import java.util.concurrent.ConcurrentHashMap

object NovaForegroundTracker {
    @Volatile
    var isAppInForeground: Boolean = false

    @Volatile
    var activeVisibleChatId: String = ""

    private val lastNotifiedMessageAt = ConcurrentHashMap<String, Long>()
    private val notifiedCallIds = ConcurrentHashMap.newKeySet<String>()

    fun shouldNotifyMessage(conversationId: String, messageAt: Long): Boolean {
        if (isAppInForeground && activeVisibleChatId == conversationId) return false
        val prev = lastNotifiedMessageAt[conversationId] ?: 0L
        if (messageAt <= prev) return false
        lastNotifiedMessageAt[conversationId] = messageAt
        return true
    }

    fun markConversationSeen(conversationId: String, timestamp: Long) {
        val prev = lastNotifiedMessageAt[conversationId] ?: 0L
        if (timestamp > prev) lastNotifiedMessageAt[conversationId] = timestamp
    }

    fun shouldNotifyCall(callId: String): Boolean = notifiedCallIds.add(callId)

    fun clearCallNotified(callId: String) {
        notifiedCallIds.remove(callId)
    }
}

object NovaNotificationManager {
    const val CHANNEL_MESSAGES = "novachat_messages"
    const val CHANNEL_CALLS = "novachat_calls"
    const val CHANNEL_SYNC = "novachat_sync"

    const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
    const val EXTRA_CALL_ID = "extra_call_id"

    const val SYNC_NOTIFICATION_ID = 9001
    private const val CALL_NOTIFICATION_ID = 9002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val msgChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "Mensagens",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notificações em tempo real de novas mensagens"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 90, 180)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PRIVATE
        }

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val ringAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val callChannel = NotificationChannel(
            CHANNEL_CALLS,
            "Chamadas",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alertas de chamadas de voz e vídeo recebidas"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 600, 400, 600, 400)
            setSound(ringtoneUri, ringAudioAttrs)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val syncChannel = NotificationChannel(
            CHANNEL_SYNC,
            "Conexão em segundo plano",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Mantém notificações de mensagens e chamadas ativas"
            setShowBadge(false)
            setSound(null, null)
            enableVibration(false)
        }

        manager.createNotificationChannels(listOf(msgChannel, callChannel, syncChannel))
    }

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun showMessageNotification(
        context: Context,
        conversationId: String,
        senderName: String,
        messageText: String,
        timestampMs: Long
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val pending = PendingIntent.getActivity(
            context,
            conversationId.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val person = Person.Builder().setName(senderName).build()
        val style = NotificationCompat.MessagingStyle(person)
            .addMessage(messageText, timestampMs, person)

        val notification = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(senderName)
            .setContentText(messageText)
            .setStyle(style)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        runCatching {
            NotificationManagerCompat.from(context).notify(conversationId.hashCode(), notification)
        }
    }

    fun showIncomingCallNotification(
        context: Context,
        callId: String,
        callerName: String,
        mediaType: CallMediaType
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
            putExtra(EXTRA_CALL_ID, callId)
        }
        val pending = PendingIntent.getActivity(
            context,
            CALL_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val subtitle = if (mediaType == CallMediaType.VIDEO) "Chamada de vídeo recebida" else "Chamada de voz recebida"
        val notification = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(callerName)
            .setContentText(subtitle)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setOngoing(true)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setFullScreenIntent(pending, true)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        runCatching {
            NotificationManagerCompat.from(context).notify(CALL_NOTIFICATION_ID, notification)
        }
    }

    fun buildSyncForegroundNotification(context: Context): Notification {
        ensureChannels(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            context,
            SYNC_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_SYNC)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("NovaChat conectado")
            .setContentText("Recebendo mensagens e chamadas em tempo real")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .setOngoing(true)
            .setContentIntent(pending)
            .build()
    }

    fun cancelConversationNotification(context: Context, conversationId: String) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(conversationId.hashCode())
        }
    }

    fun cancelCallNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(CALL_NOTIFICATION_ID)
        }
    }
}
