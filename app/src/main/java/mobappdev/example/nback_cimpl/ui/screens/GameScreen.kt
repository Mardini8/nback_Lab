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
import androidx.compose.ui.unit.dp
import mobappdev.example.nback_cimpl.ui.viewmodels.GameType
import mobappdev.example.nback_cimpl.ui.viewmodels.GameViewModel
import androidx.compose.material3.ButtonDefaults
import androidx.compose.ui.graphics.Color
import mobappdev.example.nback_cimpl.ui.viewmodels.FeedbackState
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import mobappdev.example.nback_cimpl.R

/**
 * Huvudkomponenten för spelskärmen
 */
@Composable
fun GameScreen(
    vm: GameViewModel,
) {
    val gameState by vm.gameState.collectAsState()
    val eventValue = gameState.eventValue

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
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize()
    ) {
        Icon(
            painter = painterResource(id = R.drawable.sound_on),
            contentDescription = "Audio Playing",
            modifier = Modifier
                .size(120.dp)
                .padding(bottom = 24.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "Listen to the audio",
            style = MaterialTheme.typography.headlineMedium
        )
        Text(
            text = "Press MATCH when you hear a repeat",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, start = 32.dp, end = 32.dp)
        )
    }
}