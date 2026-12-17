package com.shlok.salesbook.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Today
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.shlok.salesbook.data.SaleEntry
import com.shlok.salesbook.ui.DayState
import com.shlok.salesbook.ui.MainViewModel
import com.shlok.salesbook.ui.PaymentTag
import com.shlok.salesbook.ui.TotalsCard
import com.shlok.salesbook.util.Dates
import com.shlok.salesbook.util.qty
import com.shlok.salesbook.util.rupees
import com.shlok.salesbook.voice.VoiceParser
import com.shlok.salesbook.voice.rememberVoiceInput
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Date

private const val BACKUP_REMIND_MS = 7L * 24 * 60 * 60 * 1000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayScreen(vm: MainViewModel, modifier: Modifier = Modifier) {
    val state by vm.dayState.collectAsStateWithLifecycle()
    val knownItems by vm.knownItems.collectAsStateWithLifecycle()
    val history by vm.daySummaries.collectAsStateWithLifecycle()
    val voiceLang by vm.prefs.voice.collectAsState()
    val confirmVoice by vm.prefs.confirmVoice.collectAsState()
    val lastBackup by vm.prefs.lastBackup.collectAsState()

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()

    var draft by remember { mutableStateOf<EntryDraft?>(null) }
    var askClose by remember { mutableStateOf(false) }
    var showClosedSummary by remember { mutableStateOf(false) }
    var pickDate by remember { mutableStateOf(false) }

    fun toast(msg: String) = scope.launch { snackbar.showSnackbar(msg) }

    fun undoable(msg: String, undo: () -> Unit) = scope.launch {
        snackbar.currentSnackbarData?.dismiss()
        val r = snackbar.showSnackbar(msg, actionLabel = "Undo", duration = SnackbarDuration.Long)
        if (r == SnackbarResult.ActionPerformed) undo()
    }

    val listen = rememberVoiceInput(
        language = voiceLang,
        onText = { text ->
            val parsed = VoiceParser.parse(text)
            val complete = parsed.itemName.isNotBlank() && parsed.amount != null && parsed.payment != null
            if (!confirmVoice && complete && draft == null) {
                val entry = SaleEntry(
                    date = state.date,
                    itemName = parsed.itemName,
                    quantity = parsed.quantity ?: 1.0,
                    amount = parsed.amount!!,
                    payment = parsed.payment!!,
                )
                vm.save(entry)
                toast("Added: ${entry.itemName} × ${qty(entry.quantity)} — ${rupees(entry.amount)}")
            } else {
                draft = EntryDraft.fromVoice(text, parsed)
            }
        },
        onError = { toast(it) },
    )

    // Keep the newest line in view, scrolling only as far as needed so earlier
    // rows stay visible when everything fits.
    LaunchedEffect(state.date, state.sales.size) {
        val size = state.sales.size
        if (size == 0) return@LaunchedEffect
        snapshotFlow { listState.layoutInfo }.first { it.totalItemsCount == size }
        fun lastItem() = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == size - 1 }
        val limit = listState.layoutInfo.let { it.viewportEndOffset - it.afterContentPadding }
        val last = lastItem()
        if (last == null) {
            listState.scrollToItem(size - 1)
            val item = lastItem() ?: return@LaunchedEffect
            listState.scrollBy(-(limit - item.offset - item.size).toFloat())
        } else if (last.offset + last.size > limit) {
            listState.scrollBy((last.offset + last.size - limit).toFloat())
        }
    }

    Scaffold(
        modifier = modifier,
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbar) },
    ) { inner ->
        Column(Modifier.padding(inner).fillMaxSize()) {
            DateHeader(
                date = state.date,
                onPrev = { vm.shiftDay(-1) },
                onNext = { vm.shiftDay(1) },
                onPick = { pickDate = true },
                onToday = { vm.goToday() },
            )

            if (history.isNotEmpty() && System.currentTimeMillis() - lastBackup > BACKUP_REMIND_MS) {
                Banner(
                    icon = { Icon(Icons.Outlined.CloudUpload, null) },
                    text = if (lastBackup == 0L) "No backup yet. Save one in Settings so records are safe."
                    else "Last backup was over a week ago. Save a new one in Settings.",
                )
            }
            if (state.isClosed) {
                val at = state.day?.closedAt?.let { DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(it)) }
                Banner(
                    icon = { Icon(Icons.Outlined.Lock, null) },
                    text = "Sale day ended" + (at?.let { " at $it" } ?: "") + ". Reopen to make changes.",
                )
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                SheetTable(
                    state = state,
                    listState = listState,
                    onRowClick = { entry ->
                        if (state.isClosed) toast("This day is closed. Tap Reopen to edit.")
                        else draft = EntryDraft(existing = entry)
                    },
                )
            }

            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                TotalsCard(state.totals)
                Spacer(Modifier.height(8.dp))
                if (!state.isClosed) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = listen,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary,
                                contentColor = MaterialTheme.colorScheme.onSecondary,
                            ),
                            modifier = Modifier.weight(1f).height(56.dp),
                        ) {
                            Icon(Icons.Filled.Mic, null, Modifier.size(26.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Speak", fontSize = 19.sp)
                        }
                        FilledTonalButton(
                            onClick = { draft = EntryDraft() },
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier.height(56.dp),
                        ) {
                            Icon(Icons.Filled.Add, null); Spacer(Modifier.width(4.dp)); Text("Type")
                        }
                        OutlinedButton(
                            onClick = { askClose = true },
                            enabled = state.sales.isNotEmpty(),
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier.height(56.dp),
                        ) {
                            Icon(Icons.Outlined.Lock, null, Modifier.size(20.dp)); Spacer(Modifier.width(4.dp)); Text("End day")
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { vm.reopenDay() },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Icon(Icons.Outlined.LockOpen, null); Spacer(Modifier.width(8.dp)); Text("Reopen")
                        }
                        FilledTonalButton(
                            onClick = { share(context, vm.shareText(state)) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(52.dp),
                        ) {
                            Icon(Icons.Outlined.Share, null); Spacer(Modifier.width(8.dp)); Text("Share")
                        }
                    }
                }
            }
        }
    }

    draft?.let { d ->
        EntrySheet(
            draft = d,
            knownItems = knownItems,
            suggestUnitPrice = { vm.suggestedUnitPrice(it) },
            onListen = listen,
            onSave = { entry ->
                vm.save(entry)
                if (d.existing == null) toast("Added: ${entry.itemName} — ${rupees(entry.amount)}")
            },
            onDelete = { entry ->
                vm.delete(entry)
                undoable("Deleted ${entry.itemName}") { vm.restore(entry) }
            },
            onDismiss = { draft = null },
        )
    }

    if (askClose) {
        AlertDialog(
            onDismissRequest = { askClose = false },
            title = { Text("End sale day?") },
            text = {
                Column {
                    Text("This closes ${Dates.relative(state.date).lowercase().replaceFirstChar { it.uppercase() }}'s sheet. You can reopen it later to edit.")
                    Spacer(Modifier.height(12.dp))
                    SummaryLines(state)
                }
            },
            confirmButton = {
                Button(onClick = { askClose = false; vm.closeDay(); showClosedSummary = true }) { Text("End day") }
            },
            dismissButton = { TextButton(onClick = { askClose = false }) { Text("Not yet") } },
        )
    }

    if (showClosedSummary) {
        AlertDialog(
            onDismissRequest = { showClosedSummary = false },
            title = { Text("Day closed ✓") },
            text = { SummaryLines(state) },
            confirmButton = {
                Button(onClick = { showClosedSummary = false; share(context, vm.shareText(state)) }) {
                    Icon(Icons.Outlined.Share, null); Spacer(Modifier.width(6.dp)); Text("Share")
                }
            },
            dismissButton = { TextButton(onClick = { showClosedSummary = false }) { Text("Done") } },
        )
    }

    if (pickDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = LocalDate.parse(state.date).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long) =
                    !Instant.ofEpochMilli(utcTimeMillis).atZone(ZoneOffset.UTC).toLocalDate().isAfter(LocalDate.now())
            },
        )
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let {
                        vm.openDate(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toString())
                    }
                    pickDate = false
                }) { Text("Open") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("Cancel") } },
        ) { DatePicker(pickerState) }
    }
}

