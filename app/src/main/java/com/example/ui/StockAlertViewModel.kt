package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AgentGenerationState
import com.example.ai.ConditionModuleAgent
import com.example.ai.GeminiApiKeyStore
import com.example.ai.LongShortAgentState
import com.example.ai.LongShortRecommendation
import com.example.ai.LongShortStrategyAgent
import com.example.ai.StockNewsSummaryAgent
import com.example.ai.StockNewsUiState
import com.example.ai.StrategyContextOption
import com.example.data.AppDataBackupManager
import com.example.data.FavoriteGroup
import com.example.data.FavoriteGroupStore
import com.example.data.ModularStrategyStore
import com.example.data.StockDataManager
import com.example.data.StockRepository
import com.example.data.local.StockDatabase
import com.example.data.local.entities.BacktestRunEntity
import com.example.data.local.entities.HoldingEntity
import com.example.data.remote.CuratedGuruPortfolios
import com.example.data.remote.SmartMoneyRemoteSource
import com.example.engine.BacktestResult
import com.example.engine.BuiltInConditionModules
import com.example.engine.DisplayCurrency
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.engine.TradeSide
import com.example.factcheck.ClaimVerificationEngine
import com.example.factcheck.DeterministicClaimExtractor
import com.example.factcheck.FactCheckMode
import com.example.factcheck.FactCheckPipeline
import com.example.factcheck.FactCheckPreset
import com.example.factcheck.FactCheckSampleCatalog
import com.example.factcheck.GeminiClaimExtractor
import com.example.factcheck.InMemoryEvidenceProvider
import com.example.factcheck.LiveOfficialEvidenceProvider
import com.example.factcheck.SourceWhitelistRegistry
import com.example.factcheck.UnverifiedAuditLogger
import com.example.factcheck.WhitelistedEvidenceRetriever
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.GuruPortfolio
import com.example.model.MarketIndex
import com.example.model.MarketSyncStatus
import com.example.model.MarketType
import com.example.model.RuleType
import com.example.model.SmartMoneyUiState
import android.content.Context
import com.example.BuildConfig
import com.example.notification.NotificationHelper
import com.example.ui.screens.FactCheckUiState
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.ExpressivePaletteId
import com.example.ui.theme.SpatialMaterialMode
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateState
import com.example.update.ReleaseVersionComparator
import com.example.update.UpdateReleaseInfo
import com.example.worker.BackgroundAlertScheduler
import com.example.model.Stock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class Screen {
    data object MarketWatch : Screen()
    data class StockDetail(
        val stock: Stock,
        val returnToScanner: Boolean = false,
        val activeConditionLabels: List<String> = emptyList(),
        val highlightBollinger: Boolean = false,
        val highlightRsi: Boolean = false,
        val highlightMacd: Boolean = false
    ) : Screen()
    data class RuleBuilder(
        val stock: Stock? = null,
        val ruleType: RuleType? = null,
        val initialCustomModule: ModularConditionSpec? = null
    ) : Screen()
    data class Backtest(
        val stock: Stock? = null,
        val ruleType: RuleType? = null,
        val initialSide: TradeSide = TradeSide.LONG,
        val initialTakeProfitPct: Double? = null,
        val initialStopLossPct: Double? = null,
        val initialMaxHoldBars: Int? = null
    ) : Screen()
    data object RulesList : Screen()
    data class AlertHistoryList(val initialTab: Int = 0, val initialStockId: String? = null) : Screen()
    data object ConditionScanner : Screen()
    data class SmartMoney(val initialTab: Int = 0) : Screen()
    data object FactCheck : Screen()
}

class StockAlertViewModel(application: Application) : AndroidViewModel(application) {

    private val db = StockDatabase.getDatabase(application)
    val repository = StockRepository(
        stockDao = db.stockDao(),
        alertRuleDao = db.alertRuleDao(),
        alertHistoryDao = db.alertHistoryDao(),
        cachedCandleDao = db.cachedCandleDao(),
        recentSearchDao = db.recentSearchDao(),
        backtestRunDao = db.backtestRunDao(),
        favoriteGroupDao = db.favoriteGroupDao(),
        holdingDao = db.holdingDao()
    )
    val dataManager = StockDataManager(application, repository)
    private val modularStrategyStore = ModularStrategyStore(application)
    private val favoriteGroupStore = FavoriteGroupStore(application)
    private val geminiApiKeyStore = GeminiApiKeyStore(application)
    private val v3Prefs = application.getSharedPreferences("stocky_v3_prefs", Context.MODE_PRIVATE)
    private val updateManager = AppUpdateManager()

    private val _geminiApiKey = MutableStateFlow(geminiApiKeyStore.loadApiKey())
    val geminiApiKey: StateFlow<String> = _geminiApiKey.asStateFlow()

    fun saveGeminiApiKey(key: String) {
        val clean = key.trim()
        geminiApiKeyStore.saveApiKey(clean)
        _geminiApiKey.value = clean
    }

