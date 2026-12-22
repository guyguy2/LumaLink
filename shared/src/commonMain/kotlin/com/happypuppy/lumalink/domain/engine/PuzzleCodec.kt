package com.happypuppy.lumalink.domain.engine

import com.happypuppy.lumalink.domain.model.EndpointPair
import com.happypuppy.lumalink.domain.model.GridPos
import com.happypuppy.lumalink.domain.model.PackCatalog
import com.happypuppy.lumalink.domain.model.PackInfo
import com.happypuppy.lumalink.domain.model.PuzzleLevel
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

object PuzzleCodec {

    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun decodePacks(jsonString: String): PackCatalog {
        val file = json.decodeFromString(PacksFileDto.serializer(), jsonString)
        val packs = ArrayList<PackInfo>(file.packs.size)
        val levelsByPack = LinkedHashMap<String, List<PuzzleLevel>>(file.packs.size)

        for (packDto in file.packs) {
            val levels = packDto.levels.mapIndexed { idx, levelDto ->
                levelDto.toPuzzleLevel(packId = packDto.id, index = idx)
            }
            packs.add(
                PackInfo(
                    id = packDto.id,
                    nameKey = packDto.nameKey,
                    gridSize = packDto.gridSize,
                    levelCount = levels.size,
                ),
            )
            levelsByPack[packDto.id] = levels
        }

        return PackCatalog(packs = packs, levelsByPack = levelsByPack)
    }

    fun decodeDailyPool(jsonString: String): List<PuzzleLevel> {
        val file = json.decodeFromString(DailyPoolFileDto.serializer(), jsonString)
        return file.levels.mapIndexed { idx, levelDto ->
            levelDto.toPuzzleLevel(packId = "daily", index = idx)
        }
    }

    private fun LevelDto.toPuzzleLevel(packId: String, index: Int): PuzzleLevel {
        val pairs = ArrayList<EndpointPair>(s.size)
        val solution = LinkedHashMap<Int, List<GridPos>>(s.size)
        for ((colorId, flatPath) in s.withIndex()) {
            val positions = flatPath.map { GridPos.fromFlatIndex(it, n) }
            pairs.add(
                EndpointPair(
                    colorId = colorId,
                    start = positions.first(),
                    end = positions.last(),
                ),
            )
            solution[colorId] = positions
        }
        return PuzzleLevel(
            id = id,
            packId = packId,
            index = index,
            size = n,
            pairs = pairs,
            solution = solution,
            difficultyScore = d,
        )
    }

    @Serializable
    private data class PacksFileDto(
        val version: Int,
        val packs: List<PackDto>,
    )

    @Serializable
    private data class PackDto(
        val id: String,
        val nameKey: String,
        val gridSize: Int,
        val levels: List<LevelDto>,
    )

    @Serializable
    private data class DailyPoolFileDto(
        val version: Int,
        val levels: List<LevelDto>,
    )

    @Serializable
    private data class LevelDto(
        val id: String,
        val n: Int,
        val d: Int,
        val s: List<List<Int>>,
    )
}
