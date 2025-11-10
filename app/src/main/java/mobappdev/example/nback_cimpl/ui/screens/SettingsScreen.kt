package mobappdev.example.nback_cimpl.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import mobappdev.example.nback_cimpl.data.GameSettings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentSettings: GameSettings,
    onSaveSettings: (GameSettings) -> Unit,
    onNavigateBack: () -> Unit
) {
    var nBack by remember { mutableStateOf(currentSettings.nBack) }
    var numberOfEvents by remember { mutableStateOf(currentSettings.numberOfEvents) }
    var eventInterval by remember { mutableStateOf(currentSettings.eventInterval / 1000) } // Visa i sekunder
    var gridSize by remember { mutableStateOf(currentSettings.gridSize) }
    var numberOfLetters by remember { mutableStateOf(currentSettings.numberOfLetters) }

    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            SmallTopAppBar(
                title = { Text("Settings") }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Game Settings",
                style = MaterialTheme.typography.headlineMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // N-Back Value
            SettingSlider(
                label = "N-Back Value: $nBack",
                value = nBack.toFloat(),
                onValueChange = { nBack = it.toInt() },
                valueRange = 1f..5f,
                steps = 3
            )

            // Number of Events
            SettingSlider(
                label = "Events in Round: $numberOfEvents",
                value = numberOfEvents.toFloat(),
                onValueChange = { numberOfEvents = it.toInt() },
                valueRange = 5f..30f,
                steps = 24
            )

            // Event Interval
            SettingSlider(
                label = "Time Between Events: $eventInterval seconds",
                value = eventInterval.toFloat(),
                onValueChange = { eventInterval = it.toInt() },
                valueRange = 1f..5f,
                steps = 3
            )

            // Grid Size
            SettingSlider(
                label = "Grid Size: ${gridSize}x$gridSize",
                value = gridSize.toFloat(),
                onValueChange = { gridSize = it.toInt() },
                valueRange = 3f..5f,
                steps = 1
            )

            // Number of Letters
            SettingSlider(
                label = "Number of Spoken Letters: $numberOfLetters",
                value = numberOfLetters.toFloat(),
                onValueChange = { numberOfLetters = it.toInt() },
                valueRange = 5f..26f,
                steps = 20
            )

            Spacer(modifier = Modifier.weight(1f))

            // Save Button
            Button(
                onClick = {
                    val newSettings = GameSettings(
                        nBack = nBack,
                        numberOfEvents = numberOfEvents,
                        eventInterval = eventInterval * 1000, // Konvertera tillbaka till ms
                        gridSize = gridSize,
                        numberOfLetters = numberOfLetters
                    )
                    onSaveSettings(newSettings)
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            message = "Settings saved!",
                            duration = SnackbarDuration.Short
                        )
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text("Save Settings")
            }

            // Back Button
            OutlinedButton(
                onClick = onNavigateBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Back to Home")
            }
        }
    }
}

@Composable
fun SettingSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    valueRange: ClosedFloatingPointRange<Float>,
    steps: Int
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            steps = steps
        )
    }
}