    fun clearGeminiApiKey() {
        geminiApiKeyStore.clearApiKey()
        _geminiApiKey.value = ""
    }

    fun recordBacktestRun(result: BacktestResult) {
        viewModelScope.launch {
            repository.saveBacktestRun(
                BacktestRunEntity(
                    symbol = result.stock.symbol,
                    stockName = result.stock.name,
                    strategyLabel = result.strategyLabel,
                    totalReturnPct = result.totalReturnPct,
                    winRatePct = result.winRatePct,
                    maxDrawdownPct = result.maxDrawdownPct,
                    sharpeRatio = result.sharpeRatio,
                    totalTrades = result.totalTrades,
                    executedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    private val _themeMode = MutableStateFlow(AppThemeMode.GLACIAL_NORDIC)
    val themeMode: StateFlow<AppThemeMode> = _themeMode.asStateFlow()

    private val _updateState = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val updateState: StateFlow<AppUpdateState> = _updateState.asStateFlow()

    // --- Gemini Hub Integrated Fact-Check State ---
    private val _factCheckInputText = MutableStateFlow(FactCheckSampleCatalog.presets.first().inputText)
    val factCheckInputText: StateFlow<String> = _factCheckInputText.asStateFlow()

    private val _factCheckState = MutableStateFlow<FactCheckUiState>(FactCheckUiState.Idle)
    val factCheckState: StateFlow<FactCheckUiState> = _factCheckState.asStateFlow()

    private val _factCheckMode = MutableStateFlow(FactCheckMode.DEMO_SAMPLE)
    val factCheckMode: StateFlow<FactCheckMode> = _factCheckMode.asStateFlow()

    private val _factCheckTier2CrossCheck = MutableStateFlow(false)
    val factCheckTier2CrossCheck: StateFlow<Boolean> = _factCheckTier2CrossCheck.asStateFlow()

    private val _factCheckWhiteHouseConfirm = MutableStateFlow(false)
    val factCheckWhiteHouseConfirm: StateFlow<Boolean> = _factCheckWhiteHouseConfirm.asStateFlow()

    fun updateFactCheckInput(text: String) {
        _factCheckInputText.value = text
    }

    fun selectFactCheckPreset(preset: FactCheckPreset) {
        _factCheckMode.value = FactCheckMode.DEMO_SAMPLE
        _factCheckInputText.value = preset.inputText
        _factCheckTier2CrossCheck.value = preset.defaultTier2CrossCheck
        _factCheckWhiteHouseConfirm.value = preset.defaultWhiteHouseConfirm
        runFactCheck()
    }

    fun setFactCheckMode(mode: FactCheckMode) {
        _factCheckMode.value = mode
    }

    fun setFactCheckTier2CrossCheck(enabled: Boolean) {
        _factCheckTier2CrossCheck.value = enabled
    }

    fun setFactCheckWhiteHouseConfirm(enabled: Boolean) {
        _factCheckWhiteHouseConfirm.value = enabled
    }

    fun openFactCheckWithNews(newsText: String) {
        _factCheckMode.value = FactCheckMode.LIVE_ONLY
        _factCheckInputText.value = newsText
        _currentScreen.value = Screen.FactCheck
        runFactCheck()
    }

    fun runFactCheck() {
        val raw = _factCheckInputText.value.trim()
        if (raw.isEmpty()) {
            _factCheckState.value = FactCheckUiState.Error("검증할 뉴스·자막·리포트 문장을 입력해 주세요.")
            return
        }
        viewModelScope.launch {
            _factCheckState.value = FactCheckUiState.Running
            try {
                val app = getApplication<Application>()
                val whitelist = SourceWhitelistRegistry.loadDefault()
                val providers = when (_factCheckMode.value) {
                    FactCheckMode.LIVE_ONLY -> listOf(
                        LiveOfficialEvidenceProvider(enableTier2WireFeeds = true)
                    )
                    FactCheckMode.DEMO_SAMPLE -> listOf(
                        InMemoryEvidenceProvider(
                            FactCheckSampleCatalog.buildReferenceDocuments(
                                includeTier2CrossCheck = _factCheckTier2CrossCheck.value,
                                includeWhiteHouseConfirmation = _factCheckWhiteHouseConfirm.value
                            )
                        )
                    )
                }
                val apiKey = _geminiApiKey.value.trim()
                val extractor = if (apiKey.isNotEmpty()) {
                    GeminiClaimExtractor(
                        apiKey = apiKey,
                        fallback = DeterministicClaimExtractor(whitelist),
                        whitelist = whitelist
                    )
                } else {
                    DeterministicClaimExtractor(whitelist)
                }
                val logDir = java.io.File(app.filesDir, "factcheck_logs")
                val pipeline = FactCheckPipeline(
                    whitelist = whitelist,
                    claimExtractor = extractor,
                    evidenceRetriever = WhitelistedEvidenceRetriever(whitelist, providers),
                    verificationEngine = ClaimVerificationEngine(whitelist),
                    auditLogger = UnverifiedAuditLogger(logDir, maxRetainedRuns = UnverifiedAuditLogger.DEFAULT_MAX_RETAINED_RUNS)
                )
                val execution = pipeline.run(raw)
                _factCheckState.value = FactCheckUiState.Ready(execution = execution)
            } catch (e: CancellationException) {
                _factCheckState.value = FactCheckUiState.Idle
                throw e
            } catch (e: Exception) {
                _factCheckState.value = FactCheckUiState.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() } ?: "팩트체크 실행 중 오류가 발생했습니다."
                )
            }
        }
    }

    fun dispatchFactCheckNotification() {
        val ready = _factCheckState.value as? FactCheckUiState.Ready ?: return
        val notifier = NotificationHelper(getApplication())
        val sent = notifier.sendFactCheckedAlertNotification(ready.execution.alert)
        val notice = if (sent) {
            "VERIFIED ${ready.execution.alert.verifiedItems.size}건을 전용 채널(fact_check_alerts_channel)로 발송했습니다."
        } else {
            "확인된 사실(VERIFIED)이 없거나 알림 권한이 없어 발송하지 않았습니다."
        }
        _factCheckState.value = ready.copy(notificationNotice = notice)
    }

    fun setThemeMode(@Suppress("UNUSED_PARAMETER") mode: AppThemeMode) {
        _themeMode.value = AppThemeMode.GLACIAL_NORDIC
    }

    fun checkForAppUpdate() {
        if (_updateState.value is AppUpdateState.Checking || _updateState.value is AppUpdateState.Downloading) return
        viewModelScope.launch {
            _updateState.value = AppUpdateState.Checking
            val result = updateManager.checkLatestRelease()
            result.fold(
                onSuccess = { release ->
                    if (release == null) {
                        _updateState.value = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME, "none")
                    } else if (ReleaseVersionComparator.isNewerRelease(BuildConfig.VERSION_NAME, release.tagName)) {
                        _updateState.value = AppUpdateState.UpdateAvailable(release)
                    } else {
                        _updateState.value = AppUpdateState.UpToDate(BuildConfig.VERSION_NAME, release.tagName)
                    }
                },
                onFailure = { err ->
                    _updateState.value = AppUpdateState.Error(err.localizedMessage ?: "업데이트 확인 실패")
                }
            )
        }
    }

    fun downloadUpdateApk(release: UpdateReleaseInfo, onReadyToInstall: (java.io.File) -> Unit) {
        if (_updateState.value is AppUpdateState.Downloading) return
        viewModelScope.launch {
            _updateState.value = AppUpdateState.Downloading(release, 0f)
            val result = updateManager.downloadApk(
                context = getApplication(),
                release = release,
                onProgress = { p ->
                    _updateState.value = AppUpdateState.Downloading(release, p)
                }
            )
            result.fold(
                onSuccess = { file ->
                    _updateState.value = AppUpdateState.ReadyToInstall(release, file)
                    onReadyToInstall(file)
                },
                onFailure = { err ->
                    _updateState.value = AppUpdateState.Error(err.localizedMessage ?: "APK 다운로드 실패")
                }
            )
        }
    }

    private val _expressivePalette = MutableStateFlow(
        runCatching {
            ExpressivePaletteId.valueOf(
                v3Prefs.getString("palette_id", ExpressivePaletteId.ACID_COBALT.name)
                    ?: ExpressivePaletteId.ACID_COBALT.name
            )
        }.getOrDefault(ExpressivePaletteId.ACID_COBALT)
    )
    val expressivePalette: StateFlow<ExpressivePaletteId> = _expressivePalette.asStateFlow()

    private val _spatialMaterial = MutableStateFlow(
        runCatching {
            SpatialMaterialMode.valueOf(
                v3Prefs.getString("material_mode", SpatialMaterialMode.GLASS.name)
                    ?: SpatialMaterialMode.GLASS.name
            )
        }.getOrDefault(SpatialMaterialMode.GLASS)
    )
    val spatialMaterial: StateFlow<SpatialMaterialMode> = _spatialMaterial.asStateFlow()

    fun setExpressivePalette(palette: ExpressivePaletteId) {
        _expressivePalette.value = palette
        v3Prefs.edit().putString("palette_id", palette.name).apply()
    }

    fun setSpatialMaterial(material: SpatialMaterialMode) {
        _spatialMaterial.value = material
        v3Prefs.edit().putString("material_mode", material.name).apply()
    }

    val stocks: StateFlow<List<Stock>> = dataManager.stocks
    val marketIndices: StateFlow<List<MarketIndex>> = dataManager.marketIndices
    val sparklines: StateFlow<Map<String, List<Double>>> = dataManager.sparklines
    val usdKrwRate: StateFlow<Double> = dataManager.usdKrwRate
    val syncStatus: StateFlow<MarketSyncStatus> = dataManager.syncStatus
    val refreshCooldownSeconds: StateFlow<Int> = dataManager.refreshCooldownSeconds
    val isMonitoring: StateFlow<Boolean> = dataManager.isMonitoring
    val latestAlert: StateFlow<AlertHistory?> = dataManager.latestAlertEvent

    private val _displayCurrency = MutableStateFlow(
        runCatching {
            DisplayCurrency.valueOf(v3Prefs.getString("display_currency", DisplayCurrency.KRW.name) ?: DisplayCurrency.KRW.name)
        }.getOrDefault(DisplayCurrency.KRW)
    )
    val displayCurrency: StateFlow<DisplayCurrency> = _displayCurrency.asStateFlow()

    val holdings: StateFlow<List<HoldingEntity>> = repository.allHoldings.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val recentBacktestRuns: StateFlow<List<BacktestRunEntity>> = repository.recentBacktestRuns.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    private val _backupStatus = MutableStateFlow<String?>(null)
    val backupStatus: StateFlow<String?> = _backupStatus.asStateFlow()

    private val _stockNewsState = MutableStateFlow<StockNewsUiState>(StockNewsUiState.Idle)
    val stockNewsState: StateFlow<StockNewsUiState> = _stockNewsState.asStateFlow()
    private val newsCache = java.util.concurrent.ConcurrentHashMap<String, StockNewsUiState.Success>()

    private val smartMoneyRemote = SmartMoneyRemoteSource()
    private val _smartMoneyState = MutableStateFlow(
        SmartMoneyUiState(
            isLoading = true,
            positioning = SmartMoneyRemoteSource.fallbackNasdaqPositioning(),
            gurus = CuratedGuruPortfolios.ALL,
            selectedGuruId = CuratedGuruPortfolios.ALL.first().id
        )
    )
    val smartMoneyState: StateFlow<SmartMoneyUiState> = _smartMoneyState.asStateFlow()

    private val sec13fLastFetchedMs = mutableMapOf<String, Long>()
    private val sec13fCacheTtlMs = 6L * 60L * 60L * 1000L // 6 hours

    fun refreshSmartMoneyData() {
        viewModelScope.launch {
            _smartMoneyState.value = _smartMoneyState.value.copy(isLoading = true, errorMessage = null)
            val cot = smartMoneyRemote.fetchNasdaqFuturesPositioning()
            _smartMoneyState.value = _smartMoneyState.value.copy(
                isLoading = false,
                positioning = cot
            )
            val currentGuru = _smartMoneyState.value.selectedGuru
            if (currentGuru != null) {
                refreshSelectedGuruFromSecAndQuotes(currentGuru.id, forceSecRefresh = true)
            }
        }
    }

    fun selectGuru(guruId: String) {
        _smartMoneyState.value = _smartMoneyState.value.copy(selectedGuruId = guruId)
        refreshSelectedGuruFromSecAndQuotes(guruId, forceSecRefresh = false)
    }

    private fun refreshSelectedGuruFromSecAndQuotes(guruId: String, forceSecRefresh: Boolean) {
        val target = _smartMoneyState.value.gurus.find { it.id == guruId } ?: return
        viewModelScope.launch {
            _smartMoneyState.value = _smartMoneyState.value.copy(isRefreshingQuotes = true)
            val now = System.currentTimeMillis()
            val lastSecMs = sec13fLastFetchedMs[guruId] ?: 0L
            val needsSecFetch = forceSecRefresh || !target.isLiveSecFiling || (now - lastSecMs) >= sec13fCacheTtlMs
            val secUpdated = if (needsSecFetch) {
                val fetched = smartMoneyRemote.fetchLatestSec13fPortfolio(target)
                if (fetched.isLiveSecFiling) {
                    sec13fLastFetchedMs[guruId] = now
                }
                fetched
            } else {
                target
            }
            val hydrated = smartMoneyRemote.hydrateGuruPortfolioLiveQuotes(secUpdated)
            val updatedList = _smartMoneyState.value.gurus.map {
                if (it.id == guruId) hydrated else it
            }
            _smartMoneyState.value = _smartMoneyState.value.copy(
                isRefreshingQuotes = false,
                gurus = updatedList
            )
        }
    }

    fun copyGuruToFavoriteGroup(guru: GuruPortfolio) {
        val groupName = "${guru.investorName} 13F"
        val symbols = guru.holdings.map { it.symbol }
        val existing = _favoriteGroups.value.find { it.name == groupName }
        val updatedGroups = if (existing != null) {
            _favoriteGroups.value.map {
                if (it.id == existing.id) it.copy(symbols = symbols) else it
            }
        } else {
            val palette = FavoriteGroupStore.GROUP_COLOR_PALETTE
            _favoriteGroups.value + FavoriteGroup(
                id = "g_guru_${guru.id}",
                name = groupName,
                colorHex = palette[_favoriteGroups.value.size % palette.size],
                symbols = symbols
            )
        }
        persistGroups(updatedGroups)

        // Ensure guru stocks exist in local Room watchlist so Treemap/Donut can render them immediately
        viewModelScope.launch {
            val knownSymbols = stocks.value.map { it.symbol.uppercase() }.toSet()
            val missing = guru.holdings.filter { it.symbol.uppercase() !in knownSymbols }.map { h ->
                Stock(
                    symbol = h.symbol,
                    name = h.name,
                    market = MarketType.US,
                    currentPrice = h.livePrice,
                    changePrice = h.livePrice * (h.liveChangeRate / 100.0),
                    changeRate = h.liveChangeRate,
                    openPrice = h.livePrice,
                    highPrice = h.livePrice,
                    lowPrice = h.livePrice,
                    prevClosePrice = if (h.livePrice > 0.0) h.livePrice / (1.0 + h.liveChangeRate / 100.0) else 0.0,
                    volume = 1_000_000L,
                    tradingValue = (h.livePrice * 1_000_000L).toLong()
                )
            }
            if (missing.isNotEmpty()) {
                repository.insertStocks(missing)
                dataManager.refreshAllMarketData()
            }
        }
    }

    fun loadStockNews(stock: Stock, forceRefresh: Boolean = false) {
        val key = stock.symbol.uppercase()
        val cached = newsCache[key]
        val now = System.currentTimeMillis()
        // Keep Gemini AI summary cached for 2 hours, headlines for 10 minutes
        val ttlMs = if (cached?.summary?.sourceLabel == "GEMINI AI") 2 * 60 * 60_000L else 10 * 60_000L
        if (!forceRefresh && cached != null && (now - cached.summary.analyzedAtMillis) < ttlMs) {
            _stockNewsState.value = cached
            return
        }
        viewModelScope.launch {
            _stockNewsState.value = StockNewsUiState.Loading
            try {
                // Default load uses 0-token On-Device summary so browsing charts never wastes Gemini quota
                val articles = dataManager.fetchStockNews(stock, limit = 8)
                val summary = StockNewsSummaryAgent.summarizeOnDevice(stock = stock, articles = articles)
                val success = StockNewsUiState.Success(
                    symbol = stock.symbol,
                    articles = articles,
                    summary = summary
                )
                newsCache[key] = success
                _stockNewsState.value = success
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _stockNewsState.value = StockNewsUiState.Error(
                    symbol = stock.symbol,
                    message = "뉴스를 불러오지 못했습니다: ${e.localizedMessage ?: "네트워크 오류"}"
                )
            }
        }
    }

    /**
     * Explicit on-demand Gemini 2.5 Flash 3-line summary (only spends tokens when the user taps the AI button).
     */
    fun summarizeStockNewsWithGemini(stock: Stock) {
        val key = stock.symbol.uppercase()
        val current = (_stockNewsState.value as? StockNewsUiState.Success)
            ?.takeIf { it.symbol.equals(stock.symbol, ignoreCase = true) }
            ?: newsCache[key]
            ?: return
        if (current.isSummarizingAi || current.articles.isEmpty()) return

        viewModelScope.launch {
            _stockNewsState.value = current.copy(isSummarizingAi = true)
            try {
                val aiSummary = StockNewsSummaryAgent.summarizeNews(
                    stock = stock,
                    articles = current.articles,
                    apiKey = _geminiApiKey.value
                )
                val updated = current.copy(summary = aiSummary, isSummarizingAi = false)
                newsCache[key] = updated
                _stockNewsState.value = updated
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _stockNewsState.value = current.copy(isSummarizingAi = false)
            }
        }
    }

    fun toggleDisplayCurrency() {
        val next = if (_displayCurrency.value == DisplayCurrency.KRW) DisplayCurrency.USD else DisplayCurrency.KRW
        _displayCurrency.value = next
        v3Prefs.edit().putString("display_currency", next.name).apply()
    }

    fun saveHolding(symbol: String, quantity: Double, avgBuyPrice: Double, memo: String = "") {
        viewModelScope.launch {
            if (quantity <= 0.0) {
                repository.deleteHolding(symbol.uppercase())
            } else {
                repository.upsertHolding(
                    HoldingEntity(
                        symbol = symbol.uppercase(),
                        quantity = quantity,
                        avgBuyPrice = avgBuyPrice.coerceAtLeast(0.0),
                        memo = memo.trim(),
                        updatedAtMillis = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    fun deleteHolding(symbol: String) {
        viewModelScope.launch {
            repository.deleteHolding(symbol.uppercase())
        }
    }

    fun clearBacktestRuns() {
        viewModelScope.launch {
            repository.clearBacktestRuns()
        }
    }

    fun exportBackupJson(): String {
        val customMods = _availableModules.value.filter { it.sourceTag != ModuleSourceTag.BUILTIN }
        return AppDataBackupManager.exportToJson(
            groups = _favoriteGroups.value,
            holdings = holdings.value,
            rules = allRules.value,
            customModules = customMods
        )
    }

    fun importBackupJson(json: String) {
        viewModelScope.launch {
            val result = AppDataBackupManager.importFromJson(json)
            result.fold(
                onSuccess = { data ->
                    if (data.favoriteGroups.isNotEmpty()) {
                        persistGroups(data.favoriteGroups)
                    }
                    repository.replaceAllHoldings(data.holdings)
                    data.alertRules.forEach { repository.insertRule(it) }
                    if (data.customModules.isNotEmpty()) {
                        modularStrategyStore.saveCustomModules(data.customModules)
                        _availableModules.value = BuiltInConditionModules.ALL + data.customModules
                    }
                    _backupStatus.value = "복원 완료: 그룹 ${data.favoriteGroups.size} · 보유 ${data.holdings.size} · 규칙 ${data.alertRules.size}"
                },
                onFailure = { err ->
                    _backupStatus.value = "복원 실패: ${err.localizedMessage ?: "형식 오류"}"
                }
            )
        }
    }

    fun setBackupStatusMessage(message: String?) {
        _backupStatus.value = message
    }

    private val _favoriteGroups = MutableStateFlow(favoriteGroupStore.loadGroups())
    val favoriteGroups: StateFlow<List<FavoriteGroup>> = _favoriteGroups.asStateFlow()

    init {
        BackgroundAlertScheduler.schedulePeriodicScan(application)
        refreshSmartMoneyData()
        viewModelScope.launch {
            val dbGroups = repository.loadFavoriteGroupsFromDb()
            if (dbGroups.isNotEmpty()) {
                _favoriteGroups.value = dbGroups
            } else {
                repository.syncFavoriteGroupsToDb(_favoriteGroups.value)
            }
        }
    }

    private val _selectedGroupId = MutableStateFlow("ALL")
    val selectedGroupId: StateFlow<String> = _selectedGroupId.asStateFlow()

    val allRules: StateFlow<List<AlertRule>> = repository.allRules.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val allHistories: StateFlow<List<AlertHistory>> = repository.allHistories.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val unreadCount: StateFlow<Int> = repository.unreadCount.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = 0
    )

    private val _currentScreen = MutableStateFlow<Screen>(Screen.MarketWatch)
    val currentScreen: StateFlow<Screen> = _currentScreen.asStateFlow()

    private val _showArchitectureDocs = MutableStateFlow(false)
    val showArchitectureDocs: StateFlow<Boolean> = _showArchitectureDocs.asStateFlow()

    private val _availableModules = MutableStateFlow(modularStrategyStore.getAllAvailableModules())
    val availableModules: StateFlow<List<ModularConditionSpec>> = _availableModules.asStateFlow()

    private val _attachedModuleIds = MutableStateFlow(listOf(BuiltInConditionModules.RSI_30_MODULE.id))
    val attachedModuleIds: StateFlow<List<String>> = _attachedModuleIds.asStateFlow()

    private val _pipelineCombinator = MutableStateFlow(LogicalCombinator.AND)
    val pipelineCombinator: StateFlow<LogicalCombinator> = _pipelineCombinator.asStateFlow()

    private val _agentState = MutableStateFlow<AgentGenerationState>(AgentGenerationState.Idle)
    val agentState: StateFlow<AgentGenerationState> = _agentState.asStateFlow()

    private val _longShortState = MutableStateFlow<LongShortAgentState>(LongShortAgentState.Idle)
    val longShortState: StateFlow<LongShortAgentState> = _longShortState.asStateFlow()

    fun navigateTo(screen: Screen) {
        _currentScreen.value = screen
    }

    fun openArchitectureDocs() {
        _showArchitectureDocs.value = true
    }

    fun closeArchitectureDocs() {
        _showArchitectureDocs.value = false
    }

    fun toggleMonitoring() {
        dataManager.toggleMonitoring()
        if (dataManager.isMonitoring.value) {
            BackgroundAlertScheduler.schedulePeriodicScan(getApplication())
        } else {
            BackgroundAlertScheduler.cancelPeriodicScan(getApplication())
        }
    }

    fun openStockBySymbol(symbol: String) {
        val clean = symbol.trim()
        if (clean.isEmpty()) return
        val match = stocks.value.find { it.symbol.equals(clean, ignoreCase = true) }
        if (match != null) {
            _currentScreen.value = Screen.StockDetail(match)
        } else {
            viewModelScope.launch {
                val found = dataManager.searchAndAddStock(clean).firstOrNull()
                if (found != null) {
                    _currentScreen.value = Screen.StockDetail(found)
                }
            }
        }
    }

    private fun persistGroups(updated: List<FavoriteGroup>) {
        favoriteGroupStore.saveGroups(updated)
        _favoriteGroups.value = updated
        viewModelScope.launch {
            repository.syncFavoriteGroupsToDb(updated)
        }
    }

    fun refreshMarketData(activeSymbol: String? = null) {
        val targetSymbol = activeSymbol ?: (_currentScreen.value as? Screen.StockDetail)?.stock?.symbol
        dataManager.refreshNow(activeSymbol = targetSymbol)
    }

    fun selectGroup(groupId: String) {
        _selectedGroupId.value = groupId
    }

    fun createGroup(name: String, initialSymbol: String? = null) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val current = _favoriteGroups.value
        val palette = FavoriteGroupStore.GROUP_COLOR_PALETTE
        val newGroup = FavoriteGroup(
            id = "g_${System.currentTimeMillis()}",
            name = trimmed,
            colorHex = palette[current.size % palette.size],
            symbols = if (!initialSymbol.isNullOrBlank()) listOf(initialSymbol) else emptyList()
        )
        val updated = current + newGroup
        persistGroups(updated)
        if (initialSymbol == null) {
            _selectedGroupId.value = newGroup.id
        }
    }

    fun renameGroup(groupId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        val updated = _favoriteGroups.value.map {
            if (it.id == groupId) it.copy(name = trimmed) else it
        }
        persistGroups(updated)
    }

    fun cycleGroupColor(groupId: String) {
        val palette = FavoriteGroupStore.GROUP_COLOR_PALETTE
        val updated = _favoriteGroups.value.map { g ->
            if (g.id == groupId) {
                val nextIdx = (palette.indexOf(g.colorHex).takeIf { it >= 0 }?.plus(1) ?: 0) % palette.size
                g.copy(colorHex = palette[nextIdx])
            } else g
        }
        persistGroups(updated)
    }

    fun moveGroup(groupId: String, delta: Int) {
        val list = _favoriteGroups.value.toMutableList()
        val idx = list.indexOfFirst { it.id == groupId }
        val target = idx + delta
        if (idx < 0 || target !in list.indices) return
        val item = list.removeAt(idx)
        list.add(target, item)
        persistGroups(list)
    }

    fun toggleStockInGroup(groupId: String, symbol: String) {
        val updated = _favoriteGroups.value.map { g ->
            if (g.id == groupId) {
                val next = if (symbol in g.symbols) g.symbols.filterNot { it == symbol } else g.symbols + symbol
                g.copy(symbols = next)
            } else g
        }
        persistGroups(updated)
    }

    fun deleteGroup(groupId: String) {
        val updated = _favoriteGroups.value.filterNot { it.id == groupId }
        persistGroups(updated)
        if (_selectedGroupId.value == groupId) {
            _selectedGroupId.value = "ALL"
        }
    }

    fun clearCooldownNotice() {
        dataManager.clearCooldownNotice()
    }

    suspend fun searchAndAddRemoteStock(query: String): List<Stock> {
        return dataManager.searchAndAddStock(query)
    }

    fun toggleFavorite(symbol: String) {
        dataManager.toggleFavorite(symbol)
    }

    fun saveRule(rule: AlertRule, navigateToList: Boolean = true) {
        viewModelScope.launch {
            repository.insertRule(rule)
            if (navigateToList) {
                _currentScreen.value = Screen.RulesList
            }
        }
    }

    fun toggleRule(id: Long, isEnabled: Boolean) {
        viewModelScope.launch {
            repository.setRuleEnabled(id, isEnabled)
        }
    }

    fun deleteRule(id: Long) {
        viewModelScope.launch {
            repository.deleteRule(id)
        }
    }

    fun markHistoryAsRead(id: Long) {
        viewModelScope.launch {
            repository.markHistoryAsRead(id)
        }
    }

    fun markAllHistoriesAsRead() {
        viewModelScope.launch {
            repository.markAllHistoriesAsRead()
        }
    }

    fun clearAllHistories() {
        viewModelScope.launch {
            repository.clearAllHistories()
        }
    }

    fun dismissBanner() {
        dataManager.dismissLatestAlert()
    }

    fun toggleModuleAttached(moduleId: String) {
        val current = _attachedModuleIds.value
        _attachedModuleIds.value = if (current.contains(moduleId)) {
            if (current.size > 1) current - moduleId else current
        } else {
            current + moduleId
        }
    }

    fun setExclusiveModule(moduleId: String) {
        if (_availableModules.value.any { it.id == moduleId }) {
            _attachedModuleIds.value = listOf(moduleId)
        }
    }

    fun setPipelineCombinator(combinator: LogicalCombinator) {
        _pipelineCombinator.value = combinator
    }

    fun addOrUpdateCustomModule(spec: ModularConditionSpec, attachExclusively: Boolean = false) {
        val existingCustom = _availableModules.value.filter { it.sourceTag != ModuleSourceTag.BUILTIN }
        val updatedCustom = existingCustom.filterNot { it.id == spec.id } + spec
        modularStrategyStore.saveCustomModules(updatedCustom)
        _availableModules.value = BuiltInConditionModules.ALL + updatedCustom

        _attachedModuleIds.value = if (attachExclusively) {
            listOf(spec.id)
        } else {
            (_attachedModuleIds.value + spec.id).distinct()
        }
    }

    fun deleteCustomModule(moduleId: String) {
        val target = _availableModules.value.find { it.id == moduleId } ?: return
        if (target.sourceTag == ModuleSourceTag.BUILTIN) return
        val updatedCustom = _availableModules.value
            .filter { it.sourceTag != ModuleSourceTag.BUILTIN && it.id != moduleId }
        modularStrategyStore.saveCustomModules(updatedCustom)
        _availableModules.value = BuiltInConditionModules.ALL + updatedCustom

        val remainingAttached = _attachedModuleIds.value.filterNot { it == moduleId }
        _attachedModuleIds.value = remainingAttached.ifEmpty {
            listOf(BuiltInConditionModules.RSI_30_MODULE.id)
        }
    }

    fun generateModuleWithAgent(userPrompt: String) {
        if (_agentState.value is AgentGenerationState.Generating) return
        viewModelScope.launch {
            _agentState.value = AgentGenerationState.Generating("에이전트 연결 중...", 0)
            try {
                val generated = ConditionModuleAgent.generateConditionModule(
                    userPrompt = userPrompt,
                    apiKey = _geminiApiKey.value,
                    onProgress = { stage, chars ->
                        _agentState.value = AgentGenerationState.Generating(stage, chars)
                    }
                )
                addOrUpdateCustomModule(generated, attachExclusively = true)
                _agentState.value = AgentGenerationState.Success(generated)
            } catch (e: TimeoutCancellationException) {
                _agentState.value = AgentGenerationState.Error("AI 에이전트 응답 시간이 초과되었습니다. 다시 시도해 주세요.")
            } catch (e: CancellationException) {
                _agentState.value = AgentGenerationState.Idle
                throw e
            } catch (e: Exception) {
                val msg = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: "모듈 생성 중 오류가 발생했습니다. 조건 설명을 확인해 주세요."
                _agentState.value = AgentGenerationState.Error(msg)
            }
        }
    }

    fun resetAgentState() {
        _agentState.value = AgentGenerationState.Idle
    }

    fun recommendLongShortStrategy(
        stock: Stock,
        timeframe: ChartTimeframe,
        candles: List<CalculatedCandle>,
        selectedOptions: Set<StrategyContextOption>
    ) {
        if (_longShortState.value is LongShortAgentState.Analyzing) return
        viewModelScope.launch {
            _longShortState.value = LongShortAgentState.Analyzing(
                if (selectedOptions.isEmpty()) "Vanilla(티커 단독) 분석 준비 중..." else "선택 지표 수집 중..."
            )
            try {
                val effectiveCandles = if (selectedOptions.isNotEmpty() && candles.isEmpty()) {
                    dataManager.ensureCandlesLoaded(stock.symbol, timeframe)
                } else {
                    candles
                }
                val recommendation = LongShortStrategyAgent.recommendStrategy(
                    stock = stock,
                    timeframe = timeframe,
                    candles = effectiveCandles,
                    selectedOptions = selectedOptions,
                    onProgress = { stage, chars ->
                        _longShortState.value = LongShortAgentState.Analyzing(stage, chars)
                    }
                )
                _longShortState.value = LongShortAgentState.Success(recommendation)
            } catch (e: CancellationException) {
                _longShortState.value = LongShortAgentState.Idle
                throw e
            } catch (e: Exception) {
                _longShortState.value = LongShortAgentState.Error(
                    e.localizedMessage?.takeIf { it.isNotBlank() }
                        ?: "롱/숏 전략 추천 중 오류가 발생했습니다."
                )
            }
        }
    }

    fun applyRecommendationToBacktest(rec: LongShortRecommendation) {
        addOrUpdateCustomModule(rec.strategyModule, attachExclusively = true)
        val targetStock = stocks.value.find { it.symbol == rec.symbol }
        _currentScreen.value = Screen.Backtest(
            stock = targetStock,
            initialSide = rec.position.toTradeSide(),
            initialTakeProfitPct = rec.takeProfitPct,
            initialStopLossPct = rec.stopLossPct,
            initialMaxHoldBars = rec.maxHoldBars
        )
    }

    fun openBacktestWithModule(stock: Stock?, module: ModularConditionSpec) {
        addOrUpdateCustomModule(module, attachExclusively = true)
        _currentScreen.value = Screen.Backtest(
            stock = stock,
            initialTakeProfitPct = module.recommendedTakeProfitPct,
            initialStopLossPct = module.recommendedStopLossPct,
            initialMaxHoldBars = module.recommendedMaxHoldBars
        )
    }
}
