package mobappdev.example.nback_cimpl.data

import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

data class GameSettings(
    val nBack: Int = 2,
    val numberOfEvents: Int = 10,
    val eventInterval: Int = 2000, // millisekunder
    val gridSize: Int = 3, // 3x3 grid
    val numberOfLetters: Int = 9 // A-I
)

class UserPreferencesRepository (
    private val dataStore: DataStore<Preferences>
){
    private companion object {
        val HIGHSCORE = intPreferencesKey("highscore")
        val N_BACK = intPreferencesKey("n_back")
        val NUMBER_OF_EVENTS = intPreferencesKey("number_of_events")
        val EVENT_INTERVAL = intPreferencesKey("event_interval")
        val GRID_SIZE = intPreferencesKey("grid_size")
        val NUMBER_OF_LETTERS = intPreferencesKey("number_of_letters")
        const val TAG = "UserPreferencesRepo"
    }

    val highscore: Flow<Int> = dataStore.data
        .catch {
            if (it is IOException) {
                Log.e(TAG, "Error reading preferences", it)
                emit(emptyPreferences())
            } else {
                throw it
            }
        }
        .map { preferences ->
            preferences[HIGHSCORE] ?: 0
        }

    val gameSettings: Flow<GameSettings> = dataStore.data
        .catch {
            if (it is IOException) {
                Log.e(TAG, "Error reading preferences", it)
                emit(emptyPreferences())
            } else {
                throw it
            }
        }
        .map { preferences ->
            GameSettings(
                nBack = preferences[N_BACK] ?: 2,
                numberOfEvents = preferences[NUMBER_OF_EVENTS] ?: 10,
                eventInterval = preferences[EVENT_INTERVAL] ?: 2000,
                gridSize = preferences[GRID_SIZE] ?: 3,
                numberOfLetters = preferences[NUMBER_OF_LETTERS] ?: 9
            )
        }

    suspend fun saveHighScore(score: Int) {
        dataStore.edit { preferences ->
            preferences[HIGHSCORE] = score
        }
    }

    suspend fun saveGameSettings(settings: GameSettings) {
        dataStore.edit { preferences ->
            preferences[N_BACK] = settings.nBack
            preferences[NUMBER_OF_EVENTS] = settings.numberOfEvents
            preferences[EVENT_INTERVAL] = settings.eventInterval
            preferences[GRID_SIZE] = settings.gridSize
            preferences[NUMBER_OF_LETTERS] = settings.numberOfLetters
        }
    }
}