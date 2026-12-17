package com.shlok.salesbook.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shlok.salesbook.data.DaySummary
import com.shlok.salesbook.data.PeriodSummary
import com.shlok.salesbook.data.Totals
import com.shlok.salesbook.ui.MainViewModel
import com.shlok.salesbook.ui.SplitLine
import com.shlok.salesbook.ui.TotalsCard
import com.shlok.salesbook.util.Dates
import com.shlok.salesbook.util.qty
import com.shlok.salesbook.util.rupees

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HistoryScreen(vm: MainViewModel, modifier: Modifier = Modifier, onOpenDay: (String) -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detail by remember { mutableStateOf<PeriodSummary?>(null) }
    val days by vm.daySummaries.collectAsStateWithLifecycle()
    val months by vm.monthSummaries.collectAsStateWithLifecycle()
    val years by vm.yearSummaries.collectAsStateWithLifecycle()

    Column(modifier.fillMaxSize()) {
        Text(
            "History",
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.padding(start = 20.dp, top = 20.dp, bottom = 8.dp),
        )
        PrimaryTabRow(selectedTabIndex = tab) {
            listOf("Days", "Months", "Years").forEachIndexed { i, label ->
                Tab(selected = tab == i, onClick = { tab = i }, text = { Text(label) })
            }
        }
        when (tab) {
            0 -> DaysList(days, onOpenDay)
            1 -> PeriodList(months, label = { Dates.month(it) }, onClick = { detail = it })
            else -> PeriodList(years, label = { it }, onClick = { detail = it })
        }
    }

    detail?.let { p -> PeriodDetail(vm, p, onDismiss = { detail = null }) }
}

@Composable
private fun DaysList(days: List<DaySummary>, onOpenDay: (String) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    if (days.isEmpty()) { EmptyHistory(); return }
    val filtered = remember(days, query) {
        if (query.isBlank()) days
        else days.filter { Dates.long(it.date).contains(query, true) || it.date.contains(query) }
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                placeholder = { Text("Find a day (e.g. 12 March)") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        items(filtered, key = { it.date }) { d ->
            SummaryCard(
                title = Dates.relative(d.date),
                subtitle = (if (Dates.relative(d.date) == Dates.short(d.date)) "" else Dates.short(d.date) + " · ") + "${d.count} sales",
                total = d.total, cash = d.cash, online = d.online,
                closed = d.isClosed,
                onClick = { onOpenDay(d.date) },
            )
        }
    }
}

@Composable
private fun PeriodList(list: List<PeriodSummary>, label: (String) -> String, onClick: (PeriodSummary) -> Unit) {
    if (list.isEmpty()) { EmptyHistory(); return }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(list, key = { it.period }) { p ->
            SummaryCard(
                title = label(p.period),
                subtitle = "${p.days} days · avg ${rupees(p.total / p.days.coerceAtLeast(1))}/day",
                total = p.total, cash = p.cash, online = p.online,
                closed = false,
                onClick = { onClick(p) },
            )
        }
    }
}

@Composable
private fun SummaryCard(
    title: String,
    subtitle: String,
    total: Double,
    cash: Double,
    online: Double,
    closed: Boolean,
    onClick: () -> Unit,
) {
    Card(
        Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    if (closed) {
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Outlined.Lock, "Closed", Modifier.size(16.dp), tint = MaterialTheme.colorScheme.outline)
                    }
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(6.dp))
                SplitLine(cash, online)
            }
            Spacer(Modifier.width(8.dp))
            Text(rupees(total), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.outline)
        }
    }
}

@Composable
private fun EmptyHistory() {
    Column(
        Modifier.fillMaxWidth().padding(40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Outlined.CalendarMonth, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.outline)
        Spacer(Modifier.height(12.dp))
        Text("Past days will show up here.", style = MaterialTheme.typography.titleMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PeriodDetail(vm: MainViewModel, p: PeriodSummary, onDismiss: () -> Unit) {
    val top by remember(p.period) { vm.topItems(p.period) }.collectAsState(initial = emptyList())
    val title = if (p.period.length == 7) Dates.month(p.period) else p.period
    ModalBottomSheet(onDismissRequest = onDismiss) {
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 32.dp)) {
            item {
                Text(title, style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(12.dp))
                TotalsCard(Totals(p.total, p.cash, p.online, p.count), title = "Total for $title")
                Spacer(Modifier.height(20.dp))
                Text("Best selling items", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
            }
            items(top, key = { it.itemName }) { item ->
                Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(item.itemName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                        Text(
                            "Qty ${qty(item.quantity)} · sold ${item.times} times",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(rupees(item.amount), style = MaterialTheme.typography.titleMedium)
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}
