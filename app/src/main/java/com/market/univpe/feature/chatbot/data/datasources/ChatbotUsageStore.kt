package com.market.univpe.feature.chatbot.data.datasources

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChatbotUsageStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun getDailyCount(uid: String, dateKey: String): Int {
        val key = buildKey(uid, dateKey)
        return prefs.getInt(key, 0)
    }

    fun increment(uid: String, dateKey: String): Int {
        val key = buildKey(uid, dateKey)
        val next = prefs.getInt(key, 0) + 1
        val editor = prefs.edit().putInt(key, next)

        // Purgar claves de días anteriores para evitar crecimiento indefinido
        prefs.all.keys
            .filter { it.startsWith(KEY_PREFIX) && !it.endsWith("_$dateKey") }
            .forEach { oldKey -> editor.remove(oldKey) }

        editor.apply()
        return next
    }

    private fun buildKey(uid: String, dateKey: String): String {
        val safeUid = uid.ifBlank { "anon" }
        return "${KEY_PREFIX}${safeUid}_$dateKey"
    }

    companion object {
        private const val PREFS_NAME = "chatbot_usage_prefs"
        private const val KEY_PREFIX = "usage_"
    }
}
