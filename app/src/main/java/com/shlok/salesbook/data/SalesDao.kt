package com.shlok.salesbook.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface SalesDao {

    // ---- Days ----
    @Query("SELECT * FROM days WHERE date = :date")
    fun observeDay(date: String): Flow<DayBook?>

    @Query("SELECT * FROM days WHERE date = :date")
    suspend fun getDay(date: String): DayBook?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDayIfMissing(day: DayBook)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDay(day: DayBook)

    @Query("SELECT * FROM days")
    suspend fun allDays(): List<DayBook>

    // ---- Sales ----
    @Query("SELECT * FROM sales WHERE date = :date ORDER BY createdAt, id")
    fun observeSales(date: String): Flow<List<SaleEntry>>

    @Query("SELECT * FROM sales WHERE date = :date ORDER BY createdAt, id")
    suspend fun salesFor(date: String): List<SaleEntry>

    @Insert
    suspend fun insertSale(entry: SaleEntry): Long

    @Update
    suspend fun updateSale(entry: SaleEntry)

    @Delete
    suspend fun deleteSale(entry: SaleEntry)

    @Query("SELECT * FROM sales ORDER BY date, createdAt, id")
    suspend fun allSales(): List<SaleEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSales(entries: List<SaleEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDays(days: List<DayBook>)

    @Query("DELETE FROM sales")
    suspend fun clearSales()

    @Query("DELETE FROM days")
    suspend fun clearDays()

    @Transaction
    suspend fun replaceAll(days: List<DayBook>, sales: List<SaleEntry>) {
        clearSales()
        clearDays()
        insertDays(days)
        insertSales(sales)
    }

    // ---- Summaries ----
    @Query(
        """
        SELECT d.date AS date, d.isClosed AS isClosed,
               COALESCE(SUM(s.amount), 0) AS total,
               COALESCE(SUM(CASE WHEN s.payment = 'CASH' THEN s.amount ELSE 0 END), 0) AS cash,
               COALESCE(SUM(CASE WHEN s.payment = 'ONLINE' THEN s.amount ELSE 0 END), 0) AS online,
               COUNT(s.id) AS count
        FROM days d LEFT JOIN sales s ON s.date = d.date
        GROUP BY d.date
        HAVING count > 0 OR d.isClosed = 1
        ORDER BY d.date DESC
        """
    )
    fun observeDaySummaries(): Flow<List<DaySummary>>

    @Query(
        """
        SELECT substr(date, 1, :prefixLength) AS period,
               SUM(amount) AS total,
               SUM(CASE WHEN payment = 'CASH' THEN amount ELSE 0 END) AS cash,
               SUM(CASE WHEN payment = 'ONLINE' THEN amount ELSE 0 END) AS online,
               COUNT(*) AS count,
               COUNT(DISTINCT date) AS days
        FROM sales
        GROUP BY period
        ORDER BY period DESC
        """
    )
    fun observePeriodSummaries(prefixLength: Int): Flow<List<PeriodSummary>>

    @Query(
        """
        SELECT itemName, SUM(quantity) AS quantity, SUM(amount) AS amount, COUNT(*) AS times
        FROM sales
        WHERE date LIKE :periodPrefix || '%'
        GROUP BY itemName COLLATE NOCASE
        ORDER BY amount DESC
        LIMIT :limit
        """
    )
    fun observeTopItems(periodPrefix: String, limit: Int): Flow<List<ItemStat>>

    /** Item names she has used before, most used first, for quick suggestions. */
    @Query(
        """
        SELECT itemName FROM sales
        GROUP BY itemName COLLATE NOCASE
        ORDER BY COUNT(*) DESC, MAX(createdAt) DESC
        LIMIT 200
        """
    )
    fun observeKnownItems(): Flow<List<String>>

    /** Last price per unit seen for an item, to prefill the amount. */
    @Query(
        """
        SELECT amount / quantity FROM sales
        WHERE itemName = :name COLLATE NOCASE AND quantity > 0
        ORDER BY createdAt DESC LIMIT 1
        """
    )
    suspend fun lastUnitPrice(name: String): Double?
}
