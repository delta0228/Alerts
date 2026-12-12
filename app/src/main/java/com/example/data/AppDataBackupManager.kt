package com.example.data

import com.example.data.local.entities.HoldingEntity
import com.example.engine.ModularConditionSpec
import com.example.model.AlertRule
import com.example.model.ChartTimeframe
import com.example.model.RuleScope
import com.example.model.RuleType
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class BackupHoldingDto(
    val symbol: String,
    val quantity: Double,
    val avgBuyPrice: Double,
    val memo: String = ""
)

data class BackupGroupDto(
    val id: String,
    val name: String,
    val colorHex: Long,
    val symbols: List<String>
)

data class BackupRuleDto(
    val name: String,
    val scope: String,
    val targetSymbol: String,
    val targetSymbolName: String,
    val timeframe: String,
    val ruleType: String,
    val thresholdValue: Double,
    val param1: Int,
    val param2: Int,
    val cooldownMinutes: Int,
    val isEnabled: Boolean,
    val customExpressionJson: String = "",
    val customExpressionSummary: String = ""
)

data class StockyBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val favoriteGroups: List<BackupGroupDto> = emptyList(),
    val holdings: List<BackupHoldingDto> = emptyList(),
    val alertRules: List<BackupRuleDto> = emptyList(),
    val customModules: List<ModularConditionSpec> = emptyList()
)

data class RestoredBackupData(
    val favoriteGroups: List<FavoriteGroup>,
    val holdings: List<HoldingEntity>,
    val alertRules: List<AlertRule>,
    val customModules: List<ModularConditionSpec>
)

/**
 * Pure Moshi JSON Backup & Restore engine for Favorite Groups, Holdings, Alert Rules, and Custom Modules.
 */
object AppDataBackupManager {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(StockyBackupPayload::class.java).indent("  ")

    fun exportToJson(
        groups: List<FavoriteGroup>,
        holdings: List<HoldingEntity>,
        rules: List<AlertRule>,
        customModules: List<ModularConditionSpec>
    ): String {
        val payload = StockyBackupPayload(
            schemaVersion = 1,
            exportedAtMillis = System.currentTimeMillis(),
            favoriteGroups = groups.map { BackupGroupDto(it.id, it.name, it.colorHex, it.symbols) },
            holdings = holdings.filter { it.quantity > 0.0 }.map {
                BackupHoldingDto(it.symbol, it.quantity, it.avgBuyPrice, it.memo)
            },
            alertRules = rules.map {
                BackupRuleDto(
                    name = it.name,
                    scope = it.scope.name,
                    targetSymbol = it.targetSymbol,
                    targetSymbolName = it.targetSymbolName,
                    timeframe = it.timeframe.name,
                    ruleType = it.ruleType.name,
                    thresholdValue = it.thresholdValue,
                    param1 = it.param1,
                    param2 = it.param2,
                    cooldownMinutes = it.cooldownMinutes,
                    isEnabled = it.isEnabled,
                    customExpressionJson = it.customExpressionJson,
                    customExpressionSummary = it.customExpressionSummary
                )
            },
            customModules = customModules
        )
        return adapter.toJson(payload)
    }

    fun importFromJson(json: String): Result<RestoredBackupData> = runCatching {
        val payload = adapter.fromJson(json) ?: error("유효하지 않은 백업 파일 형식입니다.")
        val groups = payload.favoriteGroups.map {
            FavoriteGroup(it.id, it.name, it.colorHex, it.symbols.distinct())
        }
        val holdings = payload.holdings.filter { it.quantity > 0.0 }.map {
            HoldingEntity(
                symbol = it.symbol.uppercase(),
                quantity = it.quantity,
                avgBuyPrice = it.avgBuyPrice,
                memo = it.memo,
                updatedAtMillis = System.currentTimeMillis()
            )
        }
        val rules = payload.alertRules.map { dto ->
            AlertRule(
                name = dto.name,
                scope = runCatching { RuleScope.valueOf(dto.scope) }.getOrDefault(RuleScope.SPECIFIC),
                targetSymbol = dto.targetSymbol,
                targetSymbolName = dto.targetSymbolName,
                timeframe = runCatching { ChartTimeframe.valueOf(dto.timeframe) }.getOrDefault(ChartTimeframe.DAILY),
                ruleType = runCatching { RuleType.valueOf(dto.ruleType) }.getOrDefault(RuleType.PRICE_ABOVE),
                thresholdValue = dto.thresholdValue,
                param1 = dto.param1,
                param2 = dto.param2,
                cooldownMinutes = dto.cooldownMinutes,
                isEnabled = dto.isEnabled,
                customExpressionJson = dto.customExpressionJson,
                customExpressionSummary = dto.customExpressionSummary
            )
        }
        RestoredBackupData(
            favoriteGroups = groups,
            holdings = holdings,
            alertRules = rules,
            customModules = payload.customModules
        )
    }
}
