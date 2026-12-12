package com.example.data

import com.example.data.local.AlertHistoryDao
import com.example.data.local.AlertRuleDao
import com.example.data.local.BacktestRunDao
import com.example.data.local.CachedCandleDao
import com.example.data.local.CandleJsonCodec
import com.example.data.local.FavoriteGroupDao
import com.example.data.local.HoldingDao
import com.example.data.local.RecentSearchDao
import com.example.data.local.StockDao
import com.example.data.local.entities.AlertHistoryEntity
import com.example.data.local.entities.AlertRuleEntity
import com.example.data.local.entities.BacktestRunEntity
import com.example.data.local.entities.CachedCandleEntity
import com.example.data.local.entities.FavoriteGroupEntity
import com.example.data.local.entities.HoldingEntity
import com.example.data.local.entities.RecentSearchEntity
import com.example.data.local.entities.StockEntity
import com.example.model.AlertHistory
import com.example.model.AlertRule
import com.example.model.Candle
import com.example.model.ChartTimeframe
import com.example.model.RuleScope
import com.example.model.RuleType
import com.example.model.Stock
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.map

class StockRepository(
    private val stockDao: StockDao,
    private val alertRuleDao: AlertRuleDao,
    private val alertHistoryDao: AlertHistoryDao,
    private val cachedCandleDao: CachedCandleDao? = null,
    private val recentSearchDao: RecentSearchDao? = null,
    private val backtestRunDao: BacktestRunDao? = null,
    private val favoriteGroupDao: FavoriteGroupDao? = null,
    private val holdingDao: HoldingDao? = null
) {
    val allStocks: Flow<List<Stock>> = stockDao.getAllStocks().map { list ->
        list.map { it.toDomain() }
    }

    val favoriteStocks: Flow<List<Stock>> = stockDao.getFavoriteStocks().map { list ->
        list.map { it.toDomain() }
    }

    val allRules: Flow<List<AlertRule>> = alertRuleDao.getAllRules().map { list ->
        list.map { it.toDomain() }
    }

    val allHistories: Flow<List<AlertHistory>> = alertHistoryDao.getAllHistories().map { list ->
        list.map { it.toDomain() }
    }

    val unreadCount: Flow<Int> = alertHistoryDao.getUnreadCount()

    suspend fun insertStocks(stocks: List<Stock>) {
        stockDao.insertStocks(stocks.map { StockEntity.fromDomain(it) })
    }

    suspend fun toggleFavorite(symbol: String, isFavorite: Boolean) {
        stockDao.toggleFavorite(symbol, isFavorite)
    }

    suspend fun insertRule(rule: AlertRule): Long {
        return alertRuleDao.insertRule(rule.toEntity())
    }

    suspend fun setRuleEnabled(id: Long, isEnabled: Boolean) {
        alertRuleDao.setRuleEnabled(id, isEnabled)
    }

    suspend fun deleteRule(id: Long) {
        alertRuleDao.deleteRuleById(id)
    }

    suspend fun updateRuleLastTriggered(id: Long, timestamp: Long) {
        alertRuleDao.updateLastTriggered(id, timestamp)
    }

    suspend fun getActiveRules(): List<AlertRule> {
        return alertRuleDao.getActiveRules().map { it.toDomain() }
    }

    suspend fun insertHistory(history: AlertHistory): Long {
        return alertHistoryDao.insertHistory(history.toEntity())
    }

    suspend fun markHistoryAsRead(id: Long) {
        alertHistoryDao.markAsRead(id)
    }

    suspend fun markAllHistoriesAsRead() {
        alertHistoryDao.markAllAsRead()
    }

    suspend fun clearAllHistories() {
        alertHistoryDao.clearAll()
    }

    val recentSearches: Flow<List<RecentSearchEntity>> =
        recentSearchDao?.getRecentSearches() ?: emptyFlow()

    val recentBacktestRuns: Flow<List<BacktestRunEntity>> =
        backtestRunDao?.getRecentRuns() ?: emptyFlow()

    val allHoldings: Flow<List<HoldingEntity>> =
        holdingDao?.getAllHoldings() ?: emptyFlow()

    suspend fun getAllHoldingsSnapshot(): List<HoldingEntity> {
        return holdingDao?.getAllHoldingsSnapshot().orEmpty()
    }

    suspend fun upsertHolding(holding: HoldingEntity) {
        if (holding.quantity <= 0.0) {
            holdingDao?.deleteBySymbol(holding.symbol)
        } else {
            holdingDao?.upsert(holding)
        }
    }

    suspend fun replaceAllHoldings(holdings: List<HoldingEntity>) {
        val dao = holdingDao ?: return
        dao.clearAll()
        if (holdings.isNotEmpty()) {
            dao.upsertAll(holdings.filter { it.quantity > 0.0 })
        }
    }

    suspend fun deleteHolding(symbol: String) {
        holdingDao?.deleteBySymbol(symbol)
    }

    suspend fun clearBacktestRuns() {
        backtestRunDao?.clearAll()
    }

    suspend fun saveCachedCandles(symbol: String, timeframeKey: String, candles: List<Candle>) {
        if (cachedCandleDao == null || candles.isEmpty()) return
        val key = "${symbol.uppercase()}_$timeframeKey"
        cachedCandleDao.upsert(
            CachedCandleEntity(
                cacheKey = key,
                symbol = symbol.uppercase(),
                timeframeKey = timeframeKey,
                candlesJson = CandleJsonCodec.encode(candles),
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun loadCachedCandles(symbol: String, timeframeKey: String): Pair<List<Candle>, Long>? {
        val dao = cachedCandleDao ?: return null
        val key = "${symbol.uppercase()}_$timeframeKey"
        val entity = dao.getByKey(key) ?: return null
        val decoded = CandleJsonCodec.decode(entity.candlesJson)
        return if (decoded.isNotEmpty()) decoded to entity.updatedAtMillis else null
    }

    suspend fun recordRecentSearch(query: String, resolvedSymbol: String = "") {
        val q = query.trim()
        if (q.isEmpty()) return
        recentSearchDao?.upsert(
            RecentSearchEntity(
                query = q,
                resolvedSymbol = resolvedSymbol,
                searchedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveBacktestRun(run: BacktestRunEntity): Long {
        return backtestRunDao?.insert(run) ?: 0L
    }

    suspend fun loadFavoriteGroupsFromDb(): List<FavoriteGroup> {
        val rows = favoriteGroupDao?.getAllOrdered().orEmpty()
        return rows.map { row ->
            FavoriteGroup(
                id = row.id,
                name = row.name,
                colorHex = row.colorHex,
                symbols = row.symbolsCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            )
        }
    }

    suspend fun syncFavoriteGroupsToDb(groups: List<FavoriteGroup>) {
        val dao = favoriteGroupDao ?: return
        dao.clearAll()
        dao.upsertAll(
            groups.mapIndexed { idx, g ->
                FavoriteGroupEntity(
                    id = g.id,
                    name = g.name,
                    colorHex = g.colorHex,
                    symbolsCsv = g.symbols.distinct().joinToString(","),
                    sortOrder = idx
                )
            }
        )
    }
}

// Mapper extension functions
private fun AlertRuleEntity.toDomain(): AlertRule {
    return AlertRule(
        id = id,
        name = name,
        scope = try { RuleScope.valueOf(scope) } catch (e: Exception) { RuleScope.SPECIFIC },
        targetSymbol = targetSymbol,
        targetSymbolName = targetSymbolName,
        timeframe = try { ChartTimeframe.valueOf(timeframe) } catch (e: Exception) { ChartTimeframe.M5 },
        ruleType = try { RuleType.valueOf(ruleType) } catch (e: Exception) { RuleType.PRICE_ABOVE },
        thresholdValue = thresholdValue,
        param1 = param1,
        param2 = param2,
        cooldownMinutes = cooldownMinutes,
        isEnabled = isEnabled,
        lastTriggeredAt = lastTriggeredAt,
        createdAt = createdAt,
        customExpressionJson = customExpressionJson,
        customExpressionSummary = customExpressionSummary
    )
}

private fun AlertRule.toEntity(): AlertRuleEntity {
    return AlertRuleEntity(
        id = id,
        name = name,
        scope = scope.name,
        targetSymbol = targetSymbol,
        targetSymbolName = targetSymbolName,
        timeframe = timeframe.name,
        ruleType = ruleType.name,
        thresholdValue = thresholdValue,
        param1 = param1,
        param2 = param2,
        cooldownMinutes = cooldownMinutes,
        isEnabled = isEnabled,
        lastTriggeredAt = lastTriggeredAt,
        createdAt = createdAt,
        customExpressionJson = customExpressionJson,
        customExpressionSummary = customExpressionSummary
    )
}

private fun AlertHistoryEntity.toDomain(): AlertHistory {
    return AlertHistory(
        id = id,
        ruleId = ruleId,
        ruleName = ruleName,
        ruleType = try { RuleType.valueOf(ruleType) } catch (e: Exception) { RuleType.PRICE_ABOVE },
        symbol = symbol,
        stockName = stockName,
        triggeredPrice = triggeredPrice,
        changeRate = changeRate,
        message = message,
        timestamp = timestamp,
        isRead = isRead
    )
}

private fun AlertHistory.toEntity(): AlertHistoryEntity {
    return AlertHistoryEntity(
        id = id,
        ruleId = ruleId,
        ruleName = ruleName,
        ruleType = ruleType.name,
        symbol = symbol,
        stockName = stockName,
        triggeredPrice = triggeredPrice,
        changeRate = changeRate,
        message = message,
        timestamp = timestamp,
        isRead = isRead
    )
}
