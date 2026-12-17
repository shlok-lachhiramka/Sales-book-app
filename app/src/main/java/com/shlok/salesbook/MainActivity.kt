package com.shlok.salesbook

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.shlok.salesbook.ui.AppRoot
import com.shlok.salesbook.ui.theme.SalesBookTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as SalesBookApp
        setContent {
            SalesBookTheme {
                AppRoot(app)
            }
        }
    }
}
