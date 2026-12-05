package com.example.data

import android.content.Context
import com.example.engine.BuiltInConditionModules
import com.example.engine.ConditionClause
import com.example.engine.EvalMetric
import com.example.engine.EvalOperator
import com.example.engine.LogicalCombinator
import com.example.engine.ModularConditionSpec
import com.example.engine.ModuleSourceTag
import com.example.engine.OperandType
import org.json.JSONArray
import org.json.JSONObject

/**
 * 사용자가 직접 조합하거나 AI 에이전트로 생성한 백테스트 조건 모듈을 로컬 SharedPreferences에 영구 저장합니다.
 */
class ModularStrategyStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadCustomModules(): List<ModularConditionSpec> {
        val raw = prefs.getString(KEY_CUSTOM_MODULES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<ModularConditionSpec>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                deserializeSpec(obj)?.let { result.add(it) }
            }
            result
        }.getOrDefault(emptyList())
    }

    fun saveCustomModules(modules: List<ModularConditionSpec>) {
        val customOnly = modules.filter { it.sourceTag != ModuleSourceTag.BUILTIN }
        val arr = JSONArray()
        customOnly.forEach { arr.put(serializeSpec(it)) }
        prefs.edit().putString(KEY_CUSTOM_MODULES, arr.toString()).apply()
    }

    fun getAllAvailableModules(): List<ModularConditionSpec> {
        return BuiltInConditionModules.ALL + loadCustomModules()
    }

    private fun serializeSpec(spec: ModularConditionSpec): JSONObject {
        return JSONObject().apply {
            put("id", spec.id)
            put("name", spec.name)
            put("description", spec.description)
            put("sourceTag", spec.sourceTag.name)
            put("iconEmoji", spec.iconEmoji)
            put("entryCombinator", spec.entryCombinator.name)
            put("entryClauses", serializeClauses(spec.entryClauses))
            put("exitCombinator", spec.exitCombinator.name)
            put("exitClauses", serializeClauses(spec.exitClauses))
            put("recommendedTakeProfitPct", spec.recommendedTakeProfitPct)
            put("recommendedStopLossPct", spec.recommendedStopLossPct)
            put("recommendedMaxHoldBars", spec.recommendedMaxHoldBars)
            put("exitOnOppositeSignal", spec.exitOnOppositeSignal)
        }
    }

    private fun serializeClauses(clauses: List<ConditionClause>): JSONArray {
        val arr = JSONArray()
        clauses.forEach { clause ->
            arr.put(
                JSONObject().apply {
                    put("leftMetric", clause.leftMetric.name)
                    put("operator", clause.operator.name)
                    put("rightType", clause.rightType.name)
                    put("rightValue", clause.rightValue)
                    clause.rightMetric?.let { put("rightMetric", it.name) }
                }
            )
        }
        return arr
    }

    private fun deserializeSpec(obj: JSONObject): ModularConditionSpec? {
        val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
        val name = obj.optString("name").takeIf { it.isNotBlank() } ?: return null
        val entryClauses = deserializeClauses(obj.optJSONArray("entryClauses"))
        if (entryClauses.isEmpty()) return null
        val exitClauses = deserializeClauses(obj.optJSONArray("exitClauses"))

        val sourceTag = runCatching {
            ModuleSourceTag.valueOf(obj.optString("sourceTag", ModuleSourceTag.USER_CUSTOM.name))
        }.getOrDefault(ModuleSourceTag.USER_CUSTOM)

        val entryComb = runCatching {
            LogicalCombinator.valueOf(obj.optString("entryCombinator", LogicalCombinator.AND.name))
        }.getOrDefault(LogicalCombinator.AND)

        val exitComb = runCatching {
            LogicalCombinator.valueOf(obj.optString("exitCombinator", LogicalCombinator.OR.name))
        }.getOrDefault(LogicalCombinator.OR)

        return ModularConditionSpec(
            id = id,
            name = name,
            description = obj.optString("description", ""),
            sourceTag = sourceTag,
            iconEmoji = obj.optString("iconEmoji", "🧩"),
            entryCombinator = entryComb,
            entryClauses = entryClauses,
            exitCombinator = exitComb,
            exitClauses = exitClauses,
            recommendedTakeProfitPct = obj.optDouble("recommendedTakeProfitPct", 4.0),
            recommendedStopLossPct = obj.optDouble("recommendedStopLossPct", 2.0),
            recommendedMaxHoldBars = obj.optInt("recommendedMaxHoldBars", 20),
            exitOnOppositeSignal = obj.optBoolean("exitOnOppositeSignal", true)
        )
    }

    private fun deserializeClauses(arr: JSONArray?): List<ConditionClause> {
        if (arr == null) return emptyList()
        val list = mutableListOf<ConditionClause>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val leftMetric = runCatching { EvalMetric.valueOf(obj.optString("leftMetric")) }.getOrNull() ?: continue
            val op = runCatching { EvalOperator.valueOf(obj.optString("operator")) }.getOrNull() ?: continue
            val rightType = runCatching { OperandType.valueOf(obj.optString("rightType")) }.getOrDefault(OperandType.CONSTANT)
            val rightValue = obj.optDouble("rightValue", 0.0)
            val rightMetricName = obj.optString("rightMetric", "")
            val rightMetric = if (rightMetricName.isNotBlank()) {
                runCatching { EvalMetric.valueOf(rightMetricName) }.getOrNull()
            } else null

            list.add(
                ConditionClause(
                    leftMetric = leftMetric,
                    operator = op,
                    rightType = rightType,
                    rightValue = rightValue,
                    rightMetric = rightMetric
                )
            )
        }
        return list
    }

    companion object {
        private const val PREFS_NAME = "stockalert_modular_backtest"
        private const val KEY_CUSTOM_MODULES = "custom_modules_json"

        fun serializeSpecToJson(spec: ModularConditionSpec): String {
            return serializeSpecObject(spec).toString()
        }

        fun deserializeSpecFromJson(rawJson: String): ModularConditionSpec? {
            if (rawJson.isBlank()) return null
            return runCatching { deserializeSpecObject(JSONObject(rawJson)) }.getOrNull()
        }

        internal fun serializeSpecObject(spec: ModularConditionSpec): JSONObject {
            return JSONObject().apply {
                put("id", spec.id)
                put("name", spec.name)
                put("description", spec.description)
                put("sourceTag", spec.sourceTag.name)
                put("iconEmoji", spec.iconEmoji)
                put("entryCombinator", spec.entryCombinator.name)
                put("entryClauses", serializeClausesArray(spec.entryClauses))
                put("exitCombinator", spec.exitCombinator.name)
                put("exitClauses", serializeClausesArray(spec.exitClauses))
                put("recommendedTakeProfitPct", spec.recommendedTakeProfitPct)
                put("recommendedStopLossPct", spec.recommendedStopLossPct)
                put("recommendedMaxHoldBars", spec.recommendedMaxHoldBars)
                put("exitOnOppositeSignal", spec.exitOnOppositeSignal)
            }
        }

        private fun serializeClausesArray(clauses: List<ConditionClause>): JSONArray {
            val arr = JSONArray()
            clauses.forEach { clause ->
                arr.put(
                    JSONObject().apply {
                        put("leftMetric", clause.leftMetric.name)
                        put("operator", clause.operator.name)
                        put("rightType", clause.rightType.name)
                        put("rightValue", clause.rightValue)
                        clause.rightMetric?.let { put("rightMetric", it.name) }
                    }
                )
            }
            return arr
        }

        internal fun deserializeSpecObject(obj: JSONObject): ModularConditionSpec? {
            val id = obj.optString("id").takeIf { it.isNotBlank() } ?: return null
            val name = obj.optString("name").takeIf { it.isNotBlank() } ?: return null
            val entryClauses = deserializeClausesArray(obj.optJSONArray("entryClauses"))
            if (entryClauses.isEmpty()) return null
            val exitClauses = deserializeClausesArray(obj.optJSONArray("exitClauses"))

            val sourceTag = runCatching {
                ModuleSourceTag.valueOf(obj.optString("sourceTag", ModuleSourceTag.USER_CUSTOM.name))
            }.getOrDefault(ModuleSourceTag.USER_CUSTOM)

            val entryComb = runCatching {
                LogicalCombinator.valueOf(obj.optString("entryCombinator", LogicalCombinator.AND.name))
            }.getOrDefault(LogicalCombinator.AND)

            val exitComb = runCatching {
                LogicalCombinator.valueOf(obj.optString("exitCombinator", LogicalCombinator.OR.name))
            }.getOrDefault(LogicalCombinator.OR)

            return ModularConditionSpec(
                id = id,
                name = name,
                description = obj.optString("description", ""),
                sourceTag = sourceTag,
                iconEmoji = obj.optString("iconEmoji", "⚡"),
                entryCombinator = entryComb,
                entryClauses = entryClauses,
                exitCombinator = exitComb,
                exitClauses = exitClauses,
                recommendedTakeProfitPct = obj.optDouble("recommendedTakeProfitPct", 4.0),
                recommendedStopLossPct = obj.optDouble("recommendedStopLossPct", 2.0),
                recommendedMaxHoldBars = obj.optInt("recommendedMaxHoldBars", 20),
                exitOnOppositeSignal = obj.optBoolean("exitOnOppositeSignal", true)
            )
        }

        private fun deserializeClausesArray(arr: JSONArray?): List<ConditionClause> {
            if (arr == null) return emptyList()
            val list = mutableListOf<ConditionClause>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val leftMetric = runCatching { EvalMetric.valueOf(obj.optString("leftMetric")) }.getOrNull() ?: continue
                val op = runCatching { EvalOperator.valueOf(obj.optString("operator")) }.getOrNull() ?: continue
                val rightType = runCatching { OperandType.valueOf(obj.optString("rightType")) }.getOrDefault(OperandType.CONSTANT)
                val rightValue = obj.optDouble("rightValue", 0.0)
                val rightMetricName = obj.optString("rightMetric", "")
                val rightMetric = if (rightMetricName.isNotBlank()) {
                    runCatching { EvalMetric.valueOf(rightMetricName) }.getOrNull()
                } else null

                list.add(
                    ConditionClause(
                        leftMetric = leftMetric,
                        operator = op,
                        rightType = rightType,
                        rightValue = rightValue,
                        rightMetric = rightMetric
                    )
                )
            }
            return list
        }
    }
}
