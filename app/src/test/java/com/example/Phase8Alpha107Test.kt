package com.example

import com.example.data.remote.MarketDataRemoteSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class Phase8Alpha107Test {

    @Test
    fun googleNewsKrRssParserExtractsKoreanTitlesSourcesAndTimestamps() {
        val sampleRss = """
            <?xml version="1.0" encoding="UTF-8"?>
            <rss version="2.0">
              <channel>
                <item>
                  <title>삼성전자, HBM4 양산 본격화에 외국인 매수세 유입 - 한국경제</title>
                  <link>https://news.google.com/rss/articles/12345</link>
                  <pubDate>Fri, 12 Dec 2026 08:30:00 GMT</pubDate>
                  <source url="https://www.hankyung.com">한국경제</source>
                </item>
                <item>
                  <title><![CDATA[SK하이닉스 &amp; 삼성전자 반도체 업황 반등 전망 - 매일경제]]></title>
                  <link>https://news.google.com/rss/articles/67890</link>
                  <pubDate>Fri, 12 Dec 2026 07:15:00 GMT</pubDate>
                  <source url="https://www.mk.co.kr">매일경제</source>
                </item>
              </channel>
            </rss>
        """.trimIndent()

        val parsed = MarketDataRemoteSource.parseGoogleNewsRssXml(sampleRss, limit = 5)
        assertEquals(2, parsed.size)
        assertEquals("삼성전자, HBM4 양산 본격화에 외국인 매수세 유입", parsed[0].title)
        assertEquals("한국경제", parsed[0].publisher)
        assertTrue(parsed[0].publishedAtMillis > 0L)
        assertEquals("SK하이닉스 & 삼성전자 반도체 업황 반등 전망", parsed[1].title)
        assertEquals("매일경제", parsed[1].publisher)
    }
}
