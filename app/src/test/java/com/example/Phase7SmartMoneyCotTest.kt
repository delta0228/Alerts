package com.example

import com.example.data.remote.CuratedGuruPortfolios
import com.example.data.remote.SmartMoneyRemoteSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase7SmartMoneyCotTest {

    @Test
    fun parsesOfficialCftcNasdaq100CotPayloadAccurately() {
        val sampleCftcJson = """
            [
              {
                "report_date_as_yyyy_mm_dd": "2026-12-08T00:00:00.000",
                "open_interest_all": "293296",
                "lev_money_positions_long": "49340",
                "lev_money_positions_short": "50170",
                "asset_mgr_positions_long": "114430",
                "asset_mgr_positions_short": "32786",
                "dealer_positions_long_all": "48392",
                "dealer_positions_short_all": "138014",
                "nonrept_positions_long_all": "48001",
                "nonrept_positions_short_all": "28205"
              },
              {
                "report_date_as_yyyy_mm_dd": "2026-12-01T00:00:00.000",
                "open_interest_all": "288100",
                "lev_money_positions_long": "48000",
                "lev_money_positions_short": "51000",
                "asset_mgr_positions_long": "112000",
                "asset_mgr_positions_short": "34000",
                "dealer_positions_long_all": "47000",
                "dealer_positions_short_all": "135000",
                "nonrept_positions_long_all": "47500",
                "nonrept_positions_short_all": "29000"
              }
            ]
        """.trimIndent()

        val cot = SmartMoneyRemoteSource.parseCftcCotJson(
            rawJson = sampleCftcJson,
            futuresPrice = 21540.25,
            futuresChangeRate = 0.84,
            isLive = true
        )
        assertNotNull(cot)
        cot!!
        assertEquals("2026-12-08", cot.reportDate)
        assertEquals(293_296L, cot.openInterest)
        assertEquals(-830L, cot.leveragedFunds.netContracts)
        // WoW delta: (-830) - (-3000) = +2170
        assertEquals(2170L, cot.leveragedFunds.wowNetDelta)
        assertEquals(81_644L, cot.assetManagers.netContracts)
        assertTrue(cot.assetManagers.longPct > 77.0)
        assertEquals(100.0, cot.institutionalLongPct + cot.institutionalShortPct, 0.001)
        assertEquals(2, cot.history12w.size)
        assertEquals("2026-12-01", cot.history12w.first().reportDate)
        assertEquals("2026-12-08", cot.history12w.last().reportDate)
    }

    @Test
    fun curatedGuruPortfoliosAreCompleteAndComputeWeightedDailyReturn() {
        assertEquals(6, CuratedGuruPortfolios.ALL.size)
        CuratedGuruPortfolios.ALL.forEach { guru ->
            assertTrue(guru.investorName.isNotBlank())
            assertTrue(guru.holdings.size >= 5)
            assertTrue(guru.holdings.all { it.weightPct > 0.0 && it.symbol.isNotBlank() })
        }

        val buffett = CuratedGuruPortfolios.ALL.first { it.id == "buffett" }
        val hydrated = buffett.copy(
            holdings = buffett.holdings.mapIndexed { idx, h ->
                h.copy(livePrice = 100.0 + idx, liveChangeRate = if (idx == 0) 4.0 else 0.0)
            }
        )
        assertTrue(hydrated.weightedDailyChangePct > 0.0)
    }
}
