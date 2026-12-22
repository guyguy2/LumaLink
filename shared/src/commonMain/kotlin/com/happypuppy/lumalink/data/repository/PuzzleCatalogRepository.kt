package com.happypuppy.lumalink.data.repository

import com.happypuppy.lumalink.domain.engine.PuzzleCodec
import com.happypuppy.lumalink.domain.model.PackCatalog
import com.happypuppy.lumalink.domain.model.PuzzleLevel
import com.happypuppy.lumalink.resources.Res
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

interface PuzzleCatalogRepository {
    suspend fun getPackCatalog(): PackCatalog
    suspend fun getDailyPool(): List<PuzzleLevel>
}

class ResourcePuzzleCatalogRepository : PuzzleCatalogRepository {

    private val mutex = Mutex()
    private var cachedCatalog: PackCatalog? = null
    private var cachedDailyPool: List<PuzzleLevel>? = null

    override suspend fun getPackCatalog(): PackCatalog {
        cachedCatalog?.let { return it }
        return mutex.withLock {
            cachedCatalog?.let { return it }
            val jsonText = Res.readBytes("files/packs.json").decodeToString()
            PuzzleCodec.decodePacks(jsonText).also { cachedCatalog = it }
        }
    }

    override suspend fun getDailyPool(): List<PuzzleLevel> {
        cachedDailyPool?.let { return it }
        return mutex.withLock {
            cachedDailyPool?.let { return it }
            val jsonText = Res.readBytes("files/daily_pool.json").decodeToString()
            PuzzleCodec.decodeDailyPool(jsonText).also { cachedDailyPool = it }
        }
    }
}
