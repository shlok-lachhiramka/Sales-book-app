package com.shlok.salesbook.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters

class Converters {
    @TypeConverter fun fromMode(mode: PaymentMode): String = mode.name
    @TypeConverter fun toMode(value: String): PaymentMode = PaymentMode.valueOf(value)
}

@Database(entities = [DayBook::class, SaleEntry::class], version = 1, exportSchema = true)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun salesDao(): SalesDao

    companion object {
        // When the schema changes, bump the version and add a Migration here
        // so her existing records are kept.
        fun build(context: Context): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, "salesbook.db").build()
    }
}
