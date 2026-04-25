package com.neotrade.app.data.db

import androidx.room.*
import com.neotrade.app.data.model.*
import kotlinx.coroutines.flow.Flow

class Converters {
    @TypeConverter fun fromOrderType(value: OrderType): String = value.name
    @TypeConverter fun toOrderType(value: String): OrderType = OrderType.valueOf(value)
    @TypeConverter fun fromOrderSide(value: OrderSide): String = value.name
    @TypeConverter fun toOrderSide(value: String): OrderSide = OrderSide.valueOf(value)
    @TypeConverter fun fromOrderStatus(value: OrderStatus): String = value.name
    @TypeConverter fun toOrderStatus(value: String): OrderStatus = OrderStatus.valueOf(value)
}

@Dao
interface OrderDao {

    @Query("SELECT * FROM orders ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE status = 'PENDING' OR status = 'AMO_PENDING' ORDER BY createdAt DESC")
    fun observePending(): Flow<List<Order>>

    @Query("SELECT * FROM orders WHERE status = 'EXECUTED' ORDER BY executedAt DESC")
    fun observeExecuted(): Flow<List<Order>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(order: Order): Long

    @Update
    suspend fun update(order: Order)

    @Query("UPDATE orders SET status = 'CANCELLED' WHERE id = :orderId AND (status = 'PENDING' OR status = 'AMO_PENDING')")
    suspend fun cancelById(orderId: Long)

    @Query("DELETE FROM orders")
    suspend fun clearAll()
}

@Dao
interface PositionDao {

    @Query("SELECT * FROM positions")
    fun observeAll(): Flow<List<Position>>

    @Query("SELECT * FROM positions WHERE symbol = :symbol LIMIT 1")
    suspend fun findBySymbol(symbol: String): Position?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(position: Position)

    @Query("DELETE FROM positions WHERE symbol = :symbol")
    suspend fun removeBySymbol(symbol: String)

    @Query("DELETE FROM positions")
    suspend fun clearAll()
}

@Dao
interface WatchlistDao {

    @Query("SELECT * FROM watchlist ORDER BY addedAt DESC")
    fun observeAll(): Flow<List<WatchlistItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: WatchlistItem)

    @Query("DELETE FROM watchlist WHERE symbol = :symbol")
    suspend fun removeBySymbol(symbol: String)

    @Query("SELECT EXISTS(SELECT 1 FROM watchlist WHERE symbol = :symbol)")
    suspend fun isAdded(symbol: String): Boolean
}

@Dao
interface WalletDao {

    @Query("SELECT * FROM wallet WHERE id = 1")
    fun observe(): Flow<Wallet?>

    @Query("SELECT * FROM wallet WHERE id = 1")
    suspend fun get(): Wallet?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(wallet: Wallet)
}

@Dao
interface TradeHistoryDao {

    @Query("SELECT * FROM trade_history ORDER BY executedAt DESC")
    fun observeAll(): Flow<List<TradeHistory>>

    @Query("SELECT * FROM trade_history ORDER BY executedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int = 50): Flow<List<TradeHistory>>

    @Insert
    suspend fun insert(trade: TradeHistory)

    @Query("DELETE FROM trade_history")
    suspend fun clearAll()
}

@Database(
    entities = [
        Order::class,
        Position::class,
        WatchlistItem::class,
        Wallet::class,
        TradeHistory::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun orderDao(): OrderDao
    abstract fun positionDao(): PositionDao
    abstract fun watchlistDao(): WatchlistDao
    abstract fun walletDao(): WalletDao
    abstract fun tradeHistoryDao(): TradeHistoryDao
}