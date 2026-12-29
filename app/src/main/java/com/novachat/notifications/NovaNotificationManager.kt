package com.novachat.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.novachat.MainActivity
import com.novachat.R
import com.novachat.model.CallMediaType
import com.novachat.security.AuthValidator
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

data class NotificationChatLine(
    val senderName: String,
    val text: String,
    val timestampMs: Long,
    val fromMe: Boolean = false
)

object NovaNotificationManager {
    private const val LEGACY_CHANNEL_MESSAGES = "novachat_messages"
    const val CHANNEL_MESSAGES = "novachat_messages_v2"
    const val CHANNEL_CALLS = "novachat_calls"
    const val CHANNEL_SYNC = "novachat_sync"

    const val EXTRA_CONVERSATION_ID = "extra_conversation_id"
    const val EXTRA_CALL_ID = "extra_call_id"
    const val EXTRA_SENDER_NAME = "extra_sender_name"
    const val EXTRA_TIMESTAMP_MS = "extra_timestamp_ms"

    const val ACTION_DIRECT_REPLY = "com.novachat.app.action.DIRECT_REPLY"
    const val ACTION_MARK_READ = "com.novachat.app.action.MARK_READ"
    const val KEY_TEXT_REPLY = "novachat_key_text_reply"

    const val SYNC_NOTIFICATION_ID = 9001
    private const val CALL_NOTIFICATION_ID = 9002

    private val unreadHistoryByConv = ConcurrentHashMap<String, MutableList<NotificationChatLine>>()

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        // Remove legacy PRIVATE channel so Android creates the upgraded HIGH + PUBLIC rich channel
        runCatching { manager.deleteNotificationChannel(LEGACY_CHANNEL_MESSAGES) }

