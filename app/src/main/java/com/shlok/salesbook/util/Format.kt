package com.shlok.salesbook.util

import java.text.NumberFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

private val indian = Locale("en", "IN")

/** ₹1,23,456 or ₹1,234.50 using Indian digit grouping. */
fun rupees(value: Double): String {
    val nf = NumberFormat.getNumberInstance(indian)
    val whole = abs(value - value.roundToLong()) < 0.005
    nf.minimumFractionDigits = if (whole) 0 else 2
    nf.maximumFractionDigits = if (whole) 0 else 2
    return "₹" + nf.format(value)
}

/** 2 instead of 2.0, 1.5 stays 1.5. */
fun qty(value: Double): String {
    val r = value.roundToLong()
    return if (abs(value - r) < 0.0001) r.toString()
    else "%.2f".format(Locale.US, value).trimEnd('0').trimEnd('.')
}

object Dates {
    fun today(): String = LocalDate.now().toString()
    fun parse(date: String): LocalDate = LocalDate.parse(date)
    fun shift(date: String, days: Long): String = parse(date).plusDays(days).toString()

    private val long = DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale.ENGLISH)
    private val short = DateTimeFormatter.ofPattern("EEE, d MMM", Locale.ENGLISH)
    private val month = DateTimeFormatter.ofPattern("MMMM yyyy", Locale.ENGLISH)

    fun long(date: String): String = parse(date).format(long)
    fun short(date: String): String = parse(date).format(short)
    fun month(yyyyMm: String): String = YearMonth.parse(yyyyMm).format(month)

    fun relative(date: String): String {
        val d = parse(date)
        val now = LocalDate.now()
        return when (d) {
            now -> "Today"
            now.minusDays(1) -> "Yesterday"
            else -> short(date)
        }
    }
}
