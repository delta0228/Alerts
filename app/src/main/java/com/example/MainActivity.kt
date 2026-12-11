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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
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
import com.example.ui.screens.MarketWatchScreen
import com.example.ui.screens.RuleBuilderScreen
import com.example.ui.screens.RulesBacktestHubScreen
import com.example.ui.screens.StockDetailScreen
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
        is Screen.RuleBuilder -> "alerts"
    }

    fun screenOrder(s: Screen): Int = when (s) {
        is Screen.MarketWatch -> 0
        is Screen.ConditionScanner -> 1
        is Screen.AlertHistoryList, is Screen.RulesList, is Screen.Backtest -> 2
        is Screen.StockDetail -> 3
        is Screen.RuleBuilder -> 4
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
                                onSelectStock = { viewModel.navigateTo(Screen.StockDetail(it)) },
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
                                onRefreshNow = { viewModel.refreshMarketData() },
                                onClearCooldownNotice = { viewModel.clearCooldownNotice() },
                                onSearchRemoteStock = { query -> viewModel.searchAndAddRemoteStock(query) }
                            )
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
                            ConditionScannerScreen(
                                dataManager = viewModel.dataManager,
                                onSelectStock = { viewModel.navigateTo(Screen.StockDetail(it, returnToScanner = true)) },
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
                            )
                        }

                        is Screen.RulesList, is Screen.AlertHistoryList -> {
                            val hubInitialTab = (screen as? Screen.AlertHistoryList)?.initialTab ?: 0
                            val hubInitialStock = (screen as? Screen.AlertHistoryList)?.initialStockId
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
                                initialTab = hubInitialTab,
                                initialStockSymbol = hubInitialStock,
                                onGenerateModuleWithAgent = { viewModel.generateModuleWithAgent(it) },
                                onClearAgentState = { viewModel.resetAgentState() },
                                onSaveRule = { rule -> viewModel.saveRule(rule, navigateToList = false) },
                                onToggleRule = { id, enabled -> viewModel.toggleRule(id, enabled) },
                                onDeleteRule = { id -> viewModel.deleteRule(id) },
                                onSelectStock = { viewModel.navigateTo(Screen.StockDetail(it)) },
                                onMarkAsRead = { viewModel.markHistoryAsRead(it) },
                                onMarkAllAsRead = { viewModel.markAllHistoriesAsRead() },
                                onClearAllHistories = { viewModel.clearAllHistories() }
                            )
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
