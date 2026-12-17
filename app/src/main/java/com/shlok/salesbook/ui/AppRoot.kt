package com.shlok.salesbook.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.lifecycle.viewmodel.compose.viewModel
import com.shlok.salesbook.SalesBookApp
import com.shlok.salesbook.ui.screens.DayScreen
import com.shlok.salesbook.ui.screens.HistoryScreen
import com.shlok.salesbook.ui.screens.SettingsScreen

enum class Tab(val label: String, val icon: ImageVector) {
    SHEET("Sale Sheet", Icons.AutoMirrored.Outlined.MenuBook),
    HISTORY("History", Icons.Outlined.CalendarMonth),
    SETTINGS("Settings", Icons.Outlined.Settings),
}

@Composable
fun AppRoot(app: SalesBookApp) {
    val vm: MainViewModel = viewModel { MainViewModel(app.repository, app.prefs) }
    var tab by rememberSaveable { mutableStateOf(Tab.SHEET) }

    BackHandler(enabled = tab != Tab.SHEET) { tab = Tab.SHEET }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { t ->
                    NavigationBarItem(
                        selected = tab == t,
                        onClick = { tab = t },
                        icon = { Icon(t.icon, contentDescription = null) },
                        label = { Text(t.label) },
                    )
                }
            }
        },
    ) { padding ->
        val mod = Modifier.padding(padding)
        when (tab) {
            Tab.SHEET -> DayScreen(vm, mod)
            Tab.HISTORY -> HistoryScreen(vm, mod, onOpenDay = { date ->
                vm.openDate(date); tab = Tab.SHEET
            })
            Tab.SETTINGS -> SettingsScreen(vm, mod)
        }
    }
}
