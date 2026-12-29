package com.novachat.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class LocalPinnedMessage(
    val messageId: String,
    val text: String,
    val senderName: String
)

data class LocalAppLockPrefs(
    val enabled: Boolean = false,
    val pinHash: String? = null,
    val pinSalt: String? = null,
    val biometricEnabled: Boolean = true,
    val timeoutSeconds: Long = 60L
)

data class LocalPrivacyPrefs(
    val sendReadReceipts: Boolean = true,
    val showTypingIndicator: Boolean = true,
    val showOnlineStatus: Boolean = true,
    val avatarVisibility: com.novachat.model.AvatarVisibility = com.novachat.model.AvatarVisibility.EVERYONE,
    val blockScreenshots: Boolean = false
)

/**
 * UID-isolated local store for per-user chat organization, App Lock, and privacy preferences.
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

    fun loadAppLock(uid: String): LocalAppLockPrefs {
        if (uid.isBlank()) return LocalAppLockPrefs()
        return LocalAppLockPrefs(
            enabled = prefs.getBoolean(key(uid, "lock_enabled"), false),
            pinHash = prefs.getString(key(uid, "lock_pin_hash"), null),
            pinSalt = prefs.getString(key(uid, "lock_pin_salt"), null),
            biometricEnabled = prefs.getBoolean(key(uid, "lock_bio"), true),
            timeoutSeconds = prefs.getLong(key(uid, "lock_timeout"), 60L)
        )
    }

    fun saveAppLock(uid: String, data: LocalAppLockPrefs) {
        if (uid.isBlank()) return
        prefs.edit()
            .putBoolean(key(uid, "lock_enabled"), data.enabled)
            .putString(key(uid, "lock_pin_hash"), data.pinHash)
            .putString(key(uid, "lock_pin_salt"), data.pinSalt)
            .putBoolean(key(uid, "lock_bio"), data.biometricEnabled)
            .putLong(key(uid, "lock_timeout"), data.timeoutSeconds)
            .apply()
    }

    fun loadPrivacy(uid: String): LocalPrivacyPrefs {
        if (uid.isBlank()) return LocalPrivacyPrefs()
        return LocalPrivacyPrefs(
            sendReadReceipts = prefs.getBoolean(key(uid, "priv_receipts"), true),
            showTypingIndicator = prefs.getBoolean(key(uid, "priv_typing"), true),
            showOnlineStatus = prefs.getBoolean(key(uid, "priv_online"), true),
            avatarVisibility = com.novachat.model.AvatarVisibility.fromRaw(
                prefs.getString(key(uid, "priv_avatar_vis"), null)
            ),
            blockScreenshots = prefs.getBoolean(key(uid, "priv_flag_secure"), false)
        )
    }

    fun savePrivacy(uid: String, data: LocalPrivacyPrefs) {
        if (uid.isBlank()) return
        prefs.edit()
            .putBoolean(key(uid, "priv_receipts"), data.sendReadReceipts)
            .putBoolean(key(uid, "priv_typing"), data.showTypingIndicator)
            .putBoolean(key(uid, "priv_online"), data.showOnlineStatus)
            .putString(key(uid, "priv_avatar_vis"), data.avatarVisibility.name)
            .putBoolean(key(uid, "priv_flag_secure"), data.blockScreenshots)
            .apply()
    }

    fun loadDisappearingTimers(uid: String): Map<String, Long> {
        if (uid.isBlank()) return emptyMap()
        val raw = prefs.getString(key(uid, "disappearing_timers"), null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val out = LinkedHashMap<String, Long>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val convId = keys.next()
                val sec = root.optLong(convId, 0L)
                if (sec > 0L) out[convId] = sec
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun saveDisappearingTimers(uid: String, map: Map<String, Long>) {
        if (uid.isBlank()) return
        val root = JSONObject()
        map.forEach { (convId, sec) ->
            if (sec > 0L) root.put(convId, sec)
        }
        prefs.edit().putString(key(uid, "disappearing_timers"), root.toString()).apply()
    }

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

    fun loadStarredMessages(uid: String): List<com.novachat.model.StarredMessageItem> {
        if (uid.isBlank()) return emptyList()
        val raw = prefs.getString(key(uid, "starred_msgs"), null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = mutableListOf<com.novachat.model.StarredMessageItem>()
            for (idx in 0 until arr.length()) {
                val obj = arr.optJSONObject(idx) ?: continue
                val msgId = obj.optString("msgId")
                val convId = obj.optString("convId")
                if (msgId.isNotBlank() && convId.isNotBlank()) {
                    out += com.novachat.model.StarredMessageItem(
                        conversationId = convId,
                        chatName = obj.optString("chatName", "Conversa"),
                        messageId = msgId,
                        senderName = obj.optString("sender", "Contato"),
                        text = obj.optString("text"),
                        timeLabel = obj.optString("time"),
                        starredAtMs = obj.optLong("at", 0L)
                    )
                }
            }
            out.sortedByDescending { it.starredAtMs }
        }.getOrDefault(emptyList())
    }

    fun saveStarredMessages(uid: String, items: List<com.novachat.model.StarredMessageItem>) {
        if (uid.isBlank()) return
        val arr = JSONArray()
        items.take(200).forEach { item ->
            arr.put(
                JSONObject()
                    .put("convId", item.conversationId)
                    .put("chatName", item.chatName.take(60))
                    .put("msgId", item.messageId)
                    .put("sender", item.senderName.take(60))
                    .put("text", item.text.take(400))
                    .put("time", item.timeLabel)
                    .put("at", item.starredAtMs)
            )
        }
        prefs.edit().putString(key(uid, "starred_msgs"), arr.toString()).apply()
    }

    fun loadDrafts(uid: String): Map<String, String> {
        if (uid.isBlank()) return emptyMap()
        val raw = prefs.getString(key(uid, "drafts"), null) ?: return emptyMap()
        return runCatching {
            val root = JSONObject(raw)
            val out = LinkedHashMap<String, String>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val convId = keys.next()
                val text = root.optString(convId)
                if (text.isNotBlank()) out[convId] = text
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun saveDrafts(uid: String, drafts: Map<String, String>) {
        if (uid.isBlank()) return
        val root = JSONObject()
        drafts.forEach { (convId, text) ->
            if (text.isNotBlank()) root.put(convId, text.take(1000))
        }
        prefs.edit().putString(key(uid, "drafts"), root.toString()).apply()
    }

    fun clearForUser(uid: String) {
        if (uid.isBlank()) return
        prefs.edit()
            .remove(key(uid, "pinned"))
            .remove(key(uid, "archived"))
            .remove(key(uid, "muted"))
            .remove(key(uid, "blocked"))
            .remove(key(uid, "pinned_msgs"))
            .remove(key(uid, "lock_enabled"))
            .remove(key(uid, "lock_pin_hash"))
            .remove(key(uid, "lock_pin_salt"))
            .remove(key(uid, "lock_bio"))
            .remove(key(uid, "lock_timeout"))
            .remove(key(uid, "priv_receipts"))
            .remove(key(uid, "priv_typing"))
            .remove(key(uid, "priv_online"))
            .remove(key(uid, "priv_avatar_vis"))
            .remove(key(uid, "priv_flag_secure"))
            .remove(key(uid, "disappearing_timers"))
            .remove(key(uid, "starred_msgs"))
            .remove(key(uid, "drafts"))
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
