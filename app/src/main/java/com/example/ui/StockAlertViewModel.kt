package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AgentGenerationState
import com.example.ai.ConditionModuleAgent
import com.example.ai.LongShortAgentState
import com.example.ai.LongShortRecommendation
import com.example.ai.LongShortStrategyAgent
import com.example.ai.StrategyContextOption
import com.example.data.ModularStrategyStore
import com.example.data.StockDataManager
import com.example.data.StockRepository
import com.example.data.local.StockDatabase
import com.example.engine.BuiltInConditionModules
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.engine.TradeSide
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.CalculatedCandle
import com.example.model.ChartTimeframe
import com.example.model.MarketIndex
import com.example.model.MarketSyncStatus
import com.example.model.RuleType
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
    data class StockDetail(val stock: Stock) : Screen()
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
    data object AlertHistoryList : Screen()
    data object ConditionScanner : Screen()
}

class StockAlertViewModel(application: Application) : AndroidViewModel(application) {

    private val db = StockDatabase.getDatabase(application)
    val repository = StockRepository(db.stockDao(), db.alertRuleDao(), db.alertHistoryDao())
    val dataManager = StockDataManager(application, repository)
    private val modularStrategyStore = ModularStrategyStore(application)

    val stocks: StateFlow<List<Stock>> = dataManager.stocks
    val marketIndices: StateFlow<List<MarketIndex>> = dataManager.marketIndices
    val sparklines: StateFlow<Map<String, List<Double>>> = dataManager.sparklines
    val syncStatus: StateFlow<MarketSyncStatus> = dataManager.syncStatus
    val isMonitoring: StateFlow<Boolean> = dataManager.isMonitoring
    val latestAlert: StateFlow<AlertHistory?> = dataManager.latestAlertEvent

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
    }

    fun refreshMarketData() {
        dataManager.refreshNow()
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

    fun saveRule(rule: AlertRule) {
        viewModelScope.launch {
            repository.insertRule(rule)
            _currentScreen.value = Screen.RulesList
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
