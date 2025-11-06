package mobappdev.example.nback_cimpl.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import mobappdev.example.nback_cimpl.GameApplication
import mobappdev.example.nback_cimpl.NBackHelper
import mobappdev.example.nback_cimpl.data.UserPreferencesRepository

import android.speech.tts.TextToSpeech
import android.speech.tts.TextToSpeech.OnInitListener
import java.util.Locale

/**
 * This is the GameViewModel.
 *
 * It is good practice to first make an interface, which acts as the blueprint
 * for your implementation. With this interface we can create fake versions
 * of the viewmodel, which we can use to test other parts of our app that depend on the VM.
 *
 * Our viewmodel itself has functions to start a game, to specify a gametype,
 * and to check if we are having a match
 *
 * Date: 25-08-2023
 * Version: Version 1.0
 * Author: Yeetivity
 *
 */


interface GameViewModel {
    val gameState: StateFlow<GameState>
    val score: StateFlow<Int>
    val highscore: StateFlow<Int>
    val nBack: Int

    fun setGameType(gameType: GameType)
    fun startGame()

    fun checkMatch()

    fun resetFeedbackState()
}

class GameVM(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val application: GameApplication // NY: Behöver application context för TTS
): GameViewModel, ViewModel(), OnInitListener {
    private val _gameState = MutableStateFlow(GameState())
    override val gameState: StateFlow<GameState>
        get() = _gameState.asStateFlow()

    private val _score = MutableStateFlow(0)
    override val score: StateFlow<Int>
        get() = _score

    private val _highscore = MutableStateFlow(0)
    override val highscore: StateFlow<Int>
        get() = _highscore

    // nBack is currently hardcoded
    override val nBack: Int = 2

    private var job: Job? = null  // coroutine job for the game event
    private val eventInterval: Long = 2000L  // 2000 ms (2s)

    private val nBackHelper = NBackHelper()  // Helper that generate the event array
    private var events = emptyArray<Int>()  // Array with all events

    // NY KOD: TTS-implementation
    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun setGameType(gameType: GameType) {
        // update the gametype in the gamestate
        _gameState.value = _gameState.value.copy(gameType = gameType)
    }

    override fun startGame() {
        job?.cancel()  // Cancel any existing game loop

        val totalEvents = 10 // Hårdkodat värde för Basic grade, baserat på det befintliga skeleton-koden

        // Återställer tillståndet vid start av nytt spel
        _gameState.value = _gameState.value.copy(
            eventValue = -1,
            currentEventIndex = -1,
            totalEvents = totalEvents,
            correctResponses = 0
        )
        _score.value = 0

        // Get the events from our C-model (returns IntArray, so we need to convert to Array<Int>)
        events = nBackHelper.generateNBackString(10, 9, 30, nBack).toList().toTypedArray()  // Todo Higher Grade: currently the size etc. are hardcoded, make these based on user input
        Log.d("GameVM", "The following sequence was generated: ${events.contentToString()}")

        job = viewModelScope.launch {
            when (gameState.value.gameType) {
                GameType.Audio -> runAudioGame()
                GameType.AudioVisual -> runAudioVisualGame()
                GameType.Visual -> runVisualGame(events)
            }
        }
    }

    override fun checkMatch() {
        // Kontrollera att spelet är igång och att vi är efter n-back-positionen
        if (job?.isActive == true && gameState.value.currentEventIndex >= nBack && !gameState.value.hasUserAttemptedMatch) {

            // Markera att användaren har försökt matcha den här händelsen
            _gameState.value = _gameState.value.copy(hasUserAttemptedMatch = true)

            // KONTROLL:
            if (gameState.value.isMatchExpected) {
                // Rätt gissning: Match förväntades OCH användaren tryckte
                _score.value += 1
                _gameState.value = _gameState.value.copy(
                    correctResponses = gameState.value.correctResponses + 1,
                    feedbackState = FeedbackState.NONE) // Se till att det är NONE vid korrekt gissning
                Log.d("GameVM", "Correct Match!")
            } else {
                // Fel gissning: Ingen match förväntades, men användaren tryckte
                // Använder poängavdrag som "Non-offensive feedback" [cite: 127]
                _score.value -= 1
                _gameState.value = _gameState.value.copy(
                    feedbackState = FeedbackState.INCORRECT_MATCH // SÄTT FEEDBACK TILL INCORRECT
                )
                Log.d("GameVM", "Incorrect Match: No match expected. Penalty applied.")

                // OBS! För mer visuell feedback (animering av knapp t.ex.) behöver du
                // ett nytt StateFlow som GameScreen kan observera.
            }
        } else if (gameState.value.hasUserAttemptedMatch) {
            Log.d("GameVM", "Already attempted match for this event.")
        }
    }

    // NY FUNKTION: För att återställa feedback-tillståndet efter animationen
    override fun resetFeedbackState() {
        _gameState.value = _gameState.value.copy(feedbackState = FeedbackState.NONE)
    }

    // NY: TTS callback
    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                Log.e("GameVM", "TTS language not supported")
                ttsReady = false
            } else {
                ttsReady = true
                Log.d("GameVM", "TTS initialized successfully")
            }
        } else {
            Log.e("GameVM", "TTS initialization failed")
            ttsReady = false
        }
    }

    // NY: Funktion för att spela upp ljud
    private fun speakLetter(position: Int) {
        if (!ttsReady || tts == null) {
            Log.w("GameVM", "TTS not ready")
            return
        }

        // Mappar position 1-9 till bokstäver A-I
        val letters = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I")
        if (position in 1..9) {
            val letter = letters[position - 1]
            tts?.speak(letter, TextToSpeech.QUEUE_FLUSH, null, null)
            Log.d("GameVM", "Speaking letter: $letter")
        }
    }

    // NY FUNKTION: runAudioGame
    private suspend fun runAudioGame() {
        // Denna loop driver det auditiva spelet
        for (i in events.indices) {
            val event = events[i]

            // 1. Kontrollera matchningsförväntan
            val isMatch = i >= nBack && events[i] == events[i - nBack]

            _gameState.value = gameState.value.copy(
                eventValue = event,
                currentEventIndex = i,
                isMatchExpected = isMatch,
                hasUserAttemptedMatch = false
                // eventValue kan lämnas okonfigurerad då vi inte visar visuell stimuli
            )

            // TODO: Spela upp ljudet för 'event' (t.ex. bokstav 1-9)
            speakLetter(event)

            // 2. Kontrollera om match missades (gäller för event efter n-back-positionen)
            if (i >= nBack && gameState.value.isMatchExpected && !gameState.value.hasUserAttemptedMatch) {
                // Missad match (True Negative) - Användaren tryckte inte när de skulle
                _score.value -= 1 // Ger negativ feedback/poängavdrag
                Log.d("GameVM", "Missed Match! Penalty applied.")
            }

            delay(eventInterval)
        }

        // Uppdatera highscore baserat på correctResponses
        if (gameState.value.correctResponses > _highscore.value) {
            viewModelScope.launch {
                userPreferencesRepository.saveHighScore(gameState.value.correctResponses)
            }
        }

        // Återställ tillståndet efter spelet
        _gameState.value = _gameState.value.copy(eventValue = -1, currentEventIndex = -1)
    }

    // NY: Städa upp TTS när ViewModel förstörs
    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
    }

    // UPPDATERAD FUNKTION: runVisualGame
    private suspend fun runVisualGame(events: Array<Int>){
        for (i in events.indices) {
            val event = events[i]

            // 1. Kontrollera matchningsförväntan
            val isMatch = i >= nBack && events[i] == events[i - nBack]

            _gameState.value = gameState.value.copy(
                eventValue = event,
                currentEventIndex = i,
                isMatchExpected = isMatch,
                hasUserAttemptedMatch = false
            )

            // 2. Kontrollera om match missades (gäller för event efter n-back-positionen)
            if (i >= nBack && gameState.value.isMatchExpected && !gameState.value.hasUserAttemptedMatch) {
                // Missad match (True Negative) - Användaren tryckte inte när de skulle
                _score.value -= 1 // Ger negativ feedback/poängavdrag
                Log.d("GameVM", "Missed Match! Penalty applied.")
            }

            delay(eventInterval)
        }

        // Uppdatera highscore baserat på correctResponses
        if (gameState.value.correctResponses > _highscore.value) {
            viewModelScope.launch {
                userPreferencesRepository.saveHighScore(gameState.value.correctResponses)
            }
        }

        // Slut på spelet
        _gameState.value = _gameState.value.copy(eventValue = -1, currentEventIndex = -1)
    }

    private fun runAudioVisualGame(){
        // Todo: Make work for Higher grade
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val application = (this[APPLICATION_KEY] as GameApplication)
                GameVM(application.userPreferencesRespository, application)
            }
        }
    }

    init {
        // Code that runs during creation of the vm
        viewModelScope.launch {
            userPreferencesRepository.highscore.collect {
                _highscore.value = it
            }
        }
        // NY: Initiera TTS
        tts = TextToSpeech(application, this)
    }
}

