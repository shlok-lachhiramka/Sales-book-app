package com.shlok.salesbook.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.shlok.salesbook.data.DayBook
import com.shlok.salesbook.data.PaymentMode
import com.shlok.salesbook.data.Prefs
import com.shlok.salesbook.data.SaleEntry
import com.shlok.salesbook.data.SalesRepository
import com.shlok.salesbook.data.Totals
import com.shlok.salesbook.data.VoiceLanguage
import com.shlok.salesbook.data.totals
import com.shlok.salesbook.util.Dates
import com.shlok.salesbook.util.qty
import com.shlok.salesbook.util.rupees
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class DayState(
    val date: String,
    val day: DayBook?,
    val sales: List<SaleEntry>,
    val totals: Totals,
) {
    val isClosed get() = day?.isClosed == true
}

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val repo: SalesRepository,
    val prefs: Prefs,
) : ViewModel() {

    private val _date = MutableStateFlow(Dates.today())
    val date: StateFlow<String> = _date.asStateFlow()

    val dayState: StateFlow<DayState> = _date.flatMapLatest { d ->
        combine(repo.day(d), repo.sales(d)) { day, sales -> DayState(d, day, sales, sales.totals()) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), DayState(Dates.today(), null, emptyList(), Totals()))

    val knownItems = repo.knownItems().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val daySummaries = repo.daySummaries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val monthSummaries = repo.monthSummaries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val yearSummaries = repo.yearSummaries().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun topItems(prefix: String) = repo.topItems(prefix)

    fun openDate(date: String) { _date.value = date }
    fun goToday() { _date.value = Dates.today() }
    fun shiftDay(days: Long) { _date.value = Dates.shift(_date.value, days) }

    fun save(entry: SaleEntry) = viewModelScope.launch {
        if (entry.id == 0L) repo.addSale(entry.copy(date = _date.value)) else repo.updateSale(entry)
    }

    fun delete(entry: SaleEntry) = viewModelScope.launch { repo.deleteSale(entry) }

    /** Put a deleted line back (for the Undo button). */
    fun restore(entry: SaleEntry) = viewModelScope.launch { repo.addSale(entry) }

    fun closeDay() = viewModelScope.launch { repo.closeDay(_date.value) }
    fun reopenDay() = viewModelScope.launch { repo.reopenDay(_date.value) }

    suspend fun suggestedUnitPrice(item: String): Double? =
        if (item.isBlank()) null else repo.lastUnitPrice(item)

    fun setVoice(v: VoiceLanguage) = prefs.setVoice(v)

    suspend fun snapshot() = repo.snapshot()
    suspend fun restoreAll(days: List<DayBook>, sales: List<SaleEntry>) = repo.restore(days, sales)

    /** Text for WhatsApp / SMS. */
    fun shareText(state: DayState): String = buildString {
        append("*Sales Book – ").append(Dates.long(state.date)).append("*\n\n")
        state.sales.forEachIndexed { i, s ->
            append(i + 1).append(". ").append(s.itemName)
            append(" × ").append(qty(s.quantity))
            append(" — ").append(rupees(s.amount))
            append(if (s.payment == PaymentMode.CASH) " (Cash)" else " (Online)").append('\n')
        }
        append("\n*Total: ").append(rupees(state.totals.total)).append("*\n")
        append("Cash: ").append(rupees(state.totals.cash)).append('\n')
        append("Online: ").append(rupees(state.totals.online))
    }
}
