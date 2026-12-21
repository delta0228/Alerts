package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.engine.ModuleSourceTag
import com.example.model.RuleType
import com.example.notification.NotificationHelper
import com.example.ui.Screen
import com.example.ui.StockAlertViewModel
import com.example.ui.components.DrawingHubOverlay
import com.example.ui.components.KineticArtTransitionOverlay
import com.example.ui.components.MinimalBottomCommandDock
import com.example.ui.components.QuickAlertBanner
import com.example.ui.components.UnifiedThemeBackground
import com.example.ui.components.kineticArtPageTransform
import com.example.update.AppUpdateManager
import com.example.ui.screens.ArchitectureDocsDialog
import com.example.ui.screens.BacktestScreen
import com.example.ui.screens.ConditionScannerScreen
import com.example.ui.screens.FactCheckScreen
import com.example.ui.screens.MarketWatchScreen
import com.example.ui.screens.RuleBuilderScreen
import com.example.ui.screens.RulesBacktestHubScreen
import com.example.ui.screens.SmartMoneyInsightsScreen
import com.example.ui.screens.StockDetailScreen
import com.example.ui.theme.LocalAppTokens
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    private val viewModel: StockAlertViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )

        setContent {
            val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
            val paletteId by viewModel.expressivePalette.collectAsStateWithLifecycle()
            MyApplicationTheme(darkTheme = true, themeMode = themeMode, paletteId = paletteId) {
                StockAlertApp(viewModel = viewModel)
            }
        }

        handleAlertDeepLink(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleAlertDeepLink(intent)
    }

    private fun handleAlertDeepLink(intent: Intent?) {
        val symbol = NotificationHelper.extractDeepLinkSymbol(intent)
        if (!symbol.isNullOrBlank()) {
            viewModel.openStockBySymbol(symbol)
        }
    }
}

