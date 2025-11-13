package mobappdev.example.nback_cimpl.ui.viewmodels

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
import mobappdev.example.nback_cimpl.data.GameSettings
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
    val gameSettings: StateFlow<GameSettings>

    fun setGameType(gameType: GameType)
    fun startGame()
    fun stopGame()
    fun checkMatch()
    fun checkAudioMatch()
    fun resetFeedbackState()
}

class GameVM(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val application: GameApplication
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

    private val _gameSettings = MutableStateFlow(GameSettings())
    override val gameSettings: StateFlow<GameSettings>
        get() = _gameSettings.asStateFlow()

    override val nBack: Int
        get() = _gameSettings.value.nBack
    private var job: Job? = null  // coroutine job for the game event
    private val eventInterval: Long
        get() = _gameSettings.value.eventInterval.toLong()

    private val nBackHelper = NBackHelper()  // Helper that generate the event array
    private var events = emptyArray<Int>()  // Array with all events
    private var audioEvents = emptyArray<Int>()

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    override fun setGameType(gameType: GameType) {
        // update the gametype in the gamestate
        _gameState.value = _gameState.value.copy(gameType = gameType)
    }

    override fun startGame() {
        job?.cancel()  // Cancel any existing game loop

        val settings = _gameSettings.value
        val totalEvents = settings.numberOfEvents
        val combinations = if (gameState.value.gameType == GameType.Audio) {
            settings.numberOfLetters
        } else {
            settings.gridSize * settings.gridSize
        }

        _gameState.value = _gameState.value.copy(
            eventValue = -1,
            audioEventValue = -1,
            currentEventIndex = -1,
            totalEvents = totalEvents,
            correctResponses = 0,
            correctAudioResponses = 0
        )
        _score.value = 0

        when (gameState.value.gameType) {
            GameType.Visual -> {
                events = nBackHelper.generateNBackString(
                    totalEvents,
                    combinations,
                    30,
                    settings.nBack
                ).toList().toTypedArray()
            }
            GameType.Audio -> {
                events = nBackHelper.generateNBackString(
                    totalEvents,
                    settings.numberOfLetters,
                    30,
                    settings.nBack
                ).toList().toTypedArray()
            }
            GameType.AudioVisual -> {
                events = nBackHelper.generateNBackString(
                    totalEvents,
                    settings.gridSize * settings.gridSize,
                    30,
                    settings.nBack
                ).toList().toTypedArray()
                audioEvents = nBackHelper.generateNBackString(
                    totalEvents,
                    settings.numberOfLetters,
                    30,
                    settings.nBack
                ).toList().toTypedArray()
            }
        }
        job = viewModelScope.launch {
            when (gameState.value.gameType) {
                GameType.Audio -> runAudioGame()
                GameType.AudioVisual -> runAudioVisualGame()
                GameType.Visual -> runVisualGame(events)
            }
        }
    }

    override fun stopGame() {
        job?.cancel()
        _gameState.value = _gameState.value.copy(
            eventValue = -1,
            audioEventValue = -1,
            currentEventIndex = -1
        )
    }

    override fun checkMatch() {
        if (job?.isActive == true && gameState.value.currentEventIndex >= nBack && !gameState.value.hasUserAttemptedMatch) {

            _gameState.value = _gameState.value.copy(hasUserAttemptedMatch = true)

            if (gameState.value.isMatchExpected) {
                _score.value += 1
                _gameState.value = _gameState.value.copy(
                    correctResponses = gameState.value.correctResponses + 1,
                    feedbackState = FeedbackState.NONE)
            } else {
                _score.value -= 1
                _gameState.value = _gameState.value.copy(
                    feedbackState = FeedbackState.INCORRECT_MATCH
                )

            }
        } else if (gameState.value.hasUserAttemptedMatch) {
        }
    }

    override fun checkAudioMatch() {
        if (job?.isActive == true && gameState.value.currentEventIndex >= nBack && !gameState.value.hasUserAttemptedAudioMatch) {

            _gameState.value = _gameState.value.copy(hasUserAttemptedAudioMatch = true)

            if (gameState.value.isAudioMatchExpected) {
                _score.value += 1
                _gameState.value = _gameState.value.copy(
                    correctAudioResponses = gameState.value.correctAudioResponses + 1,
                    feedbackState = FeedbackState.NONE
                )
            } else {
                _score.value -= 1
                _gameState.value = _gameState.value.copy(
                    feedbackState = FeedbackState.INCORRECT_MATCH
                )
            }
        } else if (gameState.value.hasUserAttemptedAudioMatch) {
        }
    }

    override fun resetFeedbackState() {
        _gameState.value = _gameState.value.copy(feedbackState = FeedbackState.NONE)
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = tts?.setLanguage(Locale.US)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                ttsReady = false
            } else {
                ttsReady = true
            }
        } else {
            ttsReady = false
        }
    }

    private fun speakLetter(position: Int) {
        if (!ttsReady || tts == null) {
            return
        }

        val numberOfLetters = _gameSettings.value.numberOfLetters
        val letters = ('A'..'Z').take(numberOfLetters).map { it.toString() }

        if (position in 1..numberOfLetters) {
            val letter = letters[position - 1]
            tts?.speak(letter, TextToSpeech.QUEUE_FLUSH, null, null)
        }
    }

    private suspend fun runAudioGame() {
        for (i in events.indices) {
            val event = events[i]

            val isMatch = i >= nBack && events[i] == events[i - nBack]

            _gameState.value = gameState.value.copy(
                eventValue = event,
                currentEventIndex = i,
                isMatchExpected = isMatch,
                hasUserAttemptedMatch = false
            )

            speakLetter(event)

            if (i >= nBack && gameState.value.isMatchExpected && !gameState.value.hasUserAttemptedMatch) {
                _score.value -= 1
            }

            delay(eventInterval)
        }

        if (gameState.value.correctResponses > _highscore.value) {
            viewModelScope.launch {
                userPreferencesRepository.saveHighScore(gameState.value.correctResponses)
            }
        }

        _gameState.value = _gameState.value.copy(eventValue = -1, currentEventIndex = -1)
    }

    override fun onCleared() {
        super.onCleared()
        tts?.stop()
        tts?.shutdown()
    }

    private suspend fun runVisualGame(events: Array<Int>){
        for (i in events.indices) {
            val event = events[i]

            val isMatch = i >= nBack && events[i] == events[i - nBack]

            _gameState.value = gameState.value.copy(
                eventValue = event,
                currentEventIndex = i,
                isMatchExpected = isMatch,
                hasUserAttemptedMatch = false
            )

            if (i >= nBack && gameState.value.isMatchExpected && !gameState.value.hasUserAttemptedMatch) {
                _score.value -= 1
            }

            delay(eventInterval)
        }

        if (gameState.value.correctResponses > _highscore.value) {
            viewModelScope.launch {
                userPreferencesRepository.saveHighScore(gameState.value.correctResponses)
            }
        }

        _gameState.value = _gameState.value.copy(eventValue = -1, currentEventIndex = -1)
    }

    private suspend fun runAudioVisualGame() {
        for (i in events.indices) {
            val visualEvent = events[i]
            val audioEvent = audioEvents[i]

            val isVisualMatch = i >= nBack && events[i] == events[i - nBack]
            val isAudioMatch = i >= nBack && audioEvents[i] == audioEvents[i - nBack]

            _gameState.value = gameState.value.copy(
                eventValue = visualEvent,
                audioEventValue = audioEvent,
                currentEventIndex = i,
                isMatchExpected = isVisualMatch,
                isAudioMatchExpected = isAudioMatch,
                hasUserAttemptedMatch = false,
                hasUserAttemptedAudioMatch = false
            )

            speakLetter(audioEvent)

            if (i >= nBack && gameState.value.isMatchExpected && !gameState.value.hasUserAttemptedMatch) {
                _score.value -= 1
            }

            if (i >= nBack && gameState.value.isAudioMatchExpected && !gameState.value.hasUserAttemptedAudioMatch) {
                _score.value -= 1
            }

            delay(eventInterval)
        }

        val totalCorrect = gameState.value.correctResponses + gameState.value.correctAudioResponses
        if (totalCorrect > _highscore.value) {
            viewModelScope.launch {
                userPreferencesRepository.saveHighScore(totalCorrect)
            }
        }

        _gameState.value = _gameState.value.copy(eventValue = -1, audioEventValue = -1, currentEventIndex = -1)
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

        viewModelScope.launch {
            userPreferencesRepository.gameSettings.collect {
                _gameSettings.value = it
            }
        }

        tts = TextToSpeech(application, this)
    }
}

// Class with the different game types
enum class GameType{
    Audio,
    Visual,
    AudioVisual
}

enum class FeedbackState {
    NONE,
    INCORRECT_MATCH,
}
data class GameState(
    // You can use this state to push values from the VM to your UI.
    val gameType: GameType = GameType.Visual,
    val eventValue: Int = -1,
    val audioEventValue: Int = -1,
    val currentEventIndex: Int = -1,
    val totalEvents: Int = 10,
    val isMatchExpected: Boolean = false,
    val isAudioMatchExpected: Boolean = false,
    val hasUserAttemptedMatch: Boolean = false,
    val hasUserAttemptedAudioMatch: Boolean = false,
    val correctResponses: Int = 0,
    val correctAudioResponses: Int = 0,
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
    override val gameSettings: StateFlow<GameSettings>
        get() = MutableStateFlow(GameSettings()).asStateFlow()

    override fun setGameType(gameType: GameType) {
    }

    override fun startGame() {
    }

    override fun stopGame() {
    }

    override fun checkMatch() {
    }

    override fun checkAudioMatch() {
    }

    override fun resetFeedbackState() {
    }
}