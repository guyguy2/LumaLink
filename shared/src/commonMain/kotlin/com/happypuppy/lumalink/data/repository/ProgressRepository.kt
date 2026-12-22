package com.happypuppy.lumalink.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import com.happypuppy.lumalink.domain.model.DailyResult
import com.happypuppy.lumalink.domain.model.GameProgress
import com.happypuppy.lumalink.domain.model.LevelProgress
import com.happypuppy.lumalink.platform.logW
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

interface ProgressRepository {
    val progress: Flow<GameProgress>
    suspend fun recordLevelCompletion(levelId: String, moves: Int, isPerfect: Boolean, hintsUsed: Int)
    suspend fun recordDailyCompletion(dateIso: String, moves: Int, isPerfect: Boolean, hintsUsed: Int)
    suspend fun resetAllProgress()
}

class DataStoreProgressRepository(
    private val dataStore: DataStore<Preferences>,
) : ProgressRepository {

    companion object {
        private const val TAG = "ProgressRepository"
    }

    private val json = Json { ignoreUnknownKeys = true }

    private object Keys {
        val SOLVED_LEVELS_JSON = stringPreferencesKey("solved_levels_json")
        val DAILY_RESULTS_JSON = stringPreferencesKey("daily_results_json")
        val TOTAL_MOVES = intPreferencesKey("total_moves")
        val TOTAL_HINTS = intPreferencesKey("total_hints")
    }

    override val progress: Flow<GameProgress> = dataStore.data.map { prefs ->
        val solved: Map<String, LevelProgress> = prefs[Keys.SOLVED_LEVELS_JSON]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, LevelProgress>>(raw) }
                .onFailure { logW(TAG, "Failed to decode solved levels", it) }
                .getOrDefault(emptyMap())
        } ?: emptyMap()

        val daily: Map<String, DailyResult> = prefs[Keys.DAILY_RESULTS_JSON]?.let { raw ->
            runCatching { json.decodeFromString<Map<String, DailyResult>>(raw) }
                .onFailure { logW(TAG, "Failed to decode daily results", it) }
                .getOrDefault(emptyMap())
        } ?: emptyMap()

        GameProgress(
            solvedLevels = solved,
            dailyResults = daily,
            totalMoves = prefs[Keys.TOTAL_MOVES] ?: 0,
            totalHintsUsed = prefs[Keys.TOTAL_HINTS] ?: 0,
        )
    }

    override suspend fun recordLevelCompletion(
        levelId: String,
        moves: Int,
        isPerfect: Boolean,
        hintsUsed: Int,
    ) {
        dataStore.edit { prefs ->
            val currentMap = prefs[Keys.SOLVED_LEVELS_JSON]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, LevelProgress>>(raw) }
                    .getOrDefault(emptyMap())
            }?.toMutableMap() ?: mutableMapOf()

            val existing = currentMap[levelId]
            val updated = if (existing == null) {
                LevelProgress(bestMoves = moves, isPerfect = isPerfect)
            } else {
                LevelProgress(
                    bestMoves = minOf(existing.bestMoves, moves),
                    isPerfect = existing.isPerfect || isPerfect,
                )
            }
            currentMap[levelId] = updated
            prefs[Keys.SOLVED_LEVELS_JSON] = json.encodeToString(currentMap)
            prefs[Keys.TOTAL_MOVES] = (prefs[Keys.TOTAL_MOVES] ?: 0) + moves
            prefs[Keys.TOTAL_HINTS] = (prefs[Keys.TOTAL_HINTS] ?: 0) + hintsUsed
        }
    }

    override suspend fun recordDailyCompletion(
        dateIso: String,
        moves: Int,
        isPerfect: Boolean,
        hintsUsed: Int,
    ) {
        dataStore.edit { prefs ->
            val currentMap = prefs[Keys.DAILY_RESULTS_JSON]?.let { raw ->
                runCatching { json.decodeFromString<Map<String, DailyResult>>(raw) }
                    .getOrDefault(emptyMap())
            }?.toMutableMap() ?: mutableMapOf()

            val existing = currentMap[dateIso]
            val updated = if (existing == null) {
                DailyResult(dateIso = dateIso, moves = moves, isPerfect = isPerfect)
            } else {
                DailyResult(
                    dateIso = dateIso,
                    moves = minOf(existing.moves, moves),
                    isPerfect = existing.isPerfect || isPerfect,
                )
            }
            currentMap[dateIso] = updated
            prefs[Keys.DAILY_RESULTS_JSON] = json.encodeToString(currentMap)
            prefs[Keys.TOTAL_MOVES] = (prefs[Keys.TOTAL_MOVES] ?: 0) + moves
            prefs[Keys.TOTAL_HINTS] = (prefs[Keys.TOTAL_HINTS] ?: 0) + hintsUsed
        }
    }

    override suspend fun resetAllProgress() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.SOLVED_LEVELS_JSON)
            prefs.remove(Keys.DAILY_RESULTS_JSON)
            prefs[Keys.TOTAL_MOVES] = 0
            prefs[Keys.TOTAL_HINTS] = 0
        }
    }
}
