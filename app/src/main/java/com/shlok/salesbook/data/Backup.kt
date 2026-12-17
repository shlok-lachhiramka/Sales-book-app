package com.shlok.salesbook.data

import org.json.JSONArray
import org.json.JSONObject

/** Plain JSON backup so records survive a phone change. Readable and future-proof. */
object Backup {
    const val FORMAT_VERSION = 1

    fun toJson(days: List<DayBook>, sales: List<SaleEntry>): String {
        val root = JSONObject()
        root.put("app", "SalesBook")
        root.put("format", FORMAT_VERSION)
        root.put("exportedAt", System.currentTimeMillis())
        root.put("days", JSONArray().apply {
            days.forEach {
                put(JSONObject().apply {
                    put("date", it.date)
                    put("isClosed", it.isClosed)
                    put("closedAt", it.closedAt ?: JSONObject.NULL)
                    put("note", it.note)
                })
            }
        })
        root.put("sales", JSONArray().apply {
            sales.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("date", it.date)
                    put("itemName", it.itemName)
                    put("quantity", it.quantity)
                    put("amount", it.amount)
                    put("payment", it.payment.name)
                    put("createdAt", it.createdAt)
                })
            }
        })
        return root.toString(1)
    }

    /** Throws IllegalArgumentException if the file is not a Sales Book backup. */
    fun fromJson(text: String): Pair<List<DayBook>, List<SaleEntry>> {
        val root = try { JSONObject(text) } catch (e: Exception) {
            throw IllegalArgumentException("This file is not a Sales Book backup.")
        }
        require(root.optString("app") == "SalesBook") { "This file is not a Sales Book backup." }
        val days = root.getJSONArray("days").let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                DayBook(
                    date = o.getString("date"),
                    isClosed = o.optBoolean("isClosed"),
                    closedAt = if (o.isNull("closedAt")) null else o.getLong("closedAt"),
                    note = o.optString("note"),
                )
            }
        }
        val sales = root.getJSONArray("sales").let { arr ->
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                SaleEntry(
                    id = o.getLong("id"),
                    date = o.getString("date"),
                    itemName = o.getString("itemName"),
                    quantity = o.getDouble("quantity"),
                    amount = o.getDouble("amount"),
                    payment = PaymentMode.valueOf(o.getString("payment")),
                    createdAt = o.getLong("createdAt"),
                )
            }
        }
        // Make sure every sale has a page.
        val missing = sales.map { it.date }.toSet() - days.map { it.date }.toSet()
        return (days + missing.map { DayBook(it) }) to sales
    }

    /** Spreadsheet-friendly export, one row per sale. */
    fun toCsv(sales: List<SaleEntry>): String {
        fun esc(s: String) = if (s.any { it == ',' || it == '"' || it == '\n' }) "\"" + s.replace("\"", "\"\"") + "\"" else s
        val sb = StringBuilder("\uFEFFDate,S.No,Item,Quantity,Amount,Payment\n")
        sales.groupBy { it.date }.toSortedMap().forEach { (date, list) ->
            list.sortedWith(compareBy({ it.createdAt }, { it.id })).forEachIndexed { i, s ->
                sb.append(date).append(',').append(i + 1).append(',').append(esc(s.itemName)).append(',')
                    .append(s.quantity).append(',').append(s.amount).append(',')
                    .append(if (s.payment == PaymentMode.CASH) "Cash" else "Online").append('\n')
            }
        }
        return sb.toString()
    }
}