// Class with the different game types
enum class GameType{
    Audio,
    Visual,
    AudioVisual
}

// NY ENUM: För att hantera visuell feedback
enum class FeedbackState {
    NONE,
    INCORRECT_MATCH, // Användaren tryckte på match-knappen när det inte var en match
}
data class GameState(
    // Du kan använda detta tillstånd för att skicka värden från VM till ditt UI.
    val gameType: GameType = GameType.Visual,  // Typ av spelet
    val eventValue: Int = -1,  // Värdet på array-strängen (används för Visuell stimuli)
    val currentEventIndex: Int = -1, // NY: Spåra aktuell händelse (t.ex. 0 till 9)
    val totalEvents: Int = 10,       // NY: Totalt antal händelser i omgången
    val isMatchExpected: Boolean = false, // NY: Är en match förväntad just nu?
    val hasUserAttemptedMatch: Boolean = false, // NY: Har användaren redan försökt matcha den här händelsen?
    val correctResponses: Int = 0,    // NY: Antal korrekta svar
    val feedbackState: FeedbackState = FeedbackState.NONE,
)

class FakeVM: GameViewModel{
    override val gameState: StateFlow<GameState>
        get() = MutableStateFlow(GameState()).asStateFlow()
    override val score: StateFlow<Int>
        get() = MutableStateFlow(2).asStateFlow()
    override val highscore: StateFlow<Int>
        get() = MutableStateFlow(42).asStateFlow()
    override val nBack: Int
        get() = 2

    override fun setGameType(gameType: GameType) {
    }

    override fun startGame() {
    }

    override fun checkMatch() {
    }

    override fun resetFeedbackState() {
    }
}