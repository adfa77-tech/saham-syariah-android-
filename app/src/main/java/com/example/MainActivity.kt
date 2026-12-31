package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.model.ScreenerMode
import com.example.domain.model.UniverseFilter
import com.example.domain.technical.TechnicalCalculator
import com.example.ui.screens.AiAnalysisScreen
import com.example.ui.screens.CalculatorScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.JournalScreen
import com.example.ui.screens.MoversScreen
import com.example.ui.screens.NewsScreen
import com.example.ui.screens.ScreenerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StockDetailScreen
import com.example.ui.screens.StockGlossaryScreen
import com.example.ui.screens.TradingTipsScreen
import com.example.ui.screens.VirtualTradingScreen
import com.example.ui.screens.WatchlistScreen
import com.example.ui.theme.Jii70Theme
import com.example.ui.viewmodel.AiAnalysisViewModel
import com.example.ui.viewmodel.MainViewModel

object AppRoutes {
  const val DASHBOARD = "dashboard"
  const val SCREENER = "screener"
  const val WATCHLIST = "watchlist"
  const val JOURNAL = "journal"
  const val CALCULATOR = "calculator"
  const val MOVERS = "movers/{initialTab}"
  const val NEWS = "news"
  const val AI = "ai?ticker={ticker}"
  const val VIRTUAL = "virtual?ticker={ticker}"
  const val SETTINGS = "settings"
  const val TIPS = "tips"
  const val GLOSSARY = "glossary"
  const val DETAIL = "detail/{ticker}"

  fun detail(ticker: String): String = "detail/$ticker"
  fun movers(initialTab: Int = 0): String = "movers/$initialTab"
  fun ai(ticker: String? = null): String = if (ticker.isNullOrBlank()) "ai" else "ai?ticker=${ticker.uppercase()}"
  fun virtual(ticker: String? = null): String = if (ticker.isNullOrBlank()) "virtual" else "virtual?ticker=${ticker.uppercase()}"
}

private data class BottomNavTab(
  val route: String,
  val labelRes: Int,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
  val tag: String
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val app = application as Jii70Application
    setContent {
      val vm: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container.stockRepository))
      val aiVm: AiAnalysisViewModel = viewModel(factory = AiAnalysisViewModel.Factory(app.container.stockRepository))
      Jii70App(vm, aiVm)
    }
  }
}