@Composable
fun StockAlertApp(viewModel: StockAlertViewModel) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val configuration = LocalConfiguration.current
    val isExpandedDesk = configuration.screenWidthDp >= 600
    val appTokens = LocalAppTokens.current

    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = viewModel.exportBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                viewModel.setBackupStatusMessage("백업 저장 완료 (JSON)")
            }.onFailure { err ->
                viewModel.setBackupStatusMessage("백업 실패: ${err.localizedMessage ?: "쓰기 오류"}")
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val json = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
                if (json.isNotBlank()) {
                    viewModel.importBackupJson(json)
                }
            }.onFailure { err ->
                viewModel.setBackupStatusMessage("복원 읽기 실패: ${err.localizedMessage ?: "읽기 오류"}")
            }
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val currentScreen by viewModel.currentScreen.collectAsStateWithLifecycle()
    val stocks by viewModel.stocks.collectAsStateWithLifecycle()
    val marketIndices by viewModel.marketIndices.collectAsStateWithLifecycle()
    val sparklines by viewModel.sparklines.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val refreshCooldownSeconds by viewModel.refreshCooldownSeconds.collectAsStateWithLifecycle()
    val isMonitoring by viewModel.isMonitoring.collectAsStateWithLifecycle()
    val latestAlert by viewModel.latestAlert.collectAsStateWithLifecycle()
    val allRules by viewModel.allRules.collectAsStateWithLifecycle()
    val allHistories by viewModel.allHistories.collectAsStateWithLifecycle()
    val unreadCount by viewModel.unreadCount.collectAsStateWithLifecycle()
    val showDocs by viewModel.showArchitectureDocs.collectAsStateWithLifecycle()
    val availableModules by viewModel.availableModules.collectAsStateWithLifecycle()
    val attachedModuleIds by viewModel.attachedModuleIds.collectAsStateWithLifecycle()
    val pipelineCombinator by viewModel.pipelineCombinator.collectAsStateWithLifecycle()
    val agentState by viewModel.agentState.collectAsStateWithLifecycle()
    val longShortState by viewModel.longShortState.collectAsStateWithLifecycle()
    val favoriteGroups by viewModel.favoriteGroups.collectAsStateWithLifecycle()
    val selectedGroupId by viewModel.selectedGroupId.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val geminiApiKey by viewModel.geminiApiKey.collectAsStateWithLifecycle()
    val expressivePalette by viewModel.expressivePalette.collectAsStateWithLifecycle()
    val spatialMaterial by viewModel.spatialMaterial.collectAsStateWithLifecycle()
    val updateState by viewModel.updateState.collectAsStateWithLifecycle()
    val holdings by viewModel.holdings.collectAsStateWithLifecycle()
    val displayCurrency by viewModel.displayCurrency.collectAsStateWithLifecycle()
    val usdKrwRate by viewModel.usdKrwRate.collectAsStateWithLifecycle()
    val savedBacktestRuns by viewModel.recentBacktestRuns.collectAsStateWithLifecycle()
    val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
    val stockNewsState by viewModel.stockNewsState.collectAsStateWithLifecycle()
    val smartMoneyState by viewModel.smartMoneyState.collectAsStateWithLifecycle()
    val factCheckState by viewModel.factCheckState.collectAsStateWithLifecycle()
    val factCheckInputText by viewModel.factCheckInputText.collectAsStateWithLifecycle()
    val factCheckMode by viewModel.factCheckMode.collectAsStateWithLifecycle()
    val factCheckTier2CrossCheck by viewModel.factCheckTier2CrossCheck.collectAsStateWithLifecycle()
    val factCheckWhiteHouseConfirm by viewModel.factCheckWhiteHouseConfirm.collectAsStateWithLifecycle()

    // Active right-pane stock for Foldable / Tablet 2-Pane Trading Desk (600dp+)
    var deskFocusedSymbol by remember { mutableStateOf("005930") }
    var deskActiveConditionLabels by remember { mutableStateOf<List<String>>(emptyList()) }
    val deskFocusedStock = remember(stocks, deskFocusedSymbol) {
        stocks.find { it.symbol == deskFocusedSymbol }
            ?: stocks.find { it.symbol == "MSFT" }
            ?: stocks.firstOrNull()
    }
    val hasGeminiKey = geminiApiKey.isNotBlank()

    @Composable
    fun RightPaneLiveChart(modifier: Modifier) {
        val target = deskFocusedStock ?: return
        val deskRules = allRules.filter {
            it.targetSymbol == target.symbol || it.scope.name.startsWith("ALL")
        }
        StockDetailScreen(
            stock = target,
            allStocks = stocks,
            dataManager = viewModel.dataManager,
            activeRulesForStock = deskRules,
            favoriteGroups = favoriteGroups,
            activeConditionLabels = deskActiveConditionLabels,
            onSwitchStock = { nextStock ->
                deskActiveConditionLabels = emptyList()
                deskFocusedSymbol = nextStock.symbol
            },
            onSearchRemoteStock = { query -> viewModel.searchAndAddRemoteStock(query) },
            onToggleStockInGroup = { gid, sym -> viewModel.toggleStockInGroup(gid, sym) },
            onCreateGroupWithStock = { name, sym -> viewModel.createGroup(name, sym) },
            onRenameGroup = { gid, name -> viewModel.renameGroup(gid, name) },
            onCycleGroupColor = { viewModel.cycleGroupColor(it) },
            onMoveGroup = { gid, delta -> viewModel.moveGroup(gid, delta) },
            onDeleteGroup = { viewModel.deleteGroup(it) },
            onToggleRule = { id, enabled -> viewModel.toggleRule(id, enabled) },
            onDeleteRule = { id -> viewModel.deleteRule(id) },
            onAddAlert = { viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 0, initialStockId = target.symbol)) },
            onOpenBacktest = { st, _ -> viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 1, initialStockId = st.symbol)) },
            longShortAgentState = longShortState,
            onRecommendLongShort = { st, tf, candles, opts -> viewModel.recommendLongShortStrategy(st, tf, candles, opts) },
            onApplyLongShortToBacktest = { rec -> viewModel.applyRecommendationToBacktest(rec) },
            stockNewsState = stockNewsState,
            hasGeminiKey = hasGeminiKey,
            onLoadStockNews = { st, force -> viewModel.loadStockNews(st, force) },
            onRequestGeminiNewsSummary = { st -> viewModel.summarizeStockNewsWithGemini(st) },
            onOpenFactCheckWithNews = { compiled -> viewModel.openFactCheckWithNews(compiled) },
            allHoldings = holdings,
            onSaveHolding = { sym, qty, avg, memo -> viewModel.saveHolding(sym, qty, avg, memo) },
            onDeleteHolding = { sym -> viewModel.deleteHolding(sym) },
            onToggleFavorite = { viewModel.toggleFavorite(target.symbol) },
            onNavigateBack = { viewModel.navigateTo(Screen.StockDetail(target)) },
            modifier = modifier
        )
    }

    fun launchApkInstall(apkFile: java.io.File) {
        runCatching {
            if (!AppUpdateManager.canInstallPackages(context)) {
                context.startActivity(AppUpdateManager.createUnknownSourcesSettingsIntent(context))
            } else {
                context.startActivity(AppUpdateManager.createInstallApkIntent(context, apkFile))
            }
        }
    }

    if (currentScreen !is Screen.MarketWatch) {
        BackHandler {
            val detail = currentScreen as? Screen.StockDetail
            if (detail?.returnToScanner == true) {
                viewModel.navigateTo(Screen.ConditionScanner)
            } else {
                viewModel.navigateTo(Screen.MarketWatch)
            }
        }
    }

    val showBottomBar = currentScreen !is Screen.RuleBuilder
    var isHubExpanded by remember { mutableStateOf(false) }

    var hasRenderedOnce by remember { mutableStateOf(false) }
    LaunchedEffect(currentScreen) {
        isHubExpanded = false
        if (hasRenderedOnce) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        } else {
            hasRenderedOnce = true
        }
    }

    val activeRuleCount = remember(allRules) { allRules.count { it.isEnabled } }
    val activeRouteKey = when (currentScreen) {
        is Screen.MarketWatch -> "market"
        is Screen.ConditionScanner -> "scanner"
        is Screen.AlertHistoryList, is Screen.RulesList, is Screen.Backtest -> "alerts"
        is Screen.StockDetail -> "chart"
        is Screen.SmartMoney -> "smart_money"
        is Screen.FactCheck -> "fact_check"
        is Screen.RuleBuilder -> "alerts"
    }

    fun screenOrder(s: Screen): Int = when (s) {
        is Screen.MarketWatch -> 0
        is Screen.ConditionScanner -> 1
        is Screen.AlertHistoryList, is Screen.RulesList, is Screen.Backtest -> 2
        is Screen.StockDetail -> 3
        is Screen.SmartMoney -> 4
        is Screen.FactCheck -> 5
        is Screen.RuleBuilder -> 6
    }
    var previousOrder by remember { mutableStateOf(0) }
    val currentOrder = screenOrder(currentScreen)
    val navDirection = remember(currentScreen) {
        val dir = if (currentOrder >= previousOrder) 1 else -1
        previousOrder = currentOrder
        dir
    }

    UnifiedThemeBackground(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize()) {
            AnimatedContent(
                targetState = currentScreen,
                transitionSpec = { kineticArtPageTransform(direction = navDirection) },
                label = "KineticArtScreenTransition",
                modifier = Modifier.fillMaxSize()
            ) { screen ->
                when (screen) {
                    is Screen.MarketWatch -> {
                        val onMarketStockTap: (com.example.model.Stock) -> Unit = { tapped ->
                            if (isExpandedDesk) {
                                deskFocusedSymbol = tapped.symbol
                            } else {
                                viewModel.navigateTo(Screen.StockDetail(tapped))
                            }
                        }
                        if (isExpandedDesk && deskFocusedStock != null) {
                            Row(modifier = Modifier.fillMaxSize()) {
                                MarketWatchScreen(
                                    stocks = stocks,
                                    favoriteGroups = favoriteGroups,
                                    selectedGroupId = selectedGroupId,
                                    selectedPalette = expressivePalette,
                                    spatialMaterial = spatialMaterial,
                                    onSelectPalette = { viewModel.setExpressivePalette(it) },
                                    onSelectMaterial = { viewModel.setSpatialMaterial(it) },
                                    onSelectGroup = { viewModel.selectGroup(it) },
                                    onCreateGroup = { viewModel.createGroup(it) },
                                    onRenameGroup = { id, name -> viewModel.renameGroup(id, name) },
                                    onCycleGroupColor = { viewModel.cycleGroupColor(it) },
                                    onMoveGroup = { id, delta -> viewModel.moveGroup(id, delta) },
                                    onToggleStockInGroup = { gid, sym -> viewModel.toggleStockInGroup(gid, sym) },
                                    onDeleteGroup = { viewModel.deleteGroup(it) },
                                    isMonitoring = isMonitoring,
                                    onToggleMonitoring = { viewModel.toggleMonitoring() },
                                    onSelectStock = onMarketStockTap,
                                    onToggleFavorite = { viewModel.toggleFavorite(it) },
                                    onQuickAddAlert = { stock -> viewModel.navigateTo(Screen.RuleBuilder(stock = stock)) },
                                    onOpenRuleBuilder = { viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 0)) },
                                    onOpenConditionScanner = { viewModel.navigateTo(Screen.ConditionScanner) },
                                    onOpenBacktest = { viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 1)) },
                                    onOpenDocs = { viewModel.openArchitectureDocs() },
                                    marketIndices = marketIndices,
                                    sparklines = sparklines,
                                    syncStatus = syncStatus,
                                    rules = allRules,
                                    histories = allHistories,
                                    holdings = holdings,
                                    displayCurrency = displayCurrency,
                                    usdKrwRate = usdKrwRate,
                                    onToggleDisplayCurrency = { viewModel.toggleDisplayCurrency() },
                                    onSaveHolding = { sym, qty, avg, memo -> viewModel.saveHolding(sym, qty, avg, memo) },
                                    onDeleteHolding = { sym -> viewModel.deleteHolding(sym) },
                                    nasdaqPositioning = smartMoneyState.positioning,
                                    onOpenSmartMoney = { tab -> viewModel.navigateTo(Screen.SmartMoney(initialTab = tab)) },
                                    onRefreshNow = { viewModel.refreshMarketData() },
                                    onClearCooldownNotice = { viewModel.clearCooldownNotice() },
                                    onSearchRemoteStock = { query -> viewModel.searchAndAddRemoteStock(query) },
                                    modifier = Modifier.weight(0.46f).fillMaxHeight()
                                )
                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .fillMaxHeight()
                                        .background(appTokens.border)
                                )
                                RightPaneLiveChart(modifier = Modifier.weight(0.54f).fillMaxHeight())
                            }
                        } else {
                            MarketWatchScreen(
                                stocks = stocks,
                                favoriteGroups = favoriteGroups,
                                selectedGroupId = selectedGroupId,
                                selectedPalette = expressivePalette,
                                spatialMaterial = spatialMaterial,
                                onSelectPalette = { viewModel.setExpressivePalette(it) },
                                onSelectMaterial = { viewModel.setSpatialMaterial(it) },
                                onSelectGroup = { viewModel.selectGroup(it) },
                                onCreateGroup = { viewModel.createGroup(it) },
                                onRenameGroup = { id, name -> viewModel.renameGroup(id, name) },
                                onCycleGroupColor = { viewModel.cycleGroupColor(it) },
                                onMoveGroup = { id, delta -> viewModel.moveGroup(id, delta) },
                                onToggleStockInGroup = { gid, sym -> viewModel.toggleStockInGroup(gid, sym) },
                                onDeleteGroup = { viewModel.deleteGroup(it) },
                                isMonitoring = isMonitoring,
                                onToggleMonitoring = { viewModel.toggleMonitoring() },
                                onSelectStock = onMarketStockTap,
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onQuickAddAlert = { stock ->
                                    viewModel.navigateTo(Screen.RuleBuilder(stock = stock))
                                },
                                onOpenRuleBuilder = {
                                    viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 0))
                                },
                                onOpenConditionScanner = {
                                    viewModel.navigateTo(Screen.ConditionScanner)
                                },
                                onOpenBacktest = {
                                    viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 1))
                                },
                                onOpenDocs = { viewModel.openArchitectureDocs() },
                                marketIndices = marketIndices,
                                sparklines = sparklines,
                                syncStatus = syncStatus,
                                rules = allRules,
                                histories = allHistories,
                                holdings = holdings,
                                displayCurrency = displayCurrency,
                                usdKrwRate = usdKrwRate,
                                onToggleDisplayCurrency = { viewModel.toggleDisplayCurrency() },
                                onSaveHolding = { sym, qty, avg, memo -> viewModel.saveHolding(sym, qty, avg, memo) },
                                onDeleteHolding = { sym -> viewModel.deleteHolding(sym) },
                                nasdaqPositioning = smartMoneyState.positioning,
                                onOpenSmartMoney = { tab -> viewModel.navigateTo(Screen.SmartMoney(initialTab = tab)) },
                                onRefreshNow = { viewModel.refreshMarketData() },
                                onClearCooldownNotice = { viewModel.clearCooldownNotice() },
                                onSearchRemoteStock = { query -> viewModel.searchAndAddRemoteStock(query) }
                            )
                        }
                    }

                        is Screen.Backtest -> {
                            BacktestScreen(
                                stocks = stocks,
                                dataManager = viewModel.dataManager,
                                initialStock = screen.stock,
                                initialRuleType = screen.ruleType,
                                initialSide = screen.initialSide,
                                initialTakeProfitPct = screen.initialTakeProfitPct,
                                initialStopLossPct = screen.initialStopLossPct,
                                initialMaxHoldBars = screen.initialMaxHoldBars,
                                availableModules = availableModules,
                                attachedModuleIds = attachedModuleIds,
                                pipelineCombinator = pipelineCombinator,
                                agentState = agentState,
                                onToggleModuleAttached = { viewModel.toggleModuleAttached(it) },
                                onSelectExclusiveModule = { viewModel.setExclusiveModule(it) },
                                onSetPipelineCombinator = { viewModel.setPipelineCombinator(it) },
                                onSaveCustomModule = { viewModel.addOrUpdateCustomModule(it, attachExclusively = false) },
                                onDeleteCustomModule = { viewModel.deleteCustomModule(it) },
                                onGenerateModuleWithAgent = { viewModel.generateModuleWithAgent(it) },
                                onClearAgentState = { viewModel.resetAgentState() },
                                onSaveRule = { rule -> viewModel.saveRule(rule, navigateToList = false) },
                                onNavigateBack = { viewModel.navigateTo(Screen.MarketWatch) }
                            )
                        }

                        is Screen.ConditionScanner -> {
                            val customModules = remember(availableModules) {
                                availableModules.filter { it.sourceTag != ModuleSourceTag.BUILTIN }
                            }
                            val renderScanner: @Composable (Modifier) -> Unit = { mod ->
                                ConditionScannerScreen(
                                    dataManager = viewModel.dataManager,
                                    onSelectStock = { st ->
                                        if (isExpandedDesk) {
                                            deskActiveConditionLabels = emptyList()
                                            deskFocusedSymbol = st.symbol
                                        } else {
                                            viewModel.navigateTo(Screen.StockDetail(st, returnToScanner = true))
                                        }
                                    },
                                    onAddAlertForRule = { stock, ruleType ->
                                        viewModel.navigateTo(Screen.RuleBuilder(stock = stock, ruleType = ruleType))
                                    },
                                    customModules = customModules,
                                    agentState = agentState,
                                    onGenerateModuleWithAgent = { viewModel.generateModuleWithAgent(it) },
                                    onClearAgentState = { viewModel.resetAgentState() },
                                    onAddAlertForCustomModule = { stock, module ->
                                        viewModel.navigateTo(
                                            Screen.RuleBuilder(
                                                stock = stock,
                                                ruleType = RuleType.CUSTOM_EXPRESSION,
                                                initialCustomModule = module
                                            )
                                        )
                                    },
                                    onSelectStockWithIndicators = { stock, labels, hasBB, hasRsi, hasMacd ->
                                        if (isExpandedDesk) {
                                            deskActiveConditionLabels = labels
                                            deskFocusedSymbol = stock.symbol
                                        } else {
                                            viewModel.navigateTo(
                                                Screen.StockDetail(
                                                    stock = stock,
                                                    returnToScanner = true,
                                                    activeConditionLabels = labels,
                                                    highlightBollinger = hasBB,
                                                    highlightRsi = hasRsi,
                                                    highlightMacd = hasMacd
                                                )
                                            )
                                        }
                                    },
                                    modifier = mod
                                )
                            }
                            if (isExpandedDesk && deskFocusedStock != null) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    renderScanner(Modifier.weight(0.46f).fillMaxHeight())
                                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(appTokens.border))
                                    RightPaneLiveChart(modifier = Modifier.weight(0.54f).fillMaxHeight())
                                }
                            } else {
                                renderScanner(Modifier.fillMaxSize())
                            }
                        }

                        is Screen.RulesList, is Screen.AlertHistoryList -> {
                            val hubInitialTab = (screen as? Screen.AlertHistoryList)?.initialTab ?: 0
                            val hubInitialStock = (screen as? Screen.AlertHistoryList)?.initialStockId
                            val renderRulesHub: @Composable (Modifier) -> Unit = { mod ->
                                RulesBacktestHubScreen(
                                    stocks = stocks,
                                    dataManager = viewModel.dataManager,
                                    rules = allRules,
                                    histories = allHistories,
                                    availableModules = availableModules,
                                    agentState = agentState,
                                    geminiApiKey = geminiApiKey,
                                    onSaveGeminiApiKey = { viewModel.saveGeminiApiKey(it) },
                                    onClearGeminiApiKey = { viewModel.clearGeminiApiKey() },
                                    onBacktestCompleted = { viewModel.recordBacktestRun(it) },
                                    savedBacktestRuns = savedBacktestRuns,
                                    onClearSavedBacktestRuns = { viewModel.clearBacktestRuns() },
                                    initialTab = hubInitialTab,
                                    initialStockSymbol = hubInitialStock,
                                    onGenerateModuleWithAgent = { viewModel.generateModuleWithAgent(it) },
                                    onClearAgentState = { viewModel.resetAgentState() },
                                    onSaveRule = { rule -> viewModel.saveRule(rule, navigateToList = false) },
                                    onToggleRule = { id, enabled -> viewModel.toggleRule(id, enabled) },
                                    onDeleteRule = { id -> viewModel.deleteRule(id) },
                                    onSelectStock = { st ->
                                        if (isExpandedDesk) {
                                            deskActiveConditionLabels = emptyList()
                                            deskFocusedSymbol = st.symbol
                                        } else {
                                            viewModel.navigateTo(Screen.StockDetail(st))
                                        }
                                    },
                                    onMarkAsRead = { viewModel.markHistoryAsRead(it) },
                                    onMarkAllAsRead = { viewModel.markAllHistoriesAsRead() },
                                    onClearAllHistories = { viewModel.clearAllHistories() },
                                    modifier = mod
                                )
                            }
                            if (isExpandedDesk && deskFocusedStock != null) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    renderRulesHub(Modifier.weight(0.48f).fillMaxHeight())
                                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(appTokens.border))
                                    RightPaneLiveChart(modifier = Modifier.weight(0.52f).fillMaxHeight())
                                }
                            } else {
                                renderRulesHub(Modifier.fillMaxSize())
                            }
                        }

                        is Screen.StockDetail -> {
                            val liveStock = stocks.find { it.symbol == screen.stock.symbol } ?: screen.stock
                            val rulesForStock = allRules.filter {
                                it.targetSymbol == liveStock.symbol || it.scope.name.startsWith("ALL")
                            }
                            StockDetailScreen(
                                stock = liveStock,
                                allStocks = stocks,
                                dataManager = viewModel.dataManager,
                                activeRulesForStock = rulesForStock,
                                favoriteGroups = favoriteGroups,
                                activeConditionLabels = screen.activeConditionLabels,
                                onSwitchStock = { nextStock ->
                                    viewModel.navigateTo(Screen.StockDetail(nextStock))
                                },
                                onSearchRemoteStock = { query -> viewModel.searchAndAddRemoteStock(query) },
                                onToggleStockInGroup = { gid, sym -> viewModel.toggleStockInGroup(gid, sym) },
                                onCreateGroupWithStock = { name, sym -> viewModel.createGroup(name, sym) },
                                onRenameGroup = { gid, name -> viewModel.renameGroup(gid, name) },
                                onCycleGroupColor = { viewModel.cycleGroupColor(it) },
                                onMoveGroup = { gid, delta -> viewModel.moveGroup(gid, delta) },
                                onDeleteGroup = { viewModel.deleteGroup(it) },
                                onToggleRule = { id, enabled -> viewModel.toggleRule(id, enabled) },
                                onDeleteRule = { id -> viewModel.deleteRule(id) },
                                onAddAlert = { viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 0, initialStockId = liveStock.symbol)) },
                                onOpenBacktest = { stock, _ ->
                                    viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 1, initialStockId = stock.symbol))
                                },
                                longShortAgentState = longShortState,
                                onRecommendLongShort = { st, tf, candles, opts ->
                                    viewModel.recommendLongShortStrategy(st, tf, candles, opts)
                                },
                                onApplyLongShortToBacktest = { rec ->
                                    viewModel.applyRecommendationToBacktest(rec)
                                },
                                stockNewsState = stockNewsState,
                                hasGeminiKey = hasGeminiKey,
                                onLoadStockNews = { st, force -> viewModel.loadStockNews(st, force) },
                                onRequestGeminiNewsSummary = { st -> viewModel.summarizeStockNewsWithGemini(st) },
                                onOpenFactCheckWithNews = { compiled -> viewModel.openFactCheckWithNews(compiled) },
                                allHoldings = holdings,
                                onSaveHolding = { sym, qty, avg, memo -> viewModel.saveHolding(sym, qty, avg, memo) },
                                onDeleteHolding = { sym -> viewModel.deleteHolding(sym) },
                                onToggleFavorite = { viewModel.toggleFavorite(liveStock.symbol) },
                                onNavigateBack = {
                                    if (screen.returnToScanner) {
                                        viewModel.navigateTo(Screen.ConditionScanner)
                                    } else {
                                        viewModel.navigateTo(Screen.MarketWatch)
                                    }
                                }
                            )
                        }

                        is Screen.RuleBuilder -> {
                            RuleBuilderScreen(
                                stocks = stocks,
                                dataManager = viewModel.dataManager,
                                initialStock = screen.stock,
                                initialRuleType = screen.ruleType,
                                initialCustomModule = screen.initialCustomModule,
                                availableModules = availableModules,
                                agentState = agentState,
                                onGenerateModuleWithAgent = { viewModel.generateModuleWithAgent(it) },
                                onClearAgentState = { viewModel.resetAgentState() },
                                onSaveRule = { rule -> viewModel.saveRule(rule, navigateToList = true) },
                                onOpenBacktest = { stock, ruleType ->
                                    viewModel.navigateTo(Screen.Backtest(stock = stock, ruleType = ruleType))
                                },
                                onOpenBacktestWithModule = { stock, module ->
                                    viewModel.openBacktestWithModule(stock, module)
                                },
                                onNavigateBack = { viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 0)) }
                            )
                        }

                        is Screen.SmartMoney -> {
                            val renderSmartMoney: @Composable (Modifier) -> Unit = { mod ->
                                SmartMoneyInsightsScreen(
                                    state = smartMoneyState,
                                    initialTab = screen.initialTab,
                                    onSelectGuru = { guruId -> viewModel.selectGuru(guruId) },
                                    onRefreshAll = { viewModel.refreshSmartMoneyData() },
                                    onOpenStockChart = { symbol ->
                                        if (isExpandedDesk && stocks.any { it.symbol.equals(symbol, ignoreCase = true) }) {
                                            deskActiveConditionLabels = emptyList()
                                            deskFocusedSymbol = symbol
                                        } else {
                                            viewModel.openStockBySymbol(symbol)
                                        }
                                    },
                                    onCopyGuruToGroup = { guru -> viewModel.copyGuruToFavoriteGroup(guru) },
                                    onNavigateBack = { viewModel.navigateTo(Screen.MarketWatch) },
                                    modifier = mod
                                )
                            }
                            if (isExpandedDesk && deskFocusedStock != null) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    renderSmartMoney(Modifier.weight(0.46f).fillMaxHeight())
                                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(appTokens.border))
                                    RightPaneLiveChart(modifier = Modifier.weight(0.54f).fillMaxHeight())
                                }
                            } else {
                                renderSmartMoney(Modifier.fillMaxSize())
                            }
                        }

                        is Screen.FactCheck -> {
                            val renderFactCheck: @Composable (Modifier) -> Unit = { mod ->
                                FactCheckScreen(
                                    uiState = factCheckState,
                                    inputText = factCheckInputText,
                                    factCheckMode = factCheckMode,
                                    includeTier2CrossCheck = factCheckTier2CrossCheck,
                                    includeWhiteHouseConfirm = factCheckWhiteHouseConfirm,
                                    onInputTextChange = { viewModel.updateFactCheckInput(it) },
                                    onSelectPreset = { viewModel.selectFactCheckPreset(it) },
                                    onSelectMode = { viewModel.setFactCheckMode(it) },
                                    onToggleTier2CrossCheck = { viewModel.setFactCheckTier2CrossCheck(it) },
                                    onToggleWhiteHouseConfirm = { viewModel.setFactCheckWhiteHouseConfirm(it) },
                                    onRunFactCheck = { viewModel.runFactCheck() },
                                    onDispatchVerifiedAlert = { viewModel.dispatchFactCheckNotification() },
                                    onNavigateBack = { viewModel.navigateTo(Screen.MarketWatch) },
                                    modifier = mod
                                )
                            }
                            if (isExpandedDesk && deskFocusedStock != null) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    renderFactCheck(Modifier.weight(0.46f).fillMaxHeight())
                                    Box(modifier = Modifier.width(1.dp).fillMaxHeight().background(appTokens.border))
                                    RightPaneLiveChart(modifier = Modifier.weight(0.54f).fillMaxHeight())
                                }
                            } else {
                                renderFactCheck(Modifier.fillMaxSize())
                            }
                        }
                    }
                }

                // Kinetic Art Geometric Sweep Veil on Page-to-Page Transitions
                KineticArtTransitionOverlay(
                    transitionKey = currentScreen,
                    direction = navDirection
                )

                // Unified Theme + Update + Gemini Drawing-Animation Navigation Hub + 30s Cooldown Refresh
                DrawingHubOverlay(
                    visible = isHubExpanded && showBottomBar,
                    activeRouteKey = activeRouteKey,
                    selectedThemeMode = themeMode,
                    onSelectThemeMode = { viewModel.setThemeMode(it) },
                    selectedPalette = expressivePalette,
                    onSelectPalette = { viewModel.setExpressivePalette(it) },
                    updateState = updateState,
                    onCheckAppUpdate = { viewModel.checkForAppUpdate() },
                    onDownloadAndInstallUpdate = { release ->
                        viewModel.downloadUpdateApk(release) { apkFile -> launchApkInstall(apkFile) }
                    },
                    onInstallReadyApk = { apkFile -> launchApkInstall(apkFile) },
                    backupStatusMessage = backupStatus,
                    onExportBackup = { exportBackupLauncher.launch("stocky_backup.json") },
                    onImportBackup = { importBackupLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
                    unreadCount = unreadCount,
                    activeRuleCount = activeRuleCount,
                    stockCount = stocks.size,
                    refreshCooldownSeconds = refreshCooldownSeconds,
                    isRefreshing = syncStatus.isLoading,
                    marketIndices = marketIndices,
                    onDismiss = { isHubExpanded = false },
                    onOpenMarket = { viewModel.navigateTo(Screen.MarketWatch) },
                    onOpenScanner = { viewModel.navigateTo(Screen.ConditionScanner) },
                    onOpenAlertsHub = { viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 0)) },
                    onOpenChart = {
                        val defaultChartStock = (currentScreen as? Screen.StockDetail)?.stock
                            ?: stocks.find { it.symbol == "MSFT" }
                            ?: stocks.firstOrNull()
                        if (defaultChartStock != null) {
                            viewModel.navigateTo(Screen.StockDetail(defaultChartStock))
                        }
                    },
                    onOpenSmartMoney = { tab -> viewModel.navigateTo(Screen.SmartMoney(initialTab = tab)) },
                    onOpenFactCheck = {
                        viewModel.navigateTo(Screen.FactCheck)
                        if (factCheckState is com.example.ui.screens.FactCheckUiState.Idle) {
                            viewModel.runFactCheck()
                        }
                    },
                    onRefreshChartAndMarket = {
                        val activeSym = (currentScreen as? Screen.StockDetail)?.stock?.symbol
                        viewModel.refreshMarketData(activeSymbol = activeSym)
                    }
                )

                // Floating Luminous Glass Pill Bottom Dock (Chrome-Only Glassmorphism)
                if (showBottomBar) {
                    MinimalBottomCommandDock(
                        activeRouteKey = activeRouteKey,
                        isHubExpanded = isHubExpanded,
                        unreadCount = unreadCount,
                        refreshCooldownSeconds = refreshCooldownSeconds,
                        onSelectMarket = {
                            isHubExpanded = false
                            viewModel.navigateTo(Screen.MarketWatch)
                        },
                        onSelectScanner = {
                            isHubExpanded = false
                            viewModel.navigateTo(Screen.ConditionScanner)
                        },
                        onSelectAlertsHub = {
                            isHubExpanded = false
                            viewModel.navigateTo(Screen.AlertHistoryList(initialTab = 0))
                        },
                        onToggleHub = { isHubExpanded = !isHubExpanded },
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }

                QuickAlertBanner(
                    alert = latestAlert,
                    onDismiss = { viewModel.dismissBanner() },
                    onClick = { alert ->
                        viewModel.dismissBanner()
                        viewModel.markHistoryAsRead(alert.id)
                        val stock = stocks.find { it.symbol == alert.symbol }
                        if (stock != null) {
                            viewModel.navigateTo(Screen.StockDetail(stock))
                        }
                    }
                )

                if (showDocs) {
                    ArchitectureDocsDialog(onDismiss = { viewModel.closeArchitectureDocs() })
                }
        }
    }
}
