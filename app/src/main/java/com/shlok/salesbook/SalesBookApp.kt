package com.shlok.salesbook

import android.app.Application
import com.shlok.salesbook.data.AppDatabase
import com.shlok.salesbook.data.Prefs
import com.shlok.salesbook.data.SalesRepository

class SalesBookApp : Application() {
    val database by lazy { AppDatabase.build(this) }
    val repository by lazy { SalesRepository(database.salesDao()) }
    val prefs by lazy { Prefs(this) }
}
