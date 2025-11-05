package mobappdev.example.nback_cimpl.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import mobappdev.example.nback_cimpl.ui.viewmodels.FakeVM
import mobappdev.example.nback_cimpl.ui.viewmodels.GameType
import mobappdev.example.nback_cimpl.ui.viewmodels.GameViewModel
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import mobappdev.example.nback_cimpl.ui.viewmodels.FeedbackState

/**
 * Huvudkomponenten för spelskärmen
 */
@Composable
fun GameScreen(
    vm: GameViewModel,
) {
    val gameState by vm.gameState.collectAsState()
    val eventValue = gameState.eventValue
    val score by vm.score.collectAsState()

    // NY KOD: Starta spelet automatiskt när skärmen visas
    LaunchedEffect(Unit) {
        vm.startGame()
    }

    val buttonColor by animateColorAsState(
        targetValue = when (gameState.feedbackState) {
            FeedbackState.INCORRECT_MATCH -> Color.Red // Röd färg vid felaktig gissning
            else -> MaterialTheme.colorScheme.primary // Standardfärg
        },
        animationSpec = tween(durationMillis = 300) // 300ms färgövergång
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // --- 1. Tillståndsinformation (Detaljerat krav) ---
        Text(
            text = "N-Back: ${vm.nBack} | Type: ${gameState.gameType.name}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        // Visar aktuell händelse/totala händelser
        Text(
            text = "Event: ${if (gameState.currentEventIndex == -1) 0 else gameState.currentEventIndex + 1}/${gameState.totalEvents}",
            style = MaterialTheme.typography.titleMedium
        )
        // Visar korrekta svar
        Text(
            text = "Correct Responses: ${gameState.correctResponses}",
            style = MaterialTheme.typography.titleMedium
        )
        // Visar nuvarande poäng
        Text(
            text = "Score: ${score}",
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // --- 2. Stimuli-visning (Visuell eller Auditiv) ---
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (gameState.gameType) {
                GameType.Visual -> VisualStimuliGrid(activePosition = eventValue)
                GameType.Audio -> AudioStimuliPlaceholder(eventValue)
                GameType.AudioVisual -> {
                    // För Basic Grade: Vi visar det visuella rutnätet även om det är dual-läge,
                    // men den fulla implementeringen av Audio/Visual görs i Higher Grade.
                    VisualStimuliGrid(activePosition = eventValue)
                }
            }
        }

        // --- 3. Match-knapp (Detaljerat krav) ---
        Button(
            onClick = {
                vm.checkMatch()

                // Återställ feedback-tillståndet direkt efter anrop till checkMatch.
                // Detta gör att knappen "blinkar" till rött och sedan återgår till standardfärg.
                if (gameState.feedbackState == FeedbackState.INCORRECT_MATCH) {
                    vm.resetFeedbackState()
                }
            },
            // NY KOD: Använd den animerade färgen
            colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 32.dp)
        ) {
            Text(text = "MATCH (N-BACK)")
        }
    }
}

// Komponent för att visa 3x3 rutnätet (oförändrad från Steg 2)
@Composable
fun VisualStimuliGrid(activePosition: Int) {
    val positions = (1..9).toList()

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.aspectRatio(1f)
    ) {
        items(positions) { position ->
            val isActive = position == activePosition

            val color by animateColorAsState(
                targetValue = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                animationSpec = tween(durationMillis = 500)
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .aspectRatio(1f)
                    .background(color, RoundedCornerShape(8.dp)),
                contentAlignment = Alignment.Center
            ) {
            }
        }
    }
}

// NY KOMPONENT: Platshållare för Auditiv Stimuli (Basic requirement)
@Composable
fun AudioStimuliPlaceholder(eventValue: Int) {
    val letters = listOf("A", "B", "C", "D", "E", "F", "G", "H", "I")
    val currentLetter = if (eventValue in 1..9) letters[eventValue - 1] else "..."

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Audio Stimuli:",
            style = MaterialTheme.typography.headlineSmall
        )
        Text(
            text = currentLetter,
            style = MaterialTheme.typography.displayLarge,
            modifier = Modifier.padding(vertical = 16.dp)
        )
        Text(
            text = "(Listening to letter: $currentLetter)",
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp)
        )
    }
}