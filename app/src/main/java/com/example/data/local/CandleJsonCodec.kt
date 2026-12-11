package com.example.data.local

import com.example.model.Candle

/**
 * Pure-Kotlin high-speed deterministic OHLCV codec for caching Candle lists in Room
 * with zero org.json / reflection overhead (works identically on Android & JVM tests).
 */
object CandleJsonCodec {

    fun encode(candles: List<Candle>): String {
        if (candles.isEmpty()) return ""
        val sb = StringBuilder(candles.size * 48)
        candles.forEachIndexed { idx, c ->
            if (idx > 0) sb.append(';')
            sb.append(c.timestamp).append(',')
                .append(c.open).append(',')
                .append(c.high).append(',')
                .append(c.low).append(',')
                .append(c.close).append(',')
                .append(c.volume)
        }
        return sb.toString()
    }

    fun decode(encoded: String): List<Candle> {
        if (encoded.isBlank()) return emptyList()
        val rows = encoded.split(';')
        val list = ArrayList<Candle>(rows.size)
        for (row in rows) {
            val parts = row.split(',')
            if (parts.size < 6) continue
            val ts = parts[0].toLongOrNull() ?: continue
            val open = parts[1].toDoubleOrNull() ?: continue
            val high = parts[2].toDoubleOrNull() ?: continue
            val low = parts[3].toDoubleOrNull() ?: continue
            val close = parts[4].toDoubleOrNull() ?: continue
            val vol = parts[5].toLongOrNull() ?: 0L
            if (close <= 0.0) continue
            list.add(Candle(ts, open, high, low, close, vol))
        }
        return list
    }
}
