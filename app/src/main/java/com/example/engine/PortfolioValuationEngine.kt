package com.example.engine

import com.example.data.local.entities.HoldingEntity
import com.example.model.Stock
import kotlin.math.abs

enum class DisplayCurrency(val code: String, val symbol: String) {
    KRW("KRW", "₩"),
    USD("USD", "$")
}

data class HoldingValuation(
    val symbol: String,
    val stock: Stock,
    val quantity: Double,
    val avgBuyPriceNative: Double,
    val costBasisDisplay: Double,
    val marketValueDisplay: Double,
    val unrealizedPnlDisplay: Double,
    val unrealizedPnlPct: Double,
    val dailyPnlDisplay: Double,
    val weightPct: Double,
    val memo: String = ""
)

data class PortfolioValuationSummary(
    val currency: DisplayCurrency,
    val usdKrwRate: Double,
    val totalMarketValue: Double,
    val totalCostBasis: Double,
    val totalUnrealizedPnl: Double,
    val totalUnrealizedPnlPct: Double,
    val totalDailyPnl: Double,
    val totalDailyPnlPct: Double,
    val items: List<HoldingValuation>
) {
    val hasHoldings: Boolean get() = items.isNotEmpty()
}

/**
 * Pure portfolio valuation & multi-currency (KRW <-> USD) FX conversion engine.
 */
object PortfolioValuationEngine {
    const val DEFAULT_USD_KRW_RATE = 1390.0

    fun convertAmount(
        amount: Double,
        isSourceUsd: Boolean,
        targetCurrency: DisplayCurrency,
        usdKrwRate: Double
    ): Double {
        val fx = usdKrwRate.takeIf { it > 100.0 } ?: DEFAULT_USD_KRW_RATE
        return when {
            isSourceUsd && targetCurrency == DisplayCurrency.KRW -> amount * fx
            !isSourceUsd && targetCurrency == DisplayCurrency.USD -> amount / fx
            else -> amount
        }
    }

    fun evaluate(
        holdings: List<HoldingEntity>,
        stocks: List<Stock>,
        displayCurrency: DisplayCurrency,
        usdKrwRate: Double = DEFAULT_USD_KRW_RATE
    ): PortfolioValuationSummary {
        val fx = usdKrwRate.takeIf { it > 100.0 } ?: DEFAULT_USD_KRW_RATE
        val stockMap = stocks.associateBy { it.symbol.uppercase() }

        val rawItems = holdings.mapNotNull { h ->
            if (h.quantity <= 0.0) return@mapNotNull null
            val st = stockMap[h.symbol.uppercase()] ?: return@mapNotNull null
            val isUsd = st.market.isUsdPriced
            val curPrice = st.currentPrice.takeIf { it > 0.0 } ?: h.avgBuyPrice
            val costNative = h.quantity * h.avgBuyPrice
            val valueNative = h.quantity * curPrice
            val dailyDeltaNative = h.quantity * st.changePrice

            val costDisp = convertAmount(costNative, isUsd, displayCurrency, fx)
            val valDisp = convertAmount(valueNative, isUsd, displayCurrency, fx)
            val pnlDisp = valDisp - costDisp
            val pnlPct = if (costDisp > 0.0) (pnlDisp / costDisp) * 100.0 else 0.0
            val dailyDisp = convertAmount(dailyDeltaNative, isUsd, displayCurrency, fx)

            HoldingValuation(
                symbol = st.symbol,
                stock = st,
                quantity = h.quantity,
                avgBuyPriceNative = h.avgBuyPrice,
                costBasisDisplay = costDisp,
                marketValueDisplay = valDisp,
                unrealizedPnlDisplay = pnlDisp,
                unrealizedPnlPct = pnlPct,
                dailyPnlDisplay = dailyDisp,
                weightPct = 0.0,
                memo = h.memo
            )
        }

        val totalVal = rawItems.sumOf { it.marketValueDisplay }
        val totalCost = rawItems.sumOf { it.costBasisDisplay }
        val totalPnl = totalVal - totalCost
        val totalPnlPct = if (totalCost > 0.0) (totalPnl / totalCost) * 100.0 else 0.0
        val totalDaily = rawItems.sumOf { it.dailyPnlDisplay }
        val prevTotal = (totalVal - totalDaily).coerceAtLeast(1.0)
        val totalDailyPct = if (totalVal > 0.0) (totalDaily / prevTotal) * 100.0 else 0.0

        val weightedItems = rawItems
            .map { item ->
                val w = if (totalVal > 0.0) (item.marketValueDisplay / totalVal) * 100.0 else 0.0
                item.copy(weightPct = w)
            }
            .sortedByDescending { it.marketValueDisplay }

        return PortfolioValuationSummary(
            currency = displayCurrency,
            usdKrwRate = fx,
            totalMarketValue = totalVal,
            totalCostBasis = totalCost,
            totalUnrealizedPnl = totalPnl,
            totalUnrealizedPnlPct = totalPnlPct,
            totalDailyPnl = totalDaily,
            totalDailyPnlPct = totalDailyPct,
            items = weightedItems
        )
    }

    fun formatMoney(amount: Double, currency: DisplayCurrency, signed: Boolean = false): String {
        val sign = when {
            !signed -> if (amount < 0) "-" else ""
            amount > 0 -> "+"
            amount < 0 -> "-"
            else -> ""
        }
        val v = abs(amount)
        return when (currency) {
            DisplayCurrency.KRW -> {
                when {
                    v >= 100_000_000.0 -> "${sign}₩%.2f억".format(v / 100_000_000.0)
                    else -> "${sign}₩%,.0f".format(v)
                }
            }
            DisplayCurrency.USD -> {
                when {
                    v >= 1_000_000.0 -> "${sign}$%.2fM".format(v / 1_000_000.0)
                    else -> "${sign}$%,.2f".format(v)
                }
            }
        }
    }
}
