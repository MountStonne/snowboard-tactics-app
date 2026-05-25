package com.snowboardtactics.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.snowboardtactics.app.data.model.Language
import com.snowboardtactics.app.data.repository.LanguageManager
import com.snowboardtactics.app.ui.components.DrawerContent
import com.snowboardtactics.app.ui.screens.SettingsScreen
import com.snowboardtactics.app.ui.screens.TacticDetailScreen
import com.snowboardtactics.app.ui.screens.TacticListScreen
import com.snowboardtactics.app.ui.theme.SnowboardTacticsTheme
import com.snowboardtactics.app.util.LocalLanguage
import com.snowboardtactics.app.viewmodel.MainViewModel
import kotlinx.coroutines.launch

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

@Composable
private fun AppNavGraph() {
    // Drawer state, scope, and MainViewModel are hoisted ABOVE the NavHost so
    // the drawer is constructed once per process. Earlier they lived inside
    // TacticListScreen, but every time LIST was popped/restored across a
    // forward-then-back navigation, ModalNavigationDrawer's internal state
    // had to be rebuilt and could get torn down mid-animation.
    val context = LocalContext.current
    val navController = rememberNavController()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.Factory.fromContext(context),
    )
    val selectedCategory by mainViewModel.selectedCategory.collectAsStateWithLifecycle()
    val favoritesCount by mainViewModel.favoritesCount.collectAsStateWithLifecycle()

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Don't allow edge-swipe to open the drawer from Detail/Settings — only
        // the LIST screen's hamburger should open it. When the drawer is already
        // open, gestures stay enabled so swipe-to-close still works.
        gesturesEnabled = drawerState.isOpen,
        drawerContent = {
            DrawerContent(
                drawerState = drawerState,
                selected = selectedCategory,
                favoritesCount = favoritesCount,
                onCategoryClick = { category ->
                    mainViewModel.selectCategory(category)
                    scope.launch { drawerState.close() }
                },
                onSettingsClick = {
                    // Close drawer FIRST, then navigate. The opposite order
                    // would tear down the calling composable (and its scope)
                    // before the close coroutine could run.
                    scope.launch {
                        drawerState.close()
                        navController.navigate(Routes.SETTINGS)
                    }
                },
            )
        },
    ) {
        NavHost(
            navController = navController,
            startDestination = Routes.LIST,
            // Disable all default screen transitions. The default fade overlaps
            // the outgoing and incoming screens for ~300ms. During that window,
            // a tap at the top-left (back-arrow / hamburger position) lands on
            // the *outgoing* screen's IconButton (still on top, semi-
            // transparent) instead of the new one underneath. That made
            // Detail.onBack() / Settings.onBack() fire a second time when the
            // user thought they were tapping the LIST hamburger — popping LIST
            // off the stack and white-screening the app. Instant switches
            // close that window entirely.
            enterTransition = { EnterTransition.None },
            exitTransition = { ExitTransition.None },
            popEnterTransition = { EnterTransition.None },
            popExitTransition = { ExitTransition.None },
        ) {
            composable(Routes.LIST) {
                TacticListScreen(
                    viewModel = mainViewModel,
                    onTacticClick = { tacticId -> navController.navigate(Routes.detail(tacticId)) },
                    onOpenDrawer = { scope.launch { drawerState.open() } },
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
}
