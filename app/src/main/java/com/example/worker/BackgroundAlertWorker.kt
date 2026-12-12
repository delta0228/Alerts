package com.example.worker

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.data.StockRepository
import com.example.data.local.StockDatabase
import com.example.data.remote.MarketDataRemoteSource
import com.example.engine.MarketSessionHelper
import com.example.engine.RuleEvaluationEngine
import com.example.engine.TechnicalAnalysisEngine
import com.example.model.ChartTimeframe
import com.example.model.RuleScope
import com.example.notification.NotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * WorkManager CoroutineWorker:
 * - Market-hours aware: skips closed equity markets to conserve battery & mobile data
 * - Multi-timeframe aware: fetches/caches the exact ChartTimeframe required by each active AlertRule
 * - Persists quotes/candles to Room & fires deep-linked notifications on genuine triggers
 */
class BackgroundAlertWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val db = StockDatabase.getDatabase(applicationContext)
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
            val activeRules = repository.getActiveRules()
            if (activeRules.isEmpty()) return Result.success()

            val stocks = repository.allStocks.first()
            if (stocks.isEmpty()) return Result.success()

            val remote = MarketDataRemoteSource()
            val notifier = NotificationHelper(applicationContext)
            val now = System.currentTimeMillis()

            // Only evaluate stocks whose market is currently active (KR/US live or Crypto 24H)
            val targetStocks = stocks.filter { stock ->
                MarketSessionHelper.isMarketOpenForPolling(stock.market, now) &&
                    activeRules.any { rule -> matchesRuleScope(rule.scope, rule.targetSymbol, stock) }
            }.take(16)

            if (targetStocks.isEmpty()) return Result.success()

            val triggeredPairsThisPass = mutableSetOf<String>()
            val updatedStocks = mutableListOf<com.example.model.Stock>()
            for (stock in targetStocks) {
                val matchingRules = activeRules.filter { matchesRuleScope(it.scope, it.targetSymbol, stock) }
                if (matchingRules.isEmpty()) continue

                val snapshot = remote.fetchLiveQuote(stock)
                val effectiveStock = snapshot?.stock?.copy(isFavorite = stock.isFavorite) ?: stock
                if (snapshot != null) {
                    updatedStocks.add(effectiveStock)
                }

                // Fetch each distinct timeframe needed by rules matching this stock
                val candlesByTf = mutableMapOf<ChartTimeframe, List<com.example.model.CalculatedCandle>>()
                matchingRules.map { it.timeframe }.distinct().forEach { tf ->
                    val raw = remote.fetchCandles(effectiveStock, tf)
                        .ifEmpty { repository.loadCachedCandles(effectiveStock.symbol, tf.name)?.first.orEmpty() }
                    if (raw.isNotEmpty()) {
                        repository.saveCachedCandles(effectiveStock.symbol, tf.name, raw)
                        candlesByTf[tf] = TechnicalAnalysisEngine.calculateIndicators(raw)
                    }
                }

                for (rule in matchingRules) {
                    val pairKey = "${rule.id}:${effectiveStock.symbol}"
                    if (pairKey in triggeredPairsThisPass) continue
                    val calculated = candlesByTf[rule.timeframe].orEmpty()
                    if (calculated.isEmpty()) continue

                    val triggered = RuleEvaluationEngine.evaluateRule(
                        rule = rule,
                        stock = effectiveStock,
                        calculatedCandles = calculated,
                        currentTime = now
                    )
                    if (triggered != null) {
                        triggeredPairsThisPass.add(pairKey)
                        val rowId = repository.insertHistory(triggered)
                        repository.updateRuleLastTriggered(rule.id, now)
                        notifier.sendStockAlertNotification(triggered.copy(id = rowId))
                    }
                }
            }

            if (updatedStocks.isNotEmpty()) {
                repository.insertStocks(updatedStocks)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    private fun matchesRuleScope(scope: RuleScope, targetSymbol: String, stock: com.example.model.Stock): Boolean {
        return when (scope) {
            RuleScope.SPECIFIC -> targetSymbol.isBlank() || targetSymbol == stock.symbol
            RuleScope.ALL_KOSPI -> stock.market.name == "KOSPI"
            RuleScope.ALL_KOSDAQ -> stock.market.name == "KOSDAQ"
            RuleScope.ALL_US -> stock.market.name == "US"
            RuleScope.ALL_CRYPTO -> stock.market.name == "CRYPTO"
            RuleScope.FAVORITES -> stock.isFavorite
        }
    }
}

object BackgroundAlertScheduler {
    const val PERIODIC_WORK_NAME = "stocky_periodic_alert_scan"
    const val IMMEDIATE_WORK_NAME = "stocky_immediate_alert_scan"

    fun schedulePeriodicScan(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = PeriodicWorkRequestBuilder<BackgroundAlertWorker>(15, TimeUnit.MINUTES)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    fun cancelPeriodicScan(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    fun triggerImmediateScan(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()
        val req = OneTimeWorkRequestBuilder<BackgroundAlertWorker>()
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            req
        )
    }
}
