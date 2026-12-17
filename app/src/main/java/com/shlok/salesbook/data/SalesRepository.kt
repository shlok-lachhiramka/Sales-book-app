package com.shlok.salesbook.data

import kotlinx.coroutines.flow.Flow

class SalesRepository(private val dao: SalesDao) {

    fun day(date: String): Flow<DayBook?> = dao.observeDay(date)
    fun sales(date: String): Flow<List<SaleEntry>> = dao.observeSales(date)
    fun daySummaries(): Flow<List<DaySummary>> = dao.observeDaySummaries()
    fun monthSummaries(): Flow<List<PeriodSummary>> = dao.observePeriodSummaries(7)
    fun yearSummaries(): Flow<List<PeriodSummary>> = dao.observePeriodSummaries(4)
    fun topItems(periodPrefix: String, limit: Int = 10) = dao.observeTopItems(periodPrefix, limit)
    fun knownItems(): Flow<List<String>> = dao.observeKnownItems()

    suspend fun lastUnitPrice(name: String): Double? = dao.lastUnitPrice(name.trim())

    suspend fun salesFor(date: String) = dao.salesFor(date)

    suspend fun addSale(entry: SaleEntry): Long {
        dao.insertDayIfMissing(DayBook(entry.date))
        return dao.insertSale(entry.copy(itemName = entry.itemName.trim()))
    }

    suspend fun updateSale(entry: SaleEntry) = dao.updateSale(entry.copy(itemName = entry.itemName.trim()))
    suspend fun deleteSale(entry: SaleEntry) = dao.deleteSale(entry)

    suspend fun closeDay(date: String) {
        val day = dao.getDay(date) ?: DayBook(date)
        dao.upsertDay(day.copy(isClosed = true, closedAt = System.currentTimeMillis()))
    }

    suspend fun reopenDay(date: String) {
        val day = dao.getDay(date) ?: DayBook(date)
        dao.upsertDay(day.copy(isClosed = false))
    }

    suspend fun saveNote(date: String, note: String) {
        val day = dao.getDay(date) ?: DayBook(date)
        dao.upsertDay(day.copy(note = note))
    }

    suspend fun snapshot(): Pair<List<DayBook>, List<SaleEntry>> = dao.allDays() to dao.allSales()

    suspend fun restore(days: List<DayBook>, sales: List<SaleEntry>) = dao.replaceAll(days, sales)
}
