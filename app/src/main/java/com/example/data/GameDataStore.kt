package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.ControlMode
import com.example.domain.model.GameSettings
import com.example.domain.model.LevelProgress
import com.example.domain.model.TOTAL_LEVELS
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tilt_quest_prefs")

class GameDataStore(private val context: Context) {

    private object Keys {
        val SENSITIVITY = floatPreferencesKey("sensitivity")
        val CAL_OFFSET_X = floatPreferencesKey("cal_offset_x")
        val CAL_OFFSET_Y = floatPreferencesKey("cal_offset_y")
        val IS_CALIBRATED = booleanPreferencesKey("is_calibrated")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SHAKE_TO_RESTART = booleanPreferencesKey("shake_to_restart")
        val AUTO_PAUSE = booleanPreferencesKey("auto_pause")
        val KEEP_SCREEN_AWAKE = booleanPreferencesKey("keep_screen_awake")
        val CONTROL_MODE = stringPreferencesKey("control_mode")
        val HIGHEST_UNLOCKED = intPreferencesKey("highest_unlocked_level")

        fun bestStars(levelId: Int) = intPreferencesKey("best_stars_$levelId")
        fun bestTime(levelId: Int) = floatPreferencesKey("best_time_$levelId")
    }

    val settingsFlow: Flow<GameSettings> = context.dataStore.data.map { prefs ->
        GameSettings(
            sensitivity = (prefs[Keys.SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 2.5f),
            calibrationOffsetX = prefs[Keys.CAL_OFFSET_X] ?: 0f,
            calibrationOffsetY = prefs[Keys.CAL_OFFSET_Y] ?: 0f,
            isCalibrated = prefs[Keys.IS_CALIBRATED] ?: false,
            soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            shakeToRestart = prefs[Keys.SHAKE_TO_RESTART] ?: true,
            autoPauseOnBackground = prefs[Keys.AUTO_PAUSE] ?: true,
            keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
            controlMode = parseControlMode(prefs[Keys.CONTROL_MODE]),
        )
    }

    private fun parseControlMode(raw: String?): ControlMode {
        return ControlMode.entries.firstOrNull { it.name == raw } ?: ControlMode.BUTTONS
    }

    val progressFlow: Flow<List<LevelProgress>> = context.dataStore.data.map { prefs ->
        val highestUnlocked = (prefs[Keys.HIGHEST_UNLOCKED] ?: 1).coerceIn(1, TOTAL_LEVELS)
        (1..TOTAL_LEVELS).map { id ->
            val time = prefs[Keys.bestTime(id)]
            LevelProgress(
                levelId = id,
                unlocked = id <= highestUnlocked,
                bestStars = (prefs[Keys.bestStars(id)] ?: 0).coerceIn(0, 3),
                bestTimeSeconds = if (time != null && time > 0f) time else null,
            )
        }
    }

    suspend fun updateSettings(transform: (GameSettings) -> GameSettings) {
        context.dataStore.edit { prefs ->
            val current = GameSettings(
                sensitivity = (prefs[Keys.SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 2.5f),
                calibrationOffsetX = prefs[Keys.CAL_OFFSET_X] ?: 0f,
                calibrationOffsetY = prefs[Keys.CAL_OFFSET_Y] ?: 0f,
                isCalibrated = prefs[Keys.IS_CALIBRATED] ?: false,
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                shakeToRestart = prefs[Keys.SHAKE_TO_RESTART] ?: true,
                autoPauseOnBackground = prefs[Keys.AUTO_PAUSE] ?: true,
                keepScreenAwake = prefs[Keys.KEEP_SCREEN_AWAKE] ?: true,
                controlMode = parseControlMode(prefs[Keys.CONTROL_MODE]),
            )
            val updated = transform(current)
            prefs[Keys.SENSITIVITY] = updated.sensitivity.coerceIn(0.5f, 2.5f)
            prefs[Keys.CAL_OFFSET_X] = updated.calibrationOffsetX
            prefs[Keys.CAL_OFFSET_Y] = updated.calibrationOffsetY
            prefs[Keys.IS_CALIBRATED] = updated.isCalibrated
            prefs[Keys.SOUND_ENABLED] = updated.soundEnabled
            prefs[Keys.HAPTICS_ENABLED] = updated.hapticsEnabled
            prefs[Keys.SHAKE_TO_RESTART] = updated.shakeToRestart
            prefs[Keys.AUTO_PAUSE] = updated.autoPauseOnBackground
            prefs[Keys.KEEP_SCREEN_AWAKE] = updated.keepScreenAwake
            prefs[Keys.CONTROL_MODE] = updated.controlMode.name
        }
    }

    suspend fun recordLevelCompletion(
        levelId: Int,
        starsEarned: Int,
        completionTimeSeconds: Float,
    ): Boolean {
        var isNewRecord = false
        context.dataStore.edit { prefs ->
            val prevStars = prefs[Keys.bestStars(levelId)] ?: 0
            if (starsEarned > prevStars) {
                prefs[Keys.bestStars(levelId)] = starsEarned
            }
            val prevBestTime = prefs[Keys.bestTime(levelId)]
            if (prevBestTime == null || prevBestTime <= 0f || completionTimeSeconds < prevBestTime) {
                prefs[Keys.bestTime(levelId)] = completionTimeSeconds
                isNewRecord = true
            }
            val currentUnlocked = prefs[Keys.HIGHEST_UNLOCKED] ?: 1
            val nextLevel = (levelId + 1).coerceAtMost(TOTAL_LEVELS)
            if (nextLevel > currentUnlocked) {
                prefs[Keys.HIGHEST_UNLOCKED] = nextLevel
            }
        }
        return isNewRecord
    }

    suspend fun resetProgress() {
        context.dataStore.edit { prefs ->
            prefs[Keys.HIGHEST_UNLOCKED] = 1
            for (id in 1..TOTAL_LEVELS) {
                prefs.remove(Keys.bestStars(id))
                prefs.remove(Keys.bestTime(id))
            }
        }
    }
}
