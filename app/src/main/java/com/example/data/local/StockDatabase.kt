package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.local.entities.AlertHistoryEntity
import com.example.data.local.entities.AlertRuleEntity
import com.example.data.local.entities.BacktestRunEntity
import com.example.data.local.entities.CachedCandleEntity
import com.example.data.local.entities.FavoriteGroupEntity
import com.example.data.local.entities.HoldingEntity
import com.example.data.local.entities.RecentSearchEntity
import com.example.data.local.entities.StockEntity

@Database(
    entities = [
        StockEntity::class,
        AlertRuleEntity::class,
        AlertHistoryEntity::class,
        CachedCandleEntity::class,
        RecentSearchEntity::class,
        BacktestRunEntity::class,
        FavoriteGroupEntity::class,
        HoldingEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class StockDatabase : RoomDatabase() {
    abstract fun stockDao(): StockDao
    abstract fun alertRuleDao(): AlertRuleDao
    abstract fun alertHistoryDao(): AlertHistoryDao
    abstract fun cachedCandleDao(): CachedCandleDao
    abstract fun recentSearchDao(): RecentSearchDao
    abstract fun backtestRunDao(): BacktestRunDao
    abstract fun favoriteGroupDao(): FavoriteGroupDao
    abstract fun holdingDao(): HoldingDao

    companion object {
        @Volatile
        private var INSTANCE: StockDatabase? = null

        fun getDatabase(context: Context): StockDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    StockDatabase::class.java,
                    "stock_alert_db"
                ).fallbackToDestructiveMigration(dropAllTables = true).build()
                INSTANCE = instance
                instance
            }
        }
    }
}