        val msgSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val msgAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val msgChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "Mensagens",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Notificações expandidas de mensagens com resposta rápida e marcar como lida"
            enableLights(true)
            lightColor = 0xFF4F5BFF.toInt()
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 180, 90, 180)
            setSound(msgSoundUri, msgAudioAttrs)
            setShowBadge(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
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
        timestampMs: Long,
        senderAvatarBytes: ByteArray? = null,
        mediaPreviewBytes: ByteArray? = null,
        senderSeedId: String = conversationId,
        isReplyConfirmation: Boolean = false
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val notifId = conversationId.hashCode()

        // 1. Tap body / "Abrir" -> open chat directly
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
        }
        val openPending = PendingIntent.getActivity(
            context,
            notifId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // 2. "Responder" -> Inline Android Direct Reply (RemoteInput)
        val remoteInput = RemoteInput.Builder(KEY_TEXT_REPLY)
            .setLabel("Responder para $senderName...")
            .build()
        val replyIntent = Intent(context, NovaNotificationActionReceiver::class.java).apply {
            action = ACTION_DIRECT_REPLY
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
            putExtra(EXTRA_SENDER_NAME, senderName)
            putExtra(EXTRA_TIMESTAMP_MS, timestampMs)
        }
        val replyFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val replyPending = PendingIntent.getBroadcast(
            context,
            notifId xor 0x1A2B,
            replyIntent,
            replyFlags
        )
        val replyAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_send,
            "Responder",
            replyPending
        )
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(true)
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
            .setShowsUserInterface(false)
            .build()

        // 3. "Marcar lido" -> Marks conversation read & dismisses immediately
        val markReadIntent = Intent(context, NovaNotificationActionReceiver::class.java).apply {
            action = ACTION_MARK_READ
            putExtra(EXTRA_CONVERSATION_ID, conversationId)
            putExtra(EXTRA_TIMESTAMP_MS, timestampMs)
        }
        val markReadPending = PendingIntent.getBroadcast(
            context,
            notifId xor 0x3C4D,
            markReadIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val markReadAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_view,
            "Marcar lido",
            markReadPending
        )
            .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
            .setShowsUserInterface(false)
            .build()

        // 4. "Abrir chat" action
        val openAction = NotificationCompat.Action.Builder(
            android.R.drawable.ic_menu_agenda,
            "Abrir",
            openPending
        ).build()

        // Render circular sender avatar bitmap (real photo or crisp initials badge)
        val avatarBitmap = buildCircularAvatarBitmap(senderName, senderSeedId, senderAvatarBytes)
        val mediaBitmap = decodePreviewBitmap(mediaPreviewBytes)

        // Track multi-message thread lines for rich expanded conversation card
        val history = unreadHistoryByConv.computeIfAbsent(conversationId) { mutableListOf() }
        synchronized(history) {
            history.add(
                NotificationChatLine(
                    senderName = if (isReplyConfirmation) "Você" else senderName,
                    text = messageText,
                    timestampMs = timestampMs,
                    fromMe = isReplyConfirmation
                )
            )
            while (history.size > 6) history.removeAt(0)
        }

        val builder = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setLargeIcon(avatarBitmap)
            .setContentTitle(senderName)
            .setContentText(messageText)
            .setSubText("NovaChat")
            .setWhen(timestampMs)
            .setShowWhen(true)
            .setColor(0xFF4F5BFF.toInt())
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setDefaults(if (isReplyConfirmation) 0 else NotificationCompat.DEFAULT_ALL)
            .setSilent(isReplyConfirmation)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setContentIntent(openPending)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .addAction(replyAction)
            .addAction(markReadAction)
            .addAction(openAction)

        if (mediaBitmap != null && !isReplyConfirmation) {
            // Big rich expanded visual card (like the YouTube preview card on lock screen & heads-up)
            builder.setStyle(
                NotificationCompat.BigPictureStyle()
                    .bigPicture(mediaBitmap)
                    .bigLargeIcon(avatarBitmap)
                    .setBigContentTitle(senderName)
                    .setSummaryText(messageText)
            )
        } else {
            // Tall rich MessagingStyle conversation card with sender icon & multiple unread lines
            val mePerson = Person.Builder().setName("Você").build()
            val senderPerson = Person.Builder()
                .setName(senderName)
                .setIcon(IconCompat.createWithBitmap(avatarBitmap))
                .build()
            val msgStyle = NotificationCompat.MessagingStyle(mePerson)
                .setConversationTitle(senderName)
            synchronized(history) {
                history.forEach { line ->
                    val author = if (line.fromMe) mePerson else senderPerson
                    msgStyle.addMessage(line.text, line.timestampMs, author)
                }
            }
            builder.setStyle(msgStyle)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        runCatching {
            NotificationManagerCompat.from(context).notify(notifId, builder.build())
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

    fun clearConversationHistory(conversationId: String) {
        unreadHistoryByConv.remove(conversationId)
    }

    fun cancelConversationNotification(context: Context, conversationId: String) {
        unreadHistoryByConv.remove(conversationId)
        runCatching {
            NotificationManagerCompat.from(context).cancel(conversationId.hashCode())
        }
    }

    fun cancelCallNotification(context: Context) {
        runCatching {
            NotificationManagerCompat.from(context).cancel(CALL_NOTIFICATION_ID)
        }
    }

    private fun decodePreviewBitmap(bytes: ByteArray?): Bitmap? {
        if (bytes == null || bytes.isEmpty()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
        }.getOrNull()
    }

    private fun buildCircularAvatarBitmap(name: String, seed: String, photoBytes: ByteArray?): Bitmap {
        val size = 128
        if (photoBytes != null && photoBytes.isNotEmpty()) {
            val decoded = runCatching {
                BitmapFactory.decodeByteArray(photoBytes, 0, photoBytes.size)
            }.getOrNull()
            if (decoded != null) {
                val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(out)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                val rect = Rect(0, 0, size, size)
                canvas.drawOval(RectF(rect), paint)
                paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
                val side = minOf(decoded.width, decoded.height)
                val srcLeft = (decoded.width - side) / 2
                val srcTop = (decoded.height - side) / 2
                canvas.drawBitmap(decoded, Rect(srcLeft, srcTop, srcLeft + side, srcTop + side), rect, paint)
                decoded.recycle()
                return out
            }
        }

        val style = AuthValidator.avatarFor(name, seed)
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, size.toFloat(), size.toFloat(),
                style.startColorHex.toInt(),
                style.endColorHex.toInt(),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, bgPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = size * 0.40f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val baseline = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(style.initials, size / 2f, baseline, textPaint)
        return out
    }
}