@Composable
private fun DateHeader(date: String, onPrev: () -> Unit, onNext: () -> Unit, onPick: () -> Unit, onToday: () -> Unit) {
    val isToday = date == Dates.today()
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.primary)
            .padding(horizontal = 4.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrev) {
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Previous day", tint = MaterialTheme.colorScheme.onPrimary)
        }
        Column(
            Modifier.weight(1f).clickable(onClick = onPick).padding(vertical = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                Dates.relative(date),
                color = MaterialTheme.colorScheme.onPrimary,
                style = MaterialTheme.typography.titleLarge,
            )
            Text(
                Dates.long(date),
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        if (!isToday) {
            IconButton(onClick = onToday) {
                Icon(Icons.Outlined.Today, "Go to today", tint = MaterialTheme.colorScheme.onPrimary)
            }
        }
        IconButton(onClick = onNext, enabled = !isToday) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight, "Next day",
                tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = if (isToday) 0.3f else 1f),
            )
        }
    }
}

@Composable
private fun Banner(icon: @Composable () -> Unit, text: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        icon()
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun SheetTable(
    state: DayState,
    listState: androidx.compose.foundation.lazy.LazyListState,
    onRowClick: (SaleEntry) -> Unit,
) {
    Card(
        Modifier.fillMaxSize().padding(start = 12.dp, end = 12.dp, top = 12.dp),
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        HeaderRow()
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        if (state.sales.isEmpty()) {
            EmptySheet(state.isClosed)
        } else {
            LazyColumn(state = listState, contentPadding = PaddingValues(bottom = 8.dp)) {
                itemsIndexed(state.sales, key = { _, s -> s.id }) { i, s ->
                    SaleRow(i + 1, s, striped = i % 2 == 1, onClick = { onRowClick(s) })
                }
            }
        }
    }
}

@Composable
private fun HeaderRow() {
    Row(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val style = MaterialTheme.typography.labelLarge
        val color = MaterialTheme.colorScheme.onSurfaceVariant
        Text("#", style = style, color = color, modifier = Modifier.width(32.dp))
        Text("Item", style = style, color = color, modifier = Modifier.weight(1f))
        Text("Qty", style = style, color = color, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
        Text("Amount", style = style, color = color, modifier = Modifier.width(96.dp), textAlign = TextAlign.End)
    }
}

@Composable
private fun SaleRow(serial: Int, s: SaleEntry, striped: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(if (striped) MaterialTheme.colorScheme.surfaceContainerLow else MaterialTheme.colorScheme.surface)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            "$serial",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(32.dp),
        )
        Column(Modifier.weight(1f)) {
            Text(s.itemName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(4.dp))
            PaymentTag(s.payment)
        }
        Text(qty(s.quantity), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
        Text(
            rupees(s.amount),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.width(96.dp),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun EmptySheet(closed: Boolean) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 36.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(Icons.Filled.Mic, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(12.dp))
        Text(
            if (closed) "No sales were written on this day." else "No sales yet",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        if (!closed) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Tap Speak and say something like\n“School bag 2 piece 900 cash”\nor tap Type to write it.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun SummaryLines(state: DayState) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SummaryLine("Sales", "${state.totals.count}")
        SummaryLine("Cash", rupees(state.totals.cash))
        SummaryLine("Online", rupees(state.totals.online))
        HorizontalDivider(Modifier.padding(vertical = 4.dp))
        SummaryLine("Total", rupees(state.totals.total), bold = true)
    }
}

@Composable
private fun SummaryLine(label: String, value: String, bold: Boolean = false) {
    Row(Modifier.fillMaxWidth()) {
        Text(label, Modifier.weight(1f), fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)
        Text(value, fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold, fontSize = if (bold) 20.sp else 16.sp)
    }
}

fun share(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Share sales"))
}
