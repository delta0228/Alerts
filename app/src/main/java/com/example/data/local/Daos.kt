package com.example.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.local.entities.AlertHistoryEntity
import com.example.data.local.entities.AlertRuleEntity
import com.example.data.local.entities.BacktestRunEntity
import com.example.data.local.entities.CachedCandleEntity
import com.example.data.local.entities.FavoriteGroupEntity
import com.example.data.local.entities.HoldingEntity
import com.example.data.local.entities.RecentSearchEntity
import com.example.data.local.entities.StockEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface StockDao {
    @Query("SELECT * FROM stocks ORDER BY tradingValue DESC")
    fun getAllStocks(): Flow<List<StockEntity>>

    @Query("SELECT * FROM stocks WHERE symbol = :symbol")
    suspend fun getStockBySymbol(symbol: String): StockEntity?

    @Query("SELECT * FROM stocks WHERE isFavorite = 1")
    fun getFavoriteStocks(): Flow<List<StockEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStocks(stocks: List<StockEntity>)

    @Update
    suspend fun updateStock(stock: StockEntity)

    @Query("UPDATE stocks SET isFavorite = :isFavorite WHERE symbol = :symbol")
    suspend fun toggleFavorite(symbol: String, isFavorite: Boolean)
}

@Dao
interface AlertRuleDao {
    @Query("SELECT * FROM alert_rules ORDER BY createdAt DESC")
    fun getAllRules(): Flow<List<AlertRuleEntity>>

    @Query("SELECT * FROM alert_rules WHERE isEnabled = 1")
    suspend fun getActiveRules(): List<AlertRuleEntity>

    @Query("SELECT * FROM alert_rules WHERE id = :id")
    suspend fun getRuleById(id: Long): AlertRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRule(rule: AlertRuleEntity): Long

    @Update
    suspend fun updateRule(rule: AlertRuleEntity)

    @Query("UPDATE alert_rules SET isEnabled = :isEnabled WHERE id = :id")
    suspend fun setRuleEnabled(id: Long, isEnabled: Boolean)

    @Query("UPDATE alert_rules SET lastTriggeredAt = :timestamp WHERE id = :id")
    suspend fun updateLastTriggered(id: Long, timestamp: Long)

    @Delete
    suspend fun deleteRule(rule: AlertRuleEntity)

    @Query("DELETE FROM alert_rules WHERE id = :id")
    suspend fun deleteRuleById(id: Long)
}

@Dao
interface AlertHistoryDao {
    @Query("SELECT * FROM alert_histories ORDER BY timestamp DESC")
    fun getAllHistories(): Flow<List<AlertHistoryEntity>>

    @Query("SELECT COUNT(*) FROM alert_histories WHERE isRead = 0")
    fun getUnreadCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(history: AlertHistoryEntity): Long

    @Query("UPDATE alert_histories SET isRead = 1 WHERE id = :id")
    suspend fun markAsRead(id: Long)

    @Query("UPDATE alert_histories SET isRead = 1")
    suspend fun markAllAsRead()

    @Query("DELETE FROM alert_histories WHERE id = :id")
    suspend fun deleteHistory(id: Long)

    @Query("DELETE FROM alert_histories")
    suspend fun clearAll()
}

@Dao
interface CachedCandleDao {
    @Query("SELECT * FROM cached_candles WHERE cacheKey = :cacheKey LIMIT 1")
    suspend fun getByKey(cacheKey: String): CachedCandleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedCandleEntity)

    @Query("DELETE FROM cached_candles WHERE updatedAtMillis < :olderThanMillis")
    suspend fun pruneOlderThan(olderThanMillis: Long)
}

@Dao
interface RecentSearchDao {
    @Query("SELECT * FROM recent_searches ORDER BY searchedAtMillis DESC LIMIT 12")
    fun getRecentSearches(): Flow<List<RecentSearchEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RecentSearchEntity)

    @Query("DELETE FROM recent_searches")
    suspend fun clearAll()
}

@Dao
interface BacktestRunDao {
    @Query("SELECT * FROM backtest_runs ORDER BY executedAtMillis DESC LIMIT 40")
    fun getRecentRuns(): Flow<List<BacktestRunEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(run: BacktestRunEntity): Long

    @Query("DELETE FROM backtest_runs")
    suspend fun clearAll()
}

@Dao
interface FavoriteGroupDao {
    @Query("SELECT * FROM favorite_groups ORDER BY sortOrder ASC")
    suspend fun getAllOrdered(): List<FavoriteGroupEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(groups: List<FavoriteGroupEntity>)

    @Query("DELETE FROM favorite_groups")
    suspend fun clearAll()
}

@Dao
interface HoldingDao {
    @Query("SELECT * FROM holdings ORDER BY updatedAtMillis DESC")
    fun getAllHoldings(): Flow<List<HoldingEntity>>

    @Query("SELECT * FROM holdings")
    suspend fun getAllHoldingsSnapshot(): List<HoldingEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(holding: HoldingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(holdings: List<HoldingEntity>)

    @Query("DELETE FROM holdings WHERE symbol = :symbol")
    suspend fun deleteBySymbol(symbol: String)

    @Query("DELETE FROM holdings")
    suspend fun clearAll()
}
