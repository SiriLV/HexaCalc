package com.hexacalc.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.hexacalc.app.data.AppSettings
import com.hexacalc.app.data.DEFAULT_CURRENCY_RATES
import com.hexacalc.app.data.HexaCalcRepository
import com.hexacalc.app.theme.HexaCalcTheme
import com.hexacalc.app.ui.calculator.CalculatorScreen
import com.hexacalc.app.ui.home.HomeScreen
import com.hexacalc.app.ui.settings.SettingsScreen
import com.hexacalc.app.ui.tools.bodymass.BodyMassScreen
import com.hexacalc.app.ui.tools.converter.ConverterScreen
import com.hexacalc.app.ui.tools.currency.CurrencyScreen
import com.hexacalc.app.ui.tools.dates.DateCalculatorScreen
import com.hexacalc.app.ui.tools.elements.ElementsScreen
import com.hexacalc.app.ui.tools.finance.FinanceScreen
import com.hexacalc.app.ui.tools.geometry.GeometryScreen
import com.hexacalc.app.ui.tools.graph.GraphScreen
import com.hexacalc.app.ui.tools.matrices.MatricesScreen
import com.hexacalc.app.ui.tools.programmer.ProgrammerScreen
import com.hexacalc.app.ui.tools.projectile.ProjectileScreen
import com.hexacalc.app.ui.tools.resistor.ResistorScreen
import com.hexacalc.app.ui.tools.sandbox.SandboxScreen
import com.hexacalc.app.ui.tools.statistics.StatisticsScreen
import kotlinx.coroutines.launch

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val repository = remember { HexaCalcRepository(applicationContext) }
            val scope = rememberCoroutineScope()
            val settings by repository.settings.collectAsState(initial = AppSettings())
            val history by repository.history.collectAsState(initial = emptyList())
            val currencies by repository.currencies.collectAsState(initial = DEFAULT_CURRENCY_RATES)
            val converterFavs by repository.converterFavorites.collectAsState(initial = emptyList())
            val sandboxProjects by repository.sandboxProjects.collectAsState(initial = emptyList())

            HexaCalcTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor,
            ) {
                val navController = rememberNavController()
                val goBack: () -> Unit = { navController.popBackStack() }

                NavHost(navController = navController, startDestination = "calculator") {
                    composable("calculator") {
                        CalculatorScreen(
                            settings = settings,
                            history = history,
                            repository = repository,
                            onOpenHome = { navController.navigate("home") { launchSingleTop = true } },
                            onOpenSettings = { navController.navigate("settings") { launchSingleTop = true } },
                        )
                    }
                    composable("home") {
                        HomeScreen(
                            themeMode = settings.themeMode,
                            recentRoutes = settings.recentTools,
                            onOpenTool = { route ->
                                scope.launch { repository.recordRecentTool(route) }
                                navController.navigate(route) { launchSingleTop = true }
                            },
                            onOpenSettings = { navController.navigate("settings") { launchSingleTop = true } },
                            onBack = goBack,
                        )
                    }
                    composable("settings") {
                        SettingsScreen(settings = settings, repository = repository, onBack = goBack)
                    }
                    composable("graph") { GraphScreen(settings = settings, onBack = goBack) }
                    composable("matrices") { MatricesScreen(settings = settings, onBack = goBack) }
                    composable("programmer") { ProgrammerScreen(onBack = goBack) }
                    composable("geometry") { GeometryScreen(settings = settings, onBack = goBack) }
                    composable("converter") {
                        ConverterScreen(
                            settings = settings,
                            favorites = converterFavs,
                            onToggleFavorite = { fromId, toId ->
                                scope.launch { repository.toggleConverterFavorite(fromId, toId) }
                            },
                            onBack = goBack,
                        )
                    }
                    composable("currency") {
                        CurrencyScreen(
                            settings = settings,
                            currencies = currencies,
                            onSaveCurrencies = { list -> scope.launch { repository.saveCurrencies(list) } },
                            onResetCurrencies = { scope.launch { repository.resetCurrencies() } },
                            onBack = goBack,
                        )
                    }
                    composable("finance") { FinanceScreen(settings = settings, onBack = goBack) }
                    composable("dates") { DateCalculatorScreen(onBack = goBack) }
                    composable("bodymass") { BodyMassScreen(settings = settings, onBack = goBack) }
                    composable("statistics") { StatisticsScreen(settings = settings, onBack = goBack) }
                    composable("sandbox") {
                        SandboxScreen(
                            savedProjects = sandboxProjects,
                            onSaveProject = { proj -> scope.launch { repository.saveSandboxProject(proj) } },
                            onDeleteProject = { id -> scope.launch { repository.deleteSandboxProject(id) } },
                            onBack = goBack,
                        )
                    }
                    composable("projectile") { ProjectileScreen(settings = settings, onBack = goBack) }
                    composable("resistor") { ResistorScreen(onBack = goBack) }
                    composable("elements") { ElementsScreen(onBack = goBack) }
                }
            }
        }
    }
}
