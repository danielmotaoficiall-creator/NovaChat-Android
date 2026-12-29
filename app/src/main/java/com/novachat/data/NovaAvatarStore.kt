package com.novachat.data

import android.content.Context
import java.io.File

/**
 * UID-isolated private storage for the signed-in user's own avatar photo.
 * Stored inside app-private filesDir and strictly deleted on sign-out or account deletion.
 */
class NovaAvatarStore(context: Context) {
    private val dir = File(context.applicationContext.filesDir, "user_avatars")

    private fun fileFor(uid: String): File {
        val safe = uid.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "user" }
        return File(dir, "$safe.jpg")
    }

    fun save(uid: String, bytes: ByteArray) {
        if (uid.isBlank() || bytes.isEmpty()) return
        runCatching {
            dir.mkdirs()
            fileFor(uid).writeBytes(bytes)
        }
    }

    fun load(uid: String): ByteArray? {
        if (uid.isBlank()) return null
        return runCatching {
            val f = fileFor(uid)
            if (f.exists() && f.length() > 0L) f.readBytes() else null
        }.getOrNull()
    }

    fun clear(uid: String) {
        if (uid.isBlank()) return
        runCatching { fileFor(uid).delete() }
    }
}
