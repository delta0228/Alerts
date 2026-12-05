package com.example

import android.Manifest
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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoGraph
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.ListAlt
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ai.configureAppCheck
import com.example.ui.Screen
import com.example.ui.StockAlertViewModel
import com.example.ui.components.ClayCanvasBox
import com.example.ui.components.DrawingHubOverlay
import com.example.ui.components.MinimalBottomCommandDock
import com.example.ui.components.QuickAlertBanner
import com.example.ui.components.claySurface
import com.example.ui.screens.AlertHistoryScreen
import com.example.ui.screens.ArchitectureDocsDialog
import com.example.ui.screens.BacktestScreen
import com.example.ui.screens.ConditionScannerScreen
import com.example.ui.screens.MarketWatchScreen
import com.example.ui.screens.RuleBuilderScreen
import com.example.ui.screens.RulesListScreen
import com.example.ui.screens.StockDetailScreen
import com.example.ui.theme.BrandPrimary
import com.example.ui.theme.ClayBorder
import com.example.ui.theme.ClayCanvas
import com.example.ui.theme.ClayCanvasDeep
import com.example.ui.theme.ClaySurface
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.NeonRed
import com.example.ui.theme.TextMuted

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
            MyApplicationTheme(darkTheme = true) {
                StockAlertApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun StockAlertApp(viewModel: StockAlertViewModel) {
    val context = LocalContext.current

    // Request Android 13+ Notification permission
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

    if (currentScreen !is Screen.MarketWatch) {
        BackHandler {
            viewModel.navigateTo(Screen.MarketWatch)
        }
    }

    val showBottomBar = currentScreen !is Screen.StockDetail && currentScreen !is Screen.RuleBuilder
    var isHubExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(currentScreen) {
        isHubExpanded = false
    }

    val activeRuleCount = remember(allRules) { allRules.count { it.isEnabled } }

    ClayCanvasBox(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            containerColor = ClayCanvas,
            bottomBar = {
                if (showBottomBar) {
                    MinimalBottomCommandDock(
                        isMarketSelected = currentScreen is Screen.MarketWatch,
                        isAlertsSelected = currentScreen is Screen.AlertHistoryList || currentScreen is Screen.RulesList,
                        isHubExpanded = isHubExpanded,
                        unreadCount = unreadCount,
                        activeRuleCount = activeRuleCount,
                        onSelectMarket = {
                            isHubExpanded = false
                            viewModel.navigateTo(Screen.MarketWatch)
                        },
                        onToggleHub = { isHubExpanded = !isHubExpanded },
                        onSelectAlerts = {
                            isHubExpanded = false
                            viewModel.navigateTo(Screen.AlertHistoryList)
                        }
                    )
                }
            },
            modifier = Modifier.fillMaxSize()
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                AnimatedContent(
                    targetState = currentScreen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "ScreenTransition"
                ) { screen ->
                    when (screen) {
                        is Screen.MarketWatch -> {
                            MarketWatchScreen(
                                stocks = stocks,
                                isMonitoring = isMonitoring,
                                onToggleMonitoring = { viewModel.toggleMonitoring() },
                                onSelectStock = { viewModel.navigateTo(Screen.StockDetail(it)) },
                                onToggleFavorite = { viewModel.toggleFavorite(it) },
                                onQuickAddAlert = { stock ->
                                    viewModel.navigateTo(Screen.RuleBuilder(stock = stock))
                                },
                                onOpenRuleBuilder = {
                                    viewModel.navigateTo(Screen.RuleBuilder())
                                },
                                onOpenConditionScanner = {
                                    viewModel.navigateTo(Screen.ConditionScanner)
                                },
                                onOpenBacktest = {
                                    viewModel.navigateTo(Screen.Backtest())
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
                                onSaveRule = { rule -> viewModel.saveRule(rule) },
                                onNavigateBack = { viewModel.navigateTo(Screen.MarketWatch) }
                            )
                        }

                        is Screen.ConditionScanner -> {
                            val customModules = remember(availableModules) {
                                availableModules.filter { it.sourceTag != com.example.engine.ModuleSourceTag.BUILTIN }
                            }
                            ConditionScannerScreen(
                                dataManager = viewModel.dataManager,
                                onSelectStock = { viewModel.navigateTo(Screen.StockDetail(it)) },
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
                                            ruleType = com.example.model.RuleType.CUSTOM_EXPRESSION,
                                            initialCustomModule = module
                                        )
                                    )
                                }
                            )
                        }

                        is Screen.RulesList -> {
                            RulesListScreen(
                                rules = allRules,
                                onToggleRule = { id, enabled -> viewModel.toggleRule(id, enabled) },
                                onDeleteRule = { id -> viewModel.deleteRule(id) },
                                onAddNewRule = { viewModel.navigateTo(Screen.RuleBuilder()) }
                            )
                        }

                        is Screen.AlertHistoryList -> {
                            AlertHistoryScreen(
                                histories = allHistories,
                                stocks = stocks,
                                onSelectStock = { viewModel.navigateTo(Screen.StockDetail(it)) },
                                onMarkAsRead = { viewModel.markHistoryAsRead(it) },
                                onMarkAllAsRead = { viewModel.markAllHistoriesAsRead() },
                                onClearAll = { viewModel.clearAllHistories() }
                            )
                        }

                        is Screen.StockDetail -> {
                            val liveStock = stocks.find { it.symbol == screen.stock.symbol } ?: screen.stock
                            val rulesForStock = allRules.filter {
                                it.targetSymbol == liveStock.symbol || it.scope.name.startsWith("ALL")
                            }
                            StockDetailScreen(
                                stock = liveStock,
                                dataManager = viewModel.dataManager,
                                activeRulesForStock = rulesForStock,
                                onToggleRule = { id, enabled -> viewModel.toggleRule(id, enabled) },
                                onDeleteRule = { id -> viewModel.deleteRule(id) },
                                onAddAlert = { viewModel.navigateTo(Screen.RuleBuilder(stock = liveStock)) },
                                onOpenBacktest = { stock, side ->
                                    viewModel.navigateTo(Screen.Backtest(stock = stock, initialSide = side))
                                },
                                longShortAgentState = longShortState,
                                onRecommendLongShort = { st, tf, candles, opts ->
                                    viewModel.recommendLongShortStrategy(st, tf, candles, opts)
                                },
                                onApplyLongShortToBacktest = { rec ->
                                    viewModel.applyRecommendationToBacktest(rec)
                                },
                                onToggleFavorite = { viewModel.toggleFavorite(liveStock.symbol) },
                                onNavigateBack = { viewModel.navigateTo(Screen.MarketWatch) }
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
                                onSaveRule = { rule -> viewModel.saveRule(rule) },
                                onOpenBacktest = { stock, ruleType ->
                                    viewModel.navigateTo(Screen.Backtest(stock = stock, ruleType = ruleType))
                                },
                                onOpenBacktestWithModule = { stock, module ->
                                    viewModel.openBacktestWithModule(stock, module)
                                },
                                onNavigateBack = { viewModel.navigateTo(Screen.MarketWatch) }
                            )
                        }
                    }
                }

                // Drawing-Animated Consolidated Hub Overlay radiating from Bottom Dock Center
                DrawingHubOverlay(
                    visible = isHubExpanded && showBottomBar,
                    isMonitoring = isMonitoring,
                    activeRuleCount = activeRuleCount,
                    marketIndices = marketIndices,
                    onDismiss = { isHubExpanded = false },
                    onOpenBacktest = { viewModel.navigateTo(Screen.Backtest()) },
                    onOpenScanner = { viewModel.navigateTo(Screen.ConditionScanner) },
                    onOpenRuleBuilder = { viewModel.navigateTo(Screen.RuleBuilder()) },
                    onOpenRulesList = { viewModel.navigateTo(Screen.RulesList) },
                    onToggleMonitoring = { viewModel.toggleMonitoring() },
                    onRefreshMarket = { viewModel.refreshMarketData() },
                    onOpenDocs = { viewModel.openArchitectureDocs() }
                )

                // Floating Claymorphic Alert Pill Banner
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

                // Architecture & Specifications Dialog
                if (showDocs) {
                    ArchitectureDocsDialog(onDismiss = { viewModel.closeArchitectureDocs() })
                }
            }
        }
    }
}
