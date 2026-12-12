package com.example.data

import android.content.Context
import com.example.data.remote.MarketDataRemoteSource
import com.example.data.remote.OfflineMarketFallback
import com.example.engine.RuleEvaluationEngine
import com.example.engine.TechnicalAnalysisEngine
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.MarketIndex
import com.example.model.MarketSyncStatus
import com.example.model.MarketType
import com.example.model.RuleScope
import com.example.model.RuleType
import com.example.model.Stock
import com.example.notification.NotificationHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import java.util.concurrent.ConcurrentHashMap

class StockDataManager(
    private val context: Context,
    private val repository: StockRepository,
    private val remoteSource: MarketDataRemoteSource = MarketDataRemoteSource()
) {
    companion object {
        const val AUTO_REFRESH_INTERVAL_MS = 2L * 60L * 60L * 1000L // 2 hours
        const val MANUAL_REFRESH_COOLDOWN_MS = 30L * 1000L          // 30 seconds
        private const val PREFS_NAME = "market_sync_prefs"
        private const val KEY_LAST_SYNC_MS = "last_sync_millis"
        private const val KEY_CACHED_INDICES = "cached_indices"
        private const val KEY_USD_KRW_RATE = "cached_usd_krw_rate"
    }

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val notificationHelper = NotificationHelper(context)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _stocks = MutableStateFlow<List<Stock>>(emptyList())
    val stocks: StateFlow<List<Stock>> = _stocks.asStateFlow()

    private val _marketIndices = MutableStateFlow<List<MarketIndex>>(emptyList())
    val marketIndices: StateFlow<List<MarketIndex>> = _marketIndices.asStateFlow()

    private val _sparklines = MutableStateFlow<Map<String, List<Double>>>(emptyMap())
    val sparklines: StateFlow<Map<String, List<Double>>> = _sparklines.asStateFlow()

    private val _usdKrwRate = MutableStateFlow(
        prefs.getFloat(KEY_USD_KRW_RATE, com.example.engine.PortfolioValuationEngine.DEFAULT_USD_KRW_RATE.toFloat()).toDouble()
            .takeIf { it > 500.0 } ?: com.example.engine.PortfolioValuationEngine.DEFAULT_USD_KRW_RATE
    )
    val usdKrwRate: StateFlow<Double> = _usdKrwRate.asStateFlow()

    private val _syncStatus = MutableStateFlow(MarketSyncStatus(isLoading = false))
    val syncStatus: StateFlow<MarketSyncStatus> = _syncStatus.asStateFlow()

    private val candleCache = ConcurrentHashMap<String, MutableMap<String, CachedCandleSeries>>()

    private val _candleVersion = MutableStateFlow(0L)
    val candleVersion: StateFlow<Long> = _candleVersion.asStateFlow()

    private val _isCandleLoading = MutableStateFlow(false)
    val isCandleLoading: StateFlow<Boolean> = _isCandleLoading.asStateFlow()

    private val _candleError = MutableStateFlow<String?>(null)
    val candleError: StateFlow<String?> = _candleError.asStateFlow()

    private val _isMonitoring = MutableStateFlow(true)
    val isMonitoring: StateFlow<Boolean> = _isMonitoring.asStateFlow()

    private val _latestAlertEvent = MutableStateFlow<AlertHistory?>(null)
    val latestAlertEvent: StateFlow<AlertHistory?> = _latestAlertEvent.asStateFlow()

    private val _refreshCooldownSeconds = MutableStateFlow(0)
    val refreshCooldownSeconds: StateFlow<Int> = _refreshCooldownSeconds.asStateFlow()

    @Volatile
    private var lastManualRefreshAtMs: Long = 0L

    private val inFlightCandleKeys = ConcurrentHashMap.newKeySet<String>()
    private val lastTriggeredByRuleSymbol = ConcurrentHashMap<String, Long>()
    private val lastTriggeredBarTsByRuleSymbol = ConcurrentHashMap<String, Long>()

    private data class CachedCandleSeries(
        val candles: List<CalculatedCandle>,
        val fetchedAtMillis: Long
    )

    init {
        scope.launch {
            initWatchlistAndRules()
            val lastSyncMs = prefs.getLong(KEY_LAST_SYNC_MS, 0L)
            val cachedIndices = loadCachedIndices()
            if (cachedIndices.isNotEmpty()) {
                _marketIndices.value = cachedIndices
            }

            val now = System.currentTimeMillis()
            val hasValidPrices = _stocks.value.isNotEmpty() && _stocks.value.all { it.currentPrice > 0.0 }
            val needsInitialFetch = lastSyncMs == 0L ||
                (now - lastSyncMs) >= AUTO_REFRESH_INTERVAL_MS ||
                !hasValidPrices ||
                cachedIndices.isEmpty()

            if (needsInitialFetch) {
                refreshAllMarketData()
                prefetchBaseCandlesForScanner()
            } else {
                _syncStatus.value = MarketSyncStatus(
                    isLoading = false,
                    lastUpdatedMillis = lastSyncMs,
                    nextAutoRefreshMillis = lastSyncMs + AUTO_REFRESH_INTERVAL_MS,
                    errorMessage = null,
                    cooldownNotice = null,
                    isLiveConnected = true
                )
            }

            startAutoRefreshLoop()
            startConditionMonitoringEngine()
        }
    }

    private suspend fun initWatchlistAndRules() {
        val defaultExtraUsList = listOf(
            Stock("MSFT", "마이크로소프트 (Microsoft)", MarketType.US, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 89L, isFavorite = true),
            Stock("GOOGL", "구글 (Alphabet)", MarketType.US, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 88L),
            Stock("AMZN", "아마존 (Amazon)", MarketType.US, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 88L)
        )
        val defaultCryptoList = listOf(
            Stock("BTC-USD", "비트코인 (BTC)", MarketType.CRYPTO, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 87L, isFavorite = true),
            Stock("ETH-USD", "이더리움 (ETH)", MarketType.CRYPTO, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 86L, isFavorite = true),
            Stock("SOL-USD", "솔라나 (SOL)", MarketType.CRYPTO, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 85L),
            Stock("XRP-USD", "리플 (XRP)", MarketType.CRYPTO, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 84L),
            Stock("DOGE-USD", "도지코인 (DOGE)", MarketType.CRYPTO, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 83L)
        )
        val persistedStocks = repository.allStocks.first()
        val watchlist = if (persistedStocks.isNotEmpty()) {
            val existingSymbols = persistedStocks.map { it.symbol.uppercase() }.toSet()
            val missingDefaults = (defaultExtraUsList + defaultCryptoList)
                .filter { it.symbol.uppercase() !in existingSymbols }
            if (missingDefaults.isNotEmpty()) {
                repository.insertStocks(missingDefaults)
                persistedStocks + missingDefaults
            } else {
                persistedStocks
            }
        } else {
            val defaultWatchlist = listOf(
                Stock("005930", "삼성전자", MarketType.KOSPI, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 100L, isFavorite = true),
                Stock("000660", "SK하이닉스", MarketType.KOSPI, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 99L, isFavorite = true),
                Stock("373220", "LG에너지솔루션", MarketType.KOSPI, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 98L),
                Stock("005380", "현대차", MarketType.KOSPI, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 97L),
                Stock("035420", "NAVER", MarketType.KOSPI, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 96L, isFavorite = true),
                Stock("068270", "셀트리온", MarketType.KOSPI, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 95L),
                Stock("247540", "에코프로비엠", MarketType.KOSDAQ, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 94L, isFavorite = true),
                Stock("035720", "카카오", MarketType.KOSPI, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 93L),
                Stock("005490", "POSCO홀딩스", MarketType.KOSPI, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 92L),
                Stock("086520", "에코프로", MarketType.KOSDAQ, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 91L),
                Stock("NVDA", "엔비디아 (NVIDIA)", MarketType.US, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 90L, isFavorite = true),
                Stock("AAPL", "애플 (Apple)", MarketType.US, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 89L),
                Stock("TSLA", "테슬라 (Tesla)", MarketType.US, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L, 88L)
            ) + defaultExtraUsList + defaultCryptoList
            repository.insertStocks(defaultWatchlist)
            defaultWatchlist
        }
        _stocks.value = watchlist

        val existingRules = repository.allRules.first()
        if (existingRules.isEmpty()) {
            val sampleRules = listOf(
                AlertRule(
                    name = "삼성전자 5일/20일 골든크로스",
                    scope = RuleScope.SPECIFIC,
                    targetSymbol = "005930",
                    targetSymbolName = "삼성전자",
                    timeframe = ChartTimeframe.M5,
                    ruleType = RuleType.MA_GOLDEN_CROSS,
                    param1 = 5,
                    param2 = 20,
                    cooldownMinutes = 15
                ),
                AlertRule(
                    name = "코스피 전체 RSI 30 이하 과매도 포착",
                    scope = RuleScope.ALL_KOSPI,
                    timeframe = ChartTimeframe.M15,
                    ruleType = RuleType.RSI_OVERSOLD,
                    thresholdValue = 30.0,
                    cooldownMinutes = 60
                ),
                AlertRule(
                    name = "관심종목 거래량 2배 폭증 알림",
                    scope = RuleScope.FAVORITES,
                    timeframe = ChartTimeframe.DAILY,
                    ruleType = RuleType.VOLUME_SURGE,
                    thresholdValue = 2.0,
                    cooldownMinutes = 60
                )
            )
            sampleRules.forEach { repository.insertRule(it) }
        }
    }

    /**
     * Manual refresh trigger with 30-second cooldown enforcement.
     * Refreshes all live market quotes AND force-reloads candles for activeSymbol (chart) & scanner.
     */
    fun refreshNow(activeSymbol: String? = null) {
        val currentStatus = _syncStatus.value
        if (currentStatus.isLoading) return

        val now = System.currentTimeMillis()
        val elapsed = now - lastManualRefreshAtMs
        if (lastManualRefreshAtMs > 0L && elapsed in 0 until MANUAL_REFRESH_COOLDOWN_MS) {
            val remainSec = ((MANUAL_REFRESH_COOLDOWN_MS - elapsed) + 999L) / 1000L
            _refreshCooldownSeconds.value = remainSec.toInt()
            _syncStatus.value = currentStatus.copy(
                cooldownNotice = "차트·시세 갱신은 30초 쿨타임이 적용됩니다. (${remainSec}초 후 가능)"
            )
            return
        }

        lastManualRefreshAtMs = now
        startRefreshCooldownTicker()
        _syncStatus.value = currentStatus.copy(cooldownNotice = null)
        scope.launch {
            refreshAllMarketData()
            if (!activeSymbol.isNullOrBlank()) {
                ensureCandlesLoaded(activeSymbol, ChartTimeframe.DAILY, 1, forceRefresh = true)
                ensureCandlesLoaded(activeSymbol, ChartTimeframe.M5, 1, forceRefresh = true)
            }
            prefetchBaseCandlesForScanner(forceRefresh = true)
        }
    }

    private fun startRefreshCooldownTicker() {
        scope.launch {
            while (isActive) {
                val remainMs = MANUAL_REFRESH_COOLDOWN_MS - (System.currentTimeMillis() - lastManualRefreshAtMs)
                if (remainMs <= 0L) {
                    _refreshCooldownSeconds.value = 0
                    break
                }
                _refreshCooldownSeconds.value = ((remainMs + 999L) / 1000L).toInt().coerceAtMost(30)
                delay(500L)
            }
        }
    }

    fun getLatestCandlesForEvaluation(symbol: String): List<CalculatedCandle> {
        val m5 = getCachedCandlesOrNull(symbol, ChartTimeframe.M5)
        if (m5.size >= 2) return m5
        return getCachedCandlesOrNull(symbol, ChartTimeframe.DAILY)
    }

    fun filterLocalStocks(query: String): List<Stock> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return _stocks.value
        val aliasMap = mapOf(
            "005930" to listOf("samsung", "삼전", "삼성"),
            "000660" to listOf("sk hynix", "hynix", "하이닉스"),
            "373220" to listOf("lg energy", "lges", "엘지"),
            "005380" to listOf("hyundai", "현대"),
            "035420" to listOf("naver", "네이버"),
            "068270" to listOf("celltrion", "셀트리온"),
            "247540" to listOf("ecopro", "에코프로"),
            "035720" to listOf("kakao", "카카오"),
            "005490" to listOf("posco", "포스코"),
            "MSFT" to listOf("microsoft", "msft", "마소", "마이크로소프트"),
            "NVDA" to listOf("nvidia", "nvda", "엔비디아"),
            "AAPL" to listOf("apple", "aapl", "애플"),
            "GOOGL" to listOf("google", "alphabet", "googl", "구글", "알파벳"),
            "AMZN" to listOf("amazon", "amzn", "아마존"),
            "TSLA" to listOf("tesla", "tsla", "테슬라"),
            "BTC-USD" to listOf("bitcoin", "btc", "비트코인", "비트"),
            "ETH-USD" to listOf("ethereum", "eth", "이더리움", "이더"),
            "SOL-USD" to listOf("solana", "sol", "솔라나"),
            "XRP-USD" to listOf("ripple", "xrp", "리플"),
            "DOGE-USD" to listOf("dogecoin", "doge", "도지")
        )
        return _stocks.value.filter { stock ->
            stock.name.lowercase().contains(q) ||
                stock.symbol.lowercase().contains(q) ||
                stock.market.name.lowercase().contains(q) ||
                aliasMap[stock.symbol]?.any { it.contains(q) || q.contains(it) } == true
        }
    }

    fun clearCooldownNotice() {
        if (_syncStatus.value.cooldownNotice != null) {
            _syncStatus.value = _syncStatus.value.copy(cooldownNotice = null)
        }
    }

    suspend fun refreshAllMarketData() {
        val currentList = _stocks.value
        if (currentList.isEmpty()) return

        _syncStatus.value = _syncStatus.value.copy(
            isLoading = true,
            errorMessage = null,
            cooldownNotice = null
        )
        val semaphore = Semaphore(4)

        try {
            val (quoteResults, indexResults) = coroutineScope {
                val stockJobs = currentList.map { stock ->
                    async {
                        semaphore.withPermit {
                            remoteSource.fetchLiveQuote(stock)
                        }
                    }
                }
                val indexDefs = listOf(
                    "^KS11" to "KOSPI",
                    "^KQ11" to "KOSDAQ",
                    "^IXIC" to "NASDAQ",
                    "^GSPC" to "S&P 500"
                )
                val indexJobs = indexDefs.map { (sym, title) ->
                    async {
                        semaphore.withPermit {
                            remoteSource.fetchMarketIndex(sym, title)
                        }
                    }
                }
                val fxJob = async {
                    semaphore.withPermit {
                        remoteSource.fetchUsdKrwRate()
                    }
                }
                val fxRate = fxJob.await()
                if (fxRate != null && fxRate > 500.0) {
                    _usdKrwRate.value = fxRate
                    prefs.edit().putFloat(KEY_USD_KRW_RATE, fxRate.toFloat()).apply()
                }
                stockJobs.awaitAll() to indexJobs.awaitAll()
            }

            val sparkMap = _sparklines.value.toMutableMap()
            var successCount = 0
            val updatedStocks = currentList.mapIndexed { index, oldStock ->
                val snapshot = quoteResults.getOrNull(index)
                if (snapshot != null) {
                    successCount++
                    if (snapshot.sparkline.isNotEmpty()) {
                        sparkMap[oldStock.symbol] = snapshot.sparkline
                    }
                    snapshot.stock.copy(isFavorite = oldStock.isFavorite)
                } else {
                    oldStock
                }
            }

            if (successCount > 0) {
                _stocks.value = updatedStocks
                _sparklines.value = sparkMap
                repository.insertStocks(updatedStocks)
                updateLatestCandlePrices(updatedStocks)
            }

            val validIndices = indexResults.filterNotNull()
            if (validIndices.isNotEmpty()) {
                _marketIndices.value = validIndices
                saveCachedIndices(validIndices)
            }

            if (successCount > 0 || validIndices.isNotEmpty()) {
                val syncedAt = System.currentTimeMillis()
                prefs.edit().putLong(KEY_LAST_SYNC_MS, syncedAt).apply()
                _syncStatus.value = MarketSyncStatus(
                    isLoading = false,
                    lastUpdatedMillis = syncedAt,
                    nextAutoRefreshMillis = syncedAt + AUTO_REFRESH_INTERVAL_MS,
                    errorMessage = null,
                    cooldownNotice = null,
                    isLiveConnected = true
                )
            } else {
                // Hydrate any 0.0-price stocks with offline fallback reference snapshots so UI is never blank
                val hydrated = currentList.map { OfflineMarketFallback.hydrateIfZero(it) }
                if (hydrated != currentList) {
                    _stocks.value = hydrated
                    repository.insertStocks(hydrated)
                }
                _syncStatus.value = _syncStatus.value.copy(
                    isLoading = false,
                    errorMessage = "오프라인/캐시 모드로 표시 중입니다. 네트워크 복구 후 갱신하세요.",
                    isLiveConnected = false
                )
            }
        } catch (e: Exception) {
            val hydrated = currentList.map { OfflineMarketFallback.hydrateIfZero(it) }
            if (hydrated != currentList) {
                _stocks.value = hydrated
            }
            _syncStatus.value = _syncStatus.value.copy(
                isLoading = false,
                errorMessage = "시세 동기화 오류(오프라인 캐시 사용): ${e.message ?: "연결 실패"}",
                isLiveConnected = false
            )
        }
    }

    private suspend fun prefetchBaseCandlesForScanner(forceRefresh: Boolean = false) {
        val currentList = _stocks.value
        val semaphore = Semaphore(3)
        coroutineScope {
            currentList.map { stock ->
                async {
                    semaphore.withPermit {
                        ensureCandlesLoaded(stock.symbol, ChartTimeframe.M5, 1, forceRefresh = forceRefresh)
                        if (stock.isFavorite) {
                            ensureCandlesLoaded(stock.symbol, ChartTimeframe.DAILY, 1, forceRefresh = forceRefresh)
                        }
                    }
                }
            }.awaitAll()
        }
    }

    private fun updateLatestCandlePrices(updatedStocks: List<Stock>) {
        var changed = false
        updatedStocks.forEach { stock ->
            if (stock.currentPrice <= 0.0) return@forEach
            val map = candleCache[stock.symbol] ?: return@forEach
            map.forEach { (key, series) ->
                if (series.candles.isNotEmpty()) {
                    val raw = series.candles.map { it.candle }.toMutableList()
                    val last = raw.last()
                    raw[raw.lastIndex] = last.copy(
                        close = stock.currentPrice,
                        high = maxOf(last.high, stock.currentPrice),
                        low = minOf(last.low, stock.currentPrice)
                    )
                    map[key] = series.copy(candles = TechnicalAnalysisEngine.calculateIndicators(raw))
                    changed = true
                }
            }
        }
        if (changed) {
            _candleVersion.value++
        }
    }

    private fun cacheKey(timeframe: ChartTimeframe, customDays: Int, rangeSuffix: String? = null): String {
        val base = if (timeframe == ChartTimeframe.CUSTOM_DAYS) "CUSTOM_DAYS_$customDays" else timeframe.name
        return if (rangeSuffix != null) "${base}_$rangeSuffix" else base
    }

    fun getCandles(symbol: String, timeframe: ChartTimeframe, customDays: Int = 1): List<CalculatedCandle> {
        val key = cacheKey(timeframe, customDays)
        val cached = candleCache[symbol]?.get(key)?.candles
        if (!cached.isNullOrEmpty()) return cached

        val flightKey = "${symbol}_$key"
        if (inFlightCandleKeys.add(flightKey)) {
            scope.launch {
                try {
                    ensureCandlesLoaded(symbol, timeframe, customDays)
                } finally {
                    inFlightCandleKeys.remove(flightKey)
                }
            }
        }
        return emptyList()
    }

    private fun getCachedCandlesOrNull(symbol: String, timeframe: ChartTimeframe, customDays: Int = 1): List<CalculatedCandle> {
        return candleCache[symbol]?.get(cacheKey(timeframe, customDays))?.candles.orEmpty()
    }

    suspend fun ensureCandlesLoaded(
        symbol: String,
        timeframe: ChartTimeframe,
        customDays: Int = 1,
        forceRefresh: Boolean = false,
        lookbackYears: Int? = null
    ): List<CalculatedCandle> {
        val rangeSuffix = lookbackYears?.let { remoteSource.resolveYahooRange(timeframe, customDays, it) }
        val key = cacheKey(timeframe, customDays, rangeSuffix)
        val existing = candleCache[symbol]?.get(key)
        val ttlMs = if (timeframe.minutes < 1440) MANUAL_REFRESH_COOLDOWN_MS else AUTO_REFRESH_INTERVAL_MS
        val now = System.currentTimeMillis()

        val fullSeries = if (!forceRefresh && existing != null && existing.candles.isNotEmpty() && (now - existing.fetchedAtMillis) < ttlMs) {
            existing.candles
        } else {
            val stock = _stocks.value.find { it.symbol == symbol }
            if (stock == null) {
                existing?.candles ?: emptyList()
            } else {
                // Try Room offline cache immediately before hitting network when not force-refreshing
                val roomCached = if (!forceRefresh) repository.loadCachedCandles(symbol, key) else null
                if (roomCached != null && (now - roomCached.second) < ttlMs) {
                    val calc = TechnicalAnalysisEngine.calculateIndicators(roomCached.first)
                    candleCache.getOrPut(symbol) { ConcurrentHashMap() }[key] =
                        CachedCandleSeries(calc, roomCached.second)
                    _candleVersion.value++
                    calc
                } else {
                    _isCandleLoading.value = true
                    _candleError.value = null
                    try {
                        val raw = remoteSource.fetchCandles(stock, timeframe, customDays, lookbackYears)
                        if (raw.isNotEmpty()) {
                            repository.saveCachedCandles(symbol, key, raw)
                            val calculated = TechnicalAnalysisEngine.calculateIndicators(raw)
                            candleCache.getOrPut(symbol) { ConcurrentHashMap() }[key] =
                                CachedCandleSeries(calculated, System.currentTimeMillis())
                            _candleVersion.value++
                            _isCandleLoading.value = false
                            calculated
                        } else {
                            _isCandleLoading.value = false
                            val fallbackRaw = roomCached?.first
                                ?: existing?.candles?.map { it.candle }
                                ?: OfflineMarketFallback.synthesizeCandles(stock, timeframe)
                            val calculated = TechnicalAnalysisEngine.calculateIndicators(fallbackRaw)
                            candleCache.getOrPut(symbol) { ConcurrentHashMap() }[key] =
                                CachedCandleSeries(calculated, System.currentTimeMillis())
                            _candleVersion.value++
                            if (roomCached == null && existing?.candles.isNullOrEmpty()) {
                                _candleError.value = "오프라인 캐시/참조 차트로 표시 중입니다."
                            }
                            calculated
                        }
                    } catch (e: Exception) {
                        _isCandleLoading.value = false
                        val fallbackRaw = roomCached?.first
                            ?: existing?.candles?.map { it.candle }
                            ?: OfflineMarketFallback.synthesizeCandles(stock, timeframe)
                        val calculated = TechnicalAnalysisEngine.calculateIndicators(fallbackRaw)
                        candleCache.getOrPut(symbol) { ConcurrentHashMap() }[key] =
                            CachedCandleSeries(calculated, System.currentTimeMillis())
                        _candleVersion.value++
                        _candleError.value = "오프라인 참조 차트 사용 (${e.message ?: "네트워크 오류"})"
                        calculated
                    }
                }
            }
        }

        return sliceCandlesByYears(fullSeries, timeframe, lookbackYears)
    }

    private fun sliceCandlesByYears(
        candles: List<CalculatedCandle>,
        timeframe: ChartTimeframe,
        lookbackYears: Int?
    ): List<CalculatedCandle> {
        if (lookbackYears == null || candles.isEmpty()) return candles
        // Minute timeframes cannot span multi-year ranges on Yahoo Finance; return full fetched series
        if (timeframe == ChartTimeframe.M1 || timeframe == ChartTimeframe.M5 || timeframe == ChartTimeframe.M15) {
            return candles
        }
        val years = lookbackYears.coerceIn(1, 20)
        val lastTimestamp = candles.last().candle.timestamp
        val millisPerYear = 365.25 * 24 * 60 * 60 * 1000.0
        val cutoffMillis = lastTimestamp - (years * millisPerYear).toLong()
        val sliced = candles.filter { it.candle.timestamp >= cutoffMillis }
        return if (sliced.isNotEmpty()) sliced else candles
    }

    suspend fun searchAndAddStock(query: String): List<Stock> {
        val remoteMatches = remoteSource.searchRemoteStocks(query)
        repository.recordRecentSearch(
            query = query,
            resolvedSymbol = remoteMatches.firstOrNull()?.symbol.orEmpty()
        )
        if (remoteMatches.isNotEmpty()) {
            val existingSymbols = _stocks.value.map { it.symbol }.toSet()
            val newOnes = remoteMatches.filter { it.symbol !in existingSymbols }
            if (newOnes.isNotEmpty()) {
                val merged = _stocks.value + newOnes
                _stocks.value = merged
                repository.insertStocks(newOnes)
            }
        }
        return remoteMatches
    }

    suspend fun fetchStockNews(stock: Stock, limit: Int = 8): List<com.example.data.remote.StockNewsArticle> {
        return remoteSource.fetchStockNews(stock, limit)
    }

    /**
     * 2-hour periodic auto-refresh loop when monitoring is active
     */
    private fun startAutoRefreshLoop() {
        scope.launch {
            while (isActive) {
                delay(60_000L) // Check every minute without hitting network
                if (!_isMonitoring.value) continue
                val lastSync = _syncStatus.value.lastUpdatedMillis ?: 0L
                val elapsed = System.currentTimeMillis() - lastSync
                if (elapsed >= AUTO_REFRESH_INTERVAL_MS) {
                    refreshAllMarketData()
                    prefetchBaseCandlesForScanner(forceRefresh = true)
                }
            }
        }
    }

    /**
     * Continuous Condition Monitoring Engine loop (evaluates cached data in memory)
     */
    private fun startConditionMonitoringEngine() {
        scope.launch {
            while (isActive) {
                delay(10_000L)
                if (!_isMonitoring.value) continue

                val activeRules = repository.getActiveRules()
                if (activeRules.isEmpty()) continue

                val currentStocks = _stocks.value
                val now = System.currentTimeMillis()

                for (rule in activeRules) {
                    val cooldownMs = rule.cooldownMinutes * 60_000L
                    for (stock in currentStocks) {
                        if (stock.currentPrice <= 0.0) continue
                        val pairKey = "${rule.id}:${stock.symbol}"
                        val lastPairTime = lastTriggeredByRuleSymbol[pairKey] ?: 0L
                        if (cooldownMs > 0L && (now - lastPairTime) < cooldownMs) continue

                        val candles = getCachedCandlesOrNull(stock.symbol, rule.timeframe)
                        if (candles.isEmpty()) continue
                        val latestBarTs = candles.last().candle.timestamp
                        if (lastTriggeredBarTsByRuleSymbol[pairKey] == latestBarTs) continue

                        val alertHistory = RuleEvaluationEngine.evaluateRule(
                            rule = rule.copy(lastTriggeredAt = maxOf(rule.lastTriggeredAt, lastPairTime)),
                            stock = stock,
                            calculatedCandles = candles,
                            currentTime = now
                        )

                        if (alertHistory != null) {
                            lastTriggeredByRuleSymbol[pairKey] = now
                            lastTriggeredBarTsByRuleSymbol[pairKey] = latestBarTs
                            val insertedId = repository.insertHistory(alertHistory)
                            repository.updateRuleLastTriggered(rule.id, now)

                            val fullAlert = alertHistory.copy(id = insertedId)
                            _latestAlertEvent.value = fullAlert
                            notificationHelper.sendStockAlertNotification(fullAlert)
                        }
                    }
                }
            }
        }
    }

    private fun saveCachedIndices(indices: List<MarketIndex>) {
        val serialized = indices.joinToString(";") { idx ->
            val spark = idx.sparkline.joinToString(",")
            "${idx.symbol}|${idx.title}|${idx.price}|${idx.changeRate}|$spark"
        }
        prefs.edit().putString(KEY_CACHED_INDICES, serialized).apply()
    }

    private fun loadCachedIndices(): List<MarketIndex> {
        val raw = prefs.getString(KEY_CACHED_INDICES, null) ?: return emptyList()
        return raw.split(";").mapNotNull { entry ->
            val parts = entry.split("|")
            if (parts.size < 4) return@mapNotNull null
            val symbol = parts[0]
            val title = parts[1]
            val price = parts[2].toDoubleOrNull() ?: return@mapNotNull null
            val rate = parts[3].toDoubleOrNull() ?: 0.0
            val spark = parts.getOrNull(4)?.split(",")?.mapNotNull { it.toDoubleOrNull() }.orEmpty()
            MarketIndex(symbol, title, price, rate, spark)
        }
    }

    fun toggleMonitoring() {
        _isMonitoring.value = !_isMonitoring.value
    }

    fun dismissLatestAlert() {
        _latestAlertEvent.value = null
    }

    fun toggleFavorite(symbol: String) {
        scope.launch {
            val stock = _stocks.value.find { it.symbol == symbol } ?: return@launch
            val newFav = !stock.isFavorite
            _stocks.value = _stocks.value.map {
                if (it.symbol == symbol) it.copy(isFavorite = newFav) else it
            }
            repository.toggleFavorite(symbol, newFav)
        }
    }

    /**
     * Run manual full-market scan on cached M5/DAILY candles
     */
    fun runPresetScan(ruleType: RuleType, threshold: Double, param1: Int = 5, param2: Int = 20): List<Pair<Stock, String>> {
        val results = mutableListOf<Pair<Stock, String>>()
        val dummyRule = AlertRule(
            name = "즉시 스캔",
            ruleType = ruleType,
            thresholdValue = threshold,
            param1 = param1,
            param2 = param2,
            cooldownMinutes = 0
        )

        _stocks.value.forEach { stock ->
            if (stock.currentPrice <= 0.0) return@forEach
            val candles = getCandles(stock.symbol, ChartTimeframe.M5).ifEmpty {
                getCandles(stock.symbol, ChartTimeframe.DAILY)
            }
            if (candles.isEmpty()) return@forEach
            val alert = RuleEvaluationEngine.evaluateRule(dummyRule, stock, candles)
            if (alert != null) {
                results.add(stock to alert.message)
            }
        }
        return results
    }

    /**
     * Run full-market scan for a custom agent-generated composite expression (ModularConditionSpec).
     */
    fun runCustomModuleScan(spec: com.example.engine.ModularConditionSpec): List<Pair<Stock, String>> {
        val results = mutableListOf<Pair<Stock, String>>()
        val json = ModularStrategyStore.serializeSpecToJson(spec)
        val dummyRule = AlertRule(
            name = spec.name,
            ruleType = RuleType.CUSTOM_EXPRESSION,
            cooldownMinutes = 0,
            customExpressionJson = json,
            customExpressionSummary = spec.entrySummary()
        )
        _stocks.value.forEach { stock ->
            if (stock.currentPrice <= 0.0) return@forEach
            val candles = getCandles(stock.symbol, ChartTimeframe.DAILY).ifEmpty {
                getCandles(stock.symbol, ChartTimeframe.M5)
            }
            if (candles.isEmpty()) return@forEach
            val alert = RuleEvaluationEngine.evaluateRule(dummyRule, stock, candles)
            if (alert != null) {
                results.add(stock to alert.message)
            }
        }
        return results
    }
}
