package com.example

import com.example.data.remote.CuratedGuruPortfolios
import com.example.data.remote.SmartMoneyRemoteSource
import com.example.model.HoldingActionTag
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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

        val berkshire = CuratedGuruPortfolios.ALL.first { it.id == "berkshire" }
        assertEquals("그렉 아벨", berkshire.investorName)
        assertEquals("Berkshire Hathaway", berkshire.fundName)
        assertFalse(CuratedGuruPortfolios.ALL.any { it.investorName.contains("워렌 버핏") })

        val hydrated = berkshire.copy(
            holdings = berkshire.holdings.mapIndexed { idx, h ->
                h.copy(livePrice = 100.0 + idx, liveChangeRate = if (idx == 0) 4.0 else 0.0)
            }
        )
        assertTrue(hydrated.weightedDailyChangePct > 0.0)
    }

    @Test
    fun parsesLiveSecEdgarSubmissionsIndexAnd13fInfoTableWithQoQDiffs() {
        val sampleSubmissions = """
            {
              "cik": "0001067983",
              "name": "BERKSHIRE HATHAWAY INC",
              "filings": {
                "recent": {
                  "form": ["8-K", "13F-HR", "10-Q", "13F-HR"],
                  "accessionNumber": [
                    "0000950170-26-099999",
                    "0000950123-26-011111",
                    "0000950170-26-010000",
                    "0000950123-26-008888"
                  ],
                  "filingDate": ["2026-12-01", "2026-11-14", "2026-11-02", "2026-08-14"],
                  "reportDate": ["2026-12-01", "2026-09-30", "2026-09-30", "2026-06-30"]
                }
              }
            }
        """.trimIndent()

        val filings = SmartMoneyRemoteSource.parseSecSubmissionsFor13f(sampleSubmissions)
        assertEquals(2, filings.size)
        assertEquals("0000950123-26-011111", filings[0].accessionNumber)
        assertEquals("2026-11-14", filings[0].filingDate)
        assertEquals("2026-09-30", filings[0].reportDate)
        assertEquals("0000950123-26-008888", filings[1].accessionNumber)

        val sampleIndex = """
            {
              "directory": {
                "item": [
                  {"name": "primary_doc.xml", "size": "4200"},
                  {"name": "xslForm13F_X02/primary_doc.xml", "size": "4200"},
                  {"name": "form13fInfoTable.xml", "size": "182400"}
                ]
              }
            }
        """.trimIndent()
        assertEquals("form13fInfoTable.xml", SmartMoneyRemoteSource.parseSecFilingIndexForInfoTable(sampleIndex))

        val latestXml = """
            <informationTable xmlns="http://www.sec.gov/edgar/document/thirteenf/informationtable">
              <infoTable>
                <nameOfIssuer>APPLE INC</nameOfIssuer>
                <cusip>037833100</cusip>
                <value>50000000000</value>
                <shrsOrPrnAmt><sshPrnamt>200000000</sshPrnamt></shrsOrPrnAmt>
              </infoTable>
              <infoTable>
                <nameOfIssuer>APPLE INC</nameOfIssuer>
                <cusip>037833100</cusip>
                <value>20000000000</value>
                <shrsOrPrnAmt><sshPrnamt>80000000</sshPrnamt></shrsOrPrnAmt>
              </infoTable>
              <infoTable>
                <nameOfIssuer>OCCIDENTAL PETE CORP</nameOfIssuer>
                <cusip>674599105</cusip>
                <value>15000000000</value>
                <shrsOrPrnAmt><sshPrnamt>260000000</sshPrnamt></shrsOrPrnAmt>
              </infoTable>
              <infoTable>
                <nameOfIssuer>CHUBB LIMITED</nameOfIssuer>
                <cusip>H1467J104</cusip>
                <value>15000000000</value>
                <shrsOrPrnAmt><sshPrnamt>50000000</sshPrnamt></shrsOrPrnAmt>
              </infoTable>
              <infoTable>
                <nameOfIssuer>NVIDIA CORP</nameOfIssuer>
                <cusip>67066G104</cusip>
                <value>5000000000</value>
                <shrsOrPrnAmt><sshPrnamt>10000000</sshPrnamt></shrsOrPrnAmt>
                <putCall>Put</putCall>
              </infoTable>
            </informationTable>
        """.trimIndent()

        val prevXml = """
            <informationTable>
              <infoTable>
                <nameOfIssuer>APPLE INC</nameOfIssuer>
                <cusip>037833100</cusip>
                <value>75000000000</value>
                <shrsOrPrnAmt><sshPrnamt>300000000</sshPrnamt></shrsOrPrnAmt>
              </infoTable>
              <infoTable>
                <nameOfIssuer>OCCIDENTAL PETE CORP</nameOfIssuer>
                <cusip>674599105</cusip>
                <value>14000000000</value>
                <shrsOrPrnAmt><sshPrnamt>240000000</sshPrnamt></shrsOrPrnAmt>
              </infoTable>
            </informationTable>
        """.trimIndent()

        val base = CuratedGuruPortfolios.ALL.first { it.id == "berkshire" }
        val live = SmartMoneyRemoteSource.buildLivePortfolioFrom13fXml(
            base = base,
            latestMeta = filings[0],
            latestXml = latestXml,
            previousXml = prevXml
        )
        assertNotNull(live)
        live!!
        assertTrue(live.isLiveSecFiling)
        assertEquals("$100.0B", live.aumLabel)
        assertTrue(live.latestFilingDate.contains("2026-11-14"))
        assertEquals(3, live.holdings.size) // Put option excluded; duplicate AAPL rows aggregated

        val aapl = live.holdings[0]
        assertEquals("AAPL", aapl.symbol)
        assertEquals(70.0, aapl.weightPct, 0.2)
        assertEquals(HoldingActionTag.TRIM, aapl.actionTag) // 280M vs 300M -> trimmed

        val oxy = live.holdings.first { it.symbol == "OXY" }
        assertEquals(HoldingActionTag.ADD, oxy.actionTag) // 260M vs 240M -> added

        val chubb = live.holdings.first { it.symbol == "CB" }
        assertEquals(HoldingActionTag.NEW, chubb.actionTag) // not in previous quarter -> NEW
    }
}
