package mobappdev.example.nback_cimpl

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import mobappdev.example.nback_cimpl.ui.screens.HomeScreen
import mobappdev.example.nback_cimpl.ui.theme.NBack_CImplTheme
import mobappdev.example.nback_cimpl.ui.viewmodels.GameVM
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.launch
import mobappdev.example.nback_cimpl.ui.screens.GameScreen
import mobappdev.example.nback_cimpl.ui.screens.SettingsScreen
/**
 * This is the MainActivity of the application
 *
 * Your navigation between the two (or more) screens should be handled here
 * For this application you need at least a homescreen (a start is already made for you)
 * and a gamescreen (you will have to make yourself, but you can use the same viewmodel)
 *
 * Date: 25-08-2023
 * Version: Version 1.0
 * Author: Yeetivity
 *
 */


// Definiera rutter för navigering
object Destinations {
    const val HOME_ROUTE = "home"
    const val GAME_ROUTE = "game"
    const val SETTINGS_ROUTE = "settings"
}


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            NBack_CImplTheme {
                // A surface container using the 'background' color from the theme
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Instantiate the viewmodel
                    val gameViewModel: GameVM = viewModel(
                        factory = GameVM.Factory
                    )

                    // Skapa NavController
                    val navController = rememberNavController()
                    val scope = rememberCoroutineScope()
                    val settings by gameViewModel.gameSettings.collectAsState()

                    NavHost(
                        navController = navController,
                        startDestination = Destinations.HOME_ROUTE
                    ) {
                        // Hemskärmen
                        composable(Destinations.HOME_ROUTE) {
                            HomeScreen(
                                vm = gameViewModel,
                                navigateToGame = {
                                    navController.navigate(Destinations.GAME_ROUTE)
                                },
                                navigateToSettings = {
                                    navController.navigate(Destinations.SETTINGS_ROUTE)
                                }
                            )
                        }

                        // Spelskärmen
                        composable(Destinations.GAME_ROUTE) {
                            GameScreen(
                                vm = gameViewModel,
                                onNavigateHome = {
                                    navController.popBackStack() // Går tillbaka till föregående skärm (HomeScreen)
                                }                            )
                        }
                        composable(Destinations.SETTINGS_ROUTE) {
                            SettingsScreen(
                                currentSettings = settings,
                                onSaveSettings = { newSettings ->
                                    scope.launch {
                                        (application as GameApplication)
                                            .userPreferencesRespository
                                            .saveGameSettings(newSettings)
                                    }
                                },
                                onNavigateBack = {
                                    navController.popBackStack()
                                }
                            )
                        }

                    }
                }
            }
        }
    }
}