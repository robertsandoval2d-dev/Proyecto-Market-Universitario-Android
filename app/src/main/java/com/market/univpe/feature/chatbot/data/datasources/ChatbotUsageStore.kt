package com.market.univpe.feature.chatbot.data.datasources

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatbotUsageStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDailyCount(uid: String, dateKey: String): Int {
        return prefs.getInt(buildKey(uid, dateKey), 0)
    }

    fun increment(uid: String, dateKey: String): Int {
        val key = buildKey(uid, dateKey)
        val next = prefs.getInt(key, 0) + 1
        val editor = prefs.edit().putInt(key, next)
        purgeStaleKeysOncePerDay(editor, dateKey)
        editor.apply()
        return next
    }

    fun decrement(uid: String, dateKey: String): Int {
        val key = buildKey(uid, dateKey)
        val next = (prefs.getInt(key, 0) - 1).coerceAtLeast(0)
        prefs.edit().putInt(key, next).apply()
        return next
    }

    /** Recorre `prefs.all` solo la primera vez que cambia la fecha, no en cada incremento. */
    private fun purgeStaleKeysOncePerDay(editor: SharedPreferences.Editor, dateKey: String) {
        if (prefs.getString(KEY_LAST_PURGE_DATE, null) == dateKey) return
        prefs.all.keys
            .filter { it.startsWith(KEY_PREFIX) && !it.endsWith("_$dateKey") }
            .forEach { oldKey -> editor.remove(oldKey) }
        editor.putString(KEY_LAST_PURGE_DATE, dateKey)
    }

    private fun buildKey(uid: String, dateKey: String): String {
        val safeUid = uid.ifBlank { "anon" }
        return "${KEY_PREFIX}${safeUid}_$dateKey"
    }

    companion object {
        private const val PREFS_NAME = "chatbot_usage_prefs"
        private const val KEY_PREFIX = "usage_"
        private const val KEY_LAST_PURGE_DATE = "meta_last_purge_date"
    }
}
