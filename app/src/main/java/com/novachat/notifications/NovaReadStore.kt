package com.novachat.notifications

import android.content.Context

class NovaReadStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("novachat_read_state", Context.MODE_PRIVATE)

    fun loadAll(uid: String): Map<String, Long> {
        if (uid.isBlank()) return emptyMap()
        val prefix = "${uid}_"
        val out = mutableMapOf<String, Long>()
        prefs.all.forEach { (k, v) ->
            if (k.startsWith(prefix) && v is Long) {
                out[k.removePrefix(prefix)] = v
            }
        }
        return out
    }

    fun markRead(uid: String, conversationId: String, timestampMs: Long) {
        if (uid.isBlank() || conversationId.isBlank()) return
        prefs.edit().putLong("${uid}_$conversationId", timestampMs).apply()
    }
}
