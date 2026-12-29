package com.novachat.security

import android.content.Context
import android.net.Uri
import com.novachat.data.ConversationRecord
import com.novachat.data.MessageRecord
import com.novachat.model.MessageType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.SecureRandom
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

data class BackupExportStats(
    val conversationCount: Int,
    val messageCount: Int,
    val mediaCount: Int,
    val totalBytes: Long
)

data class RestoredBackupData(
    val ownerUid: String,
    val createdAt: Long,
    val conversations: List<ConversationRecord>,
    val messagesByConversation: Map<String, List<MessageRecord>>
)

object NovaBackupManager {
    private val MAGIC = byteArrayOf('N'.code.toByte(), 'V'.code.toByte(), 'B'.code.toByte(), 'K'.code.toByte())
    private const val FORMAT_VERSION: Byte = 1
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128

    fun encryptBytes(plain: ByteArray, password: String): ByteArray {
        require(password.length >= 6) { "Use uma senha de backup com pelo menos 6 caracteres." }
        val rng = SecureRandom()
        val salt = ByteArray(SALT_BYTES).also { rng.nextBytes(it) }
        val iv = ByteArray(IV_BYTES).also { rng.nextBytes(it) }
        val key = deriveKey(password, salt)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(MAGIC)
        val ciphertext = cipher.doFinal(plain)

        return ByteArrayOutputStream(MAGIC.size + 1 + SALT_BYTES + IV_BYTES + ciphertext.size).apply {
            write(MAGIC)
            write(FORMAT_VERSION.toInt())
            write(salt)
            write(iv)
            write(ciphertext)
        }.toByteArray()
    }

    fun decryptBytes(encrypted: ByteArray, password: String): ByteArray {
        val headerLen = MAGIC.size + 1 + SALT_BYTES + IV_BYTES
        if (encrypted.size <= headerLen) {
            error("Arquivo de backup inválido ou corrompido.")
        }
        for (i in MAGIC.indices) {
            if (encrypted[i] != MAGIC[i]) error("Este arquivo não é um backup válido do NovaChat.")
        }
        if (encrypted[MAGIC.size] != FORMAT_VERSION) {
            error("Versão de backup não suportada.")
        }
        val saltStart = MAGIC.size + 1
        val ivStart = saltStart + SALT_BYTES
        val cipherStart = ivStart + IV_BYTES
        val salt = encrypted.copyOfRange(saltStart, ivStart)
        val iv = encrypted.copyOfRange(ivStart, cipherStart)
        val ciphertext = encrypted.copyOfRange(cipherStart, encrypted.size)

        val key = deriveKey(password, salt)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(MAGIC)
        return try {
            cipher.doFinal(ciphertext)
        } catch (_: AEADBadTagException) {
            error("Senha de backup incorreta ou arquivo adulterado.")
        }
    }

