package com.snowboardtactics.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.snowboardtactics.app.data.model.Language
import com.snowboardtactics.app.data.repository.LanguageManager
import com.snowboardtactics.app.ui.screens.SettingsScreen
import com.snowboardtactics.app.ui.screens.TacticDetailScreen
import com.snowboardtactics.app.ui.screens.TacticListScreen
import com.snowboardtactics.app.ui.theme.SnowboardTacticsTheme
import com.snowboardtactics.app.util.LocalLanguage

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val languageManager = LanguageManager.get(applicationContext)
        setContent {
            val language by languageManager.language.collectAsState(initial = Language.ZH)
            CompositionLocalProvider(LocalLanguage provides language) {
                SnowboardTacticsTheme {
                    Surface(modifier = Modifier.fillMaxSize()) {
                        AppNavGraph()
                    }
                }
            }
        }
    }
}

object Routes {
    const val LIST = "list"
    const val DETAIL = "detail/{tacticId}"
    const val SETTINGS = "settings"
    fun detail(tacticId: String) = "detail/$tacticId"
}

@androidx.compose.runtime.Composable
private fun AppNavGraph() {
    val navController = rememberNavController()
    NavHost(navController = navController, startDestination = Routes.LIST) {
        composable(Routes.LIST) {
            TacticListScreen(
                onTacticClick = { tacticId -> navController.navigate(Routes.detail(tacticId)) },
                onSettingsClick = { navController.navigate(Routes.SETTINGS) },
            )
        }
        composable(
            Routes.DETAIL,
            arguments = listOf(navArgument("tacticId") { type = NavType.StringType }),
        ) { backStack ->
            val tacticId = backStack.arguments?.getString("tacticId").orEmpty()
            TacticDetailScreen(
                tacticId = tacticId,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
