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
import com.example.engine.RuleEvaluationEngine
import com.example.engine.TechnicalAnalysisEngine
import com.example.model.ChartTimeframe
import com.example.model.RuleScope
import com.example.notification.NotificationHelper
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

/**
 * WorkManager CoroutineWorker that evaluates active user alert rules in the background
 * even when STOCKY is closed, persisting live quotes/candles to Room and firing
 * deep-linked Android system notifications upon trigger.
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
                favoriteGroupDao = db.favoriteGroupDao()
            )
            val activeRules = repository.getActiveRules()
            if (activeRules.isEmpty()) return Result.success()

            val stocks = repository.allStocks.first()
            if (stocks.isEmpty()) return Result.success()

            val remote = MarketDataRemoteSource()
            val notifier = NotificationHelper(applicationContext)
            val now = System.currentTimeMillis()

            // Collect symbols referenced by active rules
            val targetStocks = stocks.filter { stock ->
                activeRules.any { rule ->
                    when (rule.scope) {
                        RuleScope.SPECIFIC -> rule.targetSymbol.isBlank() || rule.targetSymbol == stock.symbol
                        RuleScope.ALL_KOSPI -> stock.market.name == "KOSPI"
                        RuleScope.ALL_KOSDAQ -> stock.market.name == "KOSDAQ"
                        RuleScope.ALL_US -> stock.market.name == "US"
                        RuleScope.ALL_CRYPTO -> stock.market.name == "CRYPTO"
                        RuleScope.FAVORITES -> stock.isFavorite
                    }
                }
            }.take(16)

            val triggeredRuleIdsThisPass = mutableSetOf<Long>()
            val updatedStocks = mutableListOf<com.example.model.Stock>()
            for (stock in targetStocks) {
                val snapshot = remote.fetchLiveQuote(stock)
                val effectiveStock = snapshot?.stock?.copy(isFavorite = stock.isFavorite) ?: stock
                if (snapshot != null) {
                    updatedStocks.add(effectiveStock)
                }

                val rawCandles = remote.fetchCandles(effectiveStock, ChartTimeframe.DAILY)
                    .ifEmpty {
                        repository.loadCachedCandles(effectiveStock.symbol, ChartTimeframe.DAILY.name)?.first.orEmpty()
                    }
                if (rawCandles.isEmpty()) continue
                repository.saveCachedCandles(effectiveStock.symbol, ChartTimeframe.DAILY.name, rawCandles)
                val calculated = TechnicalAnalysisEngine.calculateIndicators(rawCandles)

                for (rule in activeRules) {
                    if (rule.id in triggeredRuleIdsThisPass && rule.cooldownMinutes > 0) continue
                    val triggered = RuleEvaluationEngine.evaluateRule(
                        rule = rule,
                        stock = effectiveStock,
                        calculatedCandles = calculated,
                        currentTime = now
                    )
                    if (triggered != null) {
                        triggeredRuleIdsThisPass.add(rule.id)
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