@Composable
fun Jii70App(
  viewModel: MainViewModel,
  aiViewModel: AiAnalysisViewModel
) {
  val settings by viewModel.settings.collectAsStateWithLifecycle()
  val stocks by viewModel.allStocks.collectAsStateWithLifecycle()
  val ihsg by viewModel.ihsgState.collectAsStateWithLifecycle()
  val syncProgress by viewModel.syncProgress.collectAsStateWithLifecycle()
  val watchlistEntries by viewModel.watchlistEntries.collectAsStateWithLifecycle()
  val alerts by viewModel.signalAlerts.collectAsStateWithLifecycle()
  val journalEntries by viewModel.journalEntries.collectAsStateWithLifecycle()
  val virtualAccount by viewModel.virtualAccount.collectAsStateWithLifecycle()
  val virtualPositions by viewModel.virtualPositions.collectAsStateWithLifecycle()
  val virtualOrders by viewModel.virtualOrders.collectAsStateWithLifecycle()
  val virtualMessage by viewModel.virtualMessage.collectAsStateWithLifecycle()
  val marketNews by viewModel.marketNews.collectAsStateWithLifecycle()
  val marketNewsLoading by viewModel.marketNewsLoading.collectAsStateWithLifecycle()
  val marketNewsError by viewModel.marketNewsError.collectAsStateWithLifecycle()
  val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
  val universeFilter by viewModel.universeFilter.collectAsStateWithLifecycle()
  val screenerMode by viewModel.screenerMode.collectAsStateWithLifecycle()
  val recFilter by viewModel.recommendationFilter.collectAsStateWithLifecycle()
  val selectedSector by viewModel.selectedSector.collectAsStateWithLifecycle()
  val sortOption by viewModel.sortOption.collectAsStateWithLifecycle()
  val calcPreset by viewModel.calculatorPreset.collectAsStateWithLifecycle()
  val journalPreset by viewModel.journalPreset.collectAsStateWithLifecycle()
  val detailMsg by viewModel.detailStatusMessage.collectAsStateWithLifecycle()
  val chartTimeframeState by viewModel.chartTimeframeState.collectAsStateWithLifecycle()

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route

  val tabs = remember {
    listOf(
      BottomNavTab(AppRoutes.DASHBOARD, R.string.nav_dashboard, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, "tab_dashboard"),
      BottomNavTab(AppRoutes.SCREENER, R.string.nav_screener, Icons.Rounded.Tune, Icons.Outlined.Tune, "tab_screener"),
      BottomNavTab(AppRoutes.WATCHLIST, R.string.nav_watchlist, Icons.Rounded.Bookmark, Icons.Outlined.BookmarkBorder, "tab_watchlist"),
      BottomNavTab(AppRoutes.JOURNAL, R.string.nav_journal, Icons.Rounded.MenuBook, Icons.Outlined.MenuBook, "tab_journal"),
      BottomNavTab(AppRoutes.CALCULATOR, R.string.nav_calculator, Icons.Rounded.Calculate, Icons.Outlined.Calculate, "tab_calculator")
    )
  }

  val showBottomBar = currentRoute in tabs.map { it.route }

  Jii70Theme(themeMode = settings.themeMode) {
    Scaffold(
      contentWindowInsets = WindowInsets.safeDrawing,
      bottomBar = {
        if (showBottomBar) {
          NavigationBar(windowInsets = WindowInsets.navigationBars) {
            tabs.forEach { tab ->
              val selected = currentRoute == tab.route
              NavigationBarItem(
                selected = selected,
                onClick = {
                  navController.navigate(tab.route) {
                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                    launchSingleTop = true
                    restoreState = true
                  }
                },
                icon = {
                  Icon(
                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                    contentDescription = stringResource(tab.labelRes)
                  )
                },
                label = { Text(stringResource(tab.labelRes), maxLines = 1) },
                modifier = Modifier.testTag(tab.tag)
              )
            }
          }
        }
      }
    ) { innerPadding ->
      Box(
        modifier = Modifier
          .fillMaxSize()
          .padding(innerPadding)
      ) {
        NavHost(
          navController = navController,
          startDestination = AppRoutes.DASHBOARD
        ) {
          composable(AppRoutes.DASHBOARD) {
            DashboardScreen(
              stocks = stocks,
              ihsg = ihsg,
              syncProgress = syncProgress,
              settings = settings,
              searchQuery = searchQuery,
              universeFilter = universeFilter,
              onSearchChange = viewModel::setSearchQuery,
              onUniverseChange = viewModel::setUniverseFilter,
              onStockClick = { ticker -> navController.navigate(AppRoutes.detail(ticker)) },
              onToggleWatchlist = viewModel::toggleWatchlist,
              onSyncJii70 = viewModel::refreshAllIssiUniverse,
              onSyncIssiBatch = viewModel::refreshMissingIssiUniverse,
              onRefreshIhsg = viewModel::refreshIhsgOnly,
              onOpenScanner = { mode ->
                if (mode == ScreenerMode.BANDAR_ACCUMULATION) {
                  viewModel.setUniverseFilter(UniverseFilter.ISSI)
                }
                viewModel.setScreenerMode(mode)
                navController.navigate(AppRoutes.SCREENER) {
                  popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                  launchSingleTop = true
                  restoreState = true
                }
              },
              onOpenMovers = { tab ->
                navController.navigate(AppRoutes.movers(tab))
              },
              onOpenAi = {
                navController.navigate(AppRoutes.ai())
              },
              onOpenNews = {
                navController.navigate(AppRoutes.NEWS)
              },
              onOpenVirtualTrading = {
                navController.navigate(AppRoutes.virtual())
              },
              onOpenTips = {
                navController.navigate(AppRoutes.TIPS)
              },
              onOpenGlossary = {
                navController.navigate(AppRoutes.GLOSSARY)
              },
              onDismissSyncMessage = viewModel::clearSyncMessage,
              onToggleTheme = viewModel::toggleLightDarkQuick,
              onOpenSettings = { navController.navigate(AppRoutes.SETTINGS) }
            )
          }

          composable(AppRoutes.SCREENER) {
            ScreenerScreen(
              stocks = stocks,
              screenerMode = screenerMode,
              universeFilter = universeFilter,
              recommendationFilter = recFilter,
              selectedSector = selectedSector,
              sortOption = sortOption,
              onModeChange = viewModel::setScreenerMode,
              onUniverseChange = viewModel::setUniverseFilter,
              onRecommendationChange = viewModel::setRecommendationFilter,
              onSectorChange = viewModel::setSelectedSector,
              onSortChange = viewModel::setSortOption,
              onStockClick = { ticker -> navController.navigate(AppRoutes.detail(ticker)) },
              onToggleWatchlist = viewModel::toggleWatchlist,
              onSyncJii70 = viewModel::refreshAllIssiUniverse,
              isSyncing = syncProgress.isSyncing
            )
          }

          composable(AppRoutes.WATCHLIST) {
            WatchlistScreen(
              stocks = stocks,
              watchlistEntries = watchlistEntries,
              alerts = alerts,
              isSyncing = syncProgress.isSyncing,
              onSyncWatchlist = viewModel::refreshWatchlistAndIhsg,
              onStockClick = { ticker -> navController.navigate(AppRoutes.detail(ticker)) },
              onToggleWatchlist = viewModel::toggleWatchlist,
              onToggleAlert = viewModel::setWatchlistAlert,
              onClearAlerts = viewModel::clearAlerts
            )
          }

          composable(AppRoutes.JOURNAL) {
            JournalScreen(
              entries = journalEntries,
              stocks = stocks,
              settings = settings,
              preset = journalPreset,
              onClearPreset = viewModel::clearJournalPreset,
              onSaveEntry = viewModel::saveJournalEntry,
              onCloseTrade = viewModel::closeJournalTrade,
              onDeleteEntry = viewModel::deleteJournalEntry,
              onStockClick = { ticker -> navController.navigate(AppRoutes.detail(ticker)) }
            )
          }

          composable(AppRoutes.CALCULATOR) {
            CalculatorScreen(
              preset = calcPreset,
              settings = settings,
              onSaveFees = viewModel::saveBrokerFees
            )
          }

          composable(
            route = AppRoutes.MOVERS,
            arguments = listOf(navArgument("initialTab") { type = NavType.IntType })
          ) { entry ->
            val tab = entry.arguments?.getInt("initialTab") ?: 0
            MoversScreen(
              stocks = stocks,
              universeFilter = universeFilter,
              isSyncing = syncProgress.isSyncing,
              onUniverseChange = viewModel::setUniverseFilter,
              onRefresh = viewModel::refreshAllIssiUniverse,
              onStockClick = { ticker -> navController.navigate(AppRoutes.detail(ticker)) },
              onBack = { navController.popBackStack() },
              initialTab = tab
            )
          }

          composable(AppRoutes.NEWS) {
            NewsScreen(
              news = marketNews,
              isLoading = marketNewsLoading,
              errorMessage = marketNewsError,
              onLoadCategory = viewModel::loadMarketNews,
              onBack = { navController.popBackStack() }
            )
          }

          composable(
            route = AppRoutes.AI,
            arguments = listOf(
              navArgument("ticker") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              }
            )
          ) { entry ->
            val tickerArg = entry.arguments?.getString("ticker")
            AiAnalysisScreen(
              aiViewModel = aiViewModel,
              stocks = stocks,
              initialTicker = tickerArg,
              onBack = { navController.popBackStack() },
              onOpenStockDetail = { t -> navController.navigate(AppRoutes.detail(t)) }
            )
          }

          composable(
            route = AppRoutes.VIRTUAL,
            arguments = listOf(
              navArgument("ticker") {
                type = NavType.StringType
                nullable = true
                defaultValue = null
              }
            )
          ) { entry ->
            val tickerArg = entry.arguments?.getString("ticker")
            VirtualTradingScreen(
              account = virtualAccount,
              positions = virtualPositions,
              orders = virtualOrders,
              stocks = stocks,
              settings = settings,
              statusMessage = virtualMessage,
              initialTicker = tickerArg,
              onBuy = viewModel::executeVirtualBuy,
              onSell = viewModel::executeVirtualSell,
              onResetAccount = viewModel::resetVirtualAccount,
              onClearMessage = viewModel::clearVirtualMessage,
              onStockClick = { t -> navController.navigate(AppRoutes.detail(t)) },
              onBack = { navController.popBackStack() }
            )
          }

          composable(AppRoutes.SETTINGS) {
            SettingsScreen(
              settings = settings,
              issiCount = stocks.count { it.isIssi },
              jii70Count = stocks.count { it.isJii70 },
              onThemeChange = viewModel::setThemeMode,
              onRefreshIntervalChange = viewModel::setRefreshIntervalMinutes,
              onNotificationsToggle = viewModel::setNotificationsEnabled,
              onSaveCustomBeiEndpoint = viewModel::saveCustomBeiEndpoint,
              onImportIssiCsv = viewModel::importIssiCsv,
              onImportJii70Csv = viewModel::importJii70Csv,
              onResetUniverse = viewModel::resetUniverseToBundled,
              onClearCache = viewModel::clearMarketCache,
              onBack = { navController.popBackStack() }
            )
          }

          composable(AppRoutes.TIPS) {
            TradingTipsScreen(
              buyFeePct = settings.brokerBuyFeePct,
              sellFeePct = settings.brokerSellFeePct,
              onBack = { navController.popBackStack() }
            )
          }

          composable(AppRoutes.GLOSSARY) {
            StockGlossaryScreen(
              onBack = { navController.popBackStack() }
            )
          }

          composable(
            route = AppRoutes.DETAIL,
            arguments = listOf(navArgument("ticker") { type = NavType.StringType })
          ) { entry ->
            val ticker = entry.arguments?.getString("ticker").orEmpty()
            val stock = remember(stocks, ticker) { stocks.firstOrNull { it.ticker == ticker } }
            val candles by remember(ticker) { viewModel.observeCandles(ticker) }
              .collectAsStateWithLifecycle(initialValue = emptyList())
            val news by remember(ticker) { viewModel.observeNews(ticker) }
              .collectAsStateWithLifecycle(initialValue = emptyList())
            val profile by remember(ticker) { viewModel.observeProfile(ticker) }
              .collectAsStateWithLifecycle(initialValue = null)
            val rs by remember(ticker) { viewModel.observeRelativeStrength(ticker) }
              .collectAsStateWithLifecycle(
                initialValue = TechnicalCalculator.calculateRelativeStrength(emptyList(), emptyList())
              )

            StockDetailScreen(
              ticker = ticker,
              stock = stock,
              candles = candles,
              relativeStrength = rs,
              profile = profile,
              news = news,
              statusMessage = detailMsg,
              onBack = {
                viewModel.clearDetailMessage()
                navController.popBackStack()
              },
              onRefresh = { viewModel.refreshStockDetail(ticker) },
              onToggleWatchlist = { viewModel.toggleWatchlist(ticker) },
              onOpenCalculator = { s, plan ->
                viewModel.loadPresetToCalculator(s, plan)
                navController.navigate(AppRoutes.CALCULATOR) {
                  launchSingleTop = true
                }
              },
              onLogToJournal = { s, plan ->
                viewModel.loadPresetToJournal(s, plan)
                navController.navigate(AppRoutes.JOURNAL) {
                  launchSingleTop = true
                }
              },
              onOpenAi = { t ->
                navController.navigate(AppRoutes.ai(t))
              },
              onOpenVirtualTrade = { t ->
                navController.navigate(AppRoutes.virtual(t))
              },
              chartTimeframeState = chartTimeframeState,
              onLoadChartTimeframe = { tf ->
                viewModel.loadChartTimeframe(ticker, tf)
              }
            )
          }
        }
      }
    }
  }
}
