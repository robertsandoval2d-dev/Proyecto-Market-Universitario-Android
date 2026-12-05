package com.market.univpe.feature.business.data.repositories

import com.market.univpe.feature.business.domain.models.ProductDraft
import com.market.univpe.feature.business.domain.repositories.ProductDraftStore
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProductDraftStoreImpl @Inject constructor() : ProductDraftStore {

    private data class StoredDraft(
        val draft: ProductDraft,
        val createdAtMillis: Long
    )

    private val lock = Any()
    private val entries = LinkedHashMap<String, StoredDraft>()

    override fun put(draft: ProductDraft): String {
        val now = System.currentTimeMillis()
        val id = UUID.randomUUID().toString().replace("-", "").take(8)
        synchronized(lock) {
            pruneExpiredLocked(now)
            while (entries.size >= MAX_ENTRIES) {
                val oldestKey = entries.keys.firstOrNull() ?: break
                entries.remove(oldestKey)
            }
            entries[id] = StoredDraft(draft = draft, createdAtMillis = now)
        }
        return id
    }

    override fun consume(draftId: String): ProductDraft? {
        if (draftId.isBlank()) return null
        val now = System.currentTimeMillis()
        synchronized(lock) {
            pruneExpiredLocked(now)
            val stored = entries.remove(draftId) ?: return null
            return if (now - stored.createdAtMillis <= TTL_MILLIS) {
                stored.draft
            } else {
                null
            }
        }
    }

    private fun pruneExpiredLocked(nowMillis: Long) {
        val iterator = entries.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next()
            if (nowMillis - entry.value.createdAtMillis > TTL_MILLIS) {
                iterator.remove()
            }
        }
    }

    companion object {
        private const val TTL_MILLIS = 10 * 60 * 1000L // 10 minutos
        private const val MAX_ENTRIES = 3
    }
}
