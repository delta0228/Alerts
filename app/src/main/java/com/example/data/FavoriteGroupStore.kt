package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class FavoriteGroup(
    val id: String,
    val name: String,
    val colorHex: Long,
    val symbols: List<String>
)

class FavoriteGroupStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun loadGroups(): List<FavoriteGroup> {
        val raw = prefs.getString(KEY_GROUPS_JSON, null)
        if (raw.isNullOrBlank()) {
            val defaults = defaultGroups()
            saveGroups(defaults)
            return defaults
        }
        return runCatching {
            val arr = JSONArray(raw)
            val result = mutableListOf<FavoriteGroup>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val symArr = obj.optJSONArray("symbols") ?: JSONArray()
                val syms = mutableListOf<String>()
                for (j in 0 until symArr.length()) {
                    val s = symArr.optString(j)
                    if (s.isNotBlank()) syms.add(s)
                }
                result.add(
                    FavoriteGroup(
                        id = obj.optString("id", "g_$i"),
                        name = obj.optString("name", "그룹 ${i + 1}"),
                        colorHex = obj.optLong("colorHex", GROUP_COLOR_PALETTE[i % GROUP_COLOR_PALETTE.size]),
                        symbols = syms.distinct()
                    )
                )
            }
            result
        }.getOrElse { defaultGroups() }
    }

    fun saveGroups(groups: List<FavoriteGroup>) {
        val arr = JSONArray()
        groups.forEach { g ->
            val obj = JSONObject()
            obj.put("id", g.id)
            obj.put("name", g.name)
            obj.put("colorHex", g.colorHex)
            val symArr = JSONArray()
            g.symbols.distinct().forEach { symArr.put(it) }
            obj.put("symbols", symArr)
            arr.put(obj)
        }
        prefs.edit().putString(KEY_GROUPS_JSON, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "stocky_favorite_groups_prefs"
        private const val KEY_GROUPS_JSON = "favorite_groups_v2"

        val GROUP_COLOR_PALETTE = listOf(
            0xFF00E5B8L, // Order Teal
            0xFF38BDF8L, // Ice Cyan
            0xFFEAB308L, // Amber
            0xFFA5B4FCL, // Indigo
            0xFFFF4D5AL, // Crimson
            0xFF14B8A6L, // Deep Teal
            0xFFF472B6L, // Rose
            0xFFFB923CL  // Orange
        )

        fun defaultGroups(): List<FavoriteGroup> = listOf(
            FavoriteGroup("g_semi", "핵심 반도체", 0xFF00E5B8L, listOf("005930", "000660", "NVDA")),
            FavoriteGroup("g_us", "미국 AI·테크", 0xFF38BDF8L, listOf("MSFT", "NVDA", "AAPL", "GOOGL")),
            FavoriteGroup("g_crypto", "크립토 메인", 0xFFEAB308L, listOf("BTC-USD", "ETH-USD", "SOL-USD", "XRP-USD")),
            FavoriteGroup("g_dip", "과매도 반등", 0xFFA5B4FCL, listOf("005930", "247540", "035720", "ETH-USD"))
        )
    }
}
