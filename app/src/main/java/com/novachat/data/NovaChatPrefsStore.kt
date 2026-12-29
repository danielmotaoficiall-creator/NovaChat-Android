package com.novachat.data

import android.content.Context
import org.json.JSONObject

data class LocalPinnedMessage(
    val messageId: String,
    val text: String,
    val senderName: String
)

/**
 * UID-isolated local store for per-user chat organization and privacy preferences:
 * pinned chats, archived chats, muted chats, blocked contacts, and fallback pinned messages.
 */
class NovaChatPrefsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(
        "novachat_chat_prefs",
        Context.MODE_PRIVATE
    )

    private fun key(uid: String, suffix: String): String = "${uid}_$suffix"

    fun loadPinnedChats(uid: String): Set<String> = loadSet(uid, "pinned")
    fun savePinnedChats(uid: String, ids: Set<String>) = saveSet(uid, "pinned", ids)

    fun loadArchivedChats(uid: String): Set<String> = loadSet(uid, "archived")
    fun saveArchivedChats(uid: String, ids: Set<String>) = saveSet(uid, "archived", ids)

    fun loadMutedChats(uid: String): Set<String> = loadSet(uid, "muted")
    fun saveMutedChats(uid: String, ids: Set<String>) = saveSet(uid, "muted", ids)

    fun loadBlockedUsers(uid: String): Set<String> = loadSet(uid, "blocked")
    fun saveBlockedUsers(uid: String, ids: Set<String>) = saveSet(uid, "blocked", ids)

    fun loadPinnedMessages(uid: String): Map<String, LocalPinnedMessage> {
        if (uid.isBlank()) return emptyMap()
        val raw = prefs.getString(key(uid, "pinned_msgs"), null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val out = LinkedHashMap<String, LocalPinnedMessage>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val convId = keys.next()
                val obj = root.optJSONObject(convId) ?: continue
                val msgId = obj.optString("id")
                if (msgId.isNotBlank()) {
                    out[convId] = LocalPinnedMessage(
                        messageId = msgId,
                        text = obj.optString("text"),
                        senderName = obj.optString("sender")
                    )
                }
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun savePinnedMessages(uid: String, map: Map<String, LocalPinnedMessage>) {
        if (uid.isBlank()) return
        val root = JSONObject()
        map.forEach { (convId, pin) ->
            root.put(
                convId,
                JSONObject()
                    .put("id", pin.messageId)
                    .put("text", pin.text.take(240))
                    .put("sender", pin.senderName.take(60))
            )
        }
        prefs.edit().putString(key(uid, "pinned_msgs"), root.toString()).apply()
    }

    fun clearForUser(uid: String) {
        if (uid.isBlank()) return
        prefs.edit()
            .remove(key(uid, "pinned"))
            .remove(key(uid, "archived"))
            .remove(key(uid, "muted"))
            .remove(key(uid, "blocked"))
            .remove(key(uid, "pinned_msgs"))
            .apply()
    }

    private fun loadSet(uid: String, suffix: String): Set<String> {
        if (uid.isBlank()) return emptySet()
        return prefs.getStringSet(key(uid, suffix), emptySet()).orEmpty().toSet()
    }

    private fun saveSet(uid: String, suffix: String, ids: Set<String>) {
        if (uid.isBlank()) return
        prefs.edit().putStringSet(key(uid, suffix), ids.toSet()).apply()
    }
}