    suspend fun exportEncryptedBackup(
        context: Context,
        outputUri: Uri,
        ownerUid: String,
        password: String,
        conversations: List<ConversationRecord>,
        messagesByConv: Map<String, List<MessageRecord>>,
        resolveChunkedMedia: suspend (conversationId: String, messageId: String, chunkCount: Int) -> ByteArray?
    ): Result<BackupExportStats> = withContext(Dispatchers.IO) {
        runCatching {
            if (password.length < 6) error("Use uma senha de backup com pelo menos 6 caracteres.")
            // Strictly export ONLY conversations the user belongs to
            val ownConvs = conversations.filter { ownerUid in it.participantIds }

            val zipOutBytes = ByteArrayOutputStream()
            var totalMessages = 0
            var totalMedia = 0

            val rootJson = JSONObject().apply {
                put("ownerUid", ownerUid)
                put("createdAt", System.currentTimeMillis())
                put("version", 1)
            }
            val convsArray = JSONArray()

            ZipOutputStream(zipOutBytes).use { zos ->
                for (conv in ownConvs) {
                    val convObj = JSONObject().apply {
                        put("id", conv.id)
                        put("type", conv.type)
                        put("title", conv.title)
                        put("description", conv.description)
                        put("participantIds", JSONArray(conv.participantIds))
                        put("adminIds", JSONArray(conv.adminIds))
                        put("participantNames", JSONObject(conv.participantNames))
                        put("participantHandles", JSONObject(conv.participantHandles))
                        put("lastMessageText", conv.lastMessageText)
                        put("lastMessageSenderId", conv.lastMessageSenderId)
                        put("lastMessageAt", conv.lastMessageAt)
                        put("createdAt", conv.createdAt)
                    }

                    val msgsArray = JSONArray()
                    val convMsgs = messagesByConv[conv.id].orEmpty()
                    for (m in convMsgs) {
                        totalMessages++
                        val mediaBytes = when {
                            m.mediaBytes != null && m.mediaBytes.isNotEmpty() -> m.mediaBytes
                            m.mediaChunkCount > 0 -> resolveChunkedMedia(conv.id, m.id, m.mediaChunkCount)
                            else -> null
                        }
                        var hasMediaEntry = false
                        if (mediaBytes != null && mediaBytes.isNotEmpty()) {
                            zos.putNextEntry(ZipEntry("media/${m.id}.bin"))
                            zos.write(mediaBytes)
                            zos.closeEntry()
                            hasMediaEntry = true
                            totalMedia++
                        }
                        var hasThumbEntry = false
                        if (m.mediaThumbBytes != null && m.mediaThumbBytes.isNotEmpty()) {
                            zos.putNextEntry(ZipEntry("thumb/${m.id}.jpg"))
                            zos.write(m.mediaThumbBytes)
                            zos.closeEntry()
                            hasThumbEntry = true
                        }

                        val msgObj = JSONObject().apply {
                            put("id", m.id)
                            put("senderId", m.senderId)
                            put("senderName", m.senderName)
                            put("text", m.text)
                            put("messageType", m.messageType.name)
                            put("hasMedia", hasMediaEntry)
                            put("hasThumb", hasThumbEntry)
                            put("mediaMime", m.mediaMime ?: "")
                            put("mediaFileName", m.mediaFileName ?: "")
                            put("mediaSizeBytes", m.mediaSizeBytes)
                            put("mediaDurationMs", m.mediaDurationMs)
                            put("contactUid", m.contactUid ?: "")
                            put("contactName", m.contactName ?: "")
                            put("contactHandle", m.contactHandle ?: "")
                            put("contactPhone", m.contactPhone ?: "")
                            put("createdAt", m.createdAt)
                        }
                        msgsArray.put(msgObj)
                    }
                    convObj.put("messages", msgsArray)
                    convsArray.put(convObj)
                }

                rootJson.put("conversations", convsArray)
                zos.putNextEntry(ZipEntry("manifest.json"))
                zos.write(rootJson.toString().toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }

            val encrypted = encryptBytes(zipOutBytes.toByteArray(), password)
            val os = context.contentResolver.openOutputStream(outputUri)
                ?: error("Não foi possível gravar o arquivo de backup no local escolhido.")
            os.use { it.write(encrypted) }

            BackupExportStats(
                conversationCount = ownConvs.size,
                messageCount = totalMessages,
                mediaCount = totalMedia,
                totalBytes = encrypted.size.toLong()
            )
        }
    }

    suspend fun importEncryptedBackup(
        context: Context,
        inputUri: Uri,
        expectedOwnerUid: String,
        password: String
    ): Result<RestoredBackupData> = withContext(Dispatchers.IO) {
        runCatching {
            if (password.length < 6) error("Digite a senha do backup (mín. 6 caracteres).")
            val input = context.contentResolver.openInputStream(inputUri)
                ?: error("Não foi possível abrir o arquivo de backup.")
            val encrypted = input.use { it.readBytes() }
            val plainZip = decryptBytes(encrypted, password)

            var manifestText: String? = null
            val mediaMap = mutableMapOf<String, ByteArray>()
            val thumbMap = mutableMapOf<String, ByteArray>()

            ZipInputStream(ByteArrayInputStream(plainZip)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    val name = entry.name
                    val data = zis.readBytes()
                    when {
                        name == "manifest.json" -> manifestText = data.toString(Charsets.UTF_8)
                        name.startsWith("media/") && name.endsWith(".bin") -> {
                            val id = name.removePrefix("media/").removeSuffix(".bin")
                            mediaMap[id] = data
                        }
                        name.startsWith("thumb/") && name.endsWith(".jpg") -> {
                            val id = name.removePrefix("thumb/").removeSuffix(".jpg")
                            thumbMap[id] = data
                        }
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }

            val manifestJson = JSONObject(manifestText ?: error("Backup incompleto ou corrompido."))
            val ownerUid = manifestJson.optString("ownerUid")
            if (ownerUid != expectedOwnerUid) {
                error("Este backup pertence a outra conta e não pode ser acessado aqui.")
            }

            val convs = mutableListOf<ConversationRecord>()
            val msgsByConv = mutableMapOf<String, List<MessageRecord>>()
            val convsArr = manifestJson.optJSONArray("conversations") ?: JSONArray()

            for (i in 0 until convsArr.length()) {
                val cObj = convsArr.getJSONObject(i)
                val convId = cObj.optString("id")
                val pIds = cObj.optJSONArray("participantIds").toStringList()
                if (expectedOwnerUid !in pIds) continue

                val conv = ConversationRecord(
                    id = convId,
                    type = cObj.optString("type", "DIRECT"),
                    title = cObj.optString("title", ""),
                    description = cObj.optString("description", ""),
                    participantIds = pIds,
                    adminIds = cObj.optJSONArray("adminIds").toStringList(),
                    participantNames = cObj.optJSONObject("participantNames").toStringMap(),
                    participantHandles = cObj.optJSONObject("participantHandles").toStringMap(),
                    lastMessageText = cObj.optString("lastMessageText", ""),
                    lastMessageSenderId = cObj.optString("lastMessageSenderId", ""),
                    lastMessageAt = cObj.optLong("lastMessageAt", 0L),
                    createdAt = cObj.optLong("createdAt", 0L)
                )
                convs.add(conv)

                val msgsArr = cObj.optJSONArray("messages") ?: JSONArray()
                val msgList = mutableListOf<MessageRecord>()
                for (j in 0 until msgsArr.length()) {
                    val mObj = msgsArr.getJSONObject(j)
                    val msgId = mObj.optString("id")
                    val type = runCatching {
                        MessageType.valueOf(mObj.optString("messageType", "TEXT"))
                    }.getOrDefault(MessageType.TEXT)
                    msgList.add(
                        MessageRecord(
                            id = msgId,
                            senderId = mObj.optString("senderId"),
                            senderName = mObj.optString("senderName", "Usuário"),
                            text = mObj.optString("text", ""),
                            messageType = type,
                            mediaBytes = mediaMap[msgId],
                            mediaThumbBytes = thumbMap[msgId],
                            mediaMime = mObj.optString("mediaMime").takeIf { it.isNotBlank() },
                            mediaFileName = mObj.optString("mediaFileName").takeIf { it.isNotBlank() },
                            mediaSizeBytes = mObj.optLong("mediaSizeBytes", 0L),
                            mediaDurationMs = mObj.optLong("mediaDurationMs", 0L),
                            contactUid = mObj.optString("contactUid").takeIf { it.isNotBlank() },
                            contactName = mObj.optString("contactName").takeIf { it.isNotBlank() },
                            contactHandle = mObj.optString("contactHandle").takeIf { it.isNotBlank() },
                            contactPhone = mObj.optString("contactPhone").takeIf { it.isNotBlank() },
                            createdAt = mObj.optLong("createdAt", 0L)
                        )
                    )
                }
                msgsByConv[convId] = msgList
            }

            RestoredBackupData(
                ownerUid = ownerUid,
                createdAt = manifestJson.optLong("createdAt", 0L),
                conversations = convs,
                messagesByConversation = msgsByConv
            )
        }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_BITS)
        val encoded = factory.generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(encoded, "AES")
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return List(length()) { optString(it) }.filter { it.isNotBlank() }
    }

    private fun JSONObject?.toStringMap(): Map<String, String> {
        if (this == null) return emptyMap()
        val out = mutableMapOf<String, String>()
        val keys = keys()
        while (keys.hasNext()) {
            val k = keys.next()
            out[k] = optString(k)
        }
        return out
    }
}
