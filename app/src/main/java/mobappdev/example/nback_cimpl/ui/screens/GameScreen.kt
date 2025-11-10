package mobappdev.example.nback_cimpl.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.unit.dp

/**
 * Huvudkomponenten för spelskärmen
 */
@Composable
fun GameScreen(
    vm: GameViewModel,
    onNavigateHome: () -> Unit
) {
    val gameState by vm.gameState.collectAsState()
    val eventValue = gameState.eventValue

    LaunchedEffect(Unit) {
        vm.startGame()
    }

    val buttonColor by animateColorAsState(
        targetValue = when (gameState.feedbackState) {
            FeedbackState.INCORRECT_MATCH -> Color.Red
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(durationMillis = 300)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "N-Back: ${vm.nBack} | Type: ${gameState.gameType.name}",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "Event: ${if (gameState.currentEventIndex == -1) 0 else gameState.currentEventIndex + 1}/${gameState.totalEvents}",
            style = MaterialTheme.typography.titleMedium
        )

        // Visa olika stats beroende på gameType
        when (gameState.gameType) {
            GameType.AudioVisual -> {
                Text(
                    text = "Visual Correct: ${gameState.correctResponses}",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = "Audio Correct: ${gameState.correctAudioResponses}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
            else -> {
                Text(
                    text = "Correct Responses: ${gameState.correctResponses}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(bottom = 16.dp)
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            when (gameState.gameType) {
                GameType.Visual -> VisualStimuliGrid(
                    activePosition = eventValue,
                    gridSize = vm.gameSettings.collectAsState().value.gridSize
                )
                GameType.Audio -> AudioStimuliPlaceholder(eventValue)
                GameType.AudioVisual -> {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.7f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            VisualStimuliGrid(
                                activePosition = eventValue,
                                gridSize = vm.gameSettings.collectAsState().value.gridSize
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(0.3f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.sound_on),
                                    contentDescription = "Audio Playing",
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(16.dp))
                                Text(
                                    text = "Listening...",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                        }
                    }
                }
            }
        }

        // Knappar
        when (gameState.gameType) {
            GameType.AudioVisual -> {
                // Två knappar för dual-mode
                Button(
                    onClick = {
                        vm.checkMatch()
                        if (gameState.feedbackState == FeedbackState.INCORRECT_MATCH) {
                            vm.resetFeedbackState()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp)
                ) {
                    Text(text = "VISUAL MATCH")
                }

                Button(
                    onClick = {
                        vm.checkAudioMatch()
                        if (gameState.feedbackState == FeedbackState.INCORRECT_MATCH) {
                            vm.resetFeedbackState()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Text(text = "AUDIO MATCH")
                }
            }
            else -> {
                // En knapp för single-mode
                Button(
                    onClick = {
                        vm.checkMatch()
                        if (gameState.feedbackState == FeedbackState.INCORRECT_MATCH) {
                            vm.resetFeedbackState()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = buttonColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 32.dp)
                ) {
                    Text(text = "MATCH (N-BACK)")
                }
            }
        }
        // NY KOD: Back to Home knapp
        OutlinedButton(
            onClick = {
                vm.stopGame() // Stoppa spelet först
                onNavigateHome() // Sedan navigera
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 16.dp)
        ) {
            Text(text = "Back to Home")
        }
    }
}

@Composable
fun VisualStimuliGrid(activePosition: Int, gridSize: Int = 3) {
    val totalPositions = gridSize * gridSize
    val positions = (1..totalPositions).toList()

    LazyVerticalGrid(
        columns = GridCells.Fixed(gridSize),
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