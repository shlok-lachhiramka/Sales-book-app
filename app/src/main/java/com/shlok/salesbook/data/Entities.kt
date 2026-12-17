package com.shlok.salesbook.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class PaymentMode { CASH, ONLINE }

/** One page of the sales book. [date] is an ISO date like 2026-12-17. */
@Entity(tableName = "days")
data class DayBook(
    @PrimaryKey val date: String,
    val isClosed: Boolean = false,
    val closedAt: Long? = null,
    val note: String = "",
)

/** One line on a day's page. Serial numbers are the order of [createdAt] within the day. */
@Entity(tableName = "sales", indices = [Index("date"), Index("itemName")])
data class SaleEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String,
    val itemName: String,
    val quantity: Double,
    val amount: Double,
    val payment: PaymentMode,
    val createdAt: Long = System.currentTimeMillis(),
)

/** Totals for a day, month or year. */
data class Totals(
    val total: Double = 0.0,
    val cash: Double = 0.0,
    val online: Double = 0.0,
    val count: Int = 0,
)

/** One row of the history list: a day with its totals. */
data class DaySummary(
    val date: String,
    val isClosed: Boolean,
    val total: Double,
    val cash: Double,
    val online: Double,
    val count: Int,
)

/** Totals grouped by a key such as "2026-12" (month) or "2026" (year). */
data class PeriodSummary(
    val period: String,
    val total: Double,
    val cash: Double,
    val online: Double,
    val count: Int,
    val days: Int,
)

data class ItemStat(
    val itemName: String,
    val quantity: Double,
    val amount: Double,
    val times: Int,
)

fun List<SaleEntry>.totals(): Totals = Totals(
    total = sumOf { it.amount },
    cash = filter { it.payment == PaymentMode.CASH }.sumOf { it.amount },
    online = filter { it.payment == PaymentMode.ONLINE }.sumOf { it.amount },
    count = size,
)